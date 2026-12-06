package com.cinema.booking.service;

import com.cinema.booking.client.*;
import com.cinema.booking.dto.*;
import com.cinema.booking.entity.*;
import com.cinema.booking.exception.ApiException;
import com.cinema.booking.repository.BookingRepository;
import com.cinema.booking.repository.BookingSeatRepository;
import com.cinema.booking.security.AuthHelper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDateTime;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Nghiệp vụ đặt vé. Dùng TransactionTemplate thay cho @Transactional cả hàm để
 * KHÔNG giữ transaction
 * (và khóa dòng) trong lúc chờ HTTP tới Movie Service hoặc Payment Service.
 */
@Service
public class BookingService {

    private static final Logger log = LoggerFactory.getLogger(BookingService.class);

    private final BookingRepository bookings;
    private final BookingSeatRepository bookingSeats;
    private final MovieClient movieClient;
    private final PaymentClient paymentClient;
    private final TransactionTemplate tx;
    private final int holdMinutes;
    private final int maxSeats;

    public BookingService(BookingRepository bookings,
            BookingSeatRepository bookingSeats,
            MovieClient movieClient,
            PaymentClient paymentClient,
            PlatformTransactionManager txManager,
            @Value("${cinema.booking.hold-minutes:5}") int holdMinutes,
            @Value("${cinema.booking.max-seats:8}") int maxSeats) {
        this.bookings = bookings;
        this.bookingSeats = bookingSeats;
        this.movieClient = movieClient;
        this.paymentClient = paymentClient;
        this.tx = new TransactionTemplate(txManager);
        this.holdMinutes = holdMinutes;
        this.maxSeats = maxSeats;
    }

    // ================= Trạng thái ghế (công khai) =================

    public SeatStatusResponse getSeatStatus(Long showtimeId) {
        List<SeatStatusResponse.Item> items = bookingSeats.findActiveSeats(showtimeId, LocalDateTime.now()).stream()
                .map(h -> new SeatStatusResponse.Item(
                        h.getSeatId(),
                        h.getStatus() == BookingStatus.CONFIRMED ? SeatState.SOLD : SeatState.HELD))
                .toList();
        return new SeatStatusResponse(showtimeId, items);
    }

    // ================= Tạo đơn và giữ ghế =================

    public BookingResponse create(Long userId, CreateBookingRequest req) {
        Set<Long> seatIds = new LinkedHashSet<>(req.seatIds());
        if (seatIds.size() > maxSeats) {
            throw ApiException.badRequest("Mỗi đơn chỉ được đặt tối đa " + maxSeats + " ghế");
        }

        // 1. Hỏi Movie Service: suất chiếu, ghế hợp lệ, giá (gọi HTTP, chưa mở
        // transaction)
        ShowtimeInfo showtime = movieClient.getShowtime(req.showtimeId());
        if (!showtime.startTime().isAfter(LocalDateTime.now())) {
            throw ApiException.badRequest("Suất chiếu đã bắt đầu, không thể đặt vé");
        }
        SeatLayout layout = movieClient.getSeatLayout(req.showtimeId());
        Map<Long, SeatLayout.SeatInfo> layoutById = layout.seats().stream()
                .collect(Collectors.toMap(SeatLayout.SeatInfo::id, Function.identity(), (a, b) -> a));

        List<SeatLayout.SeatInfo> chosen = new ArrayList<>();
        for (Long seatId : seatIds) {
            SeatLayout.SeatInfo seat = layoutById.get(seatId);
            if (seat == null) {
                throw ApiException.notFound("Không tìm thấy ghế " + seatId + " trong suất chiếu này");
            }
            chosen.add(seat);
        }
        long total = chosen.stream().mapToLong(SeatLayout.SeatInfo::price).sum();

        // 2. Giữ ghế nguyên tử trong một transaction ngắn
        try {
            return tx.execute(status -> {
                LocalDateTime now = LocalDateTime.now();
                expireOverdue(now); // dọn đơn quá hạn để ghế của chúng được trả lại ngay

                List<String> keys = chosen.stream()
                        .map(s -> BookingSeat.lockKeyOf(req.showtimeId(), s.id()))
                        .toList();
                List<BookingSeat> taken = bookingSeats.findByLockKeyIn(keys);
                if (!taken.isEmpty()) {
                    String labels = taken.stream().map(BookingSeat::getSeatLabel).collect(Collectors.joining(", "));
                    throw ApiException.conflict("Ghế " + labels + " đã được giữ hoặc đã bán");
                }

                Booking booking = new Booking();
                booking.setUserId(userId);
                booking.setShowtimeId(req.showtimeId());
                booking.setStatus(BookingStatus.PENDING_PAYMENT);
                booking.setTotalAmount(total);
                booking.setCreatedAt(now);
                booking.setExpiresAt(now.plusMinutes(holdMinutes));
                booking.setMovieTitle(showtime.movieTitle());
                booking.setCinemaName(showtime.cinemaName());
                booking.setRoomName(showtime.roomName());
                booking.setStartTime(showtime.startTime());
                for (SeatLayout.SeatInfo s : chosen) {
                    BookingSeat bs = new BookingSeat();
                    bs.setShowtimeId(req.showtimeId());
                    bs.setSeatId(s.id());
                    bs.setSeatLabel(s.label());
                    bs.setPrice(s.price());
                    bs.setLockKey(BookingSeat.lockKeyOf(req.showtimeId(), s.id()));
                    booking.addSeat(bs);
                }
                // flush ngay: nếu hai request cùng lúc thì ràng buộc UNIQUE (lock_key) chỉ cho
                // một request thắng
                bookings.saveAndFlush(booking);
                return BookingResponse.from(booking);
            });
        } catch (DataIntegrityViolationException e) {
            throw ApiException.conflict("Ghế vừa được người khác giữ, vui lòng chọn ghế khác");
        }
    }

    // ================= Xem đơn =================

    public List<BookingResponse> myBookings(Long userId) {
        return bookings.findByUserIdOrderByCreatedAtDesc(userId).stream().map(BookingResponse::from).toList();
    }

    public BookingResponse getById(Long id, Long userId, String role) {
        Booking booking = find(id);
        if (!AuthHelper.isAdmin(role) && !booking.getUserId().equals(userId)) {
            throw ApiException.forbidden("Bạn không phải chủ của đơn đặt vé này");
        }
        return BookingResponse.from(booking);
    }

    public List<BookingResponse> listAll(BookingStatus status, Long showtimeId) {
        return bookings.search(status, showtimeId).stream().map(BookingResponse::from).toList();
    }

    // ================= Thanh toán =================

    public BookingResponse pay(Long id, Long userId, PayRequest req) {
        // Bước 1: kiểm tra (chưa khóa, chưa gọi Payment)
        Booking booking = find(id);
        if (!booking.getUserId().equals(userId)) {
            throw ApiException.forbidden("Bạn không phải chủ của đơn đặt vé này");
        }
        if (booking.getStatus() == BookingStatus.CONFIRMED) {
            // Chống thanh toán lặp: trả lại đúng kết quả cũ
            return BookingResponse.from(booking, confirmedPayment(booking));
        }
        requirePending(booking);
        if (booking.getExpiresAt().isBefore(LocalDateTime.now())) {
            throw ApiException.conflict("Đơn đặt vé đã hết hạn giữ ghế"); // job sẽ chuyển sang EXPIRED
        }

        // Bước 2: gọi Payment Service (đồng bộ), không giữ transaction
        PaymentResult result = paymentClient.pay(new PaymentRequest(
                booking.getId(), userId, booking.getTotalAmount(), req.method(), req.simulateResult()));

        // Bước 3: áp dụng kết quả, khóa dòng để không đè với job hết hạn hoặc lần thanh
        // toán song song
        return tx.execute(status -> {
            Booking locked = bookings.findByIdForUpdate(id)
                    .orElseThrow(() -> ApiException.notFound("Không tìm thấy đơn đặt vé " + id));
            if (locked.getStatus() == BookingStatus.CONFIRMED) {
                return BookingResponse.from(locked, confirmedPayment(locked));
            }
            if (locked.getStatus() != BookingStatus.PENDING_PAYMENT) {
                // Đơn bị hủy hoặc hết hạn đúng lúc đang thanh toán.
                // TODO: nếu result.status() == SUCCESS thì cần hoàn tiền (bên Payment Service
                // chưa có endpoint).
                throw ApiException.conflict("Đơn đặt vé không còn ở trạng thái chờ thanh toán");
            }

            PaymentSummary summary = new PaymentSummary(
                    result.paymentId(), result.status(),
                    result.method() != null ? result.method() : req.method(),
                    result.amount() != null ? result.amount() : locked.getTotalAmount(),
                    result.paymentLinkId(),
                    result.checkoutUrl());

            // Ghi nhận paymentId ngay cả khi PayOS còn chờ để callback sau này
            // được đối chiếu với đúng giao dịch.
            locked.setPaymentId(result.paymentId());
            locked.setPaymentMethod(summary.method());

            if (result.status() == PaymentStatus.SUCCESS) {
                locked.setStatus(BookingStatus.CONFIRMED); // ghế chuyển SOLD (vẫn giữ lock_key)
                locked.setPaidAt(LocalDateTime.now());
                locked.setTicketCode(newTicketCode(locked.getId()));
            } else if (result.status() == PaymentStatus.PENDING) {
                // Giữ đơn và ghế; webhook hợp lệ sẽ hoàn tất booking sau.
                return BookingResponse.from(locked, summary);
            } else {
                // Hành động bù: hủy đơn, trả ghế. Vẫn trả HTTP 200 để Frontend hiển thị kết
                // quả.
                locked.setStatus(BookingStatus.CANCELLED);
                locked.releaseSeats();
            }
            return BookingResponse.from(locked, summary);
        });
    }

    /** Áp dụng kết quả cuối từ Payment Service, khóa booking để callback lặp an toàn. */
    public BookingResponse applyPaymentResult(Long bookingId, PaymentResultNotification result) {
        return tx.execute(status -> {
            Booking booking = bookings.findByIdForUpdate(bookingId)
                    .orElseThrow(() -> ApiException.notFound("Không tìm thấy đơn đặt vé " + bookingId));

            if (result.status() == PaymentStatus.PENDING) {
                throw ApiException.badRequest("Callback phải chứa trạng thái thanh toán cuối cùng");
            }
            if (!booking.getTotalAmount().equals(result.amount())) {
                throw ApiException.conflict("Số tiền thanh toán không khớp đơn đặt vé");
            }
            if (booking.getPaymentId() != null && !booking.getPaymentId().equals(result.paymentId())) {
                throw ApiException.conflict("Payment ID không khớp giao dịch của đơn đặt vé");
            }

            // Callback gửi lại sau khi đã áp dụng: trả kết quả hiện tại, không phát hành vé mới.
            if (booking.getStatus() == BookingStatus.CONFIRMED) {
                if (result.status() == PaymentStatus.SUCCESS
                        && Objects.equals(booking.getPaymentId(), result.paymentId())) {
                    return BookingResponse.from(booking, confirmedPayment(booking));
                }
                throw ApiException.conflict("Đơn đã được xác nhận với kết quả thanh toán khác");
            }
            if (booking.getStatus() == BookingStatus.CANCELLED || booking.getStatus() == BookingStatus.EXPIRED) {
                if (result.status() == PaymentStatus.FAILED
                        && Objects.equals(booking.getPaymentId(), result.paymentId())) {
                    return BookingResponse.from(booking,
                            new PaymentSummary(result.paymentId(), result.status(), result.method(), result.amount(), null, null));
                }
                throw ApiException.conflict("Đơn đã hủy hoặc hết hạn trước khi nhận kết quả thanh toán");
            }
            if (booking.getStatus() != BookingStatus.PENDING_PAYMENT) {
                throw ApiException.conflict("Đơn không ở trạng thái chờ thanh toán");
            }

            booking.setPaymentId(result.paymentId());
            booking.setPaymentMethod(result.method());
            if (result.status() == PaymentStatus.SUCCESS) {
                booking.setStatus(BookingStatus.CONFIRMED);
                booking.setPaidAt(LocalDateTime.now());
                if (booking.getTicketCode() == null) {
                    booking.setTicketCode(newTicketCode(booking.getId()));
                }
            } else {
                booking.setStatus(BookingStatus.CANCELLED);
                booking.releaseSeats();
            }

            PaymentSummary summary = new PaymentSummary(
                    result.paymentId(), result.status(), result.method(), result.amount(), null, null);
            return BookingResponse.from(booking, summary);
        });
    }

    // ================= Hủy đơn =================

    public BookingResponse cancel(Long id, Long userId, String role) {
        return tx.execute(status -> {
            Booking booking = bookings.findByIdForUpdate(id)
                    .orElseThrow(() -> ApiException.notFound("Không tìm thấy đơn đặt vé " + id));
            if (!AuthHelper.isAdmin(role) && !booking.getUserId().equals(userId)) {
                throw ApiException.forbidden("Bạn không phải chủ của đơn đặt vé này");
            }
            if (booking.getStatus() != BookingStatus.PENDING_PAYMENT) {
                throw ApiException.conflict("Chỉ có thể hủy đơn đang chờ thanh toán");
            }
            booking.setStatus(BookingStatus.CANCELLED);
            booking.releaseSeats();
            return BookingResponse.from(booking);
        });
    }

    // ================= Hết hạn giữ ghế =================

    /**
     * Chuyển các đơn PENDING_PAYMENT quá expiresAt sang EXPIRED và trả ghế. Trả về
     * số đơn đã xử lý.
     */
    public int expireOverdue() {
        Integer count = tx.execute(status -> expireOverdue(LocalDateTime.now()));
        return count == null ? 0 : count;
    }

    /** Phải gọi bên trong transaction. */
    private int expireOverdue(LocalDateTime now) {
        List<Booking> overdue = bookings.findByStatusAndExpiresAtBefore(BookingStatus.PENDING_PAYMENT, now);
        for (Booking b : overdue) {
            b.setStatus(BookingStatus.EXPIRED);
            b.releaseSeats();
        }
        if (!overdue.isEmpty()) {
            log.info("Đã chuyển {} đơn quá hạn giữ ghế sang EXPIRED", overdue.size());
        }
        return overdue.size();
    }

    // ================= Hàm phụ =================

    private Booking find(Long id) {
        return bookings.findById(id)
                .orElseThrow(() -> ApiException.notFound("Không tìm thấy đơn đặt vé " + id));
    }

    private void requirePending(Booking booking) {
        if (booking.getStatus() == BookingStatus.EXPIRED) {
            throw ApiException.conflict("Đơn đặt vé đã hết hạn giữ ghế");
        }
        if (booking.getStatus() == BookingStatus.CANCELLED) {
            throw ApiException.conflict("Đơn đặt vé đã bị hủy");
        }
    }

    private PaymentSummary confirmedPayment(Booking b) {
        return new PaymentSummary(b.getPaymentId(), PaymentStatus.SUCCESS, b.getPaymentMethod(), b.getTotalAmount(),
                null, null);
    }

    private String newTicketCode(Long bookingId) {
        String random = UUID.randomUUID().toString().replace("-", "").substring(0, 5).toUpperCase();
        return "CB-" + bookingId + "-" + random;
    }
}

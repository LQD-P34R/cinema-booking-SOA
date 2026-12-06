# Chạy và kiểm tra thanh toán PayOS

Hướng dẫn này áp dụng cho môi trường phát triển. Provider mặc định là `mock`; chỉ bật `payos` khi có bộ khóa kênh PayOS đã được cấp và xoay vòng an toàn.

## 1. Chuẩn bị cấu hình

Ở thư mục gốc repo, tạo `.env` từ `.env.example` nếu chưa có:

```powershell
Copy-Item .env.example .env
```

Nếu `.env` đã tồn tại, giữ file đó và chỉ chỉnh các biến cần thiết. Đặt:

```dotenv
PAYMENT_PROVIDER=payos
PAYOS_CLIENT_ID=<Client ID của kênh>
PAYOS_API_KEY=<API Key của kênh>
PAYOS_CHECKSUM_KEY=<Checksum Key của kênh>
INTERNAL_SERVICE_TOKEN=<chuỗi ngẫu nhiên riêng, tối thiểu 32 ký tự>
```

Payment Service và Booking Service phải nhận cùng một `INTERNAL_SERVICE_TOKEN`. Có thể tạo token cục bộ trong PowerShell bằng:

```powershell
([guid]::NewGuid().ToString("N") + [guid]::NewGuid().ToString("N"))
```

Đặt `PAYOS_RETURN_URL` và `PAYOS_CANCEL_URL` theo địa chỉ Frontend. Đây chỉ là URL điều hướng; không dùng các URL này để kết luận thanh toán thành công. Không đưa `.env`, khóa PayOS hoặc token vào Git, ảnh chụp terminal hay chat.

## 2. Khởi động hệ thống

Tại thư mục gốc:

```powershell
docker compose config -q
docker compose up -d --build
docker compose ps
```

Kiểm tra log của hai service:

```powershell
docker compose logs -f booking-service payment-service
```

Trong log cần thấy cả hai ứng dụng Spring Boot đã khởi động và Payment Service kết nối được MySQL. Nếu `8084` hoặc `8083` đã được Docker chiếm, không chạy thêm một bản Maven trực tiếp trên cùng cổng.

## 3. Kiểm tra webhook cục bộ

PayOS không thể gọi `localhost`. Dùng địa chỉ HTTPS công khai hoặc HTTPS tunnel trỏ tới cổng `8084`, sau đó cấu hình URL webhook trong PayOS:

```text
https://<host-cong-khai>/webhooks/payos
```

Xác nhận URL theo quy trình PayOS. Khi xác nhận, PayOS có thể gửi payload mẫu không gắn với một payment đang lưu. Service xác minh chữ ký rồi ACK `200` payload hợp lệ không khớp giao dịch và ghi log; webhook sai chữ ký vẫn phải bị từ chối. Sau đó tiếp tục bằng một giao dịch checkout có `orderCode` và số tiền khớp dữ liệu Payment.

## 4. Kiểm tra luồng giao dịch

1. Đăng nhập Frontend, tạo booking và bắt đầu thanh toán bằng `BANK_TRANSFER`.
2. Xác nhận response ban đầu có booking `PENDING_PAYMENT`, payment `PENDING`, `paymentLinkId` và `checkoutUrl`.
3. Mở checkout link và thanh toán theo môi trường PayOS của kênh.
4. Theo dõi `docker compose logs -f payment-service booking-service` để xác nhận Payment nhận webhook, gọi API Booking nội bộ và nhận phản hồi thành công.
5. Tải lại booking. Kết quả thành công phải có `CONFIRMED`, `ticketCode` và `paidAt`; Payment phải có `SUCCESS`.
6. Gửi lại webhook cùng giao dịch nếu công cụ PayOS cho phép. Booking không được phát hành ticketCode mới hoặc thay đổi trạng thái lần nữa.

Không tự sửa chữ ký để mô phỏng webhook thành công ở môi trường đang dùng khóa thật. Unit test trong repository dùng mock để kiểm tra logic; kiểm chứng thanh toán PayOS thật cần webhook do PayOS gửi.

## 5. Kiểm tra quyền endpoint nội bộ

Endpoint Booking nội bộ là `POST /internal/bookings/{bookingId}/payment-result`. Chỉ Payment Service được gọi với header `X-Internal-Service-Token`; Gateway không định tuyến `/internal/**`. Gọi thiếu hoặc sai token phải nhận `401`. Không mở endpoint này cho Frontend.

Payment Service chỉ trả `2xx` cho PayOS sau khi Booking đã xác nhận callback. Nếu Booking tạm thời không sẵn sàng, webhook cần trả `5xx` để PayOS retry. Callback lặp được xử lý idempotent.

## 6. Chạy test và kiểm tra thay đổi

```powershell
mvn -f services/booking-service/pom.xml test
mvn -f services/payment-service/pom.xml test
docker compose config -q
git diff --check
```

Các test tự động tập trung vào cập nhật trạng thái booking/payment và callback lặp. Chúng không thay cho lần kiểm thử PayOS thật với HTTPS công khai.

## 7. Giới hạn cần theo dõi

- Booking hết hạn hoặc bị hủy trước khi webhook thành công có thể tạo ra giao dịch đã thu tiền nhưng booking không còn khả năng xác nhận; cần chính sách hoàn tiền/đối soát trước khi vận hành thật.
- Nếu webhook URL của tunnel thay đổi, cập nhật lại URL đã đăng ký trong PayOS.
- Nếu Payment Service không nhận được phản hồi Booking, PayOS có thể retry webhook; theo dõi log và trạng thái giao dịch để phát hiện lỗi cấu hình `INTERNAL_SERVICE_TOKEN` hoặc địa chỉ `BOOKING_SERVICE_URL`.

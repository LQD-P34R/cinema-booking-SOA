package com.cinema.booking.client;

import com.cinema.booking.exception.ApiException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/** Gọi Movie Service (đồng bộ, REST). Chỉ đọc, các endpoint này công khai nên không cần header xác thực. */
@Component
public class MovieClient {

    private final RestClient rest;

    public MovieClient(RestClient.Builder builder, @Value("${services.movie.url}") String baseUrl) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(3000);
        factory.setReadTimeout(5000);
        this.rest = builder.baseUrl(baseUrl).requestFactory(factory).build();
    }

    public ShowtimeInfo getShowtime(Long showtimeId) {
        return get("/api/showtimes/{id}", showtimeId, ShowtimeInfo.class);
    }

    public SeatLayout getSeatLayout(Long showtimeId) {
        return get("/api/showtimes/{id}/seats", showtimeId, SeatLayout.class);
    }

    private <T> T get(String uri, Long showtimeId, Class<T> type) {
        try {
            T body = rest.get().uri(uri, showtimeId).retrieve().body(type);
            if (body == null) {
                throw ApiException.notFound("Không tìm thấy suất chiếu " + showtimeId);
            }
            return body;
        } catch (HttpClientErrorException.NotFound e) {
            throw ApiException.notFound("Không tìm thấy suất chiếu " + showtimeId);
        } catch (RestClientException e) {
            throw ApiException.serviceUnavailable("Không kết nối được Movie Service, vui lòng thử lại sau");
        }
    }
}

package ru.etu.hotel.controller;

import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import ru.etu.hotel.dto.BookingExtraRequest;
import ru.etu.hotel.dto.BookingRequest;
import ru.etu.hotel.dto.BookingResponse;
import ru.etu.hotel.dto.PaymentRequest;
import ru.etu.hotel.dto.ReviewRequest;
import ru.etu.hotel.dto.ReviewResponse;
import ru.etu.hotel.model.enums.BookingStatus;
import ru.etu.hotel.service.BookingService;
import ru.etu.hotel.service.ReviewService;
import ru.etu.hotel.service.pricing.PriceQuote;

@RestController
@RequestMapping("/api/bookings")
public class BookingController {

    private final BookingService bookingService;
    private final ReviewService reviewService;

    public BookingController(BookingService bookingService, ReviewService reviewService) {
        this.bookingService = bookingService;
        this.reviewService = reviewService;
    }

    // ----------------------------------------------------------------- CRUD

    @GetMapping
    public List<BookingResponse> findAll(@RequestParam(required = false) BookingStatus status,
                                         @RequestParam(required = false) Long guestId) {
        return bookingService.findAll(status, guestId);
    }

    @GetMapping("/{id}")
    public BookingResponse findById(@PathVariable Long id) {
        return bookingService.findById(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public BookingResponse create(@Valid @RequestBody BookingRequest request) {
        return bookingService.create(request);
    }

    @PutMapping("/{id}")
    public BookingResponse update(@PathVariable Long id, @Valid @RequestBody BookingRequest request) {
        return bookingService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        bookingService.delete(id);
    }

    /** Предварительный расчёт стоимости с детализацией скидок и наценок. */
    @GetMapping("/quote")
    public PriceQuote quote(@RequestParam Long roomId,
                            @RequestParam(required = false) Long guestId,
                            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate checkIn,
                            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate checkOut) {
        return bookingService.quote(roomId, guestId, checkIn, checkOut);
    }

    // ----------------------------------------------------------------- жизненный цикл

    @PostMapping("/{id}/confirm")
    public BookingResponse confirm(@PathVariable Long id) {
        return bookingService.confirm(id);
    }

    @PostMapping("/{id}/cancel")
    public BookingResponse cancel(@PathVariable Long id) {
        return bookingService.cancel(id);
    }

    @PostMapping("/{id}/check-in")
    public BookingResponse checkIn(@PathVariable Long id) {
        return bookingService.checkIn(id);
    }

    @PostMapping("/{id}/check-out")
    public BookingResponse checkOut(@PathVariable Long id) {
        return bookingService.checkOut(id);
    }

    // ----------------------------------------------------------------- услуги, оплата, отзыв

    @PostMapping("/{id}/extras")
    public BookingResponse addExtra(@PathVariable Long id, @Valid @RequestBody BookingExtraRequest request) {
        return bookingService.addExtra(id, request);
    }

    @PostMapping("/{id}/payments")
    public BookingResponse addPayment(@PathVariable Long id, @Valid @RequestBody PaymentRequest request) {
        return bookingService.addPayment(id, request);
    }

    @PostMapping("/{id}/review")
    @ResponseStatus(HttpStatus.CREATED)
    public ReviewResponse addReview(@PathVariable Long id, @Valid @RequestBody ReviewRequest request) {
        return reviewService.create(id, request);
    }
}

package ru.etu.hotel.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import ru.etu.hotel.model.entity.Booking;
import ru.etu.hotel.model.enums.BookingStatus;

public record BookingResponse(
        Long id,
        Long guestId,
        String guestName,
        Long roomId,
        String roomNumber,
        LocalDate checkInDate,
        LocalDate checkOutDate,
        long nights,
        int guestsCount,
        BookingStatus status,
        BigDecimal accommodationPrice,
        BigDecimal extrasTotal,
        BigDecimal totalPrice,
        BigDecimal paidAmount,
        BigDecimal balance,
        String specialRequests,
        LocalDateTime actualCheckIn,
        LocalDateTime actualCheckOut,
        List<BookingExtraResponse> extras,
        List<PaymentResponse> payments) {

    public static BookingResponse from(Booking b) {
        return new BookingResponse(
                b.getId(),
                b.getGuest().getId(),
                b.getGuest().getFullName(),
                b.getRoom().getId(),
                b.getRoom().getNumber(),
                b.getPeriod().getCheckInDate(),
                b.getPeriod().getCheckOutDate(),
                b.getPeriod().getNights(),
                b.getGuestsCount(),
                b.getStatus(),
                b.getAccommodationPrice(),
                b.getExtrasTotal(),
                b.getTotalPrice(),
                b.getPaidAmount(),
                b.getBalance(),
                b.getSpecialRequests(),
                b.getActualCheckIn(),
                b.getActualCheckOut(),
                b.getExtras().stream().map(BookingExtraResponse::from).toList(),
                b.getPayments().stream().map(PaymentResponse::from).toList());
    }
}

package ru.etu.hotel.dto;

import java.time.LocalDateTime;
import ru.etu.hotel.model.entity.Review;

public record ReviewResponse(Long id, Long bookingId, String guestName, String roomNumber, int rating,
                             String comment, LocalDateTime createdAt) {

    public static ReviewResponse from(Review review) {
        return new ReviewResponse(review.getId(), review.getBooking().getId(),
                review.getBooking().getGuest().getFullName(), review.getBooking().getRoom().getNumber(),
                review.getRating(), review.getComment(), review.getCreatedAt());
    }
}

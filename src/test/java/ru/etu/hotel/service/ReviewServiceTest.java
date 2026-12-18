package ru.etu.hotel.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static ru.etu.hotel.TestData.MONDAY;

import java.math.BigDecimal;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import ru.etu.hotel.TestData;
import ru.etu.hotel.dto.ReviewRequest;
import ru.etu.hotel.dto.ReviewResponse;
import ru.etu.hotel.exception.BusinessRuleException;
import ru.etu.hotel.exception.NotFoundException;
import ru.etu.hotel.model.entity.Booking;
import ru.etu.hotel.model.entity.Review;
import ru.etu.hotel.model.enums.PaymentMethod;
import ru.etu.hotel.repository.ReviewRepository;

@ExtendWith(MockitoExtension.class)
class ReviewServiceTest {

    @Mock
    private ReviewRepository reviewRepository;
    @Mock
    private BookingService bookingService;
    @InjectMocks
    private ReviewService reviewService;

    private Booking booking;

    @BeforeEach
    void setUp() {
        booking = new Booking(TestData.guest(1L), TestData.room(1L, "101", 1000, 2), TestData.period(MONDAY, 1), 1,
                BigDecimal.valueOf(1000));
        booking.setId(5L);
    }

    private void completeStay() {
        booking.confirm();
        booking.checkIn(MONDAY.atTime(14, 0));
        booking.addPayment(BigDecimal.valueOf(1000), PaymentMethod.CARD, MONDAY.atTime(14, 5));
        booking.checkOut(MONDAY.plusDays(1).atTime(11, 0));
    }

    @Test
    void reviewIsCreatedAfterCheckOut() {
        completeStay();
        when(bookingService.getEntity(5L)).thenReturn(booking);
        when(reviewRepository.save(any(Review.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ReviewResponse response = reviewService.create(5L, new ReviewRequest(5, "Отлично"));

        assertThat(response.rating()).isEqualTo(5);
        assertThat(response.roomNumber()).isEqualTo("101");
    }

    @Test
    void reviewBeforeCheckOutIsRejected() {
        when(bookingService.getEntity(5L)).thenReturn(booking);

        assertThatThrownBy(() -> reviewService.create(5L, new ReviewRequest(5, null)))
                .isInstanceOf(BusinessRuleException.class);
        verify(reviewRepository, never()).save(any());
    }

    @Test
    void secondReviewIsRejected() {
        when(reviewRepository.existsByBookingId(5L)).thenReturn(true);

        assertThatThrownBy(() -> reviewService.create(5L, new ReviewRequest(4, null)))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void deletingUnknownReviewFails() {
        when(reviewRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> reviewService.delete(99L)).isInstanceOf(NotFoundException.class);
    }
}

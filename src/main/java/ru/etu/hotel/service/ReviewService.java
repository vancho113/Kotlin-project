package ru.etu.hotel.service;

import java.util.List;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.etu.hotel.dto.ReviewRequest;
import ru.etu.hotel.dto.ReviewResponse;
import ru.etu.hotel.exception.BusinessRuleException;
import ru.etu.hotel.exception.NotFoundException;
import ru.etu.hotel.model.entity.Booking;
import ru.etu.hotel.model.entity.Review;
import ru.etu.hotel.repository.ReviewRepository;

@Service
public class ReviewService {

    private final ReviewRepository reviewRepository;
    private final BookingService bookingService;

    public ReviewService(ReviewRepository reviewRepository, BookingService bookingService) {
        this.reviewRepository = reviewRepository;
        this.bookingService = bookingService;
    }

    @Transactional
    public ReviewResponse create(Long bookingId, ReviewRequest request) {
        if (reviewRepository.existsByBookingId(bookingId)) {
            throw new BusinessRuleException("Отзыв по этому бронированию уже оставлен");
        }
        Booking booking = bookingService.getEntity(bookingId);
        Review review = new Review(booking, request.rating(), request.comment());
        return ReviewResponse.from(reviewRepository.save(review));
    }

    @Transactional(readOnly = true)
    public List<ReviewResponse> findAll() {
        return reviewRepository.findAll(Sort.by(Sort.Direction.DESC, "createdAt")).stream()
                .map(ReviewResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public ReviewResponse findById(Long id) {
        return ReviewResponse.from(getEntity(id));
    }

    /** Удаление отзыва (модерация администратором). */
    @Transactional
    public void delete(Long id) {
        reviewRepository.delete(getEntity(id));
    }

    @Transactional(readOnly = true)
    public List<ReviewResponse> findByRoom(Long roomId) {
        return reviewRepository.findByBookingRoomIdOrderByCreatedAtDesc(roomId).stream()
                .map(ReviewResponse::from)
                .toList();
    }

    private Review getEntity(Long id) {
        return reviewRepository.findById(id).orElseThrow(() -> new NotFoundException("Отзыв", id));
    }
}

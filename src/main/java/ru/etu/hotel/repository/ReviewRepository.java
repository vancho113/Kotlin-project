package ru.etu.hotel.repository;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import ru.etu.hotel.model.entity.Review;

public interface ReviewRepository extends JpaRepository<Review, Long> {

    boolean existsByBookingId(Long bookingId);

    List<Review> findByBookingRoomIdOrderByCreatedAtDesc(Long roomId);

    @Query("select avg(r.rating) from Review r")
    Double findAverageRating();
}

package ru.etu.hotel.repository;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import ru.etu.hotel.model.entity.Room;
import ru.etu.hotel.model.enums.BookingStatus;
import ru.etu.hotel.model.enums.RoomStatus;

public interface RoomRepository extends JpaRepository<Room, Long> {

    Optional<Room> findByNumber(String number);

    boolean existsByNumber(String number);

    List<Room> findByStatusOrderByNumber(RoomStatus status);

    long countByStatus(RoomStatus status);

    boolean existsByCategoryId(Long categoryId);

    /**
     * Свободные номера на период: подходят по вместимости, не на ремонте
     * и не имеют пересекающихся активных бронирований.
     */
    @Query("""
            select r from Room r
            where r.status <> ru.etu.hotel.model.enums.RoomStatus.MAINTENANCE
              and r.category.capacity >= :guests
              and not exists (
                  select b.id from Booking b
                  where b.room = r
                    and b.status in :statuses
                    and b.period.checkInDate < :checkOut
                    and b.period.checkOutDate > :checkIn)
            order by r.category.basePricePerNight, r.number
            """)
    List<Room> findAvailable(@Param("checkIn") LocalDate checkIn,
                             @Param("checkOut") LocalDate checkOut,
                             @Param("guests") int guests,
                             @Param("statuses") Collection<BookingStatus> statuses);
}

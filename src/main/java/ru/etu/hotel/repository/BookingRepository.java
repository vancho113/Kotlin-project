package ru.etu.hotel.repository;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import ru.etu.hotel.model.entity.Booking;
import ru.etu.hotel.model.enums.BookingStatus;

public interface BookingRepository extends JpaRepository<Booking, Long> {

    List<Booking> findByGuestIdOrderByPeriodCheckInDateDesc(Long guestId);

    List<Booking> findByGuestIdAndStatusOrderByPeriodCheckInDateDesc(Long guestId, BookingStatus status);

    boolean existsByRoomId(Long roomId);

    boolean existsByGuestId(Long guestId);

    List<Booking> findByStatusOrderByPeriodCheckInDate(BookingStatus status);

    /**
     * Сколько активных бронирований этого номера пересекаются с периодом.
     * {@code excludeId} — бронирование, которое сейчас редактируется (передайте -1, если такого нет).
     */
    @Query("""
            select count(b) from Booking b
            where b.room.id = :roomId
              and b.id <> :excludeId
              and b.status in :statuses
              and b.period.checkInDate < :checkOut
              and b.period.checkOutDate > :checkIn
            """)
    long countOverlapping(@Param("roomId") Long roomId,
                          @Param("checkIn") LocalDate checkIn,
                          @Param("checkOut") LocalDate checkOut,
                          @Param("excludeId") Long excludeId,
                          @Param("statuses") Collection<BookingStatus> statuses);

    /** Все бронирования с указанными статусами, пересекающиеся с интервалом [from, to). */
    @Query("""
            select b from Booking b
            where b.status in :statuses
              and b.period.checkInDate < :to
              and b.period.checkOutDate > :from
            """)
    List<Booking> findInRange(@Param("from") LocalDate from,
                              @Param("to") LocalDate to,
                              @Param("statuses") Collection<BookingStatus> statuses);

    /** Ожидаемые заезды на дату. */
    @Query("""
            select b from Booking b
            where b.period.checkInDate = :date and b.status = ru.etu.hotel.model.enums.BookingStatus.CONFIRMED
            order by b.room.number
            """)
    List<Booking> findArrivals(@Param("date") LocalDate date);

    /** Ожидаемые выезды на дату. */
    @Query("""
            select b from Booking b
            where b.period.checkOutDate = :date and b.status = ru.etu.hotel.model.enums.BookingStatus.CHECKED_IN
            order by b.room.number
            """)
    List<Booking> findDepartures(@Param("date") LocalDate date);

    /** Гости, которые проживают в отеле в ночь на указанную дату. */
    @Query("""
            select b from Booking b
            where b.status = ru.etu.hotel.model.enums.BookingStatus.CHECKED_IN
              and b.period.checkInDate <= :date
              and b.period.checkOutDate > :date
            """)
    List<Booking> findInHouse(@Param("date") LocalDate date);
}

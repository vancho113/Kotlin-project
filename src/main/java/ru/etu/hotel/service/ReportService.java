package ru.etu.hotel.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.EnumSet;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.etu.hotel.dto.DailySummary;
import ru.etu.hotel.dto.DailySummary.BookingShort;
import ru.etu.hotel.dto.OccupancyDay;
import ru.etu.hotel.dto.OccupancyReport;
import ru.etu.hotel.dto.RevenueReport;
import ru.etu.hotel.model.entity.Booking;
import ru.etu.hotel.model.enums.BookingStatus;
import ru.etu.hotel.model.enums.CleaningStatus;
import ru.etu.hotel.model.enums.RoomStatus;
import ru.etu.hotel.model.value.StayPeriod;
import ru.etu.hotel.repository.BookingRepository;
import ru.etu.hotel.repository.CleaningTaskRepository;
import ru.etu.hotel.repository.PaymentRepository;
import ru.etu.hotel.repository.ReviewRepository;
import ru.etu.hotel.repository.RoomRepository;

/**
 * Отчёты для руководства и ресепшена.
 */
@Service
@Transactional(readOnly = true)
public class ReportService {

    /** Максимальная длина периода для отчёта о загрузке, чтобы не строить отчёт за 100 лет. */
    static final int MAX_REPORT_DAYS = 366;

    private static final EnumSet<BookingStatus> OCCUPYING =
            EnumSet.of(BookingStatus.CONFIRMED, BookingStatus.CHECKED_IN, BookingStatus.CHECKED_OUT);

    private final BookingRepository bookingRepository;
    private final RoomRepository roomRepository;
    private final PaymentRepository paymentRepository;
    private final CleaningTaskRepository cleaningTaskRepository;
    private final ReviewRepository reviewRepository;

    public ReportService(BookingRepository bookingRepository, RoomRepository roomRepository,
                         PaymentRepository paymentRepository, CleaningTaskRepository cleaningTaskRepository,
                         ReviewRepository reviewRepository) {
        this.bookingRepository = bookingRepository;
        this.roomRepository = roomRepository;
        this.paymentRepository = paymentRepository;
        this.cleaningTaskRepository = cleaningTaskRepository;
        this.reviewRepository = reviewRepository;
    }

    /** Сводка на день для ресепшена. */
    public DailySummary dailySummary(LocalDate date) {
        List<BookingShort> arrivals = bookingRepository.findArrivals(date).stream().map(this::toShort).toList();
        List<BookingShort> departures = bookingRepository.findDepartures(date).stream().map(this::toShort).toList();
        int inHouse = bookingRepository.findInHouse(date).stream().mapToInt(Booking::getGuestsCount).sum();
        long openTasks = cleaningTaskRepository.countByScheduledDateAndStatusIn(date,
                List.of(CleaningStatus.SCHEDULED, CleaningStatus.IN_PROGRESS));
        return new DailySummary(date, arrivals, departures, inHouse,
                roomRepository.countByStatus(RoomStatus.AVAILABLE),
                roomRepository.countByStatus(RoomStatus.DIRTY),
                roomRepository.countByStatus(RoomStatus.MAINTENANCE),
                openTasks,
                reviewRepository.findAverageRating());
    }

    /** Загрузка номерного фонда по дням в интервале [from, to). */
    public OccupancyReport occupancy(LocalDate from, LocalDate to) {
        StayPeriod range = new StayPeriod(from, to);
        if (range.getNights() > MAX_REPORT_DAYS) {
            throw new IllegalArgumentException("Период отчёта не может превышать " + MAX_REPORT_DAYS + " дней");
        }
        int totalRooms = (int) roomRepository.count();
        List<Booking> bookings = bookingRepository.findInRange(from, to, OCCUPYING);

        List<OccupancyDay> days = range.getNightDates().stream()
                .map(date -> {
                    int occupied = (int) bookings.stream().filter(b -> b.getPeriod().coversNight(date)).count();
                    return new OccupancyDay(date, occupied, totalRooms, percent(occupied, totalRooms));
                })
                .toList();

        BigDecimal average = days.stream()
                .map(OccupancyDay::occupancyPercent)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .divide(BigDecimal.valueOf(days.size()), 2, RoundingMode.HALF_UP);
        return new OccupancyReport(from, to, average, days);
    }

    /** Сумма поступивших оплат в интервале дат [from, to). */
    public RevenueReport revenue(LocalDate from, LocalDate to) {
        new StayPeriod(from, to); // проверка корректности интервала
        BigDecimal total = paymentRepository.sumBetween(from.atStartOfDay(), to.atStartOfDay());
        return new RevenueReport(from, to, total);
    }

    private BookingShort toShort(Booking booking) {
        return new BookingShort(booking.getId(), booking.getRoom().getNumber(), booking.getGuest().getFullName());
    }

    private static BigDecimal percent(int part, int total) {
        if (total == 0) {
            return BigDecimal.ZERO;
        }
        return BigDecimal.valueOf(part * 100L).divide(BigDecimal.valueOf(total), 2, RoundingMode.HALF_UP);
    }
}

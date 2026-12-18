package ru.etu.hotel.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static ru.etu.hotel.TestData.MONDAY;

import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import ru.etu.hotel.TestData;
import ru.etu.hotel.dto.OccupancyDay;
import ru.etu.hotel.dto.OccupancyReport;
import ru.etu.hotel.model.entity.Booking;
import ru.etu.hotel.repository.BookingRepository;
import ru.etu.hotel.repository.CleaningTaskRepository;
import ru.etu.hotel.repository.PaymentRepository;
import ru.etu.hotel.repository.ReviewRepository;
import ru.etu.hotel.repository.RoomRepository;

@ExtendWith(MockitoExtension.class)
class ReportServiceTest {

    @Mock
    private BookingRepository bookingRepository;
    @Mock
    private RoomRepository roomRepository;
    @Mock
    private PaymentRepository paymentRepository;
    @Mock
    private CleaningTaskRepository cleaningTaskRepository;
    @Mock
    private ReviewRepository reviewRepository;
    @InjectMocks
    private ReportService reportService;

    @Test
    void occupancyIsCountedPerNight() {
        // 4 номера, один занят две ночи из четырёх: 25%, 25%, 0%, 0% → в среднем 12.5%
        Booking booking = new Booking(TestData.guest(1L), TestData.room(1L, "101", 1000, 2),
                TestData.period(MONDAY, 2), 1, BigDecimal.valueOf(2000));
        when(roomRepository.count()).thenReturn(4L);
        when(bookingRepository.findInRange(any(), any(), any())).thenReturn(List.of(booking));

        OccupancyReport report = reportService.occupancy(MONDAY, MONDAY.plusDays(4));

        assertThat(report.days()).extracting(OccupancyDay::occupiedRooms).containsExactly(1, 1, 0, 0);
        assertThat(report.averageOccupancyPercent()).isEqualByComparingTo("12.5");
    }

    @Test
    void emptyHotelHasZeroOccupancy() {
        when(roomRepository.count()).thenReturn(0L);
        when(bookingRepository.findInRange(any(), any(), any())).thenReturn(List.of());

        assertThat(reportService.occupancy(MONDAY, MONDAY.plusDays(1)).averageOccupancyPercent())
                .isEqualByComparingTo("0");
    }

    @Test
    void tooLongPeriodIsRejected() {
        assertThatThrownBy(() -> reportService.occupancy(MONDAY, MONDAY.plusDays(ReportService.MAX_REPORT_DAYS + 1L)))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void revenueDoesNotIncludeLastDay() {
        when(paymentRepository.sumBetween(MONDAY.atStartOfDay(), MONDAY.plusDays(7).atStartOfDay()))
                .thenReturn(BigDecimal.valueOf(15000));

        assertThat(reportService.revenue(MONDAY, MONDAY.plusDays(7)).totalPayments()).isEqualByComparingTo("15000");
    }
}

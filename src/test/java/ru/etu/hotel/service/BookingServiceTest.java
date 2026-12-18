package ru.etu.hotel.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import ru.etu.hotel.TestData;
import ru.etu.hotel.dto.BookingRequest;
import ru.etu.hotel.dto.BookingResponse;
import ru.etu.hotel.exception.BusinessRuleException;
import ru.etu.hotel.model.entity.Booking;
import ru.etu.hotel.model.entity.Guest;
import ru.etu.hotel.model.entity.Room;
import ru.etu.hotel.model.enums.BookingStatus;
import ru.etu.hotel.model.enums.PaymentMethod;
import ru.etu.hotel.model.enums.RoomStatus;
import ru.etu.hotel.repository.BookingRepository;
import ru.etu.hotel.service.pricing.PriceQuote;
import ru.etu.hotel.service.pricing.PricingService;

/**
 * Unit-тесты сервиса бронирований: все зависимости заменены моками Mockito.
 */
@ExtendWith(MockitoExtension.class)
class BookingServiceTest {

    private static final LocalDate TODAY = TestData.MONDAY;

    @Mock
    private BookingRepository bookingRepository;
    @Mock
    private GuestService guestService;
    @Mock
    private RoomService roomService;
    @Mock
    private HotelExtraService extraService;
    @Mock
    private PricingService pricingService;
    @Mock
    private CleaningScheduleService cleaningScheduleService;

    private BookingService bookingService;
    private Guest guest;
    private Room room;

    @BeforeEach
    void setUp() {
        Clock clock = Clock.fixed(TODAY.atTime(12, 0).toInstant(ZoneOffset.UTC), ZoneId.of("UTC"));
        bookingService = new BookingService(bookingRepository, guestService, roomService, extraService,
                pricingService, cleaningScheduleService, clock);
        guest = TestData.guest(1L);
        room = TestData.room(10L, "101", 1000, 2);
    }

    @Test
    void createsBookingWithCalculatedPrice() {
        when(guestService.getEntity(1L)).thenReturn(guest);
        when(roomService.getEntity(10L)).thenReturn(room);
        when(bookingRepository.countOverlapping(eq(10L), any(), any(), anyLong(), any())).thenReturn(0L);
        when(pricingService.quote(any())).thenReturn(
                new PriceQuote(2, BigDecimal.valueOf(1000), BigDecimal.valueOf(2000), List.of(),
                        BigDecimal.valueOf(2000)));
        when(bookingRepository.save(any(Booking.class))).thenAnswer(invocation -> invocation.getArgument(0));

        BookingResponse response = bookingService.create(
                new BookingRequest(1L, 10L, TODAY, TODAY.plusDays(2), 2, "Тихий номер"));

        assertThat(response.status()).isEqualTo(BookingStatus.PENDING);
        assertThat(response.totalPrice()).isEqualByComparingTo("2000");
        assertThat(response.nights()).isEqualTo(2);
        assertThat(response.specialRequests()).isEqualTo("Тихий номер");
    }

    @Test
    void rejectsOverlappingBooking() {
        when(guestService.getEntity(1L)).thenReturn(guest);
        when(roomService.getEntity(10L)).thenReturn(room);
        when(bookingRepository.countOverlapping(eq(10L), any(), any(), anyLong(), any())).thenReturn(1L);

        assertThatThrownBy(() -> bookingService.create(
                new BookingRequest(1L, 10L, TODAY, TODAY.plusDays(2), 1, null)))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("уже забронирован");
        verify(bookingRepository, never()).save(any());
    }

    @Test
    void rejectsCheckInDateInPast() {
        when(guestService.getEntity(1L)).thenReturn(guest);
        when(roomService.getEntity(10L)).thenReturn(room);

        assertThatThrownBy(() -> bookingService.create(
                new BookingRequest(1L, 10L, TODAY.minusDays(1), TODAY.plusDays(1), 1, null)))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("прошлом");
    }

    @Test
    void rejectsRoomUnderMaintenance() {
        room.startMaintenance();
        when(guestService.getEntity(1L)).thenReturn(guest);
        when(roomService.getEntity(10L)).thenReturn(room);

        assertThatThrownBy(() -> bookingService.create(
                new BookingRequest(1L, 10L, TODAY, TODAY.plusDays(1), 1, null)))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("ремонте");
    }

    @Test
    void checkOutSchedulesCleaning() {
        Booking booking = new Booking(guest, room, TestData.period(TODAY.minusDays(2), 2), 1,
                BigDecimal.valueOf(2000));
        booking.confirm();
        booking.checkIn(TODAY.minusDays(2).atTime(14, 0));
        booking.addPayment(BigDecimal.valueOf(2000), PaymentMethod.CARD, TODAY.minusDays(2).atTime(14, 0));
        when(bookingRepository.findById(5L)).thenReturn(Optional.of(booking));

        BookingResponse response = bookingService.checkOut(5L);

        assertThat(response.status()).isEqualTo(BookingStatus.CHECKED_OUT);
        assertThat(room.getStatus()).isEqualTo(RoomStatus.DIRTY);
        verify(cleaningScheduleService).scheduleCheckoutCleaning(room, TODAY);
    }

    @Test
    void cannotDeleteConfirmedBooking() {
        Booking booking = new Booking(guest, room, TestData.period(TODAY, 1), 1, BigDecimal.valueOf(1000));
        booking.confirm();
        when(bookingRepository.findById(5L)).thenReturn(Optional.of(booking));

        assertThatThrownBy(() -> bookingService.delete(5L)).isInstanceOf(BusinessRuleException.class);
        verify(bookingRepository, never()).delete(any());
    }
}

package ru.etu.hotel.service;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.etu.hotel.dto.BookingExtraRequest;
import ru.etu.hotel.dto.BookingRequest;
import ru.etu.hotel.dto.BookingResponse;
import ru.etu.hotel.dto.PaymentRequest;
import ru.etu.hotel.exception.BusinessRuleException;
import ru.etu.hotel.exception.NotFoundException;
import ru.etu.hotel.model.entity.Booking;
import ru.etu.hotel.model.entity.Guest;
import ru.etu.hotel.model.entity.Room;
import ru.etu.hotel.model.enums.BookingStatus;
import ru.etu.hotel.model.value.StayPeriod;
import ru.etu.hotel.repository.BookingRepository;
import ru.etu.hotel.service.pricing.PriceQuote;
import ru.etu.hotel.service.pricing.PricingContext;
import ru.etu.hotel.service.pricing.PricingService;

/**
 * Бронирования: создание с проверкой занятости номера, изменение, заезд/выезд, доп. услуги и оплаты.
 */
@Service
public class BookingService {

    /** Значение для параметра excludeId, когда исключать из проверки нечего. */
    private static final long NO_BOOKING = -1L;

    private final BookingRepository bookingRepository;
    private final GuestService guestService;
    private final RoomService roomService;
    private final HotelExtraService extraService;
    private final PricingService pricingService;
    private final CleaningScheduleService cleaningScheduleService;
    private final Clock clock;

    public BookingService(BookingRepository bookingRepository, GuestService guestService, RoomService roomService,
                          HotelExtraService extraService, PricingService pricingService,
                          CleaningScheduleService cleaningScheduleService, Clock clock) {
        this.bookingRepository = bookingRepository;
        this.guestService = guestService;
        this.roomService = roomService;
        this.extraService = extraService;
        this.pricingService = pricingService;
        this.cleaningScheduleService = cleaningScheduleService;
        this.clock = clock;
    }

    // ----------------------------------------------------------------- чтение

    @Transactional(readOnly = true)
    public List<BookingResponse> findAll(BookingStatus status, Long guestId) {
        List<Booking> bookings;
        if (guestId != null && status != null) {
            bookings = bookingRepository.findByGuestIdAndStatusOrderByPeriodCheckInDateDesc(guestId, status);
        } else if (guestId != null) {
            bookings = bookingRepository.findByGuestIdOrderByPeriodCheckInDateDesc(guestId);
        } else if (status != null) {
            bookings = bookingRepository.findByStatusOrderByPeriodCheckInDate(status);
        } else {
            bookings = bookingRepository.findAll(Sort.by(Sort.Direction.DESC, "id"));
        }
        return bookings.stream().map(BookingResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public BookingResponse findById(Long id) {
        return BookingResponse.from(getEntity(id));
    }

    /** Предварительный расчёт стоимости без создания брони. Гость необязателен (без скидки лояльности). */
    @Transactional(readOnly = true)
    public PriceQuote quote(Long roomId, Long guestId, LocalDate checkIn, LocalDate checkOut) {
        Room room = roomService.getEntity(roomId);
        Guest guest = guestId == null ? null : guestService.getEntity(guestId);
        return pricingService.quote(new PricingContext(room, guest, new StayPeriod(checkIn, checkOut)));
    }

    // ----------------------------------------------------------------- CRUD

    @Transactional
    public BookingResponse create(BookingRequest request) {
        Guest guest = guestService.getEntity(request.guestId());
        Room room = roomService.getEntity(request.roomId());
        StayPeriod period = new StayPeriod(request.checkInDate(), request.checkOutDate());
        requireNotInPast(period);
        requireRoomFree(room, period, NO_BOOKING);

        PriceQuote quote = pricingService.quote(new PricingContext(room, guest, period));
        Booking booking = new Booking(guest, room, period, request.guestsCount(), quote.total());
        booking.setSpecialRequests(request.specialRequests());
        return BookingResponse.from(bookingRepository.save(booking));
    }

    @Transactional
    public BookingResponse update(Long id, BookingRequest request) {
        Booking booking = getEntity(id);
        if (!booking.getGuest().getId().equals(request.guestId())) {
            throw new BusinessRuleException("Нельзя переоформить бронирование на другого гостя");
        }
        Room room = roomService.getEntity(request.roomId());
        StayPeriod period = new StayPeriod(request.checkInDate(), request.checkOutDate());
        requireNotInPast(period);
        requireRoomFree(room, period, booking.getId());

        PriceQuote quote = pricingService.quote(new PricingContext(room, booking.getGuest(), period));
        booking.changeStay(room, period, request.guestsCount(), quote.total());
        booking.setSpecialRequests(request.specialRequests());
        return BookingResponse.from(booking);
    }

    /** Удалить можно только неподтверждённую или отменённую бронь без оплат. */
    @Transactional
    public void delete(Long id) {
        Booking booking = getEntity(id);
        boolean deletableStatus = booking.getStatus() == BookingStatus.PENDING
                || booking.getStatus() == BookingStatus.CANCELLED;
        if (!deletableStatus || !booking.getPayments().isEmpty()) {
            throw new BusinessRuleException("Удалить можно только неподтверждённое или отменённое "
                    + "бронирование без оплат. Используйте отмену.");
        }
        bookingRepository.delete(booking);
    }

    // ----------------------------------------------------------------- жизненный цикл

    @Transactional
    public BookingResponse confirm(Long id) {
        Booking booking = getEntity(id);
        booking.confirm();
        return BookingResponse.from(booking);
    }

    @Transactional
    public BookingResponse cancel(Long id) {
        Booking booking = getEntity(id);
        booking.cancel();
        return BookingResponse.from(booking);
    }

    @Transactional
    public BookingResponse checkIn(Long id) {
        Booking booking = getEntity(id);
        booking.checkIn(LocalDateTime.now(clock));
        return BookingResponse.from(booking);
    }

    /** Выезд: номер становится «грязным», и в график уборки автоматически добавляется задача. */
    @Transactional
    public BookingResponse checkOut(Long id) {
        Booking booking = getEntity(id);
        LocalDateTime now = LocalDateTime.now(clock);
        booking.checkOut(now);
        cleaningScheduleService.scheduleCheckoutCleaning(booking.getRoom(), now.toLocalDate());
        return BookingResponse.from(booking);
    }

    // ----------------------------------------------------------------- деньги

    @Transactional
    public BookingResponse addExtra(Long id, BookingExtraRequest request) {
        Booking booking = getEntity(id);
        booking.addExtra(extraService.getEntity(request.extraId()), request.quantity());
        // flush, чтобы новая позиция получила id до формирования ответа
        return BookingResponse.from(bookingRepository.saveAndFlush(booking));
    }

    @Transactional
    public BookingResponse addPayment(Long id, PaymentRequest request) {
        Booking booking = getEntity(id);
        booking.addPayment(request.amount(), request.method(), LocalDateTime.now(clock));
        return BookingResponse.from(bookingRepository.saveAndFlush(booking));
    }

    // ----------------------------------------------------------------- вспомогательное

    @Transactional(readOnly = true)
    public Booking getEntity(Long id) {
        return bookingRepository.findById(id).orElseThrow(() -> new NotFoundException("Бронирование", id));
    }

    private void requireNotInPast(StayPeriod period) {
        if (period.getCheckInDate().isBefore(LocalDate.now(clock))) {
            throw new BusinessRuleException("Дата заезда не может быть в прошлом");
        }
    }

    private void requireRoomFree(Room room, StayPeriod period, long excludeBookingId) {
        if (!room.isBookable()) {
            throw new BusinessRuleException("Номер " + room.getNumber() + " на ремонте и недоступен для бронирования");
        }
        long overlapping = bookingRepository.countOverlapping(room.getId(), period.getCheckInDate(),
                period.getCheckOutDate(), excludeBookingId, BookingStatus.BLOCKING);
        if (overlapping > 0) {
            throw new BusinessRuleException("Номер " + room.getNumber() + " уже забронирован на даты " + period);
        }
    }
}

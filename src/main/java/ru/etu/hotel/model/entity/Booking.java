package ru.etu.hotel.model.entity;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import ru.etu.hotel.exception.BusinessRuleException;
import ru.etu.hotel.model.enums.BookingStatus;
import ru.etu.hotel.model.enums.PaymentMethod;
import ru.etu.hotel.model.value.StayPeriod;

/**
 * Бронирование номера гостем на период проживания.
 * <p>
 * Сущность сама следит за своими инвариантами (инкапсуляция): статус меняется только через
 * методы {@link #confirm()}, {@link #checkIn}, {@link #checkOut}, {@link #cancel()},
 * а оплаты и доп. услуги добавляются только через {@link #addPayment} и {@link #addExtra}.
 */
@Entity
@Table(name = "bookings")
public class Booking extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "guest_id", nullable = false)
    private Guest guest;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "room_id", nullable = false)
    private Room room;

    @Embedded
    private StayPeriod period;

    @Column(name = "guests_count", nullable = false)
    private int guestsCount;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private BookingStatus status = BookingStatus.PENDING;

    /** Стоимость проживания с учётом всех скидок и наценок (без доп. услуг). */
    @Column(name = "accommodation_price", nullable = false, precision = 12, scale = 2)
    private BigDecimal accommodationPrice;

    @Column(name = "special_requests", length = 1000)
    private String specialRequests;

    @Column(name = "actual_check_in")
    private LocalDateTime actualCheckIn;

    @Column(name = "actual_check_out")
    private LocalDateTime actualCheckOut;

    @OneToMany(mappedBy = "booking", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<BookingExtra> extras = new ArrayList<>();

    @OneToMany(mappedBy = "booking", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Payment> payments = new ArrayList<>();

    protected Booking() {
    }

    public Booking(Guest guest, Room room, StayPeriod period, int guestsCount, BigDecimal accommodationPrice) {
        this.guest = guest;
        applyStay(room, period, guestsCount, accommodationPrice);
    }

    // ----------------------------------------------------------------- изменение брони

    /** Изменить номер, даты или количество гостей (только до заезда). */
    public void changeStay(Room room, StayPeriod period, int guestsCount, BigDecimal accommodationPrice) {
        if (!status.isEditable()) {
            throw new BusinessRuleException("Бронирование в статусе " + status + " нельзя изменить");
        }
        // доп. услуги «за ночь» тоже зависят от длины нового периода, поэтому считаем их заново
        BigDecimal newTotal = accommodationPrice.add(extrasTotalFor(period));
        if (newTotal.compareTo(getPaidAmount()) < 0) {
            throw new BusinessRuleException("Новая стоимость " + newTotal + " меньше уже оплаченной суммы "
                    + getPaidAmount());
        }
        applyStay(room, period, guestsCount, accommodationPrice);
    }

    private void applyStay(Room room, StayPeriod period, int guestsCount, BigDecimal accommodationPrice) {
        if (guestsCount < 1) {
            throw new IllegalArgumentException("Количество гостей должно быть не меньше 1");
        }
        if (guestsCount > room.getCategory().getCapacity()) {
            throw new BusinessRuleException("Номер " + room.getNumber() + " вмещает максимум "
                    + room.getCategory().getCapacity() + " гостей");
        }
        this.room = room;
        this.period = period;
        this.guestsCount = guestsCount;
        this.accommodationPrice = accommodationPrice;
    }

    // ----------------------------------------------------------------- жизненный цикл

    public void confirm() {
        moveTo(BookingStatus.CONFIRMED);
    }

    public void checkIn(LocalDateTime now) {
        if (now.toLocalDate().isBefore(period.getCheckInDate())) {
            throw new BusinessRuleException("Заезд возможен не раньше " + period.getCheckInDate());
        }
        if (!now.toLocalDate().isBefore(period.getCheckOutDate())) {
            throw new BusinessRuleException("Период бронирования уже закончился");
        }
        requireTransition(BookingStatus.CHECKED_IN);
        room.occupy();
        status = BookingStatus.CHECKED_IN;
        actualCheckIn = now;
    }

    public void checkOut(LocalDateTime now) {
        requireTransition(BookingStatus.CHECKED_OUT);
        if (!isFullyPaid()) {
            throw new BusinessRuleException("Нельзя выселить гостя: не оплачено " + getBalance());
        }
        room.release();
        guest.registerCompletedStay();
        status = BookingStatus.CHECKED_OUT;
        actualCheckOut = now;
    }

    public void cancel() {
        moveTo(BookingStatus.CANCELLED);
    }

    private void moveTo(BookingStatus target) {
        requireTransition(target);
        status = target;
    }

    private void requireTransition(BookingStatus target) {
        if (!status.canTransitionTo(target)) {
            throw new BusinessRuleException("Недопустимый переход статуса: " + status + " → " + target);
        }
    }

    // ----------------------------------------------------------------- деньги

    public BookingExtra addExtra(HotelExtra extra, int quantity) {
        if (status == BookingStatus.CHECKED_OUT || status == BookingStatus.CANCELLED) {
            throw new BusinessRuleException("Нельзя добавить услугу к закрытому бронированию");
        }
        if (!extra.isActive()) {
            throw new BusinessRuleException("Услуга «" + extra.getName() + "» сейчас недоступна");
        }
        BookingExtra item = new BookingExtra(this, extra, quantity);
        extras.add(item);
        return item;
    }

    public Payment addPayment(BigDecimal amount, PaymentMethod method, LocalDateTime now) {
        if (status == BookingStatus.CANCELLED) {
            throw new BusinessRuleException("Нельзя принять оплату по отменённому бронированию");
        }
        if (amount == null || amount.signum() <= 0) {
            throw new IllegalArgumentException("Сумма оплаты должна быть положительной");
        }
        if (amount.compareTo(getBalance()) > 0) {
            throw new BusinessRuleException("Сумма оплаты " + amount + " больше остатка к оплате " + getBalance());
        }
        Payment payment = new Payment(this, amount, method, now);
        payments.add(payment);
        return payment;
    }

    public BigDecimal getExtrasTotal() {
        return extrasTotalFor(period);
    }

    private BigDecimal extrasTotalFor(StayPeriod stayPeriod) {
        return extras.stream()
                .map(extra -> extra.getTotalFor(stayPeriod))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public BigDecimal getTotalPrice() {
        return accommodationPrice.add(getExtrasTotal());
    }

    public BigDecimal getPaidAmount() {
        return payments.stream().map(Payment::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public BigDecimal getBalance() {
        return getTotalPrice().subtract(getPaidAmount());
    }

    public boolean isFullyPaid() {
        return getBalance().signum() <= 0;
    }

    // ----------------------------------------------------------------- геттеры

    public Guest getGuest() {
        return guest;
    }

    public Room getRoom() {
        return room;
    }

    public StayPeriod getPeriod() {
        return period;
    }

    public int getGuestsCount() {
        return guestsCount;
    }

    public BookingStatus getStatus() {
        return status;
    }

    public BigDecimal getAccommodationPrice() {
        return accommodationPrice;
    }

    public String getSpecialRequests() {
        return specialRequests;
    }

    public void setSpecialRequests(String specialRequests) {
        this.specialRequests = specialRequests;
    }

    public LocalDateTime getActualCheckIn() {
        return actualCheckIn;
    }

    public LocalDateTime getActualCheckOut() {
        return actualCheckOut;
    }

    public List<BookingExtra> getExtras() {
        return Collections.unmodifiableList(extras);
    }

    public List<Payment> getPayments() {
        return Collections.unmodifiableList(payments);
    }
}

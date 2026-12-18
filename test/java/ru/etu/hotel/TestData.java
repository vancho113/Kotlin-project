package ru.etu.hotel;

import java.math.BigDecimal;
import java.time.LocalDate;
import ru.etu.hotel.model.entity.Employee;
import ru.etu.hotel.model.entity.Guest;
import ru.etu.hotel.model.entity.HotelExtra;
import ru.etu.hotel.model.entity.Room;
import ru.etu.hotel.model.entity.RoomCategory;
import ru.etu.hotel.model.enums.ChargeType;
import ru.etu.hotel.model.enums.EmployeePosition;
import ru.etu.hotel.model.value.StayPeriod;

/**
 * Фабрика тестовых объектов для unit-тестов (без базы данных).
 */
public final class TestData {

    /** Понедельник. */
    public static final LocalDate MONDAY = LocalDate.of(2026, 10, 5);

    private TestData() {
    }

    public static RoomCategory category(int pricePerNight, int capacity) {
        RoomCategory category = new RoomCategory("Стандарт", null, BigDecimal.valueOf(pricePerNight), capacity);
        category.setId(1L);
        return category;
    }

    public static Room room(Long id, String number, int pricePerNight, int capacity) {
        Room room = new Room(number, 1, category(pricePerNight, capacity));
        room.setId(id);
        return room;
    }

    public static Guest guest(Long id) {
        Guest guest = new Guest("Иван", "Иванов", "+7 900 000-00-00", "ivan@example.com", "0000 00000" + id);
        guest.setId(id);
        return guest;
    }

    public static Employee housekeeper(Long id, String lastName) {
        Employee employee = new Employee("Мария", lastName, null, null, EmployeePosition.HOUSEKEEPER);
        employee.setId(id);
        return employee;
    }

    public static HotelExtra extra(Long id, int price, ChargeType chargeType) {
        HotelExtra extra = new HotelExtra("Услуга " + id, null, BigDecimal.valueOf(price), chargeType);
        extra.setId(id);
        return extra;
    }

    public static StayPeriod period(LocalDate checkIn, int nights) {
        return new StayPeriod(checkIn, checkIn.plusDays(nights));
    }
}

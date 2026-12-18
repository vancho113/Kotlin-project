package ru.etu.hotel.config;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import ru.etu.hotel.dto.BookingExtraRequest;
import ru.etu.hotel.dto.BookingRequest;
import ru.etu.hotel.dto.BookingResponse;
import ru.etu.hotel.dto.EmployeeRequest;
import ru.etu.hotel.dto.EmployeeResponse;
import ru.etu.hotel.dto.GuestRequest;
import ru.etu.hotel.dto.GuestResponse;
import ru.etu.hotel.dto.HotelExtraRequest;
import ru.etu.hotel.dto.HotelExtraResponse;
import ru.etu.hotel.dto.RegisterUserRequest;
import ru.etu.hotel.dto.RoomCategoryRequest;
import ru.etu.hotel.dto.RoomCategoryResponse;
import ru.etu.hotel.dto.RoomRequest;
import ru.etu.hotel.dto.RoomResponse;
import ru.etu.hotel.model.enums.ChargeType;
import ru.etu.hotel.model.enums.EmployeePosition;
import ru.etu.hotel.model.enums.Role;
import ru.etu.hotel.repository.AppUserRepository;
import ru.etu.hotel.service.BookingService;
import ru.etu.hotel.service.CleaningScheduleService;
import ru.etu.hotel.service.EmployeeService;
import ru.etu.hotel.service.GuestService;
import ru.etu.hotel.service.HotelExtraService;
import ru.etu.hotel.service.RoomCategoryService;
import ru.etu.hotel.service.RoomService;
import ru.etu.hotel.service.UserService;

/**
 * Заполняет пустую базу демонстрационными данными (номера, гости, сотрудники, брони, пользователи).
 * Отключается свойством {@code hotel.demo-data.enabled=false}.
 */
@Component
@ConditionalOnProperty(name = "hotel.demo-data.enabled", havingValue = "true")
public class DataInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    private final AppUserRepository userRepository;
    private final UserService userService;
    private final RoomCategoryService categoryService;
    private final RoomService roomService;
    private final GuestService guestService;
    private final EmployeeService employeeService;
    private final HotelExtraService extraService;
    private final BookingService bookingService;
    private final CleaningScheduleService cleaningScheduleService;
    private final Clock clock;

    public DataInitializer(AppUserRepository userRepository, UserService userService,
                           RoomCategoryService categoryService, RoomService roomService, GuestService guestService,
                           EmployeeService employeeService, HotelExtraService extraService,
                           BookingService bookingService, CleaningScheduleService cleaningScheduleService,
                           Clock clock) {
        this.userRepository = userRepository;
        this.userService = userService;
        this.categoryService = categoryService;
        this.roomService = roomService;
        this.guestService = guestService;
        this.employeeService = employeeService;
        this.extraService = extraService;
        this.bookingService = bookingService;
        this.cleaningScheduleService = cleaningScheduleService;
        this.clock = clock;
    }

    @Override
    public void run(String... args) {
        if (userRepository.count() > 0) {
            log.info("База уже содержит данные — демо-данные не загружаются");
            return;
        }
        LocalDate today = LocalDate.now(clock);

        // --- категории и номера
        RoomCategoryResponse standard = category("Стандарт", "Двуспальная кровать, душ", 3500, 2);
        RoomCategoryResponse superior = category("Улучшенный", "Вид на город, ванна, мини-бар", 5000, 2);
        RoomCategoryResponse family = category("Семейный", "Две комнаты, до 4 гостей", 7000, 4);
        RoomCategoryResponse suite = category("Люкс", "Гостиная, спальня, джакузи", 12000, 2);

        RoomResponse room101 = room("101", 1, standard);
        room("102", 1, standard);
        room("103", 1, standard);
        RoomResponse room201 = room("201", 2, superior);
        room("202", 2, superior);
        room("203", 2, family);
        RoomResponse room301 = room("301", 3, suite);
        room("302", 3, family);

        // --- сотрудники
        EmployeeResponse maid1 = employee("Мария", "Иванова", EmployeePosition.HOUSEKEEPER);
        employee("Анна", "Петрова", EmployeePosition.HOUSEKEEPER);
        employee("Олег", "Сидоров", EmployeePosition.RECEPTIONIST);
        employee("Игорь", "Кузнецов", EmployeePosition.TECHNICIAN);

        // --- пользователи
        userService.register(new RegisterUserRequest("admin", "admin123", Role.ADMIN, null));
        userService.register(new RegisterUserRequest("reception", "reception123", Role.RECEPTIONIST, null));
        userService.register(new RegisterUserRequest("maid", "maid123", Role.HOUSEKEEPER, maid1.id()));

        // --- доп. услуги
        HotelExtraResponse breakfast = extra("Завтрак", "Шведский стол, за гостя в сутки", 800, ChargeType.PER_NIGHT);
        extra("Парковка", "Место на подземной парковке", 500, ChargeType.PER_NIGHT);
        extra("Трансфер из аэропорта", "Встреча в аэропорту", 2500, ChargeType.ONCE);
        extra("Поздний выезд", "Выезд до 18:00", 1500, ChargeType.ONCE);

        // --- гости
        GuestResponse smirnov = guest("Алексей", "Смирнов", "4510 123456", "+7 900 111-22-33");
        GuestResponse volkova = guest("Елена", "Волкова", "4012 654321", "+7 900 444-55-66");
        GuestResponse morozov = guest("Дмитрий", "Морозов", "4608 111222", "+7 900 777-88-99");

        // --- бронирования
        BookingResponse current = bookingService.create(new BookingRequest(smirnov.id(), room101.id(),
                today, today.plusDays(3), 1, "Номер подальше от лифта"));
        bookingService.confirm(current.id());
        bookingService.checkIn(current.id());
        bookingService.addExtra(current.id(), new BookingExtraRequest(breakfast.id(), 1));

        BookingResponse longStay = bookingService.create(new BookingRequest(volkova.id(), room201.id(),
                today.plusDays(2), today.plusDays(10), 2, null));
        bookingService.confirm(longStay.id());

        bookingService.create(new BookingRequest(morozov.id(), room301.id(),
                today.plusDays(1), today.plusDays(3), 2, "Цветы в номер"));

        cleaningScheduleService.generateDailySchedule(today.plusDays(1));

        log.info("Демо-данные загружены. Пользователи: admin/admin123, reception/reception123, maid/maid123");
    }

    private RoomCategoryResponse category(String name, String description, int price, int capacity) {
        return categoryService.create(new RoomCategoryRequest(name, description, BigDecimal.valueOf(price), capacity));
    }

    private RoomResponse room(String number, int floor, RoomCategoryResponse category) {
        return roomService.create(new RoomRequest(number, floor, category.id(), null));
    }

    private EmployeeResponse employee(String firstName, String lastName, EmployeePosition position) {
        return employeeService.create(new EmployeeRequest(firstName, lastName, null, null, position,
                LocalDate.now(clock).minusYears(1), true));
    }

    private HotelExtraResponse extra(String name, String description, int price, ChargeType chargeType) {
        return extraService.create(new HotelExtraRequest(name, description, BigDecimal.valueOf(price),
                chargeType, true));
    }

    private GuestResponse guest(String firstName, String lastName, String passport, String phone) {
        return guestService.create(new GuestRequest(firstName, lastName, phone, null, passport, null, null));
    }
}

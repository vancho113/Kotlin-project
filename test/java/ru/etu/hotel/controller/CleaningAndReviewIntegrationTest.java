package ru.etu.hotel.controller;

import static org.hamcrest.Matchers.hasItem;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import ru.etu.hotel.dto.RegisterUserRequest;
import ru.etu.hotel.model.entity.Booking;
import ru.etu.hotel.model.entity.Employee;
import ru.etu.hotel.model.entity.Guest;
import ru.etu.hotel.model.entity.Review;
import ru.etu.hotel.model.entity.Room;
import ru.etu.hotel.model.entity.RoomCategory;
import ru.etu.hotel.model.enums.EmployeePosition;
import ru.etu.hotel.model.enums.PaymentMethod;
import ru.etu.hotel.model.enums.Role;
import ru.etu.hotel.model.value.StayPeriod;
import ru.etu.hotel.repository.BookingRepository;
import ru.etu.hotel.repository.EmployeeRepository;
import ru.etu.hotel.repository.GuestRepository;
import ru.etu.hotel.repository.ReviewRepository;
import ru.etu.hotel.repository.RoomCategoryRepository;
import ru.etu.hotel.repository.RoomRepository;
import ru.etu.hotel.service.UserService;

/**
 * График уборки (включая «мои задачи» горничной) и отзывы через REST API.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class CleaningAndReviewIntegrationTest {

    private static final String PASSWORD = "secret123";
    private static final LocalDate DAY = LocalDate.of(2030, 6, 10);

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private RoomCategoryRepository categoryRepository;
    @Autowired
    private RoomRepository roomRepository;
    @Autowired
    private EmployeeRepository employeeRepository;
    @Autowired
    private GuestRepository guestRepository;
    @Autowired
    private BookingRepository bookingRepository;
    @Autowired
    private ReviewRepository reviewRepository;
    @Autowired
    private UserService userService;

    private Room room;

    @BeforeEach
    void setUp() {
        RoomCategory category = categoryRepository.save(
                new RoomCategory("Clean-категория", null, BigDecimal.valueOf(1000), 2));
        room = roomRepository.save(new Room("C-1", 1, category));
        Employee maid = employeeRepository.save(
                new Employee("Мария", "Иванова", null, null, EmployeePosition.HOUSEKEEPER));
        userService.register(new RegisterUserRequest("clean_admin", PASSWORD, Role.ADMIN, null));
        userService.register(new RegisterUserRequest("clean_maid", PASSWORD, Role.HOUSEKEEPER, maid.getId()));
    }

    @Test
    void housekeeperCompletesAssignedTask() throws Exception {
        String created = mockMvc.perform(post("/api/cleaning-tasks").with(httpBasic("clean_admin", PASSWORD))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"roomId": %d, "scheduledDate": "%s", "type": "DEEP"}
                                """.formatted(room.getId(), DAY)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.employeeName").value("Иванова Мария"))
                .andReturn().getResponse().getContentAsString();
        Number taskId = JsonPath.read(created, "$.id");

        mockMvc.perform(get("/api/cleaning-tasks/my").param("date", DAY.toString())
                        .with(httpBasic("clean_maid", PASSWORD)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].roomNumber", hasItem("C-1")));
        mockMvc.perform(post("/api/cleaning-tasks/{id}/start", taskId).with(httpBasic("clean_maid", PASSWORD)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"));
        mockMvc.perform(post("/api/cleaning-tasks/{id}/complete", taskId).with(httpBasic("clean_maid", PASSWORD)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DONE"));
    }

    @Test
    void housekeeperCannotCreateTasks() throws Exception {
        mockMvc.perform(post("/api/cleaning-tasks/generate").with(httpBasic("clean_maid", PASSWORD)))
                .andExpect(status().isForbidden());
    }

    @Test
    void everyoneReadsReviewsButOnlyAdminDeletes() throws Exception {
        Long reviewId = saveReview();

        mockMvc.perform(get("/api/reviews/{id}", reviewId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rating").value(5));
        mockMvc.perform(get("/api/rooms/{id}/reviews", room.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));

        mockMvc.perform(delete("/api/reviews/{id}", reviewId).with(httpBasic("clean_maid", PASSWORD)))
                .andExpect(status().isForbidden());
        mockMvc.perform(delete("/api/reviews/{id}", reviewId).with(httpBasic("clean_admin", PASSWORD)))
                .andExpect(status().isNoContent());
        mockMvc.perform(get("/api/reviews/{id}", reviewId)).andExpect(status().isNotFound());
    }

    private Long saveReview() {
        Guest guest = guestRepository.save(new Guest("Иван", "Иванов", null, null, "CLEAN-0001"));
        Booking booking = new Booking(guest, room, new StayPeriod(DAY, DAY.plusDays(1)), 1, BigDecimal.valueOf(1000));
        booking.confirm();
        booking.checkIn(DAY.atTime(14, 0));
        booking.addPayment(BigDecimal.valueOf(1000), PaymentMethod.CARD, DAY.atTime(14, 5));
        booking.checkOut(DAY.plusDays(1).atTime(11, 0));
        bookingRepository.save(booking);
        return reviewRepository.save(new Review(booking, 5, "Отлично")).getId();
    }
}

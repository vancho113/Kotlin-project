package ru.etu.hotel.controller;

import static org.hamcrest.Matchers.hasItem;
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
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;
import ru.etu.hotel.model.entity.HotelExtra;
import ru.etu.hotel.model.entity.Room;
import ru.etu.hotel.model.entity.RoomCategory;
import ru.etu.hotel.model.enums.ChargeType;
import ru.etu.hotel.repository.HotelExtraRepository;
import ru.etu.hotel.repository.RoomCategoryRepository;
import ru.etu.hotel.repository.RoomRepository;

/**
 * Сквозной сценарий через REST API: гость → поиск номера → бронь → заезд → услуги → оплата →
 * выезд → автоматическая задача уборки → отзыв.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
@WithMockUser(roles = "ADMIN")
class BookingFlowIntegrationTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private RoomCategoryRepository categoryRepository;
    @Autowired
    private RoomRepository roomRepository;
    @Autowired
    private HotelExtraRepository extraRepository;

    private final LocalDate today = LocalDate.now();
    private Long roomId;
    private Long breakfastId;

    @BeforeEach
    void setUp() {
        RoomCategory category = categoryRepository.save(
                new RoomCategory("Flow-категория", null, BigDecimal.valueOf(3000), 2));
        roomId = roomRepository.save(new Room("F-1", 1, category)).getId();
        breakfastId = extraRepository.save(
                new HotelExtra("Flow-завтрак", null, BigDecimal.valueOf(500), ChargeType.PER_NIGHT)).getId();
    }

    @Test
    void fullStayScenario() throws Exception {
        // 1. Регистрируем гостя
        long guestId = idOf(postJson("/api/guests", """
                {"firstName": "Пётр", "lastName": "Тестов", "phone": "+7 900 123-45-67",
                 "email": "petr@example.com", "passportNumber": "FLOW-0001"}
                """).andExpect(status().isCreated()));

        // 2. Номер свободен на даты
        mockMvc.perform(get("/api/rooms/available")
                        .param("checkIn", today.toString())
                        .param("checkOut", today.plusDays(2).toString())
                        .param("guests", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].number", hasItem("F-1")));

        // 3. Бронируем
        String bookingJson = """
                {"guestId": %d, "roomId": %d, "checkInDate": "%s", "checkOutDate": "%s", "guestsCount": 2}
                """.formatted(guestId, roomId, today, today.plusDays(2));
        long bookingId = idOf(postJson("/api/bookings", bookingJson)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.nights").value(2)));

        // 4. Повторная бронь на те же даты невозможна
        postJson("/api/bookings", bookingJson).andExpect(status().isConflict());

        // 5. Подтверждение и заезд
        mockMvc.perform(post("/api/bookings/{id}/confirm", bookingId))
                .andExpect(jsonPath("$.status").value("CONFIRMED"));
        mockMvc.perform(post("/api/bookings/{id}/check-in", bookingId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CHECKED_IN"));
        mockMvc.perform(get("/api/rooms/{id}", roomId))
                .andExpect(jsonPath("$.status").value("OCCUPIED"));

        // 6. Завтрак на двоих: 500 × 2 гостя × 2 ночи = 2000
        postJson("/api/bookings/" + bookingId + "/extras", """
                {"extraId": %d, "quantity": 2}
                """.formatted(breakfastId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.extrasTotal").value(2000.0));

        // 7. Без оплаты выехать нельзя
        mockMvc.perform(post("/api/bookings/{id}/check-out", bookingId))
                .andExpect(status().isConflict());

        // 8. Оплачиваем весь остаток
        MvcResult booking = mockMvc.perform(get("/api/bookings/{id}", bookingId)).andReturn();
        Number balance = JsonPath.read(booking.getResponse().getContentAsString(), "$.balance");
        postJson("/api/bookings/" + bookingId + "/payments", """
                {"amount": %s, "method": "CARD"}
                """.formatted(balance))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balance").value(0.0));

        // 9. Выезд → номер «грязный», в графике появилась уборка
        mockMvc.perform(post("/api/bookings/{id}/check-out", bookingId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CHECKED_OUT"));
        mockMvc.perform(get("/api/rooms/{id}", roomId))
                .andExpect(jsonPath("$.status").value("DIRTY"));
        mockMvc.perform(get("/api/cleaning-tasks").param("date", today.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.roomNumber == 'F-1')].type", hasItem("CHECKOUT")));

        // 10. Отзыв
        postJson("/api/bookings/" + bookingId + "/review", """
                {"rating": 5, "comment": "Отлично!"}
                """)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.rating").value(5));
    }

    @Test
    void bookingInThePastIsRejected() throws Exception {
        long guestId = idOf(postJson("/api/guests", """
                {"firstName": "Анна", "lastName": "Тестова", "passportNumber": "FLOW-0002"}
                """));

        postJson("/api/bookings", """
                {"guestId": %d, "roomId": %d, "checkInDate": "%s", "checkOutDate": "%s", "guestsCount": 1}
                """.formatted(guestId, roomId, today.minusDays(3), today.minusDays(1)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Дата заезда не может быть в прошлом"));
    }

    @Test
    void quoteShowsPriceBreakdown() throws Exception {
        mockMvc.perform(get("/api/bookings/quote")
                        .param("roomId", roomId.toString())
                        .param("checkIn", today.plusDays(1).toString())
                        .param("checkOut", today.plusDays(8).toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nights").value(7))
                .andExpect(jsonPath("$.adjustments[*].description",
                        hasItem("Скидка за длительное проживание (от 7 ночей) -10%")));
    }

    private ResultActions postJson(String url, String json) throws Exception {
        return mockMvc.perform(post(url).contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private static long idOf(ResultActions actions) throws Exception {
        Number id = JsonPath.read(actions.andReturn().getResponse().getContentAsString(), "$.id");
        return id.longValue();
    }
}

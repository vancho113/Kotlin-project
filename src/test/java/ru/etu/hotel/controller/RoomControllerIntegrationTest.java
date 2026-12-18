package ru.etu.hotel.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import ru.etu.hotel.model.entity.RoomCategory;
import ru.etu.hotel.repository.RoomCategoryRepository;

/**
 * Интеграционные тесты REST API номеров: полный контекст Spring, H2, безопасность.
 * {@code @Transactional} откатывает изменения в БД после каждого теста.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class RoomControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private RoomCategoryRepository categoryRepository;

    private Long categoryId;

    @BeforeEach
    void setUp() {
        categoryId = categoryRepository.save(
                new RoomCategory("Тестовая", null, BigDecimal.valueOf(4000), 2)).getId();
    }

    private String roomJson(String number) {
        return """
                {"number": "%s", "floor": 5, "categoryId": %d, "description": "Тестовый номер"}
                """.formatted(number, categoryId);
    }

    @Test
    void anonymousCanViewRooms() throws Exception {
        mockMvc.perform(get("/api/rooms"))
                .andExpect(status().isOk());
    }

    @Test
    void anonymousCannotCreateRoom() throws Exception {
        mockMvc.perform(post("/api/rooms").contentType(MediaType.APPLICATION_JSON).content(roomJson("501")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(roles = "RECEPTIONIST")
    void receptionistCannotCreateRoom() throws Exception {
        mockMvc.perform(post("/api/rooms").contentType(MediaType.APPLICATION_JSON).content(roomJson("501")))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void adminCreatesRoom() throws Exception {
        mockMvc.perform(post("/api/rooms").contentType(MediaType.APPLICATION_JSON).content(roomJson("501")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.number").value("501"))
                .andExpect(jsonPath("$.categoryName").value("Тестовая"))
                .andExpect(jsonPath("$.status").value("AVAILABLE"));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void duplicateRoomNumberReturnsConflict() throws Exception {
        mockMvc.perform(post("/api/rooms").contentType(MediaType.APPLICATION_JSON).content(roomJson("502")))
                .andExpect(status().isCreated());
        mockMvc.perform(post("/api/rooms").contentType(MediaType.APPLICATION_JSON).content(roomJson("502")))
                .andExpect(status().isConflict());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void invalidRequestReturnsValidationErrors() throws Exception {
        mockMvc.perform(post("/api/rooms").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"number\": \"\", \"floor\": -1}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.number").exists())
                .andExpect(jsonPath("$.fieldErrors.floor").exists())
                .andExpect(jsonPath("$.fieldErrors.categoryId").exists());
    }

    @Test
    void unknownRoomReturnsNotFound() throws Exception {
        mockMvc.perform(get("/api/rooms/999999"))
                .andExpect(status().isNotFound());
    }
}

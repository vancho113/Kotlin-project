package ru.etu.hotel.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

/**
 * CRUD через REST API для справочников: гости, категории, услуги, сотрудники.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
@WithMockUser(roles = "ADMIN")
class CatalogControllersIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void guestCrud() throws Exception {
        checkCrud("/api/guests",
                """
                {"firstName": "Ольга", "lastName": "Новикова", "passportNumber": "CRUD-0001"}
                """,
                """
                {"firstName": "Ольга", "lastName": "Белова", "passportNumber": "CRUD-0001"}
                """,
                "$.lastName", "Белова");
    }

    @Test
    void roomCategoryCrud() throws Exception {
        checkCrud("/api/room-categories",
                """
                {"name": "Эконом", "basePricePerNight": 1500, "capacity": 1}
                """,
                """
                {"name": "Эконом+", "basePricePerNight": 1800, "capacity": 1}
                """,
                "$.name", "Эконом+");
    }

    @Test
    void hotelExtraCrud() throws Exception {
        checkCrud("/api/extras",
                """
                {"name": "Сауна", "price": 2000, "chargeType": "ONCE"}
                """,
                """
                {"name": "Сауна", "price": 2000, "chargeType": "PER_NIGHT"}
                """,
                "$.chargeType", "PER_NIGHT");
    }

    @Test
    void employeeCrud() throws Exception {
        checkCrud("/api/employees",
                """
                {"firstName": "Олег", "lastName": "Сидоров", "position": "RECEPTIONIST"}
                """,
                """
                {"firstName": "Олег", "lastName": "Сидоров", "position": "MANAGER"}
                """,
                "$.position", "MANAGER");
    }

    @Test
    void searchGuestsByLastName() throws Exception {
        postJson("/api/guests", """
                {"firstName": "Ольга", "lastName": "Новикова", "passportNumber": "CRUD-0002"}
                """).andExpect(status().isCreated());

        mockMvc.perform(get("/api/guests/search").param("lastName", "новик"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].lastName").value("Новикова"));
    }

    /** Создание → чтение → изменение → удаление → 404. */
    private void checkCrud(String url, String createJson, String updateJson, String changedField,
                           String expectedValue) throws Exception {
        String created = postJson(url, createJson)
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        Number id = JsonPath.read(created, "$.id");
        String itemUrl = url + "/" + id;

        mockMvc.perform(get(itemUrl)).andExpect(status().isOk());
        mockMvc.perform(put(itemUrl).contentType(MediaType.APPLICATION_JSON).content(updateJson))
                .andExpect(status().isOk())
                .andExpect(jsonPath(changedField).value(expectedValue));
        mockMvc.perform(delete(itemUrl)).andExpect(status().isNoContent());
        mockMvc.perform(get(itemUrl)).andExpect(status().isNotFound());
    }

    private ResultActions postJson(String url, String json) throws Exception {
        return mockMvc.perform(post(url).contentType(MediaType.APPLICATION_JSON).content(json));
    }
}

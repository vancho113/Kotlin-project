package ru.etu.hotel.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class ReportControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    @WithMockUser(roles = "ADMIN")
    void adminSeesDailySummary() throws Exception {
        mockMvc.perform(get("/api/reports/daily").param("date", "2030-01-01"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.date").value("2030-01-01"))
                .andExpect(jsonPath("$.arrivals").isArray());
    }

    @Test
    @WithMockUser(roles = "RECEPTIONIST")
    void receptionistHasNoAccessToReports() throws Exception {
        mockMvc.perform(get("/api/reports/daily")).andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void occupancyReportHasOneRowPerNight() throws Exception {
        mockMvc.perform(get("/api/reports/occupancy").param("from", "2030-01-01").param("to", "2030-01-08"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.days.length()").value(7));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void invalidPeriodReturnsBadRequest() throws Exception {
        mockMvc.perform(get("/api/reports/occupancy").param("from", "2030-01-08").param("to", "2030-01-01"))
                .andExpect(status().isBadRequest());
    }
}

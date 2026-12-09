package com.rubhesh.booking;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Runs the full stack (HTTP -> security -> service -> JPA -> real PostgreSQL with Flyway migrations).
 * Requires Docker; GitHub Actions ubuntu runners have it.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
class BookingApiIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @Autowired MockMvc mvc;

    private String bookingJson(long roomId, LocalDateTime start, LocalDateTime end) {
        return """
                {"roomId": %d, "startTime": "%s", "endTime": "%s"}
                """.formatted(roomId, start, end);
    }

    @Test
    void healthIsPublic() throws Exception {
        mvc.perform(get("/actuator/health")).andExpect(status().isOk());
    }

    @Test
    void roomsRequireAuthentication() throws Exception {
        mvc.perform(get("/api/rooms")).andExpect(status().isUnauthorized());
    }

    @Test
    void listsSeededRoomsFilteredByCapacity() throws Exception {
        mvc.perform(get("/api/rooms?minCapacity=10").with(httpBasic("alice", "password")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].name").value("Castle"));
    }

    @Test
    void onlyAdminCanCreateRooms() throws Exception {
        String body = """
                {"name": "Lace", "capacity": 6, "location": "Floor 2"}
                """;
        mvc.perform(post("/api/rooms").with(httpBasic("alice", "password"))
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isForbidden());
        mvc.perform(post("/api/rooms").with(httpBasic("admin", "admin"))
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated());
    }

    @Test
    void secondOverlappingBookingGetsConflict() throws Exception {
        LocalDateTime start = LocalDateTime.now().plusDays(3).truncatedTo(ChronoUnit.HOURS);

        mvc.perform(post("/api/bookings").with(httpBasic("alice", "password"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bookingJson(2, start, start.plusHours(2))))
                .andExpect(status().isCreated());

        mvc.perform(post("/api/bookings").with(httpBasic("bob", "password"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bookingJson(2, start.plusHours(1), start.plusHours(3))))
                .andExpect(status().isConflict());

        // Back-to-back is allowed: the slot is [start, end)
        mvc.perform(post("/api/bookings").with(httpBasic("bob", "password"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bookingJson(2, start.plusHours(2), start.plusHours(3))))
                .andExpect(status().isCreated());
    }

    @Test
    void invalidRequestReturnsProblemDetail() throws Exception {
        LocalDateTime start = LocalDateTime.now().plusDays(4);
        mvc.perform(post("/api/bookings").with(httpBasic("alice", "password"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bookingJson(1, start, start.minusHours(1))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").exists());
    }
}

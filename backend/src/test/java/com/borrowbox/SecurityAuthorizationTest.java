package com.borrowbox;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.LocalDate;
import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SecurityAuthorizationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void roleOwnershipPrivacyAndTypeSafetyAreEnforced() throws Exception {
        // Register Owner, Borrower, and Outsider
        String ownerToken = registerUser("Sec Owner", "sec-owner@borrowbox.test", "+919000000001");
        String borrowerToken = registerUser("Sec Borrower", "sec-borrower@borrowbox.test", "+919000000002");
        String outsiderToken = registerUser("Sec Outsider", "sec-outsider@borrowbox.test", "+919000000003");

        long catId = objectMapper.readTree(mockMvc.perform(get("/api/categories")).andReturn()
                .getResponse().getContentAsString()).at("/data/0/categoryId").asLong();

        // Owner creates item with private pickup address
        MvcResult itemRes = mockMvc.perform(post("/api/products")
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.ofEntries(
                                Map.entry("title", "Bosch Cordless Drill Kit"),
                                Map.entry("categoryId", catId),
                                Map.entry("description", "18V cordless drill with battery pack and charger."),
                                Map.entry("dailyRent", 200.00),
                                Map.entry("securityDeposit", 500.00),
                                Map.entry("condition", "LIKE_NEW"),
                                Map.entry("city", "Hyderabad"),
                                Map.entry("area", "Madhapur"),
                                Map.entry("pickupAddress", "Flat 402, Secret Street, Madhapur"),
                                Map.entry("status", "ACTIVE")
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        long itemId = objectMapper.readTree(itemRes.getResponse().getContentAsString()).at("/data/productId").asLong();

        // Public listing MUST NOT leak private pickupAddress
        mockMvc.perform(get("/api/products/" + itemId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.exactLocationVisible").value(false))
                .andExpect(jsonPath("$.data.pickupAddress").value(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("Flat 402"))));

        // Borrower creates a booking
        MvcResult bookRes = mockMvc.perform(post("/api/bookings")
                        .header("Authorization", "Bearer " + borrowerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "productId", itemId,
                                "startDate", LocalDate.now().plusDays(1).toString(),
                                "endDate", LocalDate.now().plusDays(3).toString()
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        long bookingId = objectMapper.readTree(bookRes.getResponse().getContentAsString()).at("/data/bookingId").asLong();

        // Borrower MUST NOT approve own booking (403)
        mockMvc.perform(patch("/api/bookings/" + bookingId + "/accept")
                        .header("Authorization", "Bearer " + borrowerToken))
                .andExpect(status().isForbidden());

        // Outsider MUST NOT view private booking details (403)
        mockMvc.perform(get("/api/bookings/" + bookingId)
                        .header("Authorization", "Bearer " + outsiderToken))
                .andExpect(status().isForbidden());

        // Normal user MUST NOT access Admin APIs (403)
        mockMvc.perform(get("/api/admin/users")
                        .header("Authorization", "Bearer " + borrowerToken))
                .andExpect(status().isForbidden());

        // Bad numeric path param returns 400 (never 500 stack leak)
        mockMvc.perform(get("/api/products/not-a-number"))
                .andExpect(status().isBadRequest());

        // Empty owner booking list returns 200 OK empty page (not invalid ID)
        mockMvc.perform(get("/api/bookings/owner/requests")
                        .header("Authorization", "Bearer " + outsiderToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items", org.hamcrest.Matchers.hasSize(0)));

        // Owner dashboard exposes exchangeReportsAwaitingAck & confirmedBookings
        mockMvc.perform(get("/api/products/owner/dashboard")
                        .header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.pendingBookingRequests").value(1))
                .andExpect(jsonPath("$.data.exchangeReportsAwaitingAck").value(0))
                .andExpect(jsonPath("$.data.confirmedBookings").value(0));
    }

    private String registerUser(String name, String email, String mobile) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "fullName", name,
                                "email", email,
                                "mobileNumber", mobile,
                                "password", "Pass@1234",
                                "confirmPassword", "Pass@1234",
                                "acceptTerms", true
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        JsonNode json = objectMapper.readTree(res.getResponse().getContentAsString());
        return json.at("/data/token").asText();
    }
}

package com.borrowbox;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.LocalDate;
import java.util.Map;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class BorrowBoxIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    private static String ownerToken;
    private static Long ownerId;
    private static String borrowerToken;
    private static Long borrowerId;
    private static String borrower2Token;
    private static String adminToken;
    private static Long productId;
    private static Long bookingId1;
    private static Long bookingId2;

    @Test
    @Order(1)
    void auth_registerAndLoginAndInvalidCredentials() throws Exception {
        System.out.println(">>> Running Test 1: Auth");
        // Register Owner
        Map<String, Object> ownerReq = Map.of(
                "fullName", "Aarav Mehta",
                "email", "aarav@borrowbox.test",
                "mobileNumber", "+919876543210",
                "password", "Pass@1234",
                "confirmPassword", "Pass@1234",
                "acceptTerms", true
        );
        MvcResult res1 = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(ownerReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.token").isNotEmpty())
                .andExpect(jsonPath("$.data.user.password").doesNotExist())
                .andReturn();

        JsonNode ownerJson = objectMapper.readTree(res1.getResponse().getContentAsString());
        ownerToken = ownerJson.at("/data/token").asText();
        ownerId = ownerJson.at("/data/user/userId").asLong();

        // Register Borrower 1
        Map<String, Object> borrowerReq = Map.of(
                "fullName", "Diya Sharma",
                "email", "diya@borrowbox.test",
                "mobileNumber", "+919811122233",
                "password", "Pass@1234",
                "confirmPassword", "Pass@1234",
                "acceptTerms", true
        );
        MvcResult res2 = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(borrowerReq)))
                .andExpect(status().isCreated())
                .andReturn();
        JsonNode bJson = objectMapper.readTree(res2.getResponse().getContentAsString());
        borrowerToken = bJson.at("/data/token").asText();
        borrowerId = bJson.at("/data/user/userId").asLong();

        // Register Borrower 2
        Map<String, Object> borrower2Req = Map.of(
                "fullName", "Kabir Verma",
                "email", "kabir@borrowbox.test",
                "mobileNumber", "+919822233344",
                "password", "Pass@1234",
                "confirmPassword", "Pass@1234",
                "acceptTerms", true
        );
        MvcResult res3 = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(borrower2Req)))
                .andExpect(status().isCreated())
                .andReturn();
        borrower2Token = objectMapper.readTree(res3.getResponse().getContentAsString()).at("/data/token").asText();

        // Invalid credentials
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("email", "aarav@borrowbox.test", "password", "WrongPass"))))
                .andExpect(status().isUnauthorized());

        // Unauthorized access
        mockMvc.perform(get("/api/auth/me"))
                .andExpect(status().isUnauthorized());

        // Role restriction: regular user cannot access admin dashboard
        mockMvc.perform(get("/api/admin/dashboard")
                        .header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isForbidden());

        // Admin login
        MvcResult adminRes = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", "admin@borrowbox.local",
                                "password", "Admin@BorrowBox123"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.user.roles", hasItem("ADMIN")))
                .andReturn();
        adminToken = objectMapper.readTree(adminRes.getResponse().getContentAsString()).at("/data/token").asText();
    }

    @Test
    @Order(2)
    void products_createUploadImagesSearchEditPause() throws Exception {
        System.out.println(">>> Running Test 2: Products");
        // Update owner location
        mockMvc.perform(put("/api/users/location")
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "city", "Bengaluru",
                                "area", "Indiranagar",
                                "preferredRole", "OWNER"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.city").value("Bengaluru"));

        // Fetch categories
        MvcResult catRes = mockMvc.perform(get("/api/categories"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data", hasSize(greaterThanOrEqualTo(7))))
                .andReturn();
        long furnitureCategoryId = objectMapper.readTree(catRes.getResponse().getContentAsString())
                .at("/data/0/categoryId").asLong();

        // Create product
        Map<String, Object> prodReq = Map.ofEntries(
                Map.entry("title", "Ergonomic Study Desk & Chair"),
                Map.entry("categoryId", furnitureCategoryId),
                Map.entry("description", "Solid oak ergonomic study desk with adjustable height and mesh chair."),
                Map.entry("dailyRent", 250.00),
                Map.entry("securityDeposit", 1000.00),
                Map.entry("condition", "LIKE_NEW"),
                Map.entry("city", "Bengaluru"),
                Map.entry("area", "Indiranagar"),
                Map.entry("status", "ACTIVE"),
                Map.entry("availableFrom", LocalDate.now().toString()),
                Map.entry("availableUntil", LocalDate.now().plusDays(45).toString())
        );
        MvcResult prodRes = mockMvc.perform(post("/api/products")
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(prodReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.title").value("Ergonomic Study Desk & Chair"))
                .andReturn();
        productId = objectMapper.readTree(prodRes.getResponse().getContentAsString()).at("/data/productId").asLong();

        // Upload 2 product images
        MockMultipartFile img1 = new MockMultipartFile("images", "desk1.jpg", "image/jpeg", "fake-jpg-1".getBytes());
        MockMultipartFile img2 = new MockMultipartFile("images", "desk2.png", "image/png", "fake-png-2".getBytes());
        mockMvc.perform(multipart("/api/products/" + productId + "/images")
                        .file(img1)
                        .file(img2)
                        .header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.images", hasSize(2)));

        // Non-owner cannot modify product
        mockMvc.perform(patch("/api/products/" + productId + "/status")
                        .header("Authorization", "Bearer " + borrowerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("status", "PAUSED"))))
                .andExpect(status().isForbidden());

        // Search & filter
        mockMvc.perform(get("/api/products")
                        .param("city", "Bengaluru")
                        .param("q", "Ergonomic")
                        .param("maxPrice", "300"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items", hasSize(1)))
                .andExpect(jsonPath("$.data.items[0].productId").value(productId));
    }

    @Test
    @Order(3)
    void bookings_availabilityOverlapCalculationAcceptRejectCancelComplete() throws Exception {
        System.out.println(">>> Running Test 3: Bookings");
        LocalDate start = LocalDate.now().plusDays(2);
        LocalDate end = LocalDate.now().plusDays(5); // 3 days * 250 = 750

        // Owner cannot book own product
        mockMvc.perform(post("/api/bookings")
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "productId", productId,
                                "startDate", start.toString(),
                                "endDate", end.toString()))))
                .andExpect(status().isBadRequest());

        // Borrower 1 sends booking request
        MvcResult b1Res = mockMvc.perform(post("/api/bookings")
                        .header("Authorization", "Bearer " + borrowerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "productId", productId,
                                "startDate", start.toString(),
                                "endDate", end.toString(),
                                "borrowerMessage", "Can pick up at 10 AM."))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.rentalDays").value(3))
                .andExpect(jsonPath("$.data.totalRent").value(750.00))
                .andExpect(jsonPath("$.data.bookingStatus").value("PENDING"))
                .andReturn();
        bookingId1 = objectMapper.readTree(b1Res.getResponse().getContentAsString()).at("/data/bookingId").asLong();

        // Borrower 2 sends overlapping pending request (allowed while first is still PENDING)
        MvcResult b2Res = mockMvc.perform(post("/api/bookings")
                        .header("Authorization", "Bearer " + borrower2Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "productId", productId,
                                "startDate", start.plusDays(1).toString(),
                                "endDate", end.plusDays(1).toString()))))
                .andExpect(status().isCreated())
                .andReturn();
        bookingId2 = objectMapper.readTree(b2Res.getResponse().getContentAsString()).at("/data/bookingId").asLong();

        // Owner accepts booking 1
        mockMvc.perform(patch("/api/bookings/" + bookingId1 + "/accept")
                        .header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.bookingStatus").value("ACCEPTED"));

        // Accepting overlapping booking 2 MUST fail with 409 Conflict
        mockMvc.perform(patch("/api/bookings/" + bookingId2 + "/accept")
                        .header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isConflict());

        // Availability check for overlapping dates returns false
        mockMvc.perform(get("/api/products/" + productId + "/availability/check")
                        .param("startDate", start.toString())
                        .param("endDate", end.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.available").value(false));

        // Owner rejects booking 2
        mockMvc.perform(patch("/api/bookings/" + bookingId2 + "/reject")
                        .header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.bookingStatus").value("REJECTED"));

        // Owner completes booking 1
        mockMvc.perform(patch("/api/bookings/" + bookingId1 + "/complete")
                        .header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.bookingStatus").value("COMPLETED"));

        // Borrower 2 creates a non-overlapping booking and cancels it
        LocalDate laterStart = LocalDate.now().plusDays(10);
        LocalDate laterEnd = LocalDate.now().plusDays(12);
        MvcResult b3Res = mockMvc.perform(post("/api/bookings")
                        .header("Authorization", "Bearer " + borrower2Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "productId", productId,
                                "startDate", laterStart.toString(),
                                "endDate", laterEnd.toString()))))
                .andExpect(status().isCreated())
                .andReturn();
        long bookingId3 = objectMapper.readTree(b3Res.getResponse().getContentAsString()).at("/data/bookingId").asLong();

        mockMvc.perform(patch("/api/bookings/" + bookingId3 + "/cancel")
                        .header("Authorization", "Bearer " + borrower2Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.bookingStatus").value("CANCELLED"));
    }

    @Test
    @Order(4)
    void favouritesNotificationsReviewsDisputesAndAdmin() throws Exception {
        System.out.println(">>> Running Test 4: Common & Admin");
        // Favourites
        mockMvc.perform(post("/api/favourites/" + productId)
                        .header("Authorization", "Bearer " + borrowerToken))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/favourites")
                        .header("Authorization", "Bearer " + borrowerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data", hasSize(1)));
        mockMvc.perform(delete("/api/favourites/" + productId)
                        .header("Authorization", "Bearer " + borrowerToken))
                .andExpect(status().isOk());

        // Notifications
        mockMvc.perform(get("/api/notifications/unread-count")
                        .header("Authorization", "Bearer " + borrowerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.unreadCount").value(greaterThanOrEqualTo(2)));

        mockMvc.perform(patch("/api/notifications/read-all")
                        .header("Authorization", "Bearer " + borrowerToken))
                .andExpect(status().isOk());

        // Reviews (Borrower reviews Owner; duplicate prevented)
        mockMvc.perform(post("/api/reviews")
                        .header("Authorization", "Bearer " + borrowerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "bookingId", bookingId1,
                                "rating", 5,
                                "comment", "Great desk and smooth meetup!"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.rating").value(5));

        mockMvc.perform(post("/api/reviews")
                        .header("Authorization", "Bearer " + borrowerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "bookingId", bookingId1,
                                "rating", 4))))
                .andExpect(status().isConflict());

        mockMvc.perform(get("/api/users/" + ownerId + "/reviews"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.averageRating").value(5.0))
                .andExpect(jsonPath("$.data.totalReviews").value(1));

        // Disputes
        MvcResult dispRes = mockMvc.perform(post("/api/disputes")
                        .header("Authorization", "Bearer " + borrowerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "bookingId", bookingId1,
                                "reason", "Deposit return delay",
                                "description", "Testing dispute workflow for completed rental."))))
                .andExpect(status().isCreated())
                .andReturn();
        long disputeId = objectMapper.readTree(dispRes.getResponse().getContentAsString()).at("/data/disputeId").asLong();

        mockMvc.perform(patch("/api/admin/disputes/" + disputeId)
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "disputeStatus", "RESOLVED",
                                "adminRemarks", "Reviewed and confirmed settled directly between users."))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.disputeStatus").value("RESOLVED"));

        // Admin Dashboard & Reports & Logout invalidation
        mockMvc.perform(get("/api/admin/dashboard")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalUsers").value(greaterThanOrEqualTo(4)))
                .andExpect(jsonPath("$.data.completedBookings").value(greaterThanOrEqualTo(1)));

        mockMvc.perform(get("/api/admin/reports")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.categoryStats.Furniture").value(greaterThanOrEqualTo(1)));

        // Logout invalidates token
        mockMvc.perform(post("/api/auth/logout")
                        .header("Authorization", "Bearer " + borrowerToken))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/auth/me")
                        .header("Authorization", "Bearer " + borrowerToken))
                .andExpect(status().isUnauthorized());

        // Forgot password & reset password flow
        MvcResult fpRes = mockMvc.perform(post("/api/auth/forgot-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("email", "diya@borrowbox.test"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.resetToken").isNotEmpty())
                .andReturn();
        String resetCode = objectMapper.readTree(fpRes.getResponse().getContentAsString()).at("/data/resetToken").asText();

        mockMvc.perform(post("/api/auth/reset-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "token", resetCode,
                                "newPassword", "NewPass@123",
                                "confirmPassword", "NewPass@123"))))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", "diya@borrowbox.test",
                                "password", "NewPass@123"))))
                .andExpect(status().isOk());

        // Product edit, pause, activate, and delete
        long catId = objectMapper.readTree(mockMvc.perform(get("/api/categories")).andReturn()
                        .getResponse().getContentAsString()).at("/data/0/categoryId").asLong();
        mockMvc.perform(put("/api/products/" + productId)
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.ofEntries(
                                Map.entry("title", "Ergonomic Study Desk (Updated)"),
                                Map.entry("categoryId", catId),
                                Map.entry("description", "Updated description with solid oak frame."),
                                Map.entry("dailyRent", 275.00),
                                Map.entry("securityDeposit", 1000.00),
                                Map.entry("condition", "LIKE_NEW"),
                                Map.entry("city", "Bengaluru"),
                                Map.entry("area", "Indiranagar")))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.title").value("Ergonomic Study Desk (Updated)"));

        mockMvc.perform(patch("/api/products/" + productId + "/status")
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("status", "PAUSED"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("PAUSED"));

        mockMvc.perform(delete("/api/products/" + productId)
                        .header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isOk());

        // Admin user suspend & activate
        mockMvc.perform(patch("/api/admin/users/" + borrowerId + "/status")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("accountStatus", "SUSPENDED"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.accountStatus").value("SUSPENDED"));

        mockMvc.perform(patch("/api/admin/users/" + borrowerId + "/status")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("accountStatus", "ACTIVE"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.accountStatus").value("ACTIVE"));
    }
}

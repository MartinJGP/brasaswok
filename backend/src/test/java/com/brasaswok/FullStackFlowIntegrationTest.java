package com.brasaswok;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class FullStackFlowIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void fullEndToEndAuditFlow_shouldWorkAcrossAuthOrdersUsersAndManyToManyReports() throws Exception {
        // 1. Public endpoints work without token
        mockMvc.perform(get("/api/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));

        mockMvc.perform(get("/api/categories"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());

        MvcResult productsRes = mockMvc.perform(get("/api/products"))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode products = objectMapper.readTree(productsRes.getResponse().getContentAsString());
        assertThat(products.size()).isGreaterThanOrEqualTo(2);
        long firstProductId = products.get(0).get("id").asLong();
        long secondProductId = products.get(1).get("id").asLong();

        // 2. Public registration forces ROLE_CUSTOMER even if ROLE_ADMIN is requested
        String uniqueUser = "flujo_cliente_" + System.currentTimeMillis();
        Map<String, Object> registerPayload = Map.of(
                "username", uniqueUser,
                "email", uniqueUser + "@test.com",
                "password", "clave1234",
                "fullName", "Cliente Flujo Completo",
                "phone", "987111222",
                "address", "Av. Arequipa 1200",
                "role", "ROLE_ADMIN"
        );
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(registerPayload)))
                .andExpect(status().isCreated());

        // 3. Login as newly registered customer
        MvcResult customerLoginRes = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "username", uniqueUser,
                                "password", "clave1234"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("ROLE_CUSTOMER"))
                .andReturn();
        JsonNode customerAuth = objectMapper.readTree(customerLoginRes.getResponse().getContentAsString());
        String customerToken = customerAuth.get("token").asText();
        long registeredUserId = customerAuth.get("id").asLong();

        // 4. Customer creates an order with 2 dishes (N:M in order_items) and processes payment
        Map<String, Object> orderPayload = Map.of(
                "deliveryAddress", "Av. Arequipa 1200, Lince",
                "deliveryPhone", "987111222",
                "deliveryNotes", "Sin ají",
                "paymentMethod", "YAPE_PLIN",
                "items", List.of(
                        Map.of("productId", firstProductId, "quantity", 2, "notes", "Bien dorado"),
                        Map.of("productId", secondProductId, "quantity", 1, "notes", "")
                )
        );
        MvcResult createOrderRes = mockMvc.perform(post("/api/orders")
                        .header("Authorization", "Bearer " + customerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(orderPayload)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDIENTE"))
                .andReturn();
        JsonNode createdOrder = objectMapper.readTree(createOrderRes.getResponse().getContentAsString());
        long createdOrderId = createdOrder.get("id").asLong();
        String orderNumber = createdOrder.get("orderNumber").asText();
        double orderTotal = createdOrder.get("totalAmount").asDouble();

        // Process payment
        mockMvc.perform(post("/api/payments/process")
                        .header("Authorization", "Bearer " + customerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "orderId", createdOrderId,
                                "paymentMethod", "YAPE_PLIN",
                                "amount", orderTotal,
                                "transactionReference", "YAPE-998877"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETADO"));

        // Customer cannot access admin routes
        mockMvc.perform(get("/api/admin/users")
                        .header("Authorization", "Bearer " + customerToken))
                .andExpect(status().isForbidden());

        // 5. Login as Admin
        MvcResult adminLoginRes = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "username", "admin",
                                "password", "admin123"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("ROLE_ADMIN"))
                .andReturn();
        String adminToken = objectMapper.readTree(adminLoginRes.getResponse().getContentAsString()).get("token").asText();

        // 6. Admin advances order status via PATCH & PUT and checks logs
        mockMvc.perform(patch("/api/admin/orders/" + createdOrderId + "/status")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "status", "EN_COCINA",
                                "comment", "Entrando a brasa"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("EN_COCINA"));

        // 7. Many-to-Many Report queries the newly created order_items & saves snapshot (@ManyToMany)
        MvcResult reportRes = mockMvc.perform(get("/api/admin/reports/many-to-many?customerId=" + registeredUserId + "&excludeCancelled=true")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.summary.totalOrders").value(1))
                .andExpect(jsonPath("$.summary.totalDistinctProducts").value(2))
                .andExpect(jsonPath("$.summary.totalUnitsSold").value(3))
                .andReturn();
        JsonNode reportJson = objectMapper.readTree(reportRes.getResponse().getContentAsString());
        assertThat(reportJson.get("associations").get(0).get("orderNumber").asText()).isEqualTo(orderNumber);

        MvcResult snapRes = mockMvc.perform(post("/api/admin/reports/snapshots")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "title", "Auditoria Flujo E2E",
                                "customerId", registeredUserId,
                                "excludeCancelled", true,
                                "notes", "Snapshot de prueba integral"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.totalOrders").value(1))
                .andExpect(jsonPath("$.totalDistinctProducts").value(2))
                .andReturn();
        long snapId = objectMapper.readTree(snapRes.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(delete("/api/admin/reports/snapshots/" + snapId)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isNoContent());

        // 8. Admin edits user details, changes role to ADMIN, and disables user
        Map<String, Object> editPayload = Map.of(
                "username", uniqueUser,
                "email", uniqueUser + "@test.com",
                "fullName", "Cliente Editado E2E",
                "phone", "900111222",
                "address", "Calle Nueva 456",
                "role", "ROLE_ADMIN",
                "isActive", true
        );
        mockMvc.perform(put("/api/admin/users/" + registeredUserId)
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(editPayload)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fullName").value("Cliente Editado E2E"))
                .andExpect(jsonPath("$.role").value("ROLE_ADMIN"));

        // Disable user
        mockMvc.perform(patch("/api/admin/users/" + registeredUserId + "/toggle-status")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.isActive").value(false));

        // 9. Disabled user CANNOT log in (403) and existing JWT is immediately rejected (401)!
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "username", uniqueUser,
                                "password", "clave1234"))))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/orders/my-orders")
                        .header("Authorization", "Bearer " + customerToken))
                .andExpect(status().isUnauthorized());
    }
}

package com.brasaswok.controller;

import com.brasaswok.config.SecurityConfig;
import com.brasaswok.dto.report.ManyToManyReportResponse;
import com.brasaswok.dto.report.ManyToManyReportResponse.SummaryStats;
import com.brasaswok.dto.report.SalesReportSnapshotRequest;
import com.brasaswok.dto.report.SalesReportSnapshotResponse;
import com.brasaswok.model.Role;
import com.brasaswok.model.User;
import com.brasaswok.security.jwt.JwtAuthenticationEntryPoint;
import com.brasaswok.security.jwt.JwtAuthenticationFilter;
import com.brasaswok.security.jwt.JwtUtils;
import com.brasaswok.security.service.UserDetailsImpl;
import com.brasaswok.security.service.UserDetailsServiceImpl;
import com.brasaswok.service.AdminReportService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AdminReportController.class)
@Import({SecurityConfig.class, JwtAuthenticationFilter.class, JwtAuthenticationEntryPoint.class})
class AdminReportControllerTest {

    @Autowired
    private MockMvc mockMvc;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @MockitoBean
    private AdminReportService adminReportService;
    @MockitoBean
    private UserDetailsServiceImpl userDetailsService;
    @MockitoBean
    private JwtUtils jwtUtils;

    private UserDetailsImpl adminDetails;
    private UserDetailsImpl customerDetails;

    @BeforeEach
    void setUp() {
        User admin = new User("admin", "admin@test.com", "pass", "Admin", "999", "San Borja", Role.ROLE_ADMIN);
        admin.setId(1L);
        adminDetails = UserDetailsImpl.build(admin);

        User customer = new User("cliente", "cliente@test.com", "pass", "Cliente", "998", "San Isidro", Role.ROLE_CUSTOMER);
        customer.setId(2L);
        customerDetails = UserDetailsImpl.build(customer);
    }

    @Test
    void getManyToManyReport_shouldReturn403_whenCustomer() throws Exception {
        mockMvc.perform(get("/api/admin/reports/many-to-many").with(user(customerDetails)))
                .andExpect(status().isForbidden());
    }

    @Test
    void getManyToManyReport_shouldReturn200_whenAdmin() throws Exception {
        SummaryStats summary = new SummaryStats(2, 4, 3, 1, 5, new BigDecimal("150.00"), new BigDecimal("2.50"));
        when(adminReportService.getManyToManyReport(any(), any(), any(), any(), any(), any(), anyBoolean()))
                .thenReturn(new ManyToManyReportResponse(summary, List.of(), List.of(), List.of()));

        mockMvc.perform(get("/api/admin/reports/many-to-many").with(user(adminDetails)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.summary.totalOrders").value(2))
                .andExpect(jsonPath("$.summary.totalDistinctProducts").value(3));
    }

    @Test
    void createAndDeleteSnapshot_shouldSucceed_whenAdmin() throws Exception {
        SalesReportSnapshotResponse snapshot = new SalesReportSnapshotResponse(
                10L, "REP-001", "Reporte Prueba", null, null, "VALIDOS", "Todas",
                2, 3, 5L, new BigDecimal("150.00"), null, "admin",
                LocalDateTime.now(), List.of("BW-1"), List.of("1 Pollo Brasa")
        );
        when(adminReportService.createReportSnapshot(any(), any())).thenReturn(snapshot);

        SalesReportSnapshotRequest req = new SalesReportSnapshotRequest();
        req.setTitle("Reporte Prueba");

        mockMvc.perform(post("/api/admin/reports/snapshots")
                        .with(user(adminDetails))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.reportCode").value("REP-001"));

        mockMvc.perform(delete("/api/admin/reports/snapshots/10")
                        .with(user(adminDetails))
                        .with(csrf()))
                .andExpect(status().isNoContent());
    }
}

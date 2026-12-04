package com.brasaswok.controller;

import com.brasaswok.config.SecurityConfig;
import com.brasaswok.dto.user.AdminRoleUpdateRequest;
import com.brasaswok.dto.user.AdminUserUpdateRequest;
import com.brasaswok.dto.user.UserResponse;
import com.brasaswok.model.Role;
import com.brasaswok.model.User;
import com.brasaswok.security.jwt.JwtAuthenticationEntryPoint;
import com.brasaswok.security.jwt.JwtAuthenticationFilter;
import com.brasaswok.security.jwt.JwtUtils;
import com.brasaswok.security.service.UserDetailsImpl;
import com.brasaswok.security.service.UserDetailsServiceImpl;
import com.brasaswok.service.UserService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(UserController.class)
@Import({SecurityConfig.class, JwtAuthenticationFilter.class, JwtAuthenticationEntryPoint.class})
class UserControllerTest {

    @Autowired
    private MockMvc mockMvc;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @MockitoBean
    private UserService userService;
    @MockitoBean
    private UserDetailsServiceImpl userDetailsService;
    @MockitoBean
    private JwtUtils jwtUtils;

    private UserDetailsImpl adminDetails;
    private UserDetailsImpl customerDetails;
    private UserResponse sampleUserResponse;

    @BeforeEach
    void setUp() {
        User admin = new User("admin", "admin@test.com", "pass", "Admin", "999", "Lima", Role.ROLE_ADMIN);
        admin.setId(1L);
        adminDetails = UserDetailsImpl.build(admin);

        User customer = new User("cliente", "cliente@test.com", "pass", "Cliente", "998", "Lima", Role.ROLE_CUSTOMER);
        customer.setId(2L);
        customerDetails = UserDetailsImpl.build(customer);

        sampleUserResponse = new UserResponse(2L, "cliente", "cliente@test.com", "Cliente",
                "998", "Lima", Role.ROLE_ADMIN, true, LocalDateTime.now());
    }

    @Test
    void getAllUsers_shouldReturn403_whenCustomer() throws Exception {
        mockMvc.perform(get("/api/admin/users").with(user(customerDetails)))
                .andExpect(status().isForbidden());
    }

    @Test
    void getAllUsers_shouldReturn200_whenAdmin() throws Exception {
        when(userService.getAllUsers()).thenReturn(List.of(sampleUserResponse));

        mockMvc.perform(get("/api/admin/users").with(user(adminDetails)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].username").value("cliente"));
    }

    @Test
    void updateUser_shouldReturn200_whenAdmin() throws Exception {
        AdminUserUpdateRequest req = new AdminUserUpdateRequest();
        req.setUsername("cliente");
        req.setEmail("cliente@test.com");
        req.setFullName("Cliente Editado");
        req.setRole(Role.ROLE_ADMIN);
        req.setIsActive(true);

        when(userService.updateUserByAdmin(eq(2L), any(), eq(1L))).thenReturn(sampleUserResponse);

        mockMvc.perform(put("/api/admin/users/2")
                        .with(user(adminDetails))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("ROLE_ADMIN"));
    }

    @Test
    void updateUserRole_shouldReturn200_whenAdmin() throws Exception {
        when(userService.updateUserRole(2L, Role.ROLE_ADMIN, 1L)).thenReturn(sampleUserResponse);

        mockMvc.perform(patch("/api/admin/users/2/role")
                        .with(user(adminDetails))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new AdminRoleUpdateRequest(Role.ROLE_ADMIN))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("ROLE_ADMIN"));
    }
}

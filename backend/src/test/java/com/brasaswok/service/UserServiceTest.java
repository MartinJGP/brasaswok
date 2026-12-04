package com.brasaswok.service;

import com.brasaswok.dto.user.AdminUserCreateRequest;
import com.brasaswok.dto.user.AdminUserUpdateRequest;
import com.brasaswok.dto.user.UserResponse;
import com.brasaswok.exception.BadRequestException;
import com.brasaswok.model.Role;
import com.brasaswok.model.User;
import com.brasaswok.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository userRepository;
    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private UserService userService;

    private User admin;
    private User customer;

    @BeforeEach
    void setUp() {
        admin = new User("admin", "admin@brasaswok.pe", "hashed", "Admin Principal",
                "999000001", "San Borja", Role.ROLE_ADMIN);
        admin.setId(1L);

        customer = new User("carlos_m", "carlos@gmail.com", "hashed", "Carlos Mendoza",
                "991234567", "San Isidro", Role.ROLE_CUSTOMER);
        customer.setId(2L);
    }

    @Test
    void getAllUsers_shouldReturnSortedUsers() {
        when(userRepository.findAll(any(Sort.class))).thenReturn(List.of(admin, customer));

        List<UserResponse> result = userService.getAllUsers();

        assertThat(result).hasSize(2);
        assertThat(result.get(0).getUsername()).isEqualTo("admin");
        assertThat(result.get(1).getRole()).isEqualTo(Role.ROLE_CUSTOMER);
    }

    @Test
    void createUserByAdmin_shouldEncodePasswordAndSave() {
        AdminUserCreateRequest req = new AdminUserCreateRequest();
        req.setUsername("nuevo_chef");
        req.setEmail("CHEF@brasaswok.pe");
        req.setPassword("secret123");
        req.setFullName("Chef Nuevo");
        req.setRole(Role.ROLE_ADMIN);
        req.setIsActive(true);

        when(userRepository.existsByUsername("nuevo_chef")).thenReturn(false);
        when(userRepository.existsByEmail("chef@brasaswok.pe")).thenReturn(false);
        when(passwordEncoder.encode("secret123")).thenReturn("encoded_secret");
        when(userRepository.save(any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            u.setId(3L);
            return u;
        });

        UserResponse res = userService.createUserByAdmin(req);

        assertThat(res.getId()).isEqualTo(3L);
        assertThat(res.getEmail()).isEqualTo("chef@brasaswok.pe");
        assertThat(res.getRole()).isEqualTo(Role.ROLE_ADMIN);
        verify(passwordEncoder).encode("secret123");
    }

    @Test
    void updateUserByAdmin_shouldUpdateFieldsAndChangeRole() {
        AdminUserUpdateRequest req = new AdminUserUpdateRequest();
        req.setUsername("carlos_m");
        req.setEmail("carlos.nuevo@gmail.com");
        req.setFullName("Carlos Mendoza Actualizado");
        req.setPhone("988777666");
        req.setAddress("Surco 123");
        req.setRole(Role.ROLE_ADMIN);
        req.setIsActive(false);

        when(userRepository.findById(2L)).thenReturn(Optional.of(customer));
        when(userRepository.existsByUsernameAndIdNot("carlos_m", 2L)).thenReturn(false);
        when(userRepository.existsByEmailAndIdNot("carlos.nuevo@gmail.com", 2L)).thenReturn(false);
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        UserResponse res = userService.updateUserByAdmin(2L, req, 1L);

        assertThat(res.getFullName()).isEqualTo("Carlos Mendoza Actualizado");
        assertThat(res.getRole()).isEqualTo(Role.ROLE_ADMIN);
        assertThat(res.getIsActive()).isFalse();
    }

    @Test
    void updateUserByAdmin_shouldBlockSelfDisableOrSelfDemotion() {
        AdminUserUpdateRequest req = new AdminUserUpdateRequest();
        req.setUsername("admin");
        req.setEmail("admin@brasaswok.pe");
        req.setFullName("Admin Principal");
        req.setRole(Role.ROLE_CUSTOMER);
        req.setIsActive(true);

        when(userRepository.findById(1L)).thenReturn(Optional.of(admin));
        when(userRepository.existsByUsernameAndIdNot("admin", 1L)).thenReturn(false);
        when(userRepository.existsByEmailAndIdNot("admin@brasaswok.pe", 1L)).thenReturn(false);

        assertThatThrownBy(() -> userService.updateUserByAdmin(1L, req, 1L))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("propio rol");
    }

    @Test
    void toggleUserStatus_shouldDisableCustomer_andBlockSelfDeactivation() {
        when(userRepository.findById(2L)).thenReturn(Optional.of(customer));
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        UserResponse disabled = userService.toggleUserStatus(2L, 1L);
        assertThat(disabled.getIsActive()).isFalse();

        when(userRepository.findById(1L)).thenReturn(Optional.of(admin));
        assertThatThrownBy(() -> userService.toggleUserStatus(1L, 1L))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("inhabilitar tu propia cuenta");
    }
}

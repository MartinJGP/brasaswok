package com.brasaswok.security;

import com.brasaswok.dto.auth.RegisterRequest;
import com.brasaswok.model.Role;
import com.brasaswok.model.User;
import com.brasaswok.repository.UserRepository;
import com.brasaswok.security.jwt.JwtUtils;
import com.brasaswok.security.service.UserDetailsImpl;
import com.brasaswok.service.impl.AuthServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthSecurityAuditTest {

    @Mock
    private AuthenticationManager authenticationManager;
    @Mock
    private UserRepository userRepository;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private JwtUtils jwtUtils;

    @InjectMocks
    private AuthServiceImpl authService;

    @Test
    void register_shouldAlwaysForceCustomerRole_evenIfAdminRequested() {
        RegisterRequest req = new RegisterRequest(
                "atacante", "atacante@test.com", "123456",
                "Usuario Prueba", "999111222", "Lima", Role.ROLE_ADMIN);

        when(userRepository.existsByUsername("atacante")).thenReturn(false);
        when(userRepository.existsByEmail("atacante@test.com")).thenReturn(false);
        when(passwordEncoder.encode("123456")).thenReturn("hashed");
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        authService.register(req);

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(captor.capture());
        assertThat(captor.getValue().getRole()).isEqualTo(Role.ROLE_CUSTOMER);
    }

    @Test
    void userDetailsImpl_shouldRespectUserIsActiveFlag() {
        User disabledUser = new User("bloqueado", "b@test.com", "pass", "Bloqueado", "999", "Lima", Role.ROLE_CUSTOMER);
        disabledUser.setId(5L);
        disabledUser.setIsActive(false);

        UserDetailsImpl details = UserDetailsImpl.build(disabledUser);
        assertThat(details.isEnabled()).isFalse();
    }
}

package com.brasaswok.service;

import com.brasaswok.dto.user.AdminUserCreateRequest;
import com.brasaswok.dto.user.AdminUserUpdateRequest;
import com.brasaswok.dto.user.UpdateProfileRequest;
import com.brasaswok.dto.user.UserResponse;
import com.brasaswok.exception.BadRequestException;
import com.brasaswok.exception.ResourceNotFoundException;
import com.brasaswok.model.Role;
import com.brasaswok.model.User;
import com.brasaswok.repository.UserRepository;
import com.brasaswok.security.service.UserDetailsImpl;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public UserResponse updateProfile(UserDetailsImpl userDetails, UpdateProfileRequest request) {
        User user = findUserOrThrow(userDetails.getId());

        user.setFullName(request.getFullName().trim());
        if (request.getPhone() != null) {
            user.setPhone(request.getPhone().trim());
        }
        if (request.getAddress() != null) {
            user.setAddress(request.getAddress().trim());
        }

        return toResponse(userRepository.save(user));
    }

    @Transactional(readOnly = true)
    public List<UserResponse> getAllUsers() {
        return userRepository.findAll(Sort.by(Sort.Direction.ASC, "id")).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public UserResponse getUserById(Long userId) {
        return toResponse(findUserOrThrow(userId));
    }

    @Transactional
    public UserResponse createUserByAdmin(AdminUserCreateRequest request) {
        String cleanUsername = request.getUsername().trim();
        String cleanEmail = request.getEmail().trim().toLowerCase();

        if (userRepository.existsByUsername(cleanUsername)) {
            throw new BadRequestException("El nombre de usuario '" + cleanUsername + "' ya está registrado.");
        }
        if (userRepository.existsByEmail(cleanEmail)) {
            throw new BadRequestException("El correo electrónico '" + cleanEmail + "' ya está en uso.");
        }

        User user = new User(
                cleanUsername,
                cleanEmail,
                passwordEncoder.encode(request.getPassword()),
                request.getFullName().trim(),
                request.getPhone() != null ? request.getPhone().trim() : null,
                request.getAddress() != null ? request.getAddress().trim() : null,
                request.getRole()
        );
        user.setIsActive(request.getIsActive() != null ? request.getIsActive() : true);

        return toResponse(userRepository.save(user));
    }

    @Transactional
    public UserResponse updateUserByAdmin(Long userId, AdminUserUpdateRequest request, Long currentAdminId) {
        User user = findUserOrThrow(userId);

        String cleanUsername = request.getUsername().trim();
        String cleanEmail = request.getEmail().trim().toLowerCase();

        if (userRepository.existsByUsernameAndIdNot(cleanUsername, userId)) {
            throw new BadRequestException("El nombre de usuario '" + cleanUsername + "' ya pertenece a otro usuario.");
        }
        if (userRepository.existsByEmailAndIdNot(cleanEmail, userId)) {
            throw new BadRequestException("El correo electrónico '" + cleanEmail + "' ya pertenece a otra cuenta.");
        }

        if (currentAdminId != null && currentAdminId.equals(userId)) {
            if (!Boolean.TRUE.equals(request.getIsActive())) {
                throw new BadRequestException("No puedes inhabilitar tu propia cuenta de administrador.");
            }
            if (request.getRole() != Role.ROLE_ADMIN) {
                throw new BadRequestException("No puedes degradar tu propio rol de administrador.");
            }
        }

        user.setUsername(cleanUsername);
        user.setEmail(cleanEmail);
        user.setFullName(request.getFullName().trim());
        user.setPhone(request.getPhone() != null ? request.getPhone().trim() : null);
        user.setAddress(request.getAddress() != null ? request.getAddress().trim() : null);
        user.setRole(request.getRole());
        user.setIsActive(Boolean.TRUE.equals(request.getIsActive()));

        if (request.getPassword() != null && !request.getPassword().isBlank()) {
            String trimmedPass = request.getPassword().trim();
            if (trimmedPass.length() < 6 || trimmedPass.length() > 100) {
                throw new BadRequestException("La nueva contraseña debe tener entre 6 y 100 caracteres.");
            }
            user.setPassword(passwordEncoder.encode(trimmedPass));
        }

        return toResponse(userRepository.save(user));
    }

    @Transactional
    public UserResponse updateUserRole(Long userId, Role newRole, Long currentAdminId) {
        User user = findUserOrThrow(userId);

        if (currentAdminId != null && currentAdminId.equals(userId) && newRole != Role.ROLE_ADMIN) {
            throw new BadRequestException("No puedes quitar el rol administrador a tu propia sesión.");
        }

        user.setRole(newRole);
        return toResponse(userRepository.save(user));
    }

    @Transactional
    public UserResponse toggleUserStatus(Long userId) {
        return toggleUserStatus(userId, null);
    }

    @Transactional
    public UserResponse toggleUserStatus(Long userId, Long currentAdminId) {
        User user = findUserOrThrow(userId);

        boolean nextActive = !Boolean.TRUE.equals(user.getIsActive());
        if (currentAdminId != null && currentAdminId.equals(userId) && !nextActive) {
            throw new BadRequestException("No puedes inhabilitar tu propia cuenta de administrador.");
        }

        user.setIsActive(nextActive);
        return toResponse(userRepository.save(user));
    }

    private User findUserOrThrow(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario no encontrado con id: " + userId));
    }

    private UserResponse toResponse(User user) {
        return new UserResponse(
                user.getId(),
                user.getUsername(),
                user.getEmail(),
                user.getFullName(),
                user.getPhone(),
                user.getAddress(),
                user.getRole(),
                user.getIsActive(),
                user.getCreatedAt()
        );
    }
}

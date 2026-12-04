package com.brasaswok.dto.user;

import com.brasaswok.model.Role;
import jakarta.validation.constraints.NotNull;

public class AdminRoleUpdateRequest {

    @NotNull(message = "El rol es requerido")
    private Role role;

    public AdminRoleUpdateRequest() {
    }

    public AdminRoleUpdateRequest(Role role) {
        this.role = role;
    }

    public Role getRole() {
        return role;
    }

    public void setRole(Role role) {
        this.role = role;
    }
}

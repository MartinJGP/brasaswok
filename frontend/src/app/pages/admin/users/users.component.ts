import { Component, OnInit, inject, signal, computed } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { IconComponent } from '../../../shared/components/icon/icon.component';
import {
  AdminService,
  AdminUser,
  AdminUserCreateRequest,
  AdminUserUpdateRequest
} from '../../../core/services/admin.service';
import { AuthService } from '../../../core/services/auth.service';
import { ToastService } from '../../../core/services/toast.service';

@Component({
  selector: 'app-admin-users',
  standalone: true,
  imports: [CommonModule, FormsModule, IconComponent],
  templateUrl: './users.component.html'
})
export class AdminUsersComponent implements OnInit {
  private readonly adminService = inject(AdminService);
  private readonly authService = inject(AuthService);
  private readonly toastService = inject(ToastService);

  readonly users = signal<AdminUser[]>([]);
  readonly isLoading = signal<boolean>(true);
  readonly errorMessage = signal<string | null>(null);

  readonly searchTerm = signal<string>('');
  readonly selectedRole = signal<string>('ALL');
  readonly selectedStatus = signal<string>('ALL');

  readonly showUserModal = signal<boolean>(false);
  readonly modalMode = signal<'create' | 'edit'>('create');
  readonly editingUserId = signal<number | null>(null);
  readonly isSaving = signal<boolean>(false);
  readonly modalError = signal<string | null>(null);

  readonly confirmActionUser = signal<AdminUser | null>(null);
  readonly confirmActionType = signal<'toggleStatus' | 'changeRole' | null>(null);
  readonly targetNewRole = signal<'ROLE_ADMIN' | 'ROLE_CUSTOMER'>('ROLE_CUSTOMER');
  readonly isProcessingAction = signal<boolean>(false);

  userForm: {
    fullName: string;
    username: string;
    email: string;
    phone: string;
    address: string;
    role: 'ROLE_ADMIN' | 'ROLE_CUSTOMER';
    isActive: boolean;
    password: string;
  } = {
    fullName: '',
    username: '',
    email: '',
    phone: '',
    address: '',
    role: 'ROLE_CUSTOMER',
    isActive: true,
    password: ''
  };

  readonly currentAdminId = computed<number | null>(() => {
    return this.authService.currentUser()?.id ?? null;
  });

  readonly filteredUsers = computed<AdminUser[]>(() => {
    let list = this.users();
    const search = this.searchTerm().trim().toLowerCase();
    const role = this.selectedRole();
    const status = this.selectedStatus();

    if (role !== 'ALL') {
      list = list.filter(u => u.role === role);
    }

    if (status === 'ACTIVE') {
      list = list.filter(u => u.isActive);
    } else if (status === 'INACTIVE') {
      list = list.filter(u => !u.isActive);
    }

    if (search) {
      list = list.filter(u =>
        u.fullName.toLowerCase().includes(search) ||
        u.username.toLowerCase().includes(search) ||
        u.email.toLowerCase().includes(search) ||
        (u.phone && u.phone.toLowerCase().includes(search))
      );
    }

    return list;
  });

  readonly totalCustomers = computed<number>(() => {
    return this.users().filter(u => u.role === 'ROLE_CUSTOMER' || u.role === 'CLIENT' || u.role === 'CUSTOMER').length;
  });

  readonly totalAdmins = computed<number>(() => {
    return this.users().filter(u => u.role === 'ROLE_ADMIN' || u.role === 'ADMIN').length;
  });

  readonly totalActive = computed<number>(() => {
    return this.users().filter(u => u.isActive).length;
  });

  readonly totalInactive = computed<number>(() => {
    return this.users().filter(u => !u.isActive).length;
  });

  ngOnInit(): void {
    this.loadUsers();
  }

  loadUsers(): void {
    this.isLoading.set(true);
    this.errorMessage.set(null);

    this.adminService.getUsers().subscribe({
      next: (data) => {
        this.users.set(data || []);
        this.isLoading.set(false);
      },
      error: () => {
        this.errorMessage.set('No se pudo cargar la lista de usuarios. Verifica tus permisos o la conexión con el servidor.');
        this.isLoading.set(false);
      }
    });
  }

  openCreateModal(): void {
    this.modalMode.set('create');
    this.editingUserId.set(null);
    this.modalError.set(null);
    this.userForm = {
      fullName: '',
      username: '',
      email: '',
      phone: '',
      address: '',
      role: 'ROLE_CUSTOMER',
      isActive: true,
      password: ''
    };
    this.showUserModal.set(true);
  }

  openEditModal(user: AdminUser): void {
    this.modalMode.set('edit');
    this.editingUserId.set(user.id);
    this.modalError.set(null);
    this.userForm = {
      fullName: user.fullName || '',
      username: user.username || '',
      email: user.email || '',
      phone: user.phone || '',
      address: user.address || '',
      role: this.isRoleAdmin(user.role) ? 'ROLE_ADMIN' : 'ROLE_CUSTOMER',
      isActive: !!user.isActive,
      password: ''
    };
    this.showUserModal.set(true);
  }

  closeUserModal(): void {
    this.showUserModal.set(false);
    this.modalError.set(null);
  }

  handleSaveUser(): void {
    this.modalError.set(null);

    const fullName = this.userForm.fullName.trim();
    const username = this.userForm.username.trim();
    const email = this.userForm.email.trim();
    const password = this.userForm.password?.trim() || '';

    if (fullName.length < 2) {
      this.modalError.set('El nombre completo debe tener al menos 2 caracteres.');
      return;
    }
    if (username.length < 3) {
      this.modalError.set('El nombre de usuario debe tener al menos 3 caracteres.');
      return;
    }
    if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email)) {
      this.modalError.set('Ingresa un correo electrónico válido.');
      return;
    }

    if (this.modalMode() === 'create') {
      if (password.length < 6) {
        this.modalError.set('La contraseña para el nuevo usuario debe tener mínimo 6 caracteres.');
        return;
      }

      const payload: AdminUserCreateRequest = {
        fullName,
        username,
        email,
        phone: this.userForm.phone?.trim() || '',
        address: this.userForm.address?.trim() || '',
        role: this.userForm.role,
        isActive: this.userForm.isActive,
        password
      };

      this.isSaving.set(true);
      this.adminService.createUser(payload).subscribe({
        next: (created) => {
          this.users.update(list => [...list, created]);
          this.isSaving.set(false);
          this.closeUserModal();
          this.toastService.success(`Usuario "@${created.username}" registrado correctamente.`);
        },
        error: (err) => {
          this.isSaving.set(false);
          this.modalError.set(this.extractErrorMessage(err, 'No se pudo registrar el usuario.'));
        }
      });
    } else {
      const id = this.editingUserId();
      if (!id) return;

      if (password && password.length < 6) {
        this.modalError.set('Si deseas cambiar la contraseña, debe tener mínimo 6 caracteres.');
        return;
      }

      const payload: AdminUserUpdateRequest = {
        fullName,
        username,
        email,
        phone: this.userForm.phone?.trim() || '',
        address: this.userForm.address?.trim() || '',
        role: this.userForm.role,
        isActive: this.userForm.isActive,
        ...(password ? { password } : {})
      };

      this.isSaving.set(true);
      this.adminService.updateUser(id, payload).subscribe({
        next: (updated) => {
          this.users.update(list => list.map(u => u.id === updated.id ? updated : u));
          this.isSaving.set(false);
          this.closeUserModal();
          this.toastService.success(`Usuario "@${updated.username}" actualizado correctamente.`);
        },
        error: (err) => {
          this.isSaving.set(false);
          this.modalError.set(this.extractErrorMessage(err, 'No se pudo actualizar el usuario.'));
        }
      });
    }
  }

  requestToggleStatus(user: AdminUser): void {
    if (this.isSelf(user)) {
      this.toastService.error('No puedes inhabilitar tu propia cuenta de administrador.');
      return;
    }
    this.confirmActionUser.set(user);
    this.confirmActionType.set('toggleStatus');
  }

  requestRoleChange(user: AdminUser): void {
    if (this.isSelf(user)) {
      this.toastService.error('No puedes modificar tu propio rol de administrador.');
      return;
    }
    const nextRole: 'ROLE_ADMIN' | 'ROLE_CUSTOMER' = this.isRoleAdmin(user.role)
      ? 'ROLE_CUSTOMER'
      : 'ROLE_ADMIN';
    this.targetNewRole.set(nextRole);
    this.confirmActionUser.set(user);
    this.confirmActionType.set('changeRole');
  }

  cancelConfirmAction(): void {
    this.confirmActionUser.set(null);
    this.confirmActionType.set(null);
    this.isProcessingAction.set(false);
  }

  executeConfirmAction(): void {
    const user = this.confirmActionUser();
    const actionType = this.confirmActionType();
    if (!user || !actionType) return;

    this.isProcessingAction.set(true);

    if (actionType === 'toggleStatus') {
      this.adminService.toggleUserStatus(user.id).subscribe({
        next: (updated) => {
          this.users.update(list => list.map(u => u.id === updated.id ? updated : u));
          this.cancelConfirmAction();
          this.toastService.success(
            updated.isActive
              ? `Cuenta "@${updated.username}" reactivada exitosamente.`
              : `Cuenta "@${updated.username}" inhabilitada. No podrá iniciar sesión.`
          );
        },
        error: (err) => {
          this.cancelConfirmAction();
          this.toastService.error(this.extractErrorMessage(err, 'No se pudo cambiar el estado del usuario.'));
        }
      });
    } else if (actionType === 'changeRole') {
      const nextRole = this.targetNewRole();
      this.adminService.updateUserRole(user.id, nextRole).subscribe({
        next: (updated) => {
          this.users.update(list => list.map(u => u.id === updated.id ? updated : u));
          this.cancelConfirmAction();
          const roleText = nextRole === 'ROLE_ADMIN' ? 'Administrador' : 'Cliente';
          this.toastService.success(`Rol de "@${updated.username}" cambiado a ${roleText}.`);
        },
        error: (err) => {
          this.cancelConfirmAction();
          this.toastService.error(this.extractErrorMessage(err, 'No se pudo cambiar el rol del usuario.'));
        }
      });
    }
  }

  isSelf(user: AdminUser): boolean {
    return this.currentAdminId() !== null && this.currentAdminId() === user.id;
  }

  getInitials(name: string): string {
    if (!name) return 'U';
    const parts = name.trim().split(' ').filter(Boolean);
    if (parts.length >= 2) {
      return (parts[0][0] + parts[1][0]).toUpperCase();
    }
    return name.slice(0, 2).toUpperCase();
  }

  isRoleAdmin(role: string): boolean {
    return role === 'ROLE_ADMIN' || role === 'ADMIN';
  }

  private extractErrorMessage(err: any, fallback: string): string {
    if (Array.isArray(err?.error?.details) && err.error.details.length > 0) {
      return err.error.details.join(' · ');
    }
    return err?.error?.message || fallback;
  }
}

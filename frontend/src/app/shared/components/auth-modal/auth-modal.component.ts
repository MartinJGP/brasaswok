import { Component, EventEmitter, Output, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { Router } from '@angular/router';
import { HttpErrorResponse } from '@angular/common/http';
import { IconComponent } from '../icon/icon.component';
import { AuthService } from '../../../core/services/auth.service';
import { ToastService } from '../../../core/services/toast.service';
import { LoginRequest, RegisterRequest } from '../../../core/models/user.model';

@Component({
  selector: 'app-auth-modal',
  standalone: true,
  imports: [CommonModule, FormsModule, IconComponent],
  templateUrl: './auth-modal.component.html'
})
export class AuthModalComponent {
  @Output() closeEvent = new EventEmitter<void>();

  readonly activeTab = signal<'login' | 'register'>('login');
  readonly isLoading = signal<boolean>(false);
  readonly isSuccess = signal<boolean>(false);
  readonly successTitle = signal<string>('');
  readonly errorMessage = signal<string>('');
  readonly errorDetails = signal<string[]>([]);
  readonly successMessage = signal<string>('');
  readonly showPassword = signal<boolean>(false);

  loginForm: LoginRequest = {
    username: '',
    password: ''
  };

  registerForm: RegisterRequest = {
    fullName: '',
    username: '',
    email: '',
    password: '',
    phone: '',
    address: ''
  };

  constructor(
    private readonly authService: AuthService,
    private readonly router: Router,
    private readonly toastService: ToastService
  ) {}

  togglePasswordVisibility(): void {
    this.showPassword.update(v => !v);
  }

  setTab(tab: 'login' | 'register'): void {
    this.activeTab.set(tab);
    this.errorMessage.set('');
    this.errorDetails.set([]);
    this.successMessage.set('');
  }

  // valida y envía formulario de inicio de sesión
  handleLogin(): void {
    this.errorMessage.set('');
    this.errorDetails.set([]);

    const username = this.loginForm.username?.trim();
    const password = this.loginForm.password;

    if (!username) {
      this.errorMessage.set('Por favor ingresa tu usuario o correo electrónico.');
      return;
    }
    if (!password) {
      this.errorMessage.set('Por favor ingresa tu contraseña de acceso.');
      return;
    }

    this.isLoading.set(true);
    this.successMessage.set('');

    this.authService.login({ username, password }).subscribe({
      next: (user) => {
        this.isLoading.set(false);
        this.isSuccess.set(true);
        this.successTitle.set('¡Inicio de Sesión Exitoso!');
        this.successMessage.set(`Bienvenido(a), ${user.fullName}.`);
        this.toastService.success(`¡Bienvenido(a), ${user.fullName}!`);
        setTimeout(() => {
          this.close();
          if (user.role === 'ROLE_ADMIN') {
            this.router.navigate(['/admin/dashboard']);
          } else if (this.router.url.startsWith('/forbidden') || this.router.url.startsWith('/admin')) {
            this.router.navigate(['/']);
          }
        }, 700);
      },
      error: (err: HttpErrorResponse) => {
        this.isLoading.set(false);
        if (err.status === 401) {
          this.errorMessage.set('Credenciales incorrectas. Verifica que tu usuario y contraseña sean correctos.');
        } else if (err.status === 403) {
          this.errorMessage.set(
            err?.error?.message ||
            'Tu cuenta se encuentra inactiva o suspendida. Por favor comunícate con administración.'
          );
        } else if (err.status === 0) {
          this.errorMessage.set('No se pudo conectar con el servidor de autenticación. Verifica tu conexión a internet o el estado del backend.');
        } else {
          this.errorMessage.set(err?.error?.message || 'Error al iniciar sesión. Por favor verifica los datos ingresados.');
        }
      }
    });
  }

  // valida y registra nuevo usuario cliente con manejo granular de excepciones
  handleRegister(): void {
    this.errorMessage.set('');
    this.errorDetails.set([]);

    const fullName = this.registerForm.fullName?.trim();
    const username = this.registerForm.username?.trim();
    const email = this.registerForm.email?.trim();
    const password = this.registerForm.password;
    const phone = this.registerForm.phone?.trim();
    const address = this.registerForm.address?.trim();

    const localErrors: string[] = [];
    if (!fullName || fullName.length < 3) {
      localErrors.push('El nombre completo debe tener al menos 3 caracteres.');
    }
    if (!username || username.length < 3) {
      localErrors.push('El nombre de usuario debe tener mínimo 3 caracteres alfanuméricos.');
    }
    const emailRegex = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;
    if (!email || !emailRegex.test(email)) {
      localErrors.push('Ingresa un correo electrónico con formato válido (ejemplo: usuario@correo.com).');
    }
    if (!password || password.length < 6) {
      localErrors.push('La contraseña debe tener un mínimo de 6 caracteres para mayor seguridad.');
    }

    if (localErrors.length > 0) {
      this.errorMessage.set('Por favor corrige los siguientes campos antes de continuar:');
      this.errorDetails.set(localErrors);
      return;
    }

    this.isLoading.set(true);
    this.successMessage.set('');

    const payload: RegisterRequest = {
      fullName,
      username,
      email,
      password,
      phone: phone || '',
      address: address || ''
    };

    this.authService.register(payload).subscribe({
      next: () => {
        this.authService.login({ username, password }).subscribe({
          next: (user) => {
            this.isLoading.set(false);
            this.isSuccess.set(true);
            this.successTitle.set('¡Cuenta Creada con Éxito!');
            this.successMessage.set(`Bienvenido(a), ${user.fullName}. Sesión iniciada.`);
            this.toastService.success(`¡Cuenta creada con éxito! Bienvenido(a), ${user.fullName}.`);
            setTimeout(() => {
              this.close();
              if (this.router.url.startsWith('/forbidden') || this.router.url.startsWith('/admin')) {
                this.router.navigate(['/']);
              }
            }, 800);
          },
          error: () => {
            this.isLoading.set(false);
            this.isSuccess.set(true);
            this.successTitle.set('¡Registro Completado!');
            this.successMessage.set('Tu cuenta fue creada exitosamente. Ya puedes iniciar sesión.');
            this.toastService.success('¡Cuenta registrada con éxito! Ya puedes iniciar sesión.');
            setTimeout(() => {
              this.isSuccess.set(false);
              this.setTab('login');
            }, 1100);
          }
        });
      },
      error: (err: HttpErrorResponse) => {
        this.isLoading.set(false);

        if (err.status === 400) {
          if (Array.isArray(err.error?.details) && err.error.details.length > 0) {
            this.errorMessage.set('Errores de validación en el registro:');
            this.errorDetails.set(err.error.details);
          } else if (Array.isArray(err.error?.errors) && err.error.errors.length > 0) {
            this.errorMessage.set('Errores de validación en el registro:');
            this.errorDetails.set(err.error.errors);
          } else if (err.error?.message?.includes('Username') || err.error?.message?.includes('usuario')) {
            this.errorMessage.set('El nombre de usuario ya está registrado por otro cliente. Por favor elige otro.');
          } else if (err.error?.message?.includes('Email') || err.error?.message?.includes('correo')) {
            this.errorMessage.set('El correo electrónico ya tiene una cuenta asociada. ¿Deseas iniciar sesión?');
          } else {
            this.errorMessage.set(err.error?.message || 'Los datos ingresados no son válidos. Revisa cada campo.');
          }
        } else if (err.status === 409) {
          this.errorMessage.set('El usuario o correo electrónico ya se encuentra registrado. Inicia sesión con tus credenciales.');
        } else if (err.status === 0) {
          this.errorMessage.set('No se pudo conectar con el servidor. Verifica tu conexión de red o el servicio backend.');
        } else {
          this.errorMessage.set(err?.error?.message || 'Ocurrió un error inesperado al procesar el registro. Inténtalo nuevamente.');
        }
      }
    });
  }

  close(): void {
    this.closeEvent.emit();
  }
}

import { Component, EventEmitter, Input, Output, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { HttpClient } from '@angular/common/http';
import { IconComponent } from '../icon/icon.component';
import { CartService } from '../../../core/services/cart.service';
import { AuthService } from '../../../core/services/auth.service';
import { ToastService } from '../../../core/services/toast.service';
import { environment } from '../../../../environments/environment';

export type PaymentMethodType = 'TARJETA' | 'YAPE_PLIN' | 'EFECTIVO' | 'TRANSFERENCIA';

@Component({
  selector: 'app-checkout-modal',
  standalone: true,
  imports: [CommonModule, FormsModule, IconComponent],
  templateUrl: './checkout-modal.component.html'
})
export class CheckoutModalComponent {
  readonly isOpenSignal = signal<boolean>(false);

  @Input()
  set isOpen(value: boolean) {
    this.isOpenSignal.set(value);
    if (value) {
      this.step.set('form');
      this.errorMessage.set('');
      this.populateUserDetails();
    }
  }
  get isOpen(): boolean {
    return this.isOpenSignal();
  }

  @Output() closeEvent = new EventEmitter<void>();
  @Output() orderCompleted = new EventEmitter<any>();

  readonly cartService = inject(CartService);
  readonly authService = inject(AuthService);
  private readonly toastService = inject(ToastService);
  private readonly http = inject(HttpClient);

  readonly step = signal<'form' | 'processing' | 'success' | 'error'>('form');
  selectedMethod: PaymentMethodType = 'TARJETA';
  readonly errorMessage = signal<string>('');

  deliveryAddress = '';
  deliveryPhone = '';
  deliveryNotes = '';

  cardNumber = '';
  cardExpiry = '';
  cardCvv = '';
  cardHolder = '';

  yapeRef = '849201';
  cashAmount = 100;
  transferRef = 'OP-948102';

  readonly confirmedOrderNumber = signal<string>('');
  readonly confirmedTotal = signal<number>(0);

  // asigna datos por defecto del usuario autenticado
  populateUserDetails(): void {
    const user = this.authService.currentUser();
    if (user?.address) {
      this.deliveryAddress = user.address;
    }
    if (user?.phone) {
      this.deliveryPhone = user.phone;
    }
    if (user?.fullName && !this.cardHolder) {
      this.cardHolder = user.fullName.toUpperCase();
    }
  }

  // procesa comanda y pago en el backend
  processCheckout(): void {
    this.errorMessage.set('');

    if (this.authService.isAdmin()) {
      this.step.set('error');
      this.errorMessage.set('Los pedidos de delivery solo pueden ser realizados por clientes. Tu cuenta tiene rol de Administrador.');
      return;
    }

    this.step.set('processing');
    this.confirmedTotal.set(this.cartService.total());

    const orderPayload = {
      deliveryAddress: this.deliveryAddress,
      deliveryPhone: this.deliveryPhone,
      deliveryNotes: this.deliveryNotes,
      paymentMethod: this.selectedMethod,
      items: this.cartService.items().map(i => ({
        productId: i.productId,
        quantity: i.quantity,
        notes: i.notes || ''
      }))
    };

    this.http.post<any>(`${environment.apiUrl}/orders`, orderPayload).subscribe({
      next: (createdOrder) => {
        if (createdOrder?.orderNumber) {
          this.confirmedOrderNumber.set(createdOrder.orderNumber);
        }
        if (createdOrder?.totalAmount !== undefined && createdOrder?.totalAmount !== null) {
          this.confirmedTotal.set(Number(createdOrder.totalAmount));
        }

        const paymentPayload = {
          orderId: createdOrder.id,
          paymentMethod: this.selectedMethod,
          amount: createdOrder.totalAmount,
          transactionReference: this.getTransactionReference()
        };

        this.http.post<any>(`${environment.apiUrl}/payments/process`, paymentPayload).subscribe({
          next: () => {
            this.handleSuccess();
          },
          error: (payErr) => {
            this.step.set('error');
            this.errorMessage.set(payErr?.error?.message || 'El pedido fue creado pero falló el registro del pago simulado.');
          }
        });
      },
      error: (ordErr) => {
        this.step.set('error');
        this.errorMessage.set(ordErr?.error?.message || 'No se pudo registrar la comanda en el servidor. Verifica tu conexión.');
      }
    });
  }

  // genera codigo de referencia segun metodo
  private getTransactionReference(): string {
    switch (this.selectedMethod) {
      case 'TARJETA':
        return `CARD-${this.cardNumber.slice(-4) || '4242'}`;
      case 'YAPE_PLIN':
        return `YAPE-${this.yapeRef}`;
      case 'TRANSFERENCIA':
        return `TRANS-${this.transferRef}`;
      case 'EFECTIVO':
        return `CASH-${this.cashAmount}`;
    }
  }

  // completa pedido y limpia carrito manteniendo abierta la confirmacion
  private handleSuccess(): void {
    this.step.set('success');
    this.cartService.clearCart();
    this.toastService.success(`¡Pedido #${this.confirmedOrderNumber()} confirmado exitosamente!`);
  }

  // resetea estado y cierra modal
  close(): void {
    this.step.set('form');
    this.errorMessage.set('');
    this.closeEvent.emit();
  }

  // finaliza flujo de compra tras revisar confirmacion
  finish(): void {
    this.orderCompleted.emit({
      orderNumber: this.confirmedOrderNumber(),
      total: this.confirmedTotal(),
      method: this.selectedMethod
    });
    this.close();
    this.cartService.closeDrawer();
  }
}

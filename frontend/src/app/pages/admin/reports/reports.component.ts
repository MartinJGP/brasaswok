import { Component, OnInit, inject, signal, computed } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { forkJoin } from 'rxjs';
import { IconComponent } from '../../../shared/components/icon/icon.component';
import {
  AdminService,
  AdminCategory,
  AdminProduct,
  AdminUser,
  ManyToManyReportResponse,
  OrderProductAssociationItem,
  ProductOrderSummary,
  CustomerProductSummary,
  SalesReportSnapshotResponse
} from '../../../core/services/admin.service';
import { ToastService } from '../../../core/services/toast.service';

@Component({
  selector: 'app-admin-reports',
  standalone: true,
  imports: [CommonModule, FormsModule, IconComponent],
  templateUrl: './reports.component.html'
})
export class AdminReportsComponent implements OnInit {
  readonly Number = Number;
  private readonly adminService = inject(AdminService);
  private readonly toastService = inject(ToastService);

  readonly isLoading = signal<boolean>(true);
  readonly errorMessage = signal<string | null>(null);

  readonly reportData = signal<ManyToManyReportResponse | null>(null);
  readonly snapshots = signal<SalesReportSnapshotResponse[]>([]);
  readonly categories = signal<AdminCategory[]>([]);
  readonly products = signal<AdminProduct[]>([]);
  readonly users = signal<AdminUser[]>([]);

  readonly activeTab = signal<'associations' | 'byProduct' | 'byCustomer' | 'snapshots'>('associations');
  readonly searchTerm = signal<string>('');

  // Filtros de consulta N:M
  filterStartDate = '';
  filterEndDate = '';
  filterStatus = 'VALIDOS'; // VALIDOS (excluye CANCELADO), TODOS, PENDIENTE, EN_COCINA, EN_CAMINO, ENTREGADO, CANCELADO
  filterCategoryId: number | 'ALL' = 'ALL';
  filterProductId: number | 'ALL' = 'ALL';
  filterCustomerId: number | 'ALL' = 'ALL';

  // Modal guardar snapshot en BD (@ManyToMany)
  readonly showSaveModal = signal<boolean>(false);
  readonly isSavingSnapshot = signal<boolean>(false);
  snapshotTitle = '';
  snapshotNotes = '';

  // Modal detalle rápido para ver tickets asociados
  readonly selectedProductOrders = signal<ProductOrderSummary | null>(null);

  readonly filteredAssociations = computed<OrderProductAssociationItem[]>(() => {
    const data = this.reportData();
    if (!data) return [];
    const search = this.searchTerm().trim().toLowerCase();
    if (!search) return data.associations;

    return data.associations.filter(item =>
      item.orderNumber.toLowerCase().includes(search) ||
      item.productName.toLowerCase().includes(search) ||
      item.customerName.toLowerCase().includes(search) ||
      item.customerUsername.toLowerCase().includes(search) ||
      item.categoryName.toLowerCase().includes(search)
    );
  });

  readonly filteredByProduct = computed<ProductOrderSummary[]>(() => {
    const data = this.reportData();
    if (!data) return [];
    const search = this.searchTerm().trim().toLowerCase();
    if (!search) return data.byProduct;

    return data.byProduct.filter(p =>
      p.productName.toLowerCase().includes(search) ||
      p.categoryName.toLowerCase().includes(search) ||
      p.orderNumbers.some(on => on.toLowerCase().includes(search)) ||
      p.customerNames.some(cn => cn.toLowerCase().includes(search))
    );
  });

  readonly filteredByCustomer = computed<CustomerProductSummary[]>(() => {
    const data = this.reportData();
    if (!data) return [];
    const search = this.searchTerm().trim().toLowerCase();
    if (!search) return data.byCustomer;

    return data.byCustomer.filter(c =>
      c.customerName.toLowerCase().includes(search) ||
      c.customerUsername.toLowerCase().includes(search) ||
      c.dishesBreakdown.some(d => d.productName.toLowerCase().includes(search))
    );
  });

  ngOnInit(): void {
    this.loadInitialData();
  }

  loadInitialData(): void {
    this.isLoading.set(true);
    this.errorMessage.set(null);

    forkJoin({
      categories: this.adminService.getCategories(),
      products: this.adminService.getProducts(),
      users: this.adminService.getUsers(),
      snapshots: this.adminService.getSavedReportSnapshots(),
      report: this.adminService.getManyToManyReport(this.buildReportParams())
    }).subscribe({
      next: ({ categories, products, users, snapshots, report }) => {
        this.categories.set(categories || []);
        this.products.set(products || []);
        this.users.set(users || []);
        this.snapshots.set(snapshots || []);
        this.reportData.set(report);
        this.isLoading.set(false);
      },
      error: (err) => {
        this.errorMessage.set(err?.error?.message || 'No se pudo cargar el reporte relacional muchos a muchos.');
        this.isLoading.set(false);
      }
    });
  }

  applyFilters(): void {
    this.isLoading.set(true);
    this.errorMessage.set(null);

    this.adminService.getManyToManyReport(this.buildReportParams()).subscribe({
      next: (report) => {
        this.reportData.set(report);
        this.isLoading.set(false);
      },
      error: (err) => {
        this.errorMessage.set(err?.error?.message || 'Error al filtrar el reporte en base de datos.');
        this.isLoading.set(false);
      }
    });
  }

  resetFilters(): void {
    this.filterStartDate = '';
    this.filterEndDate = '';
    this.filterStatus = 'VALIDOS';
    this.filterCategoryId = 'ALL';
    this.filterProductId = 'ALL';
    this.filterCustomerId = 'ALL';
    this.searchTerm.set('');
    this.applyFilters();
  }

  openSaveSnapshotModal(): void {
    const today = new Date().toISOString().slice(0, 10);
    this.snapshotTitle = `Reporte N:M Pedidos-Platos (${today})`;
    this.snapshotNotes = '';
    this.showSaveModal.set(true);
  }

  closeSaveSnapshotModal(): void {
    this.showSaveModal.set(false);
  }

  saveReportSnapshot(): void {
    const title = this.snapshotTitle.trim();
    if (!title) {
      this.toastService.error('Ingresa un título para guardar el reporte.');
      return;
    }

    const params = this.buildReportParams();
    this.isSavingSnapshot.set(true);

    this.adminService.createReportSnapshot({
      title,
      startDate: params.startDate,
      endDate: params.endDate,
      status: this.filterStatus !== 'VALIDOS' && this.filterStatus !== 'TODOS' ? this.filterStatus : undefined,
      categoryId: params.categoryId ?? undefined,
      productId: params.productId ?? undefined,
      customerId: params.customerId ?? undefined,
      excludeCancelled: params.excludeCancelled,
      notes: this.snapshotNotes.trim() || undefined
    }).subscribe({
      next: (created) => {
        this.snapshots.update(list => [created, ...list]);
        this.isSavingSnapshot.set(false);
        this.showSaveModal.set(false);
        this.activeTab.set('snapshots');
        this.toastService.success(`Reporte "${created.reportCode}" guardado en BD con relación @ManyToMany.`);
      },
      error: (err) => {
        this.isSavingSnapshot.set(false);
        this.toastService.error(err?.error?.message || 'No se pudo guardar la instantánea del reporte.');
      }
    });
  }

  deleteSnapshot(snapshot: SalesReportSnapshotResponse): void {
    this.adminService.deleteReportSnapshot(snapshot.id).subscribe({
      next: () => {
        this.snapshots.update(list => list.filter(s => s.id !== snapshot.id));
        this.toastService.success(`Corte "${snapshot.reportCode}" eliminado del historial.`);
      },
      error: (err) => {
        this.toastService.error(err?.error?.message || 'No se pudo eliminar el reporte guardado.');
      }
    });
  }

  exportToCsv(): void {
    const rows = this.filteredAssociations();
    if (rows.length === 0) {
      this.toastService.info('No hay registros filtrados para exportar.');
      return;
    }

    const headers = [
      'ID Linea (order_items)',
      'Ticket Pedido',
      'Fecha',
      'Estado Pedido',
      'Metodo Pago',
      'Cliente',
      'Usuario',
      'Categoria',
      'Plato / Producto',
      'Cantidad',
      'Precio Unitario (S/)',
      'Subtotal (S/)',
      'Notas'
    ];

    const escapeCsv = (val: unknown): string => {
      const s = String(val ?? '').replace(/"/g, '""');
      return `"${s}"`;
    };

    const lines = [
      headers.map(escapeCsv).join(','),
      ...rows.map(r => [
        r.orderItemId,
        r.orderNumber,
        r.orderCreatedAt ? new Date(r.orderCreatedAt).toLocaleString('es-PE') : '',
        r.orderStatus,
        r.paymentMethod,
        r.customerName,
        '@' + r.customerUsername,
        r.categoryName,
        r.productName,
        r.quantity,
        Number(r.unitPrice).toFixed(2),
        Number(r.subtotal).toFixed(2),
        r.notes || ''
      ].map(escapeCsv).join(','))
    ];

    const csvContent = '\uFEFF' + lines.join('\r\n');
    const blob = new Blob([csvContent], { type: 'text/csv;charset=utf-8;' });
    const url = URL.createObjectURL(blob);
    const link = document.createElement('a');
    link.href = url;
    link.setAttribute('download', `brasas_wok_reporte_muchos_a_muchos_${new Date().toISOString().slice(0, 10)}.csv`);
    document.body.appendChild(link);
    link.click();
    document.body.removeChild(link);
    URL.revokeObjectURL(url);
    this.toastService.success('Reporte N:M exportado a CSV correctamente.');
  }

  getStatusBadgeClass(status: string): string {
    switch (status) {
      case 'PENDIENTE':
        return 'bg-amber-50 text-amber-800 border border-amber-200';
      case 'EN_COCINA':
        return 'bg-brand-primary/10 text-brand-primary border border-brand-primary/20';
      case 'EN_CAMINO':
        return 'bg-sky-50 text-sky-700 border border-sky-200';
      case 'ENTREGADO':
        return 'bg-emerald-50 text-emerald-700 border border-emerald-200';
      case 'CANCELADO':
        return 'bg-rose-50 text-rose-700 border border-rose-200';
      default:
        return 'bg-stone-100 text-stone-700 border border-stone-200';
    }
  }

  private buildReportParams() {
    return {
      startDate: this.filterStartDate || undefined,
      endDate: this.filterEndDate || undefined,
      status: this.filterStatus !== 'VALIDOS' && this.filterStatus !== 'TODOS' ? this.filterStatus : undefined,
      categoryId: this.filterCategoryId !== 'ALL' ? Number(this.filterCategoryId) : null,
      productId: this.filterProductId !== 'ALL' ? Number(this.filterProductId) : null,
      customerId: this.filterCustomerId !== 'ALL' ? Number(this.filterCustomerId) : null,
      excludeCancelled: this.filterStatus === 'VALIDOS'
    };
  }
}

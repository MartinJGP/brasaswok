import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable, map } from 'rxjs';
import { DEFAULT_DISH_IMAGE, resolveDishImageUrl } from '../utils/dish-image.util';

export interface AdminOrder {
  id: number;
  orderNumber: string;
  customerId: number;
  customerName: string;
  customerPhone: string;
  status: 'PENDIENTE' | 'EN_COCINA' | 'EN_CAMINO' | 'ENTREGADO' | 'CANCELADO';
  paymentMethod: string;
  deliveryAddress: string;
  deliveryPhone: string;
  deliveryNotes?: string;
  subtotal: number;
  deliveryFee: number;
  totalAmount: number;
  createdAt: string;
  items?: Array<{
    id: number;
    productId: number;
    productName: string;
    unitPrice: number;
    quantity: number;
    subtotal: number;
    notes?: string;
  }>;
}

export interface AdminProduct {
  id: number;
  name: string;
  slug?: string;
  description: string;
  price: number;
  categoryId: number;
  categoryName?: string;
  imageUrl?: string;
  isAvailable: boolean;
}

export interface AdminCategory {
  id: number;
  name: string;
  description: string;
  isActive: boolean;
}

export interface AdminUser {
  id: number;
  username: string;
  email: string;
  fullName: string;
  phone?: string;
  address?: string;
  role: 'ROLE_ADMIN' | 'ROLE_CUSTOMER' | string;
  isActive: boolean;
  createdAt: string;
}

export interface AdminUserCreateRequest {
  username: string;
  email: string;
  password: string;
  fullName: string;
  phone?: string;
  address?: string;
  role: 'ROLE_ADMIN' | 'ROLE_CUSTOMER';
  isActive: boolean;
}

export interface AdminUserUpdateRequest {
  username: string;
  email: string;
  fullName: string;
  phone?: string;
  address?: string;
  role: 'ROLE_ADMIN' | 'ROLE_CUSTOMER';
  isActive: boolean;
  password?: string;
}

export interface ManyToManySummaryStats {
  totalOrders: number;
  totalOrderItems: number;
  totalDistinctProducts: number;
  totalDistinctCustomers: number;
  totalUnitsSold: number;
  totalRevenue: number;
  averageItemsPerOrder: number;
}

export interface OrderProductAssociationItem {
  orderItemId: number;
  orderId: number;
  orderNumber: string;
  orderCreatedAt: string;
  orderStatus: string;
  paymentMethod: string;
  customerId: number;
  customerName: string;
  customerUsername: string;
  productId: number;
  productName: string;
  categoryId?: number;
  categoryName: string;
  quantity: number;
  unitPrice: number;
  subtotal: number;
  notes?: string;
}

export interface ProductOrderSummary {
  productId: number;
  productName: string;
  categoryName: string;
  ordersCount: number;
  distinctCustomersCount: number;
  totalUnits: number;
  totalRevenue: number;
  orderNumbers: string[];
  customerNames: string[];
}

export interface CustomerDishBreakdown {
  productId: number;
  productName: string;
  categoryName: string;
  quantity: number;
  totalRevenue: number;
}

export interface CustomerProductSummary {
  customerId: number;
  customerName: string;
  customerUsername: string;
  ordersCount: number;
  distinctProductsCount: number;
  totalUnits: number;
  totalSpent: number;
  dishesBreakdown: CustomerDishBreakdown[];
}

export interface ManyToManyReportResponse {
  summary: ManyToManySummaryStats;
  associations: OrderProductAssociationItem[];
  byProduct: ProductOrderSummary[];
  byCustomer: CustomerProductSummary[];
}

export interface SalesReportSnapshotRequest {
  title: string;
  startDate?: string;
  endDate?: string;
  status?: string;
  categoryId?: number;
  productId?: number;
  customerId?: number;
  excludeCancelled?: boolean;
  notes?: string;
}

export interface SalesReportSnapshotResponse {
  id: number;
  reportCode: string;
  title: string;
  dateFrom?: string;
  dateTo?: string;
  statusFilter?: string;
  categoryName?: string;
  totalOrders: number;
  totalDistinctProducts: number;
  totalUnitsSold: number;
  totalRevenue: number;
  notes?: string;
  generatedByUsername: string;
  createdAt: string;
  orderNumbers: string[];
  productNames: string[];
}

export interface DashboardStatsResponse {
  todaySales: number;
  activeOrders: number;
  averageTicket: number;
  totalOrdersToday: number;
  ordersByStatus: Record<string, number>;
  topDishes: Array<{
    name: string;
    quantity: number;
    totalRevenue?: number;
    revenue?: number;
  }>;
}

import { environment } from '../../../environments/environment';

@Injectable({
  providedIn: 'root'
})
export class AdminService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = environment.apiUrl;

  // obtiene comandas para gestion administrativa
  getOrders(status?: string): Observable<AdminOrder[]> {
    const url = status && status !== 'TODOS'
      ? `${this.baseUrl}/admin/orders?status=${status}`
      : `${this.baseUrl}/admin/orders`;

    return this.http.get<AdminOrder[]>(url);
  }

  // actualiza estado de comanda en cocina o delivery
  updateOrderStatus(orderId: number, newStatus: string, notes?: string): Observable<AdminOrder> {
    return this.http.put<AdminOrder>(`${this.baseUrl}/admin/orders/${orderId}/status`, {
      status: newStatus,
      comment: notes || ''
    });
  }

  // consulta historial de cambios de comanda
  getOrderLogs(orderId: number): Observable<any[]> {
    return this.http.get<any[]>(`${this.baseUrl}/admin/orders/${orderId}/logs`);
  }

  // lista productos del catalogo
  getProducts(): Observable<AdminProduct[]> {
    return this.http.get<AdminProduct[]>(`${this.baseUrl}/products?all=true`).pipe(
      map(products => (products || []).map(p => ({ ...p, imageUrl: resolveDishImageUrl(p.imageUrl) })))
    );
  }

  // registra nuevo plato en la carta
  createProduct(product: Partial<AdminProduct>): Observable<AdminProduct> {
    const slug = product.slug || product.name?.toLowerCase().trim().replace(/[^a-z0-9]+/g, '-').replace(/(^-|-$)/g, '') || `producto-${Date.now()}`;
    const payload = {
      name: product.name,
      slug: slug,
      description: product.description || '',
      price: Number(product.price),
      categoryId: Number(product.categoryId) || 1,
      imageUrl: product.imageUrl?.trim() ? resolveDishImageUrl(product.imageUrl) : DEFAULT_DISH_IMAGE,
      isAvailable: product.isAvailable ?? true
    };

    return this.http.post<AdminProduct>(`${this.baseUrl}/products`, payload);
  }

  // actualiza datos de un plato existente
  updateProduct(id: number, product: Partial<AdminProduct>): Observable<AdminProduct> {
    const slug = product.slug || product.name?.toLowerCase().trim().replace(/[^a-z0-9]+/g, '-').replace(/(^-|-$)/g, '') || `producto-${id}`;
    const payload = {
      name: product.name,
      slug: slug,
      description: product.description || '',
      price: Number(product.price),
      categoryId: Number(product.categoryId) || 1,
      imageUrl: product.imageUrl || '',
      isAvailable: product.isAvailable ?? true
    };

    return this.http.put<AdminProduct>(`${this.baseUrl}/products/${id}`, payload);
  }

  // alterna disponibilidad de plato
  toggleProductAvailability(productId: number): Observable<AdminProduct> {
    return this.http.patch<AdminProduct>(`${this.baseUrl}/products/${productId}/toggle-availability`, {});
  }

  // elimina plato del sistema
  deleteProduct(productId: number): Observable<void> {
    return this.http.delete<void>(`${this.baseUrl}/products/${productId}`);
  }

  // lista categorias de la carta
  getCategories(): Observable<AdminCategory[]> {
    return this.http.get<AdminCategory[]>(`${this.baseUrl}/categories?all=true`);
  }

  // registra nueva categoria
  createCategory(category: Partial<AdminCategory>): Observable<AdminCategory> {
    const slug = (category as any).slug || category.name?.toLowerCase().trim().replace(/[^a-z0-9]+/g, '-').replace(/(^-|-$)/g, '') || `categoria-${Date.now()}`;
    const payload = {
      name: category.name,
      slug: slug,
      description: category.description || '',
      imageUrl: '',
      displayOrder: 0,
      isActive: true
    };

    return this.http.post<AdminCategory>(`${this.baseUrl}/categories`, payload);
  }

  // actualiza datos de categoria existente
  updateCategory(categoryId: number, category: Partial<AdminCategory>): Observable<AdminCategory> {
    const slug = (category as any).slug || category.name?.toLowerCase().trim().replace(/[^a-z0-9]+/g, '-').replace(/(^-|-$)/g, '') || `categoria-${categoryId}`;
    const payload = {
      name: category.name,
      slug: slug,
      description: category.description || '',
      imageUrl: '',
      displayOrder: 0,
      isActive: category.isActive ?? true
    };

    return this.http.put<AdminCategory>(`${this.baseUrl}/categories/${categoryId}`, payload);
  }

  // alterna estado de categoria
  toggleCategoryStatus(categoryId: number): Observable<AdminCategory> {
    return this.http.patch<AdminCategory>(`${this.baseUrl}/categories/${categoryId}/toggle-status`, {});
  }

  // elimina categoria
  deleteCategory(categoryId: number): Observable<void> {
    return this.http.delete<void>(`${this.baseUrl}/categories/${categoryId}`);
  }

  // lista todos los usuarios registrados (solo admin)
  getUsers(): Observable<AdminUser[]> {
    return this.http.get<AdminUser[]>(`${this.baseUrl}/admin/users`);
  }

  // crea un nuevo usuario desde administracion
  createUser(payload: AdminUserCreateRequest): Observable<AdminUser> {
    return this.http.post<AdminUser>(`${this.baseUrl}/admin/users`, payload);
  }

  // actualiza datos completos y rol de un usuario
  updateUser(userId: number, payload: AdminUserUpdateRequest): Observable<AdminUser> {
    return this.http.put<AdminUser>(`${this.baseUrl}/admin/users/${userId}`, payload);
  }

  // cambia el rol de un usuario
  updateUserRole(userId: number, role: 'ROLE_ADMIN' | 'ROLE_CUSTOMER'): Observable<AdminUser> {
    return this.http.patch<AdminUser>(`${this.baseUrl}/admin/users/${userId}/role`, { role });
  }

  // alterna estado activo/inactivo de una cuenta de usuario
  toggleUserStatus(userId: number): Observable<AdminUser> {
    return this.http.patch<AdminUser>(`${this.baseUrl}/admin/users/${userId}/toggle-status`, {});
  }

  // consulta reporte relacional muchos a muchos (orders <-> order_items <-> products)
  getManyToManyReport(filters?: {
    startDate?: string;
    endDate?: string;
    status?: string;
    categoryId?: number | null;
    productId?: number | null;
    customerId?: number | null;
    excludeCancelled?: boolean;
  }): Observable<ManyToManyReportResponse> {
    const params = new URLSearchParams();
    if (filters?.startDate) params.set('startDate', filters.startDate);
    if (filters?.endDate) params.set('endDate', filters.endDate);
    if (filters?.status && filters.status !== 'TODOS' && filters.status !== 'VALIDOS') {
      params.set('status', filters.status);
    }
    if (filters?.categoryId) params.set('categoryId', String(filters.categoryId));
    if (filters?.productId) params.set('productId', String(filters.productId));
    if (filters?.customerId) params.set('customerId', String(filters.customerId));
    if (filters?.excludeCancelled) params.set('excludeCancelled', 'true');

    const query = params.toString();
    const url = query
      ? `${this.baseUrl}/admin/reports/many-to-many?${query}`
      : `${this.baseUrl}/admin/reports/many-to-many`;
    return this.http.get<ManyToManyReportResponse>(url);
  }

  // lista instantaneas guardadas de reportes N:M
  getSavedReportSnapshots(): Observable<SalesReportSnapshotResponse[]> {
    return this.http.get<SalesReportSnapshotResponse[]>(`${this.baseUrl}/admin/reports/snapshots`);
  }

  // guarda un corte de reporte en BD conectado muchos a muchos a pedidos y platos
  createReportSnapshot(payload: SalesReportSnapshotRequest): Observable<SalesReportSnapshotResponse> {
    return this.http.post<SalesReportSnapshotResponse>(`${this.baseUrl}/admin/reports/snapshots`, payload);
  }

  // elimina un corte de reporte guardado
  deleteReportSnapshot(reportId: number): Observable<void> {
    return this.http.delete<void>(`${this.baseUrl}/admin/reports/snapshots/${reportId}`);
  }

  // obtiene metricas para dashboard general
  getDashboardStats(): Observable<DashboardStatsResponse> {
    return this.http.get<DashboardStatsResponse>(`${this.baseUrl}/admin/dashboard/stats`);
  }

  // sube archivo de imagen al servidor
  uploadImage(file: File): Observable<{ url: string; filename: string }> {
    const formData = new FormData();
    formData.append('file', file);
    return this.http.post<{ url: string; filename: string }>(`${this.baseUrl}/upload/image`, formData);
  }
}

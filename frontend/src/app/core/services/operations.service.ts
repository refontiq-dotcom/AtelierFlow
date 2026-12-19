import { Injectable } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import {
  Appointment,
  ClothingModel,
  Customer,
  MeasurementItem,
  MeasurementProfile,
  Order,
  OrderItem,
  OrderStatus,
  Payment,
  PaymentMethod
} from '../models/operations.models';
import { API_BASE_URL } from '../config';

@Injectable({ providedIn: 'root' })
export class OperationsService {
  private readonly apiBase = API_BASE_URL;

  constructor(private readonly http: HttpClient) {}

  // Customers
  searchCustomers(query = ''): Observable<Customer[]> {
    const params = query ? new HttpParams().set('q', query) : undefined;
    return this.http.get<Customer[]>(`${this.apiBase}/customers`, { params });
  }

  getCustomer(id: string): Observable<Customer> {
    return this.http.get<Customer>(`${this.apiBase}/customers/${id}`);
  }

  createCustomer(payload: Partial<Customer>): Observable<Customer> {
    return this.http.post<Customer>(`${this.apiBase}/customers`, payload);
  }

  updateCustomer(id: string, payload: Partial<Customer>): Observable<Customer> {
    return this.http.patch<Customer>(`${this.apiBase}/customers/${id}`, payload);
  }

  // Measurements
  listMeasurements(customerId: string): Observable<MeasurementProfile[]> {
    return this.http.get<MeasurementProfile[]>(`${this.apiBase}/customers/${customerId}/measurements`);
  }

  createMeasurementProfile(
    customerId: string,
    payload: { garmentType: string; label: string; takenAt?: string; comments?: string; measurements: MeasurementItem[] }
  ): Observable<MeasurementProfile> {
    return this.http.post<MeasurementProfile>(`${this.apiBase}/customers/${customerId}/measurements`, payload);
  }

  updateMeasurementProfile(
    profileId: string,
    payload: {
      garmentType: string;
      label: string;
      takenAt?: string;
      comments?: string;
      photoUrl?: string;
      measurements: MeasurementItem[];
    }
  ): Observable<MeasurementProfile> {
    return this.http.patch<MeasurementProfile>(`${this.apiBase}/measurements/${profileId}`, payload);
  }

  duplicateMeasurementProfile(profileId: string): Observable<MeasurementProfile> {
    return this.http.post<MeasurementProfile>(`${this.apiBase}/measurements/${profileId}/duplicate`, {});
  }

  // Models
  listModels(): Observable<ClothingModel[]> {
    return this.http.get<ClothingModel[]>(`${this.apiBase}/models`);
  }

  createModel(payload: Partial<ClothingModel>): Observable<ClothingModel> {
    return this.http.post<ClothingModel>(`${this.apiBase}/models`, payload);
  }

  updateModel(id: string, payload: Partial<ClothingModel>): Observable<ClothingModel> {
    return this.http.patch<ClothingModel>(`${this.apiBase}/models/${id}`, payload);
  }

  // Orders
  listOrders(status?: OrderStatus, customerId?: string): Observable<Order[]> {
    let params = new HttpParams();
    if (status) params = params.set('status', status);
    if (customerId) params = params.set('customerId', customerId);
    return this.http.get<Order[]>(`${this.apiBase}/orders`, { params });
  }

  getOrder(id: string): Observable<Order> {
    return this.http.get<Order>(`${this.apiBase}/orders/${id}`);
  }

  createOrder(payload: {
    customerId: string;
    agreedPrice: number;
    initialDeposit?: number;
    depositMethod?: PaymentMethod;
    dueDate?: string;
    specialInstructions?: string;
    referencePhotoUrl?: string;
    items: OrderItem[];
  }): Observable<Order> {
    return this.http.post<Order>(`${this.apiBase}/orders`, payload);
  }

  updateOrderStatus(id: string, status: OrderStatus): Observable<Order> {
    return this.http.patch<Order>(`${this.apiBase}/orders/${id}/status`, { status });
  }

  // Appointments (Calendrier)
  listAppointments(): Observable<Appointment[]> {
    return this.http.get<Appointment[]>(`${this.apiBase}/appointments`);
  }

  createAppointment(payload: {
    customerId: string;
    scheduledAt: string;
    title: string;
    orderId?: string;
    notes?: string;
  }): Observable<Appointment> {
    return this.http.post<Appointment>(`${this.apiBase}/appointments`, payload);
  }

  updateAppointmentStatus(id: string, status: string): Observable<Appointment> {
    return this.http.patch<Appointment>(`${this.apiBase}/appointments/${id}/status`, { status });
  }

  // Payments
  listPayments(orderId: string): Observable<Payment[]> {
    return this.http.get<Payment[]>(`${this.apiBase}/orders/${orderId}/payments`);
  }

  recordPayment(
    orderId: string,
    payload: { amount: number; paymentMethod: PaymentMethod; customMethodLabel?: string; notes?: string }
  ): Observable<Payment> {
    return this.http.post<Payment>(`${this.apiBase}/orders/${orderId}/payments`, payload);
  }
}

import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { RoleCode, UiMode } from '../models/auth.models';
import { API_BASE_URL } from '../config';

export interface DashboardSummary {
  inProgressOrders: number;
  completedOrders: number;
  overdueOrders: number;
  totalCustomers: number;
  totalPaymentsReceived: number;
  totalRemainingBalances: number;
  monthlyExpenses: number;
  lowStockItems: number;
  upcomingDeliveries: {
    orderId: string;
    orderNumber: string;
    customerName: string;
    dueDate: string;
    overdue: boolean;
    remainingBalance: number;
  }[];
}

export interface InventoryItem {
  id: string;
  name: string;
  category: string;
  unit: string;
  quantity: number;
  alertThreshold: number;
  lowStock: boolean;
}

export interface ExpenseItem {
  id: string;
  category: string;
  amount: number;
  expenseDate: string;
  description?: string;
}

export interface ProductionTask {
  id: string;
  orderItemId: string;
  garmentLabel: string;
  orderNumber: string;
  title: string;
  status: 'TODO' | 'IN_PROGRESS' | 'DONE';
  assignedToUserId?: string;
  assignedToName?: string;
  dueDate?: string;
  comments?: string;
}

export interface TeamMember {
  id: string;
  fullName: string;
  phone: string;
  email?: string;
  role: RoleCode;
  preferredUiMode: UiMode;
  active: boolean;
}

@Injectable({ providedIn: 'root' })
export class AtelierService {
  private readonly apiBase = API_BASE_URL;

  constructor(private readonly http: HttpClient) {}

  getDashboardSummary(): Observable<DashboardSummary> {
    return this.http.get<DashboardSummary>(`${this.apiBase}/dashboard/summary`);
  }

  exportOrdersCsv(): Observable<Blob> {
    return this.http.get(`${this.apiBase}/reports/export`, { responseType: 'blob' });
  }

  listInventory(): Observable<InventoryItem[]> {
    return this.http.get<InventoryItem[]>(`${this.apiBase}/inventory`);
  }

  createInventoryItem(payload: { name: string; category: string; unit: string; quantity: number; alertThreshold: number }): Observable<InventoryItem> {
    return this.http.post<InventoryItem>(`${this.apiBase}/inventory`, payload);
  }

  recordStockMovement(itemId: string, payload: { movementType: 'IN' | 'OUT'; quantity: number; reason?: string }): Observable<InventoryItem> {
    return this.http.post<InventoryItem>(`${this.apiBase}/inventory/${itemId}/movements`, payload);
  }

  listExpenses(): Observable<ExpenseItem[]> {
    return this.http.get<ExpenseItem[]>(`${this.apiBase}/expenses`);
  }

  createExpense(payload: { category: string; amount: number; description?: string }): Observable<ExpenseItem> {
    return this.http.post<ExpenseItem>(`${this.apiBase}/expenses`, payload);
  }

  listTasks(): Observable<ProductionTask[]> {
    return this.http.get<ProductionTask[]>(`${this.apiBase}/production/tasks`);
  }

  updateTask(taskId: string, payload: { status?: 'TODO' | 'IN_PROGRESS' | 'DONE'; comments?: string }): Observable<ProductionTask> {
    return this.http.patch<ProductionTask>(`${this.apiBase}/production/tasks/${taskId}`, payload);
  }

  listTeam(): Observable<TeamMember[]> {
    return this.http.get<TeamMember[]>(`${this.apiBase}/users`);
  }

  createTeamMember(payload: { fullName: string; phone: string; password: string; role: RoleCode }): Observable<TeamMember> {
    return this.http.post<TeamMember>(`${this.apiBase}/users`, payload);
  }
}

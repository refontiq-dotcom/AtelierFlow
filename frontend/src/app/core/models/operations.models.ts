export type OrderStatus =
  | 'NEW'
  | 'WAITING_FABRIC'
  | 'IN_PREPARATION'
  | 'IN_PRODUCTION'
  | 'FINISHING'
  | 'READY'
  | 'DELIVERED'
  | 'CANCELLED';

export type PaymentMethod = 'CASH' | 'MOBILE_MONEY' | 'TRANSFER' | 'OTHER';

export interface Customer {
  id: string;
  fullName: string;
  phone: string;
  neighborhoodAddress?: string | null;
  notes?: string | null;
  photoUrl?: string | null;
  createdAt: string;
  updatedAt: string;
}

export interface MeasurementItem {
  name: string;
  valueCm: number;
  unit: string;
}

export interface MeasurementProfile {
  id: string;
  customerId: string;
  garmentType: string;
  label: string;
  takenAt: string;
  comments?: string | null;
  photoUrl?: string | null;
  measurements: MeasurementItem[];
  createdAt: string;
}

export interface ClothingModel {
  id: string;
  name: string;
  category: string;
  description?: string | null;
  fabricType?: string | null;
  makingInstructions?: string | null;
  indicativePrice?: number | null;
  estimatedHours?: number | null;
  photoUrl?: string | null;
  createdAt: string;
}

export interface OrderItem {
  id?: string;
  clothingModelId?: string | null;
  measurementProfileId?: string | null;
  garmentLabel: string;
  quantity: number;
  unitPrice: number;
  notes?: string | null;
}

export interface Order {
  id: string;
  orderNumber: string;
  customerId: string;
  customerName: string;
  customerPhone: string;
  status: OrderStatus;
  agreedPrice: number;
  totalPaid: number;
  remainingBalance: number;
  dueDate?: string | null;
  specialInstructions?: string | null;
  assignedToUserId?: string | null;
  assignedToName?: string | null;
  referencePhotoUrl?: string | null;
  items: OrderItem[];
  createdAt: string;
  updatedAt: string;
}

export interface Appointment {
  id: string;
  customerId: string;
  customerName: string;
  orderId?: string | null;
  title: string;
  scheduledAt: string;
  notes?: string | null;
  status: string;
  createdAt?: string;
  updatedAt?: string;
}

export interface Payment {
  id: string;
  orderId: string;
  amount: number;
  paymentMethod: PaymentMethod;
  customMethodLabel?: string | null;
  paidAt: string;
  notes?: string | null;
}

export const GARMENT_MEASUREMENT_PRESETS: Record<string, string[]> = {
  'Robe': ['Tour de poitrine', 'Tour de taille', 'Tour de bassin', 'Longueur robe', 'Largeur épaules', 'Longueur manches'],
  'Chemise': ['Tour de cou', 'Tour de poitrine', 'Largeur épaules', 'Longueur manches', 'Longueur chemise', 'Tour de bras'],
  'Pantalon': ['Tour de taille', 'Tour de bassin', 'Tour de cuisse', 'Entrejambe', 'Longueur pantalon', 'Bas de pantalon'],
  'Ensemble traditionnel': ['Tour de poitrine', 'Tour de taille', 'Tour de bassin', 'Longueur haut', 'Longueur manches', 'Longueur bas'],
  'Costume': ['Tour de poitrine', 'Tour de taille', 'Largeur épaules', 'Longueur veste', 'Longueur manches', 'Longueur pantalon'],
  'Autre': ['Tour de poitrine', 'Tour de taille', 'Longueur vêtement']
};

export const ORDER_STATUS_LABELS: Record<OrderStatus, { label: string; color: string }> = {
  NEW: { label: 'Nouvelle', color: '#1B4332' },
  WAITING_FABRIC: { label: 'Attente tissu', color: '#E07A22' },
  IN_PREPARATION: { label: 'En préparation', color: '#2B6CB0' },
  IN_PRODUCTION: { label: 'En confection', color: '#6B46C1' },
  FINISHING: { label: 'En finition', color: '#D69E2E' },
  READY: { label: 'Prête', color: '#2D6A4F' },
  DELIVERED: { label: 'Livrée', color: '#52606D' },
  CANCELLED: { label: 'Annulée', color: '#C1121F' }
};

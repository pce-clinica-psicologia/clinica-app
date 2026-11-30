import apiClient from '../../../core/api/client';
import { ENDPOINTS } from '../../../core/api/endpoints';
import type {
  BackendAppointment,
  CreateAppointmentValues,
  RecurringAppointmentValues,
} from '../types';

interface ApiEnvelope<T> {
  success: boolean;
  message: string | null;
  data: T;
}

// No delete: an appointment is only ever cancelled (CFP/LGPD retention).
export const appointmentService = {
  async listSchedule(from: string, to: string): Promise<BackendAppointment[]> {
    const { data } = await apiClient.get<ApiEnvelope<BackendAppointment[]>>(
      ENDPOINTS.appointments.root,
      { params: { from, to } }
    );
    return data.data;
  },

  async createAppointment(
    values: CreateAppointmentValues
  ): Promise<BackendAppointment> {
    const { data } = await apiClient.post<ApiEnvelope<BackendAppointment>>(
      ENDPOINTS.appointments.root,
      values
    );
    return data.data;
  },

  async createRecurring(
    values: RecurringAppointmentValues
  ): Promise<BackendAppointment[]> {
    const { data } = await apiClient.post<ApiEnvelope<BackendAppointment[]>>(
      `${ENDPOINTS.appointments.root}/recurring`,
      values
    );
    return data.data;
  },

  async cancelAppointment(id: number): Promise<BackendAppointment> {
    const { data } = await apiClient.patch<ApiEnvelope<BackendAppointment>>(
      `${ENDPOINTS.appointments.byId(String(id))}/cancel`
    );
    return data.data;
  },

  async completeAppointment(id: number): Promise<BackendAppointment> {
    const { data } = await apiClient.patch<ApiEnvelope<BackendAppointment>>(
      `${ENDPOINTS.appointments.byId(String(id))}/complete`
    );
    return data.data;
  },
};

/**
 * Shapes of the scheduling API (server: appointment/AppointmentDto). Dates travel as ISO local
 * date-time strings without time zone, e.g. "2030-03-05T14:00:00".
 */

export type AppointmentStatus =
  'SCHEDULED' | 'COMPLETED' | 'NO_SHOW' | 'CANCELLED';

export type RecurrenceFrequency = 'WEEKLY' | 'BIWEEKLY' | 'MONTHLY';

export interface BackendAppointment {
  id: number;
  patientId: number;
  professionalId: number;
  modalityTypeId: number;
  roomId: number | null;
  status: AppointmentStatus;
  startDateTime: string;
  endDateTime: string;
  recurring: boolean;
  scheduledByUser: number;
}

export interface CreateAppointmentValues {
  patientId: number;
  modalityTypeId: number;
  startDateTime: string;
  endDateTime: string;
}

export interface RecurringAppointmentValues {
  firstAppointment: CreateAppointmentValues;
  frequency: RecurrenceFrequency;
  until: string;
}

/**
 * Modality ids as seeded by V2__seed_lookup_data.sql (IN_PERSON first, ONLINE second). The API has
 * no lookup route for modalities yet, so they are mirrored here.
 */
export const MODALITIES = [
  { id: 1, label: 'Presencial' },
  { id: 2, label: 'Online' },
] as const;

export const STATUS_LABELS: Record<AppointmentStatus, string> = {
  SCHEDULED: 'Agendado',
  COMPLETED: 'Realizado',
  NO_SHOW: 'Falta',
  CANCELLED: 'Cancelado',
};

export const FREQUENCY_LABELS: Record<RecurrenceFrequency, string> = {
  WEEKLY: 'Semanal',
  BIWEEKLY: 'Quinzenal',
  MONTHLY: 'Mensal',
};

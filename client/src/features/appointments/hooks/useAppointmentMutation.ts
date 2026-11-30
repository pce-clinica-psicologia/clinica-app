import { useMutation, useQueryClient } from '@tanstack/react-query';

import { appointmentService } from '../services/appointmentService';
import type {
  CreateAppointmentValues,
  RecurringAppointmentValues,
} from '../types';
import { APPOINTMENTS_QUERY_KEY } from './useAppointments';

export function useAppointmentMutation() {
  const queryClient = useQueryClient();
  const invalidate = () =>
    queryClient.invalidateQueries({ queryKey: [APPOINTMENTS_QUERY_KEY] });

  const createAppointment = useMutation({
    mutationFn: (values: CreateAppointmentValues) =>
      appointmentService.createAppointment(values),
    onSuccess: invalidate,
  });

  const createRecurring = useMutation({
    mutationFn: (values: RecurringAppointmentValues) =>
      appointmentService.createRecurring(values),
    onSuccess: invalidate,
  });

  const cancelAppointment = useMutation({
    mutationFn: (id: number) => appointmentService.cancelAppointment(id),
    onSuccess: invalidate,
  });

  const completeAppointment = useMutation({
    mutationFn: (id: number) => appointmentService.completeAppointment(id),
    onSuccess: invalidate,
  });

  return {
    createAppointment,
    createRecurring,
    cancelAppointment,
    completeAppointment,
  };
}

import { useQuery } from '@tanstack/react-query';

import { appointmentService } from '../services/appointmentService';

export const APPOINTMENTS_QUERY_KEY = 'appointments';

/** Schedule inside [from, to). The server already limits psychologists to their own. */
export function useAppointments(from: string, to: string) {
  const query = useQuery({
    queryKey: [APPOINTMENTS_QUERY_KEY, from, to],
    queryFn: () => appointmentService.listSchedule(from, to),
  });
  return { ...query, appointments: query.data ?? [] };
}

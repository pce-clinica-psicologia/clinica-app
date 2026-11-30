import { useState } from 'react';

import AddIcon from '@mui/icons-material/Add';
import ChevronLeftIcon from '@mui/icons-material/ChevronLeft';
import ChevronRightIcon from '@mui/icons-material/ChevronRight';
import Alert from '@mui/material/Alert';
import Box from '@mui/material/Box';
import Button from '@mui/material/Button';
import Chip from '@mui/material/Chip';
import CircularProgress from '@mui/material/CircularProgress';
import Divider from '@mui/material/Divider';
import IconButton from '@mui/material/IconButton';
import Stack from '@mui/material/Stack';
import Typography from '@mui/material/Typography';
import { addDays, format, isSameDay, parseISO, startOfWeek } from 'date-fns';
import { ptBR } from 'date-fns/locale';

import { useAuth } from '../../../core/auth';
import { usePermissions } from '../../../hooks/usePermissions';
import { PageLayout } from '../../../shared/templates/PageLayout';
import { AppointmentForm } from '../components/AppointmentForm';
import { CancellationDialog } from '../components/CancellationDialog';
import { apiErrorMessage } from '../components/apiErrorMessage';
import { useAppointmentMutation } from '../hooks/useAppointmentMutation';
import { useAppointments } from '../hooks/useAppointments';
import { MODALITIES, STATUS_LABELS } from '../types';
import type { AppointmentStatus, BackendAppointment } from '../types';

const STATUS_COLORS: Record<
  AppointmentStatus,
  'primary' | 'success' | 'warning' | 'default'
> = {
  SCHEDULED: 'primary',
  COMPLETED: 'success',
  NO_SHOW: 'warning',
  CANCELLED: 'default',
};

/**
 * Week view of the schedule. Secretary and coordinator see the general schedule and can schedule
 * and cancel; the psychologist sees only their own appointments (the API filters it) and can mark
 * them as done once they have started.
 */
export function SchedulerPage() {
  const { can } = usePermissions();
  const { user } = useAuth();
  const [weekStart, setWeekStart] = useState(() =>
    startOfWeek(new Date(), { weekStartsOn: 1 })
  );
  // Reference time for "has it started?"; fixed per visit to keep render pure.
  const [now] = useState(() => Date.now());
  const [formOpen, setFormOpen] = useState(false);
  const [toCancel, setToCancel] = useState<BackendAppointment | null>(null);
  const [actionError, setActionError] = useState<string | null>(null);
  const { completeAppointment } = useAppointmentMutation();

  const weekEnd = addDays(weekStart, 7);
  const from = format(weekStart, "yyyy-MM-dd'T'00:00:00");
  const to = format(weekEnd, "yyyy-MM-dd'T'00:00:00");
  const { appointments, isLoading, isError } = useAppointments(from, to);
  const days = Array.from({ length: 7 }, (_, i) => addDays(weekStart, i));

  const canCreate = can('create', 'appointment');
  const canCancel = can('cancel', 'appointment');
  const canComplete = user?.role === 'psychologist' || user?.role === 'admin';

  const handleComplete = async (appointment: BackendAppointment) => {
    setActionError(null);
    try {
      await completeAppointment.mutateAsync(appointment.id);
    } catch (err) {
      setActionError(apiErrorMessage(err));
    }
  };

  return (
    <PageLayout
      title="Agendamentos"
      description="Agenda da clínica, semana a semana"
      actions={
        canCreate ? (
          <Button
            variant="contained"
            startIcon={<AddIcon />}
            onClick={() => setFormOpen(true)}
          >
            Novo agendamento
          </Button>
        ) : undefined
      }
    >
      <Stack direction="row" spacing={1} sx={{ alignItems: 'center', mb: 2 }}>
        <IconButton
          aria-label="Semana anterior"
          onClick={() => setWeekStart(addDays(weekStart, -7))}
        >
          <ChevronLeftIcon />
        </IconButton>
        <Typography variant="subtitle1" sx={{ minWidth: 220 }}>
          {format(weekStart, "dd 'de' MMM", { locale: ptBR })} –{' '}
          {format(addDays(weekEnd, -1), "dd 'de' MMM yyyy", { locale: ptBR })}
        </Typography>
        <IconButton
          aria-label="Próxima semana"
          onClick={() => setWeekStart(addDays(weekStart, 7))}
        >
          <ChevronRightIcon />
        </IconButton>
        <Button
          size="small"
          onClick={() =>
            setWeekStart(startOfWeek(new Date(), { weekStartsOn: 1 }))
          }
        >
          Hoje
        </Button>
      </Stack>

      {actionError && (
        <Alert
          severity="error"
          sx={{ mb: 2 }}
          onClose={() => setActionError(null)}
        >
          {actionError}
        </Alert>
      )}
      {isError && (
        <Alert severity="error">Não foi possível carregar a agenda.</Alert>
      )}
      {isLoading && <CircularProgress size={28} />}

      {!isLoading && !isError && (
        <Stack divider={<Divider flexItem />} spacing={1}>
          {days.map(day => {
            const ofDay = appointments.filter(a =>
              isSameDay(parseISO(a.startDateTime), day)
            );
            return (
              <Box key={day.toISOString()}>
                <Typography
                  variant="subtitle2"
                  sx={{ textTransform: 'capitalize', mb: 0.5 }}
                >
                  {format(day, 'EEEE, dd/MM', { locale: ptBR })}
                </Typography>
                {ofDay.length === 0 ? (
                  <Typography variant="body2" color="text.secondary">
                    Sem atendimentos
                  </Typography>
                ) : (
                  <Stack spacing={1}>
                    {ofDay.map(a => (
                      <AppointmentRow
                        key={a.id}
                        appointment={a}
                        canCancel={canCancel}
                        canComplete={canComplete}
                        now={now}
                        onCancel={() => setToCancel(a)}
                        onComplete={() => handleComplete(a)}
                      />
                    ))}
                  </Stack>
                )}
              </Box>
            );
          })}
        </Stack>
      )}

      <AppointmentForm open={formOpen} onClose={() => setFormOpen(false)} />
      <CancellationDialog
        appointment={toCancel}
        onClose={() => setToCancel(null)}
      />
    </PageLayout>
  );
}

interface AppointmentRowProps {
  appointment: BackendAppointment;
  canCancel: boolean;
  canComplete: boolean;
  now: number;
  onCancel: () => void;
  onComplete: () => void;
}

function AppointmentRow({
  appointment,
  canCancel,
  canComplete,
  now,
  onCancel,
  onComplete,
}: AppointmentRowProps) {
  const start = parseISO(appointment.startDateTime);
  const end = parseISO(appointment.endDateTime);
  const scheduled = appointment.status === 'SCHEDULED';
  const started = start.getTime() <= now;
  const modality =
    MODALITIES.find(m => m.id === appointment.modalityTypeId)?.label ?? '—';

  return (
    <Stack
      direction={{ xs: 'column', sm: 'row' }}
      spacing={1}
      sx={{
        alignItems: { sm: 'center' },
        p: 1,
        borderRadius: 1,
        bgcolor: 'action.hover',
      }}
    >
      <Typography variant="body2" sx={{ minWidth: 110, fontWeight: 600 }}>
        {format(start, 'HH:mm')}–{format(end, 'HH:mm')}
      </Typography>
      <Typography variant="body2" sx={{ flexGrow: 1 }}>
        Paciente #{appointment.patientId} · Psicólogo #
        {appointment.professionalId} · {modality}
        {appointment.recurring ? ' · recorrente' : ''}
      </Typography>
      <Chip
        size="small"
        label={STATUS_LABELS[appointment.status]}
        color={STATUS_COLORS[appointment.status]}
      />
      {scheduled && canComplete && started && (
        <Button size="small" onClick={onComplete}>
          Marcar realizado
        </Button>
      )}
      {scheduled && canCancel && (
        <Button size="small" color="error" onClick={onCancel}>
          Cancelar
        </Button>
      )}
    </Stack>
  );
}

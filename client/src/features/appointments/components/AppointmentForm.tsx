import { useState } from 'react';

import Alert from '@mui/material/Alert';
import Button from '@mui/material/Button';
import Dialog from '@mui/material/Dialog';
import DialogActions from '@mui/material/DialogActions';
import DialogContent from '@mui/material/DialogContent';
import DialogTitle from '@mui/material/DialogTitle';
import FormControlLabel from '@mui/material/FormControlLabel';
import MenuItem from '@mui/material/MenuItem';
import Stack from '@mui/material/Stack';
import Switch from '@mui/material/Switch';
import TextField from '@mui/material/TextField';

import { useAppointmentMutation } from '../hooks/useAppointmentMutation';
import { FREQUENCY_LABELS, MODALITIES } from '../types';
import type { RecurrenceFrequency } from '../types';
import { apiErrorMessage } from './apiErrorMessage';

interface AppointmentFormProps {
  open: boolean;
  onClose: () => void;
}

const FREQUENCIES = Object.keys(FREQUENCY_LABELS) as RecurrenceFrequency[];

/**
 * AppointmentForm - schedules one appointment or a recurring series. The psychologist is not
 * chosen here: the server uses the one linked to the patient. Patient names are encrypted, so the
 * patient is identified by id (searching by id was the agreed approach).
 */
export function AppointmentForm({ open, onClose }: AppointmentFormProps) {
  const { createAppointment, createRecurring } = useAppointmentMutation();
  const [patientId, setPatientId] = useState('');
  const [modalityTypeId, setModalityTypeId] = useState<number>(
    MODALITIES[0].id
  );
  const [date, setDate] = useState('');
  const [startTime, setStartTime] = useState('');
  const [durationMinutes, setDurationMinutes] = useState('50');
  const [recurring, setRecurring] = useState(false);
  const [frequency, setFrequency] = useState<RecurrenceFrequency>('WEEKLY');
  const [until, setUntil] = useState('');
  const [error, setError] = useState<string | null>(null);

  const saving = createAppointment.isPending || createRecurring.isPending;
  const canSubmit =
    Number(patientId) > 0 &&
    date !== '' &&
    startTime !== '' &&
    Number(durationMinutes) > 0 &&
    (!recurring || until !== '');

  const reset = () => {
    setPatientId('');
    setDate('');
    setStartTime('');
    setDurationMinutes('50');
    setRecurring(false);
    setUntil('');
    setError(null);
  };

  const handleClose = () => {
    reset();
    onClose();
  };

  const handleSubmit = async () => {
    const start = new Date(`${date}T${startTime}:00`);
    const end = new Date(start.getTime() + Number(durationMinutes) * 60_000);
    const appointment = {
      patientId: Number(patientId),
      modalityTypeId,
      startDateTime: toLocalIso(start),
      endDateTime: toLocalIso(end),
    };
    setError(null);
    try {
      if (recurring) {
        await createRecurring.mutateAsync({
          firstAppointment: appointment,
          frequency,
          until,
        });
      } else {
        await createAppointment.mutateAsync(appointment);
      }
      handleClose();
    } catch (err) {
      setError(apiErrorMessage(err));
    }
  };

  return (
    <Dialog open={open} onClose={handleClose} fullWidth maxWidth="sm">
      <DialogTitle>Novo agendamento</DialogTitle>
      <DialogContent>
        <Stack spacing={2} sx={{ mt: 1 }}>
          {error && <Alert severity="error">{error}</Alert>}
          <TextField
            label="Paciente (id)"
            type="number"
            value={patientId}
            onChange={e => setPatientId(e.target.value)}
            helperText="O atendimento é com o psicólogo vinculado ao paciente"
            required
          />
          <TextField
            select
            label="Modalidade"
            value={modalityTypeId}
            onChange={e => setModalityTypeId(Number(e.target.value))}
          >
            {MODALITIES.map(m => (
              <MenuItem key={m.id} value={m.id}>
                {m.label}
              </MenuItem>
            ))}
          </TextField>
          <Stack direction={{ xs: 'column', sm: 'row' }} spacing={2}>
            <TextField
              label="Data"
              type="date"
              value={date}
              onChange={e => setDate(e.target.value)}
              slotProps={{ inputLabel: { shrink: true } }}
              required
              fullWidth
            />
            <TextField
              label="Início"
              type="time"
              value={startTime}
              onChange={e => setStartTime(e.target.value)}
              slotProps={{ inputLabel: { shrink: true } }}
              required
              fullWidth
            />
            <TextField
              label="Duração (min)"
              type="number"
              value={durationMinutes}
              onChange={e => setDurationMinutes(e.target.value)}
              fullWidth
            />
          </Stack>
          <FormControlLabel
            control={
              <Switch
                checked={recurring}
                onChange={e => setRecurring(e.target.checked)}
              />
            }
            label="Repetir (até 6 meses)"
          />
          {recurring && (
            <Stack direction={{ xs: 'column', sm: 'row' }} spacing={2}>
              <TextField
                select
                label="Frequência"
                value={frequency}
                onChange={e =>
                  setFrequency(e.target.value as RecurrenceFrequency)
                }
                fullWidth
              >
                {FREQUENCIES.map(f => (
                  <MenuItem key={f} value={f}>
                    {FREQUENCY_LABELS[f]}
                  </MenuItem>
                ))}
              </TextField>
              <TextField
                label="Até"
                type="date"
                value={until}
                onChange={e => setUntil(e.target.value)}
                slotProps={{ inputLabel: { shrink: true } }}
                required
                fullWidth
              />
            </Stack>
          )}
        </Stack>
      </DialogContent>
      <DialogActions>
        <Button onClick={handleClose} disabled={saving}>
          Voltar
        </Button>
        <Button
          variant="contained"
          onClick={handleSubmit}
          disabled={!canSubmit || saving}
        >
          Agendar
        </Button>
      </DialogActions>
    </Dialog>
  );
}

/** "2030-03-05T14:00:00" in local time — the API takes date-times without time zone. */
function toLocalIso(date: Date): string {
  const pad = (n: number) => String(n).padStart(2, '0');
  return (
    `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}` +
    `T${pad(date.getHours())}:${pad(date.getMinutes())}:00`
  );
}

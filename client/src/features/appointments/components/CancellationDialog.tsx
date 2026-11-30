import { useState } from 'react';

import Alert from '@mui/material/Alert';
import Button from '@mui/material/Button';
import Dialog from '@mui/material/Dialog';
import DialogActions from '@mui/material/DialogActions';
import DialogContent from '@mui/material/DialogContent';
import DialogContentText from '@mui/material/DialogContentText';
import DialogTitle from '@mui/material/DialogTitle';

import { useAppointmentMutation } from '../hooks/useAppointmentMutation';
import type { BackendAppointment } from '../types';
import { apiErrorMessage } from './apiErrorMessage';

interface CancellationDialogProps {
  appointment: BackendAppointment | null;
  onClose: () => void;
}

/**
 * CancellationDialog - confirms cancelling an appointment. Nothing is deleted: the appointment
 * stays in the history with status Cancelado.
 */
export function CancellationDialog({
  appointment,
  onClose,
}: CancellationDialogProps) {
  const { cancelAppointment } = useAppointmentMutation();
  const [error, setError] = useState<string | null>(null);

  const handleClose = () => {
    setError(null);
    onClose();
  };

  const handleConfirm = async () => {
    if (!appointment) return;
    try {
      await cancelAppointment.mutateAsync(appointment.id);
      handleClose();
    } catch (err) {
      setError(apiErrorMessage(err));
    }
  };

  return (
    <Dialog open={appointment !== null} onClose={handleClose}>
      <DialogTitle>Cancelar atendimento?</DialogTitle>
      <DialogContent>
        {error && (
          <Alert severity="error" sx={{ mb: 2 }}>
            {error}
          </Alert>
        )}
        <DialogContentText>
          O atendimento continua no histórico como cancelado e o horário fica
          livre para outro paciente.
        </DialogContentText>
      </DialogContent>
      <DialogActions>
        <Button onClick={handleClose} disabled={cancelAppointment.isPending}>
          Voltar
        </Button>
        <Button
          color="error"
          variant="contained"
          onClick={handleConfirm}
          disabled={cancelAppointment.isPending}
        >
          Cancelar atendimento
        </Button>
      </DialogActions>
    </Dialog>
  );
}

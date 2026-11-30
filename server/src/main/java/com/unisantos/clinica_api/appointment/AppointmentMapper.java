package com.unisantos.clinica_api.appointment;

import com.unisantos.clinica_api.session.TherapySession;
import org.springframework.stereotype.Component;

@Component
public class AppointmentMapper {

  public AppointmentDto toDto(TherapySession session) {
    if (session == null) {
      return null;
    }
    return AppointmentDto.builder()
        .id(session.getId())
        .patientId(session.getPatient() != null ? session.getPatient().getId() : null)
        .professionalId(
            session.getProfessional() != null ? session.getProfessional().getId() : null)
        .modalityTypeId(
            session.getModalityType() != null ? session.getModalityType().getId() : null)
        .roomId(session.getRoom() != null ? session.getRoom().getId() : null)
        .status(session.getStatus() != null ? session.getStatus().getStatusName() : null)
        .startDateTime(session.getStartDateTime())
        .endDateTime(session.getEndDateTime())
        .recurring(session.isRecurring())
        .scheduledByUser(session.getScheduledByUser())
        .build();
  }
}

package com.unisantos.clinica_api.appointment;

import com.unisantos.clinica_api.common.exception.ValidationException;
import java.time.LocalDateTime;
import org.springframework.stereotype.Component;

/** Checks that only look at the request itself, before anything is loaded from the database. */
@Component
public class AppointmentValidator {

  public void validateForCreation(AppointmentDto dto) {
    if (dto.getPatientId() == null) {
      throw new ValidationException("patientId is required");
    }
    if (dto.getModalityTypeId() == null) {
      throw new ValidationException("modalityTypeId is required");
    }
    validateTimeSlot(dto.getStartDateTime(), dto.getEndDateTime());
  }

  public void validateRange(LocalDateTime from, LocalDateTime to) {
    if (from == null || to == null) {
      throw new ValidationException("from and to are required");
    }
    if (!to.isAfter(from)) {
      throw new ValidationException("to must be after from");
    }
  }

  private void validateTimeSlot(LocalDateTime start, LocalDateTime end) {
    if (start == null || end == null) {
      throw new ValidationException("startDateTime and endDateTime are required");
    }
    if (!end.isAfter(start)) {
      throw new ValidationException("endDateTime must be after startDateTime");
    }
    if (!start.toLocalDate().equals(end.toLocalDate())) {
      throw new ValidationException("An appointment must start and end on the same day");
    }
    if (start.isBefore(LocalDateTime.now())) {
      throw new ValidationException("An appointment cannot be scheduled in the past");
    }
  }
}

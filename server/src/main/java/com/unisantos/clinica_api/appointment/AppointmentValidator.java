package com.unisantos.clinica_api.appointment;

import com.unisantos.clinica_api.common.exception.ValidationException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import org.springframework.stereotype.Component;

/** Checks that only look at the request itself, before anything is loaded from the database. */
@Component
public class AppointmentValidator {

  static final int MAX_SERIES_MONTHS = 6;

  public void validateForCreation(AppointmentDto dto) {
    if (dto.getPatientId() == null) {
      throw new ValidationException("patientId is required");
    }
    if (dto.getModalityTypeId() == null) {
      throw new ValidationException("modalityTypeId is required");
    }
    validateTimeSlot(dto.getStartDateTime(), dto.getEndDateTime());
  }

  /**
   * A series cannot go past six months after its first appointment: interns rotate every semester,
   * so a longer series would keep booking a psychologist who may no longer be at the clinic.
   */
  public void validateRecurrence(RecurringAppointmentRequest request) {
    if (request.getFirstAppointment() == null) {
      throw new ValidationException("firstAppointment is required");
    }
    if (request.getFrequency() == null) {
      throw new ValidationException("frequency is required");
    }
    if (request.getUntil() == null) {
      throw new ValidationException("until is required");
    }
    validateForCreation(request.getFirstAppointment());
    LocalDate firstDay = request.getFirstAppointment().getStartDateTime().toLocalDate();
    if (request.getUntil().isBefore(firstDay)) {
      throw new ValidationException("until must not be before the first appointment");
    }
    if (request.getUntil().isAfter(firstDay.plusMonths(MAX_SERIES_MONTHS))) {
      throw new ValidationException(
          "A recurring series can last at most " + MAX_SERIES_MONTHS + " months");
    }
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

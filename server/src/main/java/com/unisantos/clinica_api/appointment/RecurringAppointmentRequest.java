package com.unisantos.clinica_api.appointment;

import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Body of POST /appointments/recurring: the first appointment, how often it repeats and the last
 * day a repetition may fall on (inclusive).
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RecurringAppointmentRequest {

  @NotNull private AppointmentDto firstAppointment;

  @NotNull private RecurrenceFrequency frequency;

  @NotNull private LocalDate until;
}

package com.unisantos.clinica_api.appointment;

import jakarta.validation.constraints.NotNull;
import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Request and response body of the appointment endpoints. On creation the client sends the patient,
 * modality, optional room and the time slot; the professional comes from the patient's link (see
 * AppointmentFactory) and the remaining fields are filled by the server.
 */
@Data
@Builder(toBuilder = true)
@NoArgsConstructor
@AllArgsConstructor
public class AppointmentDto {

  private Integer id;

  @NotNull private Long patientId;

  /** Optional on creation — when sent, it must match the patient's linked psychologist. */
  private Long professionalId;

  @NotNull private Integer modalityTypeId;

  private Integer roomId;

  private String status;

  @NotNull private LocalDateTime startDateTime;

  @NotNull private LocalDateTime endDateTime;

  private boolean recurring;

  private Long scheduledByUser;
}

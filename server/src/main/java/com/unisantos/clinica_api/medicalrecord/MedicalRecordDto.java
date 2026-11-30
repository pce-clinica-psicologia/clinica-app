package com.unisantos.clinica_api.medicalrecord;

import com.unisantos.clinica_api.anamnesis.AnamnesisDto;
import com.unisantos.clinica_api.appointment.AppointmentDto;
import com.unisantos.clinica_api.triage.TriageDto;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Consolidated view of a patient's record. There is no Medical_Record table: this is assembled from
 * the triage, the anamnesis and the session history (schema.dbml, Medical_Record_Transfer note).
 *
 * <p>When clinicalContentIncluded is false (secretary), triage and anamnesis are null and only the
 * administrative part is filled.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MedicalRecordDto {

  private Long patientId;

  private Long professionalId;

  private String patientStatus;

  private boolean clinicalContentIncluded;

  private TriageDto triage;

  private AnamnesisDto anamnesis;

  private List<AppointmentDto> sessions;
}

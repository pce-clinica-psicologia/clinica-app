package com.unisantos.clinica_api.medicalrecord;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.unisantos.clinica_api.anamnesis.Anamnesis;
import com.unisantos.clinica_api.anamnesis.AnamnesisMapper;
import com.unisantos.clinica_api.anamnesis.AnamnesisRepository;
import com.unisantos.clinica_api.appointment.AppointmentMapper;
import com.unisantos.clinica_api.audit.AuditService;
import com.unisantos.clinica_api.common.exception.PermissionDeniedException;
import com.unisantos.clinica_api.domain.PatientStatus;
import com.unisantos.clinica_api.patient.Patient;
import com.unisantos.clinica_api.patient.PatientRepository;
import com.unisantos.clinica_api.security.permissions.ClinicalAccessService;
import com.unisantos.clinica_api.security.permissions.PermissionService;
import com.unisantos.clinica_api.session.SessionRepository;
import com.unisantos.clinica_api.session.TherapySession;
import com.unisantos.clinica_api.triage.Triage;
import com.unisantos.clinica_api.triage.TriageMapper;
import com.unisantos.clinica_api.triage.TriageRepository;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * Medical record rules from permissions-matrix.md section 2.9.
 *
 * <p>Scenarios: 1. The linked psychologist gets the full record and the view is audited 2. The
 * secretary gets only the administrative part and never triggers the clinical queries 3. Another
 * psychologist is denied
 */
@ExtendWith(MockitoExtension.class)
class MedicalRecordServiceTest {

  private static final Long PSYCHOLOGIST = 20L;
  private static final Long SECRETARY = 10L;

  @Mock private PatientRepository patientRepository;
  @Mock private TriageRepository triageRepository;
  @Mock private AnamnesisRepository anamnesisRepository;
  @Mock private SessionRepository sessionRepository;
  @Spy private TriageMapper triageMapper = new TriageMapper();
  @Spy private AnamnesisMapper anamnesisMapper = new AnamnesisMapper();
  @Spy private AppointmentMapper appointmentMapper = new AppointmentMapper();
  @Mock private PermissionService permissionService;
  @Mock private ClinicalAccessService clinicalAccessService;
  @Mock private AuditService auditService;

  @InjectMocks private MedicalRecordService medicalRecordService;

  @Test
  @DisplayName("Scenario 1: The linked psychologist gets the full record and it is audited")
  void psychologistGetsFullRecord() {
    Patient patient = patient();
    when(patientRepository.findById(1L)).thenReturn(Optional.of(patient));
    when(clinicalAccessService.canAccessPatient(patient, PSYCHOLOGIST)).thenReturn(true);
    when(sessionRepository.findByPatientId(1L)).thenReturn(List.of(session()));
    when(triageRepository.findByPatientId(1L))
        .thenReturn(Optional.of(Triage.builder().id(3).initialComplaint(new byte[] {1}).build()));
    when(anamnesisRepository.findByPatientId(1L))
        .thenReturn(Optional.of(Anamnesis.builder().id(4).build()));

    MedicalRecordDto record = medicalRecordService.getMedicalRecord(1L, PSYCHOLOGIST);

    assertThat(record.isClinicalContentIncluded()).isTrue();
    assertThat(record.getTriage().getId()).isEqualTo(3);
    assertThat(record.getAnamnesis().getId()).isEqualTo(4);
    assertThat(record.getSessions()).hasSize(1);
    verify(auditService).log("PATIENT_RECORD_VIEWED", 1L, PSYCHOLOGIST);
  }

  @Test
  @DisplayName("Scenario 2: The secretary only gets the administrative part")
  void secretaryGetsAdministrativePartOnly() {
    Patient patient = patient();
    when(patientRepository.findById(1L)).thenReturn(Optional.of(patient));
    when(clinicalAccessService.canAccessPatient(patient, SECRETARY)).thenReturn(false);
    when(permissionService.isSecretary(SECRETARY)).thenReturn(true);
    when(sessionRepository.findByPatientId(1L)).thenReturn(List.of(session()));

    MedicalRecordDto record = medicalRecordService.getMedicalRecord(1L, SECRETARY);

    assertThat(record.isClinicalContentIncluded()).isFalse();
    assertThat(record.getTriage()).isNull();
    assertThat(record.getAnamnesis()).isNull();
    assertThat(record.getPatientStatus()).isEqualTo("ACTIVE");
    assertThat(record.getSessions()).hasSize(1);
    verify(triageRepository, never()).findByPatientId(any());
    verify(anamnesisRepository, never()).findByPatientId(any());
  }

  @Test
  @DisplayName("Scenario 3: Another psychologist is denied")
  void otherPsychologistIsDenied() {
    Long otherPsychologist = 21L;
    Patient patient = patient();
    when(patientRepository.findById(1L)).thenReturn(Optional.of(patient));
    when(clinicalAccessService.canAccessPatient(patient, otherPsychologist)).thenReturn(false);
    when(permissionService.isSecretary(otherPsychologist)).thenReturn(false);

    assertThatThrownBy(() -> medicalRecordService.getMedicalRecord(1L, otherPsychologist))
        .isInstanceOf(PermissionDeniedException.class);
    verify(sessionRepository, never()).findByPatientId(any());
  }

  private static Patient patient() {
    Patient patient = new Patient();
    patient.setId(1L);
    patient.setProfessionalId(7L);
    patient.setStatus(PatientStatus.builder().statusName("ACTIVE").build());
    return patient;
  }

  private static TherapySession session() {
    TherapySession session = new TherapySession();
    session.setId(5);
    session.setStartDateTime(LocalDateTime.of(2030, 3, 5, 14, 0));
    session.setEndDateTime(LocalDateTime.of(2030, 3, 5, 14, 50));
    return session;
  }
}

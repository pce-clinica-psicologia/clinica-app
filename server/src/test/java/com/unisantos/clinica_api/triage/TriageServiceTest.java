package com.unisantos.clinica_api.triage;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.unisantos.clinica_api.audit.AuditService;
import com.unisantos.clinica_api.common.exception.PermissionDeniedException;
import com.unisantos.clinica_api.common.exception.ValidationException;
import com.unisantos.clinica_api.patient.Patient;
import com.unisantos.clinica_api.patient.PatientRepository;
import com.unisantos.clinica_api.professional.Professional;
import com.unisantos.clinica_api.security.permissions.ClinicalAccessService;
import com.unisantos.clinica_api.security.permissions.PermissionService;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * Triage rules from permissions-matrix.md section 2.6.
 *
 * <p>Scenarios: 1. Psychologist records the triage of a linked patient, under that patient's
 * psychologist 2. Secretary cannot record a triage 3. Psychologist cannot record the triage of a
 * patient linked to someone else 4. A second triage for the same patient is rejected 5. Editing
 * keeps fields that were not sent 6. A patient without a linked psychologist cannot be triaged
 */
@ExtendWith(MockitoExtension.class)
class TriageServiceTest {

  private static final Long PSYCHOLOGIST = 20L;

  @Mock private TriageRepository triageRepository;
  @Spy private TriageFactory triageFactory = new TriageFactory();
  @Spy private TriageMapper triageMapper = new TriageMapper();
  @Spy private TriageValidator triageValidator = new TriageValidator();
  @Mock private PatientRepository patientRepository;
  @Mock private PermissionService permissionService;
  @Mock private ClinicalAccessService clinicalAccessService;
  @Mock private AuditService auditService;

  @InjectMocks private TriageService triageService;

  @Test
  @DisplayName("Scenario 1: Psychologist records the triage of a linked patient")
  void psychologistRecordsTriage() {
    Patient patient = linkedPatient();
    when(permissionService.canCreate("triage", PSYCHOLOGIST)).thenReturn(true);
    when(patientRepository.findById(1L)).thenReturn(Optional.of(patient));
    when(triageRepository.existsByPatientId(1L)).thenReturn(false);
    when(triageRepository.save(any())).thenAnswer(inv -> withId(inv.getArgument(0)));

    TriageDto result = triageService.createTriage(request(), PSYCHOLOGIST);

    assertThat(result.getProfessionalId()).isEqualTo(7L);
    assertThat(result.getTriageDate()).isNotNull();
    assertThat(result.getInitialComplaint()).isEqualTo("cipher".getBytes());
    verify(clinicalAccessService).requireAccessToPatient(patient, PSYCHOLOGIST);
    verify(auditService).log("TRIAGE_CREATED", 3L, PSYCHOLOGIST);
  }

  @Test
  @DisplayName("Scenario 2: Secretary cannot record a triage")
  void secretaryCannotRecordTriage() {
    Long secretaryId = 10L;
    when(permissionService.canCreate("triage", secretaryId)).thenReturn(false);

    assertThatThrownBy(() -> triageService.createTriage(request(), secretaryId))
        .isInstanceOf(PermissionDeniedException.class);
    verify(triageRepository, never()).save(any());
  }

  @Test
  @DisplayName("Scenario 3: Psychologist cannot triage a patient linked to someone else")
  void psychologistCannotTriageOthersPatient() {
    Patient patient = linkedPatient();
    when(permissionService.canCreate("triage", PSYCHOLOGIST)).thenReturn(true);
    when(patientRepository.findById(1L)).thenReturn(Optional.of(patient));
    doThrow(new PermissionDeniedException("denied"))
        .when(clinicalAccessService)
        .requireAccessToPatient(patient, PSYCHOLOGIST);

    assertThatThrownBy(() -> triageService.createTriage(request(), PSYCHOLOGIST))
        .isInstanceOf(PermissionDeniedException.class);
    verify(triageRepository, never()).save(any());
  }

  @Test
  @DisplayName("Scenario 4: A second triage for the same patient is rejected")
  void secondTriageIsRejected() {
    when(permissionService.canCreate("triage", PSYCHOLOGIST)).thenReturn(true);
    when(patientRepository.findById(1L)).thenReturn(Optional.of(linkedPatient()));
    when(triageRepository.existsByPatientId(1L)).thenReturn(true);

    assertThatThrownBy(() -> triageService.createTriage(request(), PSYCHOLOGIST))
        .isInstanceOf(ValidationException.class)
        .hasMessageContaining("already has a triage");
  }

  @Test
  @DisplayName("Scenario 5: Editing keeps the fields that were not sent")
  void editKeepsFieldsNotSent() {
    Triage existing =
        Triage.builder()
            .id(3)
            .patient(linkedPatient())
            .initialComplaint("old-complaint".getBytes())
            .notes("old-notes".getBytes())
            .build();
    when(permissionService.canUpdate("triage", PSYCHOLOGIST, 3L)).thenReturn(true);
    when(triageRepository.findById(3)).thenReturn(Optional.of(existing));
    when(triageRepository.save(existing)).thenReturn(existing);

    TriageDto edit = TriageDto.builder().notes("new-notes".getBytes()).build();
    TriageDto result = triageService.updateTriage(3, edit, PSYCHOLOGIST);

    assertThat(result.getInitialComplaint()).isEqualTo("old-complaint".getBytes());
    assertThat(result.getNotes()).isEqualTo("new-notes".getBytes());
    verify(auditService).log("TRIAGE_UPDATED", 3L, PSYCHOLOGIST);
  }

  @Test
  @DisplayName("Scenario 6: A patient without a linked psychologist cannot be triaged")
  void patientWithoutPsychologistIsRejected() {
    Patient patient = new Patient();
    patient.setId(1L);
    when(permissionService.canCreate("triage", 1L)).thenReturn(true);
    when(patientRepository.findById(1L)).thenReturn(Optional.of(patient));
    when(triageRepository.existsByPatientId(1L)).thenReturn(false);

    assertThatThrownBy(() -> triageService.createTriage(request(), 1L))
        .isInstanceOf(ValidationException.class)
        .hasMessageContaining("no linked psychologist");
  }

  private static TriageDto request() {
    return TriageDto.builder().patientId(1L).initialComplaint("cipher".getBytes()).build();
  }

  private static Patient linkedPatient() {
    Professional professional = new Professional();
    professional.setId(7L);
    Patient patient = new Patient();
    patient.setId(1L);
    patient.setProfessionalId(7L);
    patient.setProfessional(professional);
    return patient;
  }

  private static Triage withId(Triage triage) {
    triage.setId(3);
    return triage;
  }
}

package com.unisantos.clinica_api.anamnesis;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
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
import com.unisantos.clinica_api.triage.TriageRepository;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * Anamnesis rules from permissions-matrix.md section 2.7.
 *
 * <p>Scenarios: 1. Psychologist opens the anamnesis of a triaged, linked patient 2. A patient who
 * was not triaged yet cannot have an anamnesis 3. A second anamnesis for the same patient is
 * rejected 4. Secretary cannot open an anamnesis 5. Editing keeps fields that were not sent
 */
@ExtendWith(MockitoExtension.class)
class AnamnesisServiceTest {

  private static final Long PSYCHOLOGIST = 20L;

  @Mock private AnamnesisRepository anamnesisRepository;

  @Spy
  private AnamnesisFactory anamnesisFactory =
      new AnamnesisFactory(
          mock(AnamnesisComplaintsRepository.class), mock(AnamnesisEmotionsRepository.class));

  @Spy private AnamnesisMapper anamnesisMapper = new AnamnesisMapper();
  @Spy private AnamnesisValidator anamnesisValidator = new AnamnesisValidator();
  @Mock private PatientRepository patientRepository;
  @Mock private TriageRepository triageRepository;
  @Mock private PermissionService permissionService;
  @Mock private ClinicalAccessService clinicalAccessService;
  @Mock private AuditService auditService;

  @InjectMocks private AnamnesisService anamnesisService;

  @Test
  @DisplayName("Scenario 1: Psychologist opens the anamnesis of a triaged, linked patient")
  void psychologistOpensAnamnesis() {
    Patient patient = linkedPatient();
    when(permissionService.canCreate("anamnesis", PSYCHOLOGIST)).thenReturn(true);
    when(patientRepository.findById(1L)).thenReturn(Optional.of(patient));
    when(triageRepository.existsByPatientId(1L)).thenReturn(true);
    when(anamnesisRepository.existsByPatientId(1L)).thenReturn(false);
    when(anamnesisRepository.save(any())).thenAnswer(inv -> withId(inv.getArgument(0)));

    AnamnesisDto result = anamnesisService.createAnamnesis(request(), PSYCHOLOGIST);

    assertThat(result.getProfessionalId()).isEqualTo(7L);
    assertThat(result.getOpeningDate()).isNotNull();
    assertThat(result.getTreatmentPlan()).isEqualTo("cipher".getBytes());
    verify(clinicalAccessService).requireAccessToPatient(patient, PSYCHOLOGIST);
    verify(auditService).log("ANAMNESIS_CREATED", 4L, PSYCHOLOGIST);
  }

  @Test
  @DisplayName("Scenario 2: A patient who was not triaged cannot have an anamnesis")
  void untriagedPatientIsRejected() {
    when(permissionService.canCreate("anamnesis", PSYCHOLOGIST)).thenReturn(true);
    when(patientRepository.findById(1L)).thenReturn(Optional.of(linkedPatient()));
    when(triageRepository.existsByPatientId(1L)).thenReturn(false);

    assertThatThrownBy(() -> anamnesisService.createAnamnesis(request(), PSYCHOLOGIST))
        .isInstanceOf(ValidationException.class)
        .hasMessageContaining("triaged");
    verify(anamnesisRepository, never()).save(any());
  }

  @Test
  @DisplayName("Scenario 3: A second anamnesis for the same patient is rejected")
  void secondAnamnesisIsRejected() {
    when(permissionService.canCreate("anamnesis", PSYCHOLOGIST)).thenReturn(true);
    when(patientRepository.findById(1L)).thenReturn(Optional.of(linkedPatient()));
    when(triageRepository.existsByPatientId(1L)).thenReturn(true);
    when(anamnesisRepository.existsByPatientId(1L)).thenReturn(true);

    assertThatThrownBy(() -> anamnesisService.createAnamnesis(request(), PSYCHOLOGIST))
        .isInstanceOf(ValidationException.class)
        .hasMessageContaining("already has an anamnesis");
  }

  @Test
  @DisplayName("Scenario 4: Secretary cannot open an anamnesis")
  void secretaryCannotOpenAnamnesis() {
    Long secretaryId = 10L;
    when(permissionService.canCreate("anamnesis", secretaryId)).thenReturn(false);

    assertThatThrownBy(() -> anamnesisService.createAnamnesis(request(), secretaryId))
        .isInstanceOf(PermissionDeniedException.class);
  }

  @Test
  @DisplayName("Scenario 5: Editing keeps the fields that were not sent")
  void editKeepsFieldsNotSent() {
    Anamnesis existing =
        Anamnesis.builder()
            .id(4)
            .patient(linkedPatient())
            .familyHistory("old-history".getBytes())
            .treatmentPlan("old-plan".getBytes())
            .build();
    when(permissionService.canUpdate("anamnesis", PSYCHOLOGIST, 4L)).thenReturn(true);
    when(anamnesisRepository.findById(4)).thenReturn(Optional.of(existing));
    when(anamnesisRepository.save(existing)).thenReturn(existing);

    AnamnesisDto edit = AnamnesisDto.builder().treatmentPlan("new-plan".getBytes()).build();
    AnamnesisDto result = anamnesisService.updateAnamnesis(4, edit, PSYCHOLOGIST);

    assertThat(result.getFamilyHistory()).isEqualTo("old-history".getBytes());
    assertThat(result.getTreatmentPlan()).isEqualTo("new-plan".getBytes());
    verify(auditService).log("ANAMNESIS_UPDATED", 4L, PSYCHOLOGIST);
  }

  private static AnamnesisDto request() {
    return AnamnesisDto.builder().patientId(1L).treatmentPlan("cipher".getBytes()).build();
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

  private static Anamnesis withId(Anamnesis anamnesis) {
    anamnesis.setId(4);
    return anamnesis;
  }
}

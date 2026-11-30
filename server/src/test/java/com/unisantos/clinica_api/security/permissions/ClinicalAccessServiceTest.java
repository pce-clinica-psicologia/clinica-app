package com.unisantos.clinica_api.security.permissions;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import com.unisantos.clinica_api.common.exception.PermissionDeniedException;
import com.unisantos.clinica_api.patient.Patient;
import com.unisantos.clinica_api.professional.Professional;
import com.unisantos.clinica_api.user.User;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/** Row-level access to clinical data (permissions-matrix.md sections 2.6 to 2.9). */
@ExtendWith(MockitoExtension.class)
class ClinicalAccessServiceTest {

  private static final Long LINKED_PSYCHOLOGIST = 20L;
  private static final Long OTHER_PSYCHOLOGIST = 21L;
  private static final Long COORDINATOR = 1L;
  private static final Long SECRETARY = 10L;

  @Mock private PermissionService permissionService;

  @InjectMocks private ClinicalAccessService clinicalAccessService;

  @Test
  @DisplayName("The linked psychologist reaches the patient")
  void linkedPsychologistHasAccess() {
    when(permissionService.isCoordinator(LINKED_PSYCHOLOGIST)).thenReturn(false);
    when(permissionService.isPsychologist(LINKED_PSYCHOLOGIST)).thenReturn(true);

    assertThat(clinicalAccessService.canAccessPatient(patientLinkedTo(20L), LINKED_PSYCHOLOGIST))
        .isTrue();
  }

  @Test
  @DisplayName("Another psychologist does not reach the patient")
  void otherPsychologistHasNoAccess() {
    when(permissionService.isCoordinator(OTHER_PSYCHOLOGIST)).thenReturn(false);
    when(permissionService.isPsychologist(OTHER_PSYCHOLOGIST)).thenReturn(true);

    assertThatThrownBy(
            () ->
                clinicalAccessService.requireAccessToPatient(
                    patientLinkedTo(20L), OTHER_PSYCHOLOGIST))
        .isInstanceOf(PermissionDeniedException.class);
  }

  @Test
  @DisplayName("The coordinator reaches any patient, even one without a psychologist")
  void coordinatorHasAccess() {
    when(permissionService.isCoordinator(COORDINATOR)).thenReturn(true);

    assertThat(clinicalAccessService.canAccessPatient(new Patient(), COORDINATOR)).isTrue();
  }

  @Test
  @DisplayName("The secretary never reaches clinical data")
  void secretaryHasNoAccess() {
    when(permissionService.isCoordinator(SECRETARY)).thenReturn(false);
    when(permissionService.isPsychologist(SECRETARY)).thenReturn(false);

    assertThat(clinicalAccessService.canAccessPatient(patientLinkedTo(20L), SECRETARY)).isFalse();
  }

  static Patient patientLinkedTo(Long psychologistUserId) {
    User user = new User();
    user.setId(psychologistUserId);
    Professional professional = new Professional();
    professional.setId(7L);
    professional.setUser(user);
    Patient patient = new Patient();
    patient.setId(1L);
    patient.setProfessionalId(7L);
    patient.setProfessional(professional);
    return patient;
  }
}

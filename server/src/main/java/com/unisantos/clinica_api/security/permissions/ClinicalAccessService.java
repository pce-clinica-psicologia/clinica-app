package com.unisantos.clinica_api.security.permissions;

import com.unisantos.clinica_api.common.exception.PermissionDeniedException;
import com.unisantos.clinica_api.patient.Patient;
import org.springframework.stereotype.Service;

/**
 * Row-level rule for clinical data (triage, anamnesis, medical record), per permissions-matrix.md
 * sections 2.6 to 2.9: the coordinator reaches every patient, a psychologist only the patients
 * linked to them, and nobody else reaches clinical content.
 *
 * <p>The PermissionStrategy classes answer "can this role touch triage at all?"; this class answers
 * "can this user touch the triage of this patient?".
 */
@Service
public class ClinicalAccessService {

  private final PermissionService permissionService;

  public ClinicalAccessService(PermissionService permissionService) {
    this.permissionService = permissionService;
  }

  public boolean canAccessPatient(Patient patient, Long userId) {
    if (permissionService.isCoordinator(userId)) {
      return true;
    }
    if (permissionService.isPsychologist(userId)) {
      return isLinkedTo(patient, userId);
    }
    return false;
  }

  public void requireAccessToPatient(Patient patient, Long userId) {
    if (!canAccessPatient(patient, userId)) {
      throw new PermissionDeniedException(
          "Clinical data is only available to the patient's psychologist or a coordinator");
    }
  }

  private boolean isLinkedTo(Patient patient, Long userId) {
    return patient.getProfessional() != null
        && patient.getProfessional().getUser() != null
        && userId.equals(patient.getProfessional().getUser().getId());
  }
}

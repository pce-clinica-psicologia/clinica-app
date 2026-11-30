package com.unisantos.clinica_api.triage;

import com.unisantos.clinica_api.common.exception.ValidationException;
import org.springframework.stereotype.Component;

/**
 * Presence checks only. The clinical fields are ciphertext, so the server can tell whether
 * something was sent, never what it says.
 */
@Component
public class TriageValidator {

  public void validateForCreation(TriageDto dto) {
    if (dto.getPatientId() == null) {
      throw new ValidationException("patientId is required");
    }
    if (isEmpty(dto.getInitialComplaint())) {
      throw new ValidationException("initialComplaint is required");
    }
  }

  public void validateForUpdate(TriageDto dto) {
    if (dto.getInitialComplaint() != null && dto.getInitialComplaint().length == 0) {
      throw new ValidationException("initialComplaint cannot be emptied");
    }
  }

  private static boolean isEmpty(byte[] value) {
    return value == null || value.length == 0;
  }
}

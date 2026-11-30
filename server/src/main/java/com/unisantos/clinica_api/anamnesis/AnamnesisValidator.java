package com.unisantos.clinica_api.anamnesis;

import com.unisantos.clinica_api.common.exception.ValidationException;
import org.springframework.stereotype.Component;

/** Presence checks only — the clinical fields are ciphertext the server cannot read. */
@Component
public class AnamnesisValidator {

  public void validateForCreation(AnamnesisDto dto) {
    if (dto.getPatientId() == null) {
      throw new ValidationException("patientId is required");
    }
  }
}

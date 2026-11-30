package com.unisantos.clinica_api.triage;

import jakarta.validation.constraints.NotNull;
import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Triage request and response. The byte[] fields travel base64-encoded in JSON and hold ciphertext
 * produced by the client.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TriageDto {

  private Integer id;

  @NotNull private Long patientId;

  private Long professionalId;

  private LocalDateTime triageDate;

  private byte[] initialComplaint;

  private byte[] referralRecommendation;

  private byte[] notes;
}

package com.unisantos.clinica_api.medicalrecord;

import com.unisantos.clinica_api.common.dto.ApiResponse;
import com.unisantos.clinica_api.security.user.UserPrincipal;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/medical-records")
@Tag(name = "Medical Record", description = "Consolidated patient record (prontuário)")
public class MedicalRecordController {

  private final MedicalRecordService medicalRecordService;

  public MedicalRecordController(MedicalRecordService medicalRecordService) {
    this.medicalRecordService = medicalRecordService;
  }

  @GetMapping("/{patientId}")
  @Operation(
      summary = "Open a patient's medical record",
      description =
          "Triage, anamnesis and session history in one response. The secretary only gets the"
              + " administrative part (clinicalContentIncluded = false).")
  public ResponseEntity<ApiResponse<MedicalRecordDto>> getMedicalRecord(
      @PathVariable Long patientId, @AuthenticationPrincipal UserDetails userDetails) {
    MedicalRecordDto result =
        medicalRecordService.getMedicalRecord(patientId, extractUserId(userDetails));
    return ResponseEntity.ok(new ApiResponse<>(result));
  }

  private Long extractUserId(UserDetails userDetails) {
    if (userDetails instanceof UserPrincipal userPrincipal) {
      return userPrincipal.getId();
    }
    return Long.parseLong(userDetails.getUsername());
  }
}

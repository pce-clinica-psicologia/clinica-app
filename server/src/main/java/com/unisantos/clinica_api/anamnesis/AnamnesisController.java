package com.unisantos.clinica_api.anamnesis;

import com.unisantos.clinica_api.common.constants.AppConstants;
import com.unisantos.clinica_api.common.dto.ApiResponse;
import com.unisantos.clinica_api.security.user.UserPrincipal;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/anamnesis")
@Tag(
    name = "Anamnesis",
    description = "Anamnesis (anamnese) — psychologist of the patient and coordinator")
public class AnamnesisController {

  private final AnamnesisService anamnesisService;

  public AnamnesisController(AnamnesisService anamnesisService) {
    this.anamnesisService = anamnesisService;
  }

  @PostMapping
  @Operation(
      summary = "Open a patient's anamnesis",
      description =
          "One per patient, only after the triage. Clinical fields are client-side ciphertext"
              + " (base64).")
  public ResponseEntity<ApiResponse<AnamnesisDto>> createAnamnesis(
      @Valid @RequestBody AnamnesisDto dto, @AuthenticationPrincipal UserDetails userDetails) {
    AnamnesisDto result = anamnesisService.createAnamnesis(dto, extractUserId(userDetails));
    return ResponseEntity.status(HttpStatus.CREATED).body(new ApiResponse<>(result));
  }

  @GetMapping
  @Operation(
      summary = "List anamneses",
      description = "Psychologists only see the anamneses of their own linked patients.")
  public ResponseEntity<ApiResponse<Page<AnamnesisDto>>> getAnamneses(
      @RequestParam(defaultValue = "0") int page,
      @RequestParam(defaultValue = "10") int size,
      @AuthenticationPrincipal UserDetails userDetails) {
    PageRequest pageable =
        PageRequest.of(
            page, Math.min(size, AppConstants.MAX_PAGE_SIZE), Sort.by("openingDate").descending());
    Page<AnamnesisDto> result = anamnesisService.getAnamneses(extractUserId(userDetails), pageable);
    return ResponseEntity.ok(new ApiResponse<>(result));
  }

  @GetMapping("/patient/{patientId}")
  @Operation(summary = "Get the anamnesis of one patient")
  public ResponseEntity<ApiResponse<AnamnesisDto>> getAnamnesisByPatient(
      @PathVariable Long patientId, @AuthenticationPrincipal UserDetails userDetails) {
    AnamnesisDto result =
        anamnesisService.getAnamnesisByPatient(patientId, extractUserId(userDetails));
    return ResponseEntity.ok(new ApiResponse<>(result));
  }

  @GetMapping("/{id}")
  @Operation(summary = "Get one anamnesis")
  public ResponseEntity<ApiResponse<AnamnesisDto>> getAnamnesis(
      @PathVariable Integer id, @AuthenticationPrincipal UserDetails userDetails) {
    AnamnesisDto result = anamnesisService.getAnamnesis(id, extractUserId(userDetails));
    return ResponseEntity.ok(new ApiResponse<>(result));
  }

  @PutMapping("/{id}")
  @Operation(
      summary = "Edit an anamnesis",
      description = "Only the clinical fields change; fields sent as null are kept.")
  public ResponseEntity<ApiResponse<AnamnesisDto>> updateAnamnesis(
      @PathVariable Integer id,
      @RequestBody AnamnesisDto dto,
      @AuthenticationPrincipal UserDetails userDetails) {
    AnamnesisDto result = anamnesisService.updateAnamnesis(id, dto, extractUserId(userDetails));
    return ResponseEntity.ok(new ApiResponse<>(result));
  }

  private Long extractUserId(UserDetails userDetails) {
    if (userDetails instanceof UserPrincipal userPrincipal) {
      return userPrincipal.getId();
    }
    return Long.parseLong(userDetails.getUsername());
  }
}

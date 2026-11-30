package com.unisantos.clinica_api.triage;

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
@RequestMapping("/api/v1/triage")
@Tag(
    name = "Triage",
    description = "Triage (triagem) — psychologist of the patient and coordinator")
public class TriageController {

  private final TriageService triageService;

  public TriageController(TriageService triageService) {
    this.triageService = triageService;
  }

  @PostMapping
  @Operation(
      summary = "Record a patient's triage",
      description = "One triage per patient. Clinical fields are client-side ciphertext (base64).")
  public ResponseEntity<ApiResponse<TriageDto>> createTriage(
      @Valid @RequestBody TriageDto dto, @AuthenticationPrincipal UserDetails userDetails) {
    TriageDto result = triageService.createTriage(dto, extractUserId(userDetails));
    return ResponseEntity.status(HttpStatus.CREATED).body(new ApiResponse<>(result));
  }

  @GetMapping
  @Operation(
      summary = "List triages",
      description = "Psychologists only see the triages of their own linked patients.")
  public ResponseEntity<ApiResponse<Page<TriageDto>>> getTriages(
      @RequestParam(defaultValue = "0") int page,
      @RequestParam(defaultValue = "10") int size,
      @AuthenticationPrincipal UserDetails userDetails) {
    PageRequest pageable =
        PageRequest.of(
            page, Math.min(size, AppConstants.MAX_PAGE_SIZE), Sort.by("triageDate").descending());
    Page<TriageDto> result = triageService.getTriages(extractUserId(userDetails), pageable);
    return ResponseEntity.ok(new ApiResponse<>(result));
  }

  @GetMapping("/patient/{patientId}")
  @Operation(summary = "Get the triage of one patient")
  public ResponseEntity<ApiResponse<TriageDto>> getTriageByPatient(
      @PathVariable Long patientId, @AuthenticationPrincipal UserDetails userDetails) {
    TriageDto result = triageService.getTriageByPatient(patientId, extractUserId(userDetails));
    return ResponseEntity.ok(new ApiResponse<>(result));
  }

  @GetMapping("/{id}")
  @Operation(summary = "Get one triage")
  public ResponseEntity<ApiResponse<TriageDto>> getTriage(
      @PathVariable Integer id, @AuthenticationPrincipal UserDetails userDetails) {
    TriageDto result = triageService.getTriage(id, extractUserId(userDetails));
    return ResponseEntity.ok(new ApiResponse<>(result));
  }

  @PutMapping("/{id}")
  @Operation(
      summary = "Edit a triage",
      description = "Only the clinical fields change; fields sent as null are kept.")
  public ResponseEntity<ApiResponse<TriageDto>> updateTriage(
      @PathVariable Integer id,
      @RequestBody TriageDto dto,
      @AuthenticationPrincipal UserDetails userDetails) {
    TriageDto result = triageService.updateTriage(id, dto, extractUserId(userDetails));
    return ResponseEntity.ok(new ApiResponse<>(result));
  }

  private Long extractUserId(UserDetails userDetails) {
    if (userDetails instanceof UserPrincipal userPrincipal) {
      return userPrincipal.getId();
    }
    return Long.parseLong(userDetails.getUsername());
  }
}

package com.unisantos.clinica_api.appointment;

import com.unisantos.clinica_api.common.dto.ApiResponse;
import com.unisantos.clinica_api.security.user.UserPrincipal;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/appointments")
@Tag(name = "Appointments", description = "Scheduling (agendamento)")
public class AppointmentController {

  private final AppointmentService appointmentService;

  public AppointmentController(AppointmentService appointmentService) {
    this.appointmentService = appointmentService;
  }

  @PostMapping
  @Operation(
      summary = "Schedule an appointment",
      description =
          "Secretary and coordinator only. The psychologist is the one linked to the patient.")
  public ResponseEntity<ApiResponse<AppointmentDto>> createAppointment(
      @Valid @RequestBody AppointmentDto dto, @AuthenticationPrincipal UserDetails userDetails) {
    AppointmentDto result = appointmentService.createAppointment(dto, extractUserId(userDetails));
    return ResponseEntity.status(HttpStatus.CREATED).body(new ApiResponse<>(result));
  }

  @PostMapping("/recurring")
  @Operation(
      summary = "Schedule a recurring series",
      description =
          "Secretary and coordinator only. Weekly, biweekly or monthly, up to six months. If any"
              + " occurrence conflicts, nothing is created.")
  public ResponseEntity<ApiResponse<List<AppointmentDto>>> createRecurringAppointments(
      @Valid @RequestBody RecurringAppointmentRequest request,
      @AuthenticationPrincipal UserDetails userDetails) {
    List<AppointmentDto> result =
        appointmentService.createRecurringAppointments(request, extractUserId(userDetails));
    return ResponseEntity.status(HttpStatus.CREATED).body(new ApiResponse<>(result));
  }

  @GetMapping
  @Operation(
      summary = "List the schedule in a time window",
      description =
          "Secretary and coordinator see the general schedule (optionally filtered by"
              + " professionalId); psychologists only see their own appointments.")
  public ResponseEntity<ApiResponse<List<AppointmentDto>>> getSchedule(
      @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime from,
      @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime to,
      @RequestParam(required = false) Long professionalId,
      @AuthenticationPrincipal UserDetails userDetails) {
    List<AppointmentDto> result =
        appointmentService.getSchedule(from, to, professionalId, extractUserId(userDetails));
    return ResponseEntity.ok(new ApiResponse<>(result));
  }

  @GetMapping("/{id}")
  @Operation(summary = "Get one appointment")
  public ResponseEntity<ApiResponse<AppointmentDto>> getAppointment(
      @PathVariable Integer id, @AuthenticationPrincipal UserDetails userDetails) {
    AppointmentDto result = appointmentService.getAppointmentById(id, extractUserId(userDetails));
    return ResponseEntity.ok(new ApiResponse<>(result));
  }

  @PatchMapping("/{id}/cancel")
  @Operation(
      summary = "Cancel an appointment",
      description =
          "Secretary and coordinator only. The appointment is kept with status CANCELLED.")
  public ResponseEntity<ApiResponse<AppointmentDto>> cancelAppointment(
      @PathVariable Integer id, @AuthenticationPrincipal UserDetails userDetails) {
    AppointmentDto result = appointmentService.cancelAppointment(id, extractUserId(userDetails));
    return ResponseEntity.ok(new ApiResponse<>(result));
  }

  @PatchMapping("/{id}/complete")
  @Operation(
      summary = "Mark an appointment as done",
      description = "The appointment's own psychologist or a coordinator, once it has started.")
  public ResponseEntity<ApiResponse<AppointmentDto>> completeAppointment(
      @PathVariable Integer id, @AuthenticationPrincipal UserDetails userDetails) {
    AppointmentDto result = appointmentService.completeAppointment(id, extractUserId(userDetails));
    return ResponseEntity.ok(new ApiResponse<>(result));
  }

  private Long extractUserId(UserDetails userDetails) {
    if (userDetails instanceof UserPrincipal userPrincipal) {
      return userPrincipal.getId();
    }
    return Long.parseLong(userDetails.getUsername());
  }
}

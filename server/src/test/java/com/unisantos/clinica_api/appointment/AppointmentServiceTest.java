package com.unisantos.clinica_api.appointment;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.unisantos.clinica_api.audit.AuditService;
import com.unisantos.clinica_api.common.exception.PermissionDeniedException;
import com.unisantos.clinica_api.professional.Professional;
import com.unisantos.clinica_api.security.permissions.PermissionService;
import com.unisantos.clinica_api.session.SessionRepository;
import com.unisantos.clinica_api.session.TherapySession;
import com.unisantos.clinica_api.user.User;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * Scheduling rules from permissions-matrix.md section 2.4.
 *
 * <p>Scenarios: 1. Secretary schedules and the action is audited 2. Psychologist cannot schedule 3.
 * Psychologist listing ignores the professional filter and only gets own appointments 4. Secretary
 * listing with a filter uses the professional query 5. Psychologist cannot open another
 * psychologist's appointment
 */
@ExtendWith(MockitoExtension.class)
class AppointmentServiceTest {

  private static final LocalDateTime FROM = LocalDateTime.of(2030, 3, 4, 0, 0);
  private static final LocalDateTime TO = LocalDateTime.of(2030, 3, 11, 0, 0);

  @Mock private SessionRepository sessionRepository;
  @Mock private AppointmentFactory appointmentFactory;
  @Mock private AppointmentMapper appointmentMapper;
  @Mock private AppointmentValidator appointmentValidator;
  @Mock private PermissionService permissionService;
  @Mock private AuditService auditService;

  @InjectMocks private AppointmentService appointmentService;

  @Test
  @DisplayName("Scenario 1: Secretary schedules an appointment and it is audited")
  void secretaryCanSchedule() {
    Long secretaryId = 10L;
    AppointmentDto dto = AppointmentDto.builder().patientId(1L).modalityTypeId(1).build();
    TherapySession session = new TherapySession();
    session.setId(5);
    when(permissionService.canCreate("appointment", secretaryId)).thenReturn(true);
    when(appointmentFactory.create(dto)).thenReturn(session);
    when(sessionRepository.save(session)).thenReturn(session);
    when(appointmentMapper.toDto(session)).thenReturn(AppointmentDto.builder().id(5).build());

    AppointmentDto result = appointmentService.createAppointment(dto, secretaryId);

    assertThat(result.getId()).isEqualTo(5);
    assertThat(session.getScheduledByUser()).isEqualTo(secretaryId);
    verify(appointmentValidator).validateForCreation(dto);
    verify(auditService).log("APPOINTMENT_CREATED", 5L, secretaryId);
  }

  @Test
  @DisplayName("Scenario 2: Psychologist cannot schedule appointments")
  void psychologistCannotSchedule() {
    Long psychologistId = 20L;
    AppointmentDto dto = AppointmentDto.builder().patientId(1L).build();
    when(permissionService.canCreate("appointment", psychologistId)).thenReturn(false);

    assertThatThrownBy(() -> appointmentService.createAppointment(dto, psychologistId))
        .isInstanceOf(PermissionDeniedException.class);
    verify(sessionRepository, never()).save(any());
  }

  @Test
  @DisplayName("Scenario 3: Psychologist only gets own appointments, even when filtering")
  void psychologistOnlySeesOwnSchedule() {
    Long psychologistId = 20L;
    when(permissionService.canRead("appointment", psychologistId, null)).thenReturn(true);
    when(permissionService.isPsychologist(psychologistId)).thenReturn(true);
    when(sessionRepository.findInRangeByProfessionalUserId(psychologistId, FROM, TO))
        .thenReturn(List.of());

    appointmentService.getSchedule(FROM, TO, 99L, psychologistId);

    verify(sessionRepository).findInRangeByProfessionalUserId(psychologistId, FROM, TO);
    verify(sessionRepository, never()).findInRangeByProfessionalId(any(), any(), any());
    verify(sessionRepository, never()).findInRange(any(), any());
  }

  @Test
  @DisplayName("Scenario 4: Secretary can filter the general schedule by professional")
  void secretaryFiltersByProfessional() {
    Long secretaryId = 10L;
    when(permissionService.canRead("appointment", secretaryId, null)).thenReturn(true);
    when(permissionService.isPsychologist(secretaryId)).thenReturn(false);
    when(sessionRepository.findInRangeByProfessionalId(7L, FROM, TO)).thenReturn(List.of());

    appointmentService.getSchedule(FROM, TO, 7L, secretaryId);

    verify(sessionRepository).findInRangeByProfessionalId(7L, FROM, TO);
  }

  @Test
  @DisplayName("Scenario 5: Psychologist cannot open another psychologist's appointment")
  void psychologistCannotOpenOthersAppointment() {
    Long psychologistId = 20L;
    TherapySession othersSession = sessionOwnedByUser(21L);
    when(permissionService.canRead("appointment", psychologistId, 5L)).thenReturn(true);
    when(permissionService.isPsychologist(psychologistId)).thenReturn(true);
    when(sessionRepository.findById(5)).thenReturn(Optional.of(othersSession));

    assertThatThrownBy(() -> appointmentService.getAppointmentById(5, psychologistId))
        .isInstanceOf(PermissionDeniedException.class);
  }

  static TherapySession sessionOwnedByUser(Long userId) {
    User user = new User();
    user.setId(userId);
    Professional professional = new Professional();
    professional.setUser(user);
    TherapySession session = new TherapySession();
    session.setId(5);
    session.setProfessional(professional);
    return session;
  }
}

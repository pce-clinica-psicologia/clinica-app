package com.unisantos.clinica_api.appointment;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.unisantos.clinica_api.audit.AuditService;
import com.unisantos.clinica_api.common.exception.PermissionDeniedException;
import com.unisantos.clinica_api.common.exception.ValidationException;
import com.unisantos.clinica_api.domain.Room;
import com.unisantos.clinica_api.domain.SessionStatus;
import com.unisantos.clinica_api.domain.SessionStatusRepository;
import com.unisantos.clinica_api.patient.Patient;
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
 * psychologist's appointment 6. Secretary cancels a scheduled appointment 7. A cancelled
 * appointment cannot be cancelled again 8. Psychologist marks own appointment as done 9.
 * Psychologist cannot mark another psychologist's appointment as done 10. A future appointment
 * cannot be marked as done
 */
@ExtendWith(MockitoExtension.class)
class AppointmentServiceTest {

  private static final LocalDateTime FROM = LocalDateTime.of(2030, 3, 4, 0, 0);
  private static final LocalDateTime TO = LocalDateTime.of(2030, 3, 11, 0, 0);
  private static final LocalDateTime START = LocalDateTime.of(2030, 3, 5, 14, 0);
  private static final LocalDateTime END = START.plusMinutes(50);

  @Mock private SessionRepository sessionRepository;
  @Mock private AppointmentFactory appointmentFactory;
  @Mock private AppointmentMapper appointmentMapper;
  @Mock private AppointmentValidator appointmentValidator;
  @Mock private PermissionService permissionService;
  @Mock private AuditService auditService;
  @Mock private SessionStatusRepository sessionStatusRepository;

  @InjectMocks private AppointmentService appointmentService;

  @Test
  @DisplayName("Scenario 1: Secretary schedules an appointment and it is audited")
  void secretaryCanSchedule() {
    Long secretaryId = 10L;
    AppointmentDto dto = AppointmentDto.builder().patientId(1L).modalityTypeId(1).build();
    TherapySession session = newSession(null);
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

  @Test
  @DisplayName("Scenario 6: Secretary cancels a scheduled appointment")
  void secretaryCancelsAppointment() {
    Long secretaryId = 10L;
    TherapySession session = sessionOwnedByUser(20L);
    session.setStatus(status("SCHEDULED"));
    when(permissionService.canUpdate("appointment", secretaryId, 5L)).thenReturn(true);
    when(sessionRepository.findById(5)).thenReturn(Optional.of(session));
    when(sessionStatusRepository.findByStatusName("CANCELLED"))
        .thenReturn(Optional.of(status("CANCELLED")));
    when(sessionRepository.save(session)).thenReturn(session);

    appointmentService.cancelAppointment(5, secretaryId);

    assertThat(session.getStatus().getStatusName()).isEqualTo("CANCELLED");
    verify(auditService).log("APPOINTMENT_CANCELLED", 5L, secretaryId);
  }

  @Test
  @DisplayName("Scenario 7: A cancelled appointment cannot be cancelled again")
  void cancelledAppointmentCannotBeCancelledAgain() {
    Long secretaryId = 10L;
    TherapySession session = sessionOwnedByUser(20L);
    session.setStatus(status("CANCELLED"));
    when(permissionService.canUpdate("appointment", secretaryId, 5L)).thenReturn(true);
    when(sessionRepository.findById(5)).thenReturn(Optional.of(session));

    assertThatThrownBy(() -> appointmentService.cancelAppointment(5, secretaryId))
        .isInstanceOf(ValidationException.class);
    verify(sessionRepository, never()).save(any());
  }

  @Test
  @DisplayName("Scenario 8: Psychologist marks own appointment as done")
  void psychologistCompletesOwnAppointment() {
    Long psychologistId = 20L;
    TherapySession session = sessionOwnedByUser(psychologistId);
    session.setStatus(status("SCHEDULED"));
    session.setStartDateTime(LocalDateTime.now().minusHours(1));
    when(sessionRepository.findById(5)).thenReturn(Optional.of(session));
    when(permissionService.isPsychologist(psychologistId)).thenReturn(true);
    when(sessionStatusRepository.findByStatusName("COMPLETED"))
        .thenReturn(Optional.of(status("COMPLETED")));
    when(sessionRepository.save(session)).thenReturn(session);

    appointmentService.completeAppointment(5, psychologistId);

    assertThat(session.getStatus().getStatusName()).isEqualTo("COMPLETED");
    verify(auditService).log("APPOINTMENT_COMPLETED", 5L, psychologistId);
  }

  @Test
  @DisplayName("Scenario 9: Psychologist cannot mark another psychologist's appointment as done")
  void psychologistCannotCompleteOthersAppointment() {
    Long psychologistId = 20L;
    TherapySession session = sessionOwnedByUser(21L);
    session.setStatus(status("SCHEDULED"));
    when(sessionRepository.findById(5)).thenReturn(Optional.of(session));
    when(permissionService.isPsychologist(psychologistId)).thenReturn(true);
    when(permissionService.isCoordinator(psychologistId)).thenReturn(false);

    assertThatThrownBy(() -> appointmentService.completeAppointment(5, psychologistId))
        .isInstanceOf(PermissionDeniedException.class);
  }

  @Test
  @DisplayName("Scenario 10: A future appointment cannot be marked as done")
  void futureAppointmentCannotBeCompleted() {
    Long coordinatorId = 1L;
    TherapySession session = sessionOwnedByUser(20L);
    session.setStatus(status("SCHEDULED"));
    session.setStartDateTime(LocalDateTime.now().plusDays(1));
    when(sessionRepository.findById(5)).thenReturn(Optional.of(session));
    when(permissionService.isPsychologist(coordinatorId)).thenReturn(false);
    when(permissionService.isCoordinator(coordinatorId)).thenReturn(true);

    assertThatThrownBy(() -> appointmentService.completeAppointment(5, coordinatorId))
        .isInstanceOf(ValidationException.class)
        .hasMessageContaining("before it starts");
  }

  @Test
  @DisplayName("Scenario 11: The psychologist's busy slot blocks a new appointment")
  void psychologistOverlapIsRejected() {
    Long secretaryId = 10L;
    AppointmentDto dto = AppointmentDto.builder().patientId(1L).build();
    TherapySession session = newSession(null);
    when(permissionService.canCreate("appointment", secretaryId)).thenReturn(true);
    when(appointmentFactory.create(dto)).thenReturn(session);
    when(sessionRepository.professionalHasOverlap(7L, START, END)).thenReturn(true);

    assertThatThrownBy(() -> appointmentService.createAppointment(dto, secretaryId))
        .isInstanceOf(ValidationException.class)
        .hasMessageContaining("psychologist already has");
    verify(sessionRepository, never()).save(any());
  }

  @Test
  @DisplayName("Scenario 12: A taken room blocks a new appointment")
  void roomOverlapIsRejected() {
    Long secretaryId = 10L;
    AppointmentDto dto = AppointmentDto.builder().patientId(1L).build();
    TherapySession session = newSession(Room.builder().id(3).build());
    when(permissionService.canCreate("appointment", secretaryId)).thenReturn(true);
    when(appointmentFactory.create(dto)).thenReturn(session);
    when(sessionRepository.professionalHasOverlap(7L, START, END)).thenReturn(false);
    when(sessionRepository.patientHasOverlap(1L, START, END)).thenReturn(false);
    when(sessionRepository.roomHasOverlap(3, START, END)).thenReturn(true);

    assertThatThrownBy(() -> appointmentService.createAppointment(dto, secretaryId))
        .isInstanceOf(ValidationException.class)
        .hasMessageContaining("room");
    verify(sessionRepository, never()).save(any());
  }

  /** A session as the factory would build it: linked professional 7, patient 1, fixed slot. */
  private static TherapySession newSession(Room room) {
    Professional professional = new Professional();
    professional.setId(7L);
    Patient patient = new Patient();
    patient.setId(1L);
    TherapySession session = new TherapySession();
    session.setId(5);
    session.setProfessional(professional);
    session.setPatient(patient);
    session.setRoom(room);
    session.setStartDateTime(START);
    session.setEndDateTime(END);
    return session;
  }

  private static SessionStatus status(String name) {
    return SessionStatus.builder().statusName(name).build();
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

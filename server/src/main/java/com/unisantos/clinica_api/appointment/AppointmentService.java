package com.unisantos.clinica_api.appointment;

import com.unisantos.clinica_api.audit.AuditService;
import com.unisantos.clinica_api.common.exception.PermissionDeniedException;
import com.unisantos.clinica_api.common.exception.ResourceNotFoundException;
import com.unisantos.clinica_api.common.exception.ValidationException;
import com.unisantos.clinica_api.domain.SessionStatusRepository;
import com.unisantos.clinica_api.security.permissions.PermissionService;
import com.unisantos.clinica_api.session.SessionRepository;
import com.unisantos.clinica_api.session.TherapySession;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Scheduling rules from permissions-matrix.md section 2.4: secretary and coordinator manage the
 * general schedule; the psychologist only sees their own appointments.
 */
@Service
@Transactional
public class AppointmentService {

  private static final String RESOURCE = "appointment";
  private static final String STATUS_SCHEDULED = "SCHEDULED";
  private static final String STATUS_CANCELLED = "CANCELLED";
  private static final String STATUS_COMPLETED = "COMPLETED";

  private final SessionRepository sessionRepository;
  private final AppointmentFactory appointmentFactory;
  private final AppointmentMapper appointmentMapper;
  private final AppointmentValidator appointmentValidator;
  private final PermissionService permissionService;
  private final AuditService auditService;
  private final SessionStatusRepository sessionStatusRepository;

  public AppointmentService(
      SessionRepository sessionRepository,
      AppointmentFactory appointmentFactory,
      AppointmentMapper appointmentMapper,
      AppointmentValidator appointmentValidator,
      PermissionService permissionService,
      AuditService auditService,
      SessionStatusRepository sessionStatusRepository) {
    this.sessionRepository = sessionRepository;
    this.appointmentFactory = appointmentFactory;
    this.appointmentMapper = appointmentMapper;
    this.appointmentValidator = appointmentValidator;
    this.permissionService = permissionService;
    this.auditService = auditService;
    this.sessionStatusRepository = sessionStatusRepository;
  }

  public AppointmentDto createAppointment(AppointmentDto dto, Long currentUserId) {
    if (!permissionService.canCreate(RESOURCE, currentUserId)) {
      throw new PermissionDeniedException("User does not have permission to create appointments");
    }
    appointmentValidator.validateForCreation(dto);
    TherapySession session = appointmentFactory.create(dto);
    checkConflicts(session);
    session.setScheduledByUser(currentUserId);
    TherapySession saved = sessionRepository.save(session);
    auditService.log("APPOINTMENT_CREATED", saved.getId().longValue(), currentUserId);
    return appointmentMapper.toDto(saved);
  }

  /**
   * Creates a whole series at once (weekly, biweekly or monthly) up to the until date. Every
   * occurrence goes through the same linking and conflict rules as a single appointment; if any of
   * them fails, nothing is saved, so the series never ends up half created.
   */
  public List<AppointmentDto> createRecurringAppointments(
      RecurringAppointmentRequest request, Long currentUserId) {
    if (!permissionService.canCreate(RESOURCE, currentUserId)) {
      throw new PermissionDeniedException("User does not have permission to create appointments");
    }
    appointmentValidator.validateRecurrence(request);

    AppointmentDto first = request.getFirstAppointment();
    long durationMinutes =
        Duration.between(first.getStartDateTime(), first.getEndDateTime()).toMinutes();
    List<TherapySession> series = new ArrayList<>();
    for (int n = 0; ; n++) {
      LocalDateTime start = request.getFrequency().occurrence(first.getStartDateTime(), n);
      if (start.toLocalDate().isAfter(request.getUntil())) {
        break;
      }
      AppointmentDto occurrence =
          first.toBuilder()
              .startDateTime(start)
              .endDateTime(start.plusMinutes(durationMinutes))
              .build();
      TherapySession session = appointmentFactory.create(occurrence);
      checkConflicts(session);
      session.setRecurring(true);
      session.setScheduledByUser(currentUserId);
      series.add(session);
    }

    List<TherapySession> saved = sessionRepository.saveAll(series);
    saved.forEach(
        s -> auditService.log("APPOINTMENT_CREATED", s.getId().longValue(), currentUserId));
    return saved.stream().map(appointmentMapper::toDto).toList();
  }

  /**
   * Returns the schedule inside the window. Psychologists always get only their own appointments,
   * whatever professionalId they send; secretary and coordinator get everything, optionally
   * filtered by one professional.
   */
  @Transactional(readOnly = true)
  public List<AppointmentDto> getSchedule(
      LocalDateTime from, LocalDateTime to, Long professionalId, Long currentUserId) {
    if (!permissionService.canRead(RESOURCE, currentUserId, null)) {
      throw new PermissionDeniedException("User does not have permission to view the schedule");
    }
    appointmentValidator.validateRange(from, to);

    List<TherapySession> sessions;
    if (permissionService.isPsychologist(currentUserId)) {
      sessions = sessionRepository.findInRangeByProfessionalUserId(currentUserId, from, to);
    } else if (professionalId != null) {
      sessions = sessionRepository.findInRangeByProfessionalId(professionalId, from, to);
    } else {
      sessions = sessionRepository.findInRange(from, to);
    }
    return sessions.stream().map(appointmentMapper::toDto).toList();
  }

  @Transactional(readOnly = true)
  public AppointmentDto getAppointmentById(Integer appointmentId, Long currentUserId) {
    TherapySession session = findReadable(appointmentId, currentUserId);
    return appointmentMapper.toDto(session);
  }

  /**
   * Cancels a scheduled appointment. Secretary and coordinator only (psychologists cannot cancel
   * from the schedule). Nothing is deleted: the row stays with status CANCELLED.
   */
  public AppointmentDto cancelAppointment(Integer appointmentId, Long currentUserId) {
    if (!permissionService.canUpdate(RESOURCE, currentUserId, appointmentId.longValue())) {
      throw new PermissionDeniedException("User does not have permission to cancel appointments");
    }
    TherapySession session = findById(appointmentId);
    requireScheduled(session);
    return changeStatus(session, STATUS_CANCELLED, "APPOINTMENT_CANCELLED", currentUserId);
  }

  /**
   * Marks a scheduled appointment as done. Only the psychologist who owns it, or the coordinator,
   * and only once the appointment has started.
   */
  public AppointmentDto completeAppointment(Integer appointmentId, Long currentUserId) {
    TherapySession session = findById(appointmentId);
    boolean ownPsychologist =
        permissionService.isPsychologist(currentUserId) && isOwnedBy(session, currentUserId);
    if (!ownPsychologist && !permissionService.isCoordinator(currentUserId)) {
      throw new PermissionDeniedException(
          "Only the appointment's psychologist or a coordinator can mark it as done");
    }
    requireScheduled(session);
    if (session.getStartDateTime().isAfter(LocalDateTime.now())) {
      throw new ValidationException("An appointment cannot be marked as done before it starts");
    }
    return changeStatus(session, STATUS_COMPLETED, "APPOINTMENT_COMPLETED", currentUserId);
  }

  /**
   * Two scheduled appointments cannot overlap for the same psychologist, the same patient or the
   * same room. Cancelled and completed ones do not block the slot.
   */
  private void checkConflicts(TherapySession session) {
    LocalDateTime start = session.getStartDateTime();
    LocalDateTime end = session.getEndDateTime();
    if (sessionRepository.professionalHasOverlap(session.getProfessional().getId(), start, end)) {
      throw new ValidationException("The psychologist already has an appointment at " + start);
    }
    if (sessionRepository.patientHasOverlap(session.getPatient().getId(), start, end)) {
      throw new ValidationException("The patient already has an appointment at " + start);
    }
    if (session.getRoom() != null
        && sessionRepository.roomHasOverlap(session.getRoom().getId(), start, end)) {
      throw new ValidationException("The room is already taken at " + start);
    }
  }

  private AppointmentDto changeStatus(
      TherapySession session, String statusName, String auditAction, Long currentUserId) {
    session.setStatus(
        sessionStatusRepository
            .findByStatusName(statusName)
            .orElseThrow(
                () -> new ResourceNotFoundException("SessionStatus " + statusName + " not found")));
    TherapySession saved = sessionRepository.save(session);
    auditService.log(auditAction, saved.getId().longValue(), currentUserId);
    return appointmentMapper.toDto(saved);
  }

  private void requireScheduled(TherapySession session) {
    if (session.getStatus() == null
        || !STATUS_SCHEDULED.equals(session.getStatus().getStatusName())) {
      throw new ValidationException("Only scheduled appointments can be changed");
    }
  }

  private TherapySession findById(Integer appointmentId) {
    return sessionRepository
        .findById(appointmentId)
        .orElseThrow(
            () -> new ResourceNotFoundException("Appointment not found with id: " + appointmentId));
  }

  private TherapySession findReadable(Integer appointmentId, Long currentUserId) {
    if (!permissionService.canRead(RESOURCE, currentUserId, appointmentId.longValue())) {
      throw new PermissionDeniedException("User does not have permission to view appointments");
    }
    TherapySession session = findById(appointmentId);
    if (permissionService.isPsychologist(currentUserId) && !isOwnedBy(session, currentUserId)) {
      throw new PermissionDeniedException("Psychologists can only view their own appointments");
    }
    return session;
  }

  private boolean isOwnedBy(TherapySession session, Long userId) {
    return session.getProfessional() != null
        && session.getProfessional().getUser() != null
        && userId.equals(session.getProfessional().getUser().getId());
  }
}

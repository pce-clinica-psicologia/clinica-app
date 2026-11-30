package com.unisantos.clinica_api.appointment;

import com.unisantos.clinica_api.audit.AuditService;
import com.unisantos.clinica_api.common.exception.PermissionDeniedException;
import com.unisantos.clinica_api.common.exception.ResourceNotFoundException;
import com.unisantos.clinica_api.security.permissions.PermissionService;
import com.unisantos.clinica_api.session.SessionRepository;
import com.unisantos.clinica_api.session.TherapySession;
import java.time.LocalDateTime;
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

  private final SessionRepository sessionRepository;
  private final AppointmentFactory appointmentFactory;
  private final AppointmentMapper appointmentMapper;
  private final AppointmentValidator appointmentValidator;
  private final PermissionService permissionService;
  private final AuditService auditService;

  public AppointmentService(
      SessionRepository sessionRepository,
      AppointmentFactory appointmentFactory,
      AppointmentMapper appointmentMapper,
      AppointmentValidator appointmentValidator,
      PermissionService permissionService,
      AuditService auditService) {
    this.sessionRepository = sessionRepository;
    this.appointmentFactory = appointmentFactory;
    this.appointmentMapper = appointmentMapper;
    this.appointmentValidator = appointmentValidator;
    this.permissionService = permissionService;
    this.auditService = auditService;
  }

  public AppointmentDto createAppointment(AppointmentDto dto, Long currentUserId) {
    if (!permissionService.canCreate(RESOURCE, currentUserId)) {
      throw new PermissionDeniedException("User does not have permission to create appointments");
    }
    appointmentValidator.validateForCreation(dto);
    TherapySession session = appointmentFactory.create(dto);
    session.setScheduledByUser(currentUserId);
    TherapySession saved = sessionRepository.save(session);
    auditService.log("APPOINTMENT_CREATED", saved.getId().longValue(), currentUserId);
    return appointmentMapper.toDto(saved);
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

  private TherapySession findReadable(Integer appointmentId, Long currentUserId) {
    if (!permissionService.canRead(RESOURCE, currentUserId, appointmentId.longValue())) {
      throw new PermissionDeniedException("User does not have permission to view appointments");
    }
    TherapySession session =
        sessionRepository
            .findById(appointmentId)
            .orElseThrow(
                () ->
                    new ResourceNotFoundException(
                        "Appointment not found with id: " + appointmentId));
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

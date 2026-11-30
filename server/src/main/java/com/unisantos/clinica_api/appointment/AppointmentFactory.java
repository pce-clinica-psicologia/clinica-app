package com.unisantos.clinica_api.appointment;

import com.unisantos.clinica_api.common.exception.ResourceNotFoundException;
import com.unisantos.clinica_api.common.exception.ValidationException;
import com.unisantos.clinica_api.common.factory.EntityFactory;
import com.unisantos.clinica_api.domain.ModalityType;
import com.unisantos.clinica_api.domain.ModalityTypeRepository;
import com.unisantos.clinica_api.domain.Room;
import com.unisantos.clinica_api.domain.RoomRepository;
import com.unisantos.clinica_api.domain.SessionStatusRepository;
import com.unisantos.clinica_api.patient.Patient;
import com.unisantos.clinica_api.patient.PatientRepository;
import com.unisantos.clinica_api.session.TherapySession;
import org.springframework.stereotype.Component;

/**
 * Builds a new scheduled session from an appointment request.
 *
 * <p>Linking rule (vinculacao): an appointment is always with the psychologist linked to the
 * patient. The professional is taken from the patient, never chosen freely, so the schedule cannot
 * drift away from who is responsible for the case.
 */
@Component
public class AppointmentFactory implements EntityFactory<TherapySession, AppointmentDto> {

  static final String STATUS_SCHEDULED = "SCHEDULED";
  static final String PATIENT_ACTIVE = "ACTIVE";
  static final String MODALITY_ONLINE = "ONLINE";

  private final PatientRepository patientRepository;
  private final ModalityTypeRepository modalityTypeRepository;
  private final RoomRepository roomRepository;
  private final SessionStatusRepository sessionStatusRepository;

  public AppointmentFactory(
      PatientRepository patientRepository,
      ModalityTypeRepository modalityTypeRepository,
      RoomRepository roomRepository,
      SessionStatusRepository sessionStatusRepository) {
    this.patientRepository = patientRepository;
    this.modalityTypeRepository = modalityTypeRepository;
    this.roomRepository = roomRepository;
    this.sessionStatusRepository = sessionStatusRepository;
  }

  @Override
  public TherapySession create(AppointmentDto dto) {
    Patient patient =
        patientRepository
            .findById(dto.getPatientId())
            .orElseThrow(
                () ->
                    new ResourceNotFoundException(
                        "Patient not found with id: " + dto.getPatientId()));
    checkPatientCanBeScheduled(patient, dto.getProfessionalId());

    ModalityType modality =
        modalityTypeRepository
            .findById(dto.getModalityTypeId())
            .orElseThrow(
                () ->
                    new ValidationException("Invalid modalityTypeId: " + dto.getModalityTypeId()));

    TherapySession session = new TherapySession();
    session.setPatient(patient);
    session.setProfessional(patient.getProfessional());
    session.setModalityType(modality);
    session.setRoom(resolveRoom(dto.getRoomId(), modality));
    session.setStatus(
        sessionStatusRepository
            .findByStatusName(STATUS_SCHEDULED)
            .orElseThrow(() -> new ResourceNotFoundException("SessionStatus SCHEDULED not found")));
    session.setStartDateTime(dto.getStartDateTime());
    session.setEndDateTime(dto.getEndDateTime());
    session.setRecurring(false);
    return session;
  }

  private void checkPatientCanBeScheduled(Patient patient, Long requestedProfessionalId) {
    if (patient.getStatus() == null
        || !PATIENT_ACTIVE.equals(patient.getStatus().getStatusName())) {
      throw new ValidationException("Only active patients can be scheduled");
    }
    if (patient.getProfessionalId() == null) {
      throw new ValidationException(
          "Patient has no linked psychologist — link one before scheduling");
    }
    if (requestedProfessionalId != null
        && !requestedProfessionalId.equals(patient.getProfessionalId())) {
      throw new ValidationException(
          "Appointments must be with the psychologist linked to the patient");
    }
  }

  private Room resolveRoom(Integer roomId, ModalityType modality) {
    if (roomId == null) {
      return null;
    }
    if (MODALITY_ONLINE.equals(modality.getModalityName())) {
      throw new ValidationException("Online appointments do not take a room");
    }
    Room room =
        roomRepository
            .findById(roomId)
            .orElseThrow(() -> new ValidationException("Invalid roomId: " + roomId));
    if (!room.isActive()) {
      throw new ValidationException("Room is not active: " + room.getRoomName());
    }
    return room;
  }
}

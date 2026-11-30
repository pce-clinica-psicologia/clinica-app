package com.unisantos.clinica_api.appointment;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import com.unisantos.clinica_api.common.exception.ValidationException;
import com.unisantos.clinica_api.domain.ModalityType;
import com.unisantos.clinica_api.domain.ModalityTypeRepository;
import com.unisantos.clinica_api.domain.PatientStatus;
import com.unisantos.clinica_api.domain.RoomRepository;
import com.unisantos.clinica_api.domain.SessionStatus;
import com.unisantos.clinica_api.domain.SessionStatusRepository;
import com.unisantos.clinica_api.patient.Patient;
import com.unisantos.clinica_api.patient.PatientRepository;
import com.unisantos.clinica_api.professional.Professional;
import com.unisantos.clinica_api.session.TherapySession;
import java.time.LocalDateTime;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * Linking rule (vinculacao): an appointment is always with the patient's linked psychologist.
 *
 * <p>Scenarios: 1. The professional comes from the patient's link 2. Patient without a linked
 * psychologist cannot be scheduled 3. A different professional than the linked one is rejected 4.
 * Inactive patient cannot be scheduled 5. Online appointment cannot take a room
 */
@ExtendWith(MockitoExtension.class)
class AppointmentFactoryTest {

  private static final LocalDateTime START = LocalDateTime.of(2030, 3, 4, 14, 0);
  private static final LocalDateTime END = START.plusMinutes(50);

  @Mock private PatientRepository patientRepository;
  @Mock private ModalityTypeRepository modalityTypeRepository;
  @Mock private RoomRepository roomRepository;
  @Mock private SessionStatusRepository sessionStatusRepository;

  @InjectMocks private AppointmentFactory appointmentFactory;

  @Test
  @DisplayName("Scenario 1: The professional is the one linked to the patient")
  void professionalComesFromPatientLink() {
    Patient patient = patient("ACTIVE", 7L);
    when(patientRepository.findById(1L)).thenReturn(Optional.of(patient));
    when(modalityTypeRepository.findById(1)).thenReturn(Optional.of(modality(1, "IN_PERSON")));
    when(sessionStatusRepository.findByStatusName("SCHEDULED"))
        .thenReturn(Optional.of(SessionStatus.builder().id(1).statusName("SCHEDULED").build()));

    TherapySession session = appointmentFactory.create(request(null));

    assertThat(session.getProfessional().getId()).isEqualTo(7L);
    assertThat(session.getStatus().getStatusName()).isEqualTo("SCHEDULED");
    assertThat(session.getRoom()).isNull();
  }

  @Test
  @DisplayName("Scenario 2: Patient without a linked psychologist cannot be scheduled")
  void patientWithoutLinkIsRejected() {
    when(patientRepository.findById(1L)).thenReturn(Optional.of(patient("ACTIVE", null)));

    assertThatThrownBy(() -> appointmentFactory.create(request(null)))
        .isInstanceOf(ValidationException.class)
        .hasMessageContaining("no linked psychologist");
  }

  @Test
  @DisplayName("Scenario 3: A professional other than the linked one is rejected")
  void otherProfessionalIsRejected() {
    when(patientRepository.findById(1L)).thenReturn(Optional.of(patient("ACTIVE", 7L)));

    assertThatThrownBy(() -> appointmentFactory.create(request(8L)))
        .isInstanceOf(ValidationException.class)
        .hasMessageContaining("linked to the patient");
  }

  @Test
  @DisplayName("Scenario 4: Inactive patient cannot be scheduled")
  void inactivePatientIsRejected() {
    when(patientRepository.findById(1L)).thenReturn(Optional.of(patient("DEACTIVATED", 7L)));

    assertThatThrownBy(() -> appointmentFactory.create(request(null)))
        .isInstanceOf(ValidationException.class)
        .hasMessageContaining("active");
  }

  @Test
  @DisplayName("Scenario 5: Online appointment cannot take a room")
  void onlineAppointmentWithRoomIsRejected() {
    when(patientRepository.findById(1L)).thenReturn(Optional.of(patient("ACTIVE", 7L)));
    when(modalityTypeRepository.findById(2)).thenReturn(Optional.of(modality(2, "ONLINE")));
    AppointmentDto dto = request(null);
    dto.setModalityTypeId(2);
    dto.setRoomId(3);

    assertThatThrownBy(() -> appointmentFactory.create(dto))
        .isInstanceOf(ValidationException.class)
        .hasMessageContaining("room");
  }

  private static AppointmentDto request(Long professionalId) {
    return AppointmentDto.builder()
        .patientId(1L)
        .professionalId(professionalId)
        .modalityTypeId(1)
        .startDateTime(START)
        .endDateTime(END)
        .build();
  }

  private static Patient patient(String status, Long professionalId) {
    Patient patient = new Patient();
    patient.setId(1L);
    patient.setStatus(PatientStatus.builder().statusName(status).build());
    patient.setProfessionalId(professionalId);
    if (professionalId != null) {
      Professional professional = new Professional();
      professional.setId(professionalId);
      patient.setProfessional(professional);
    }
    return patient;
  }

  private static ModalityType modality(Integer id, String name) {
    return ModalityType.builder().id(id).modalityName(name).build();
  }
}

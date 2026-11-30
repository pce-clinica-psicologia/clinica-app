package com.unisantos.clinica_api.session;

import com.unisantos.clinica_api.domain.ModalityType;
import com.unisantos.clinica_api.domain.Room;
import com.unisantos.clinica_api.domain.SessionStatus;
import com.unisantos.clinica_api.patient.Patient;
import com.unisantos.clinica_api.professional.Professional;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/**
 * A scheduled slot between one professional and one patient. There is no separate Appointment
 * table: the appointment module (scheduling) and the session module (clinical follow-up) both work
 * on this row.
 */
@Entity
@Table(name = "Therapy_Session")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TherapySession {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  @Column(name = "id_session")
  private Integer id;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "id_professional", nullable = false)
  private Professional professional;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "id_patient", nullable = false)
  private Patient patient;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "id_modality_type", nullable = false)
  private ModalityType modalityType;

  /** Null for online sessions. */
  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "id_room")
  private Room room;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "id_session_status", nullable = false)
  private SessionStatus status;

  @Column(name = "start_datetime", nullable = false)
  private LocalDateTime startDateTime;

  @Column(name = "end_datetime", nullable = false)
  private LocalDateTime endDateTime;

  @Column(name = "is_recurring", nullable = false)
  private boolean recurring;

  @Column(name = "virtual_room_token", columnDefinition = "VARBINARY(64)")
  private byte[] virtualRoomToken;

  @Column(name = "virtual_room_expires")
  private LocalDateTime virtualRoomExpires;

  @JdbcTypeCode(SqlTypes.INTEGER)
  @Column(name = "scheduled_by_user", nullable = false)
  private Long scheduledByUser;

  @Column(name = "no_show_processed_at")
  private LocalDateTime noShowProcessedAt;
}

package com.unisantos.clinica_api.session;

import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface SessionRepository extends JpaRepository<TherapySession, Integer> {

  /** Every session that overlaps the [from, to) window, for the general schedule. */
  @Query(
      "SELECT s FROM TherapySession s"
          + " WHERE s.startDateTime < :to AND s.endDateTime > :from"
          + " ORDER BY s.startDateTime")
  List<TherapySession> findInRange(
      @Param("from") LocalDateTime from, @Param("to") LocalDateTime to);

  /** Same window, filtered by one professional (general schedule with a filter applied). */
  @Query(
      "SELECT s FROM TherapySession s"
          + " WHERE s.professional.id = :professionalId"
          + " AND s.startDateTime < :to AND s.endDateTime > :from"
          + " ORDER BY s.startDateTime")
  List<TherapySession> findInRangeByProfessionalId(
      @Param("professionalId") Long professionalId,
      @Param("from") LocalDateTime from,
      @Param("to") LocalDateTime to);

  /** Same window, only the sessions of the logged-in psychologist (own schedule). */
  @Query(
      "SELECT s FROM TherapySession s"
          + " WHERE s.professional.user.id = :userId"
          + " AND s.startDateTime < :to AND s.endDateTime > :from"
          + " ORDER BY s.startDateTime")
  List<TherapySession> findInRangeByProfessionalUserId(
      @Param("userId") Long userId,
      @Param("from") LocalDateTime from,
      @Param("to") LocalDateTime to);

  /** True when the professional already has a SCHEDULED session overlapping [start, end). */
  @Query(
      "SELECT CASE WHEN COUNT(s) > 0 THEN TRUE ELSE FALSE END FROM TherapySession s"
          + " WHERE s.professional.id = :professionalId"
          + " AND s.status.statusName = 'SCHEDULED'"
          + " AND s.startDateTime < :end AND s.endDateTime > :start")
  boolean professionalHasOverlap(
      @Param("professionalId") Long professionalId,
      @Param("start") LocalDateTime start,
      @Param("end") LocalDateTime end);

  /** True when the patient already has a SCHEDULED session overlapping [start, end). */
  @Query(
      "SELECT CASE WHEN COUNT(s) > 0 THEN TRUE ELSE FALSE END FROM TherapySession s"
          + " WHERE s.patient.id = :patientId"
          + " AND s.status.statusName = 'SCHEDULED'"
          + " AND s.startDateTime < :end AND s.endDateTime > :start")
  boolean patientHasOverlap(
      @Param("patientId") Long patientId,
      @Param("start") LocalDateTime start,
      @Param("end") LocalDateTime end);

  /** True when the room is already taken by a SCHEDULED session overlapping [start, end). */
  @Query(
      "SELECT CASE WHEN COUNT(s) > 0 THEN TRUE ELSE FALSE END FROM TherapySession s"
          + " WHERE s.room.id = :roomId"
          + " AND s.status.statusName = 'SCHEDULED'"
          + " AND s.startDateTime < :end AND s.endDateTime > :start")
  boolean roomHasOverlap(
      @Param("roomId") Integer roomId,
      @Param("start") LocalDateTime start,
      @Param("end") LocalDateTime end);

  /** Every session of one patient, oldest first — the session history in the medical record. */
  @Query("SELECT s FROM TherapySession s WHERE s.patient.id = :patientId ORDER BY s.startDateTime")
  List<TherapySession> findByPatientId(@Param("patientId") Long patientId);
}

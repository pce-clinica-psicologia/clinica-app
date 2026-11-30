package com.unisantos.clinica_api.triage;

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
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * First clinical contact with the patient. One triage per patient (id_patient is UNIQUE).
 *
 * <p>Zero-Trust: the text fields arrive already encrypted by the client and are stored as opaque
 * BLOBs — the server never reads them.
 */
@Entity
@Table(name = "Triage")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Triage {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  @Column(name = "id_triage")
  private Integer id;

  @OneToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "id_patient", nullable = false, unique = true, updatable = false)
  private Patient patient;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "id_professional", nullable = false, updatable = false)
  private Professional professional;

  @Column(name = "triage_date", nullable = false, updatable = false)
  private LocalDateTime triageDate;

  @Column(name = "initial_complaint", columnDefinition = "BLOB", nullable = false)
  private byte[] initialComplaint;

  @Column(name = "referral_recommendation", columnDefinition = "BLOB")
  private byte[] referralRecommendation;

  @Column(name = "notes", columnDefinition = "BLOB")
  private byte[] notes;
}

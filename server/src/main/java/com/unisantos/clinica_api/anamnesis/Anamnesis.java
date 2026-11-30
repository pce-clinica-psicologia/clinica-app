package com.unisantos.clinica_api.anamnesis;

import com.unisantos.clinica_api.patient.Patient;
import com.unisantos.clinica_api.professional.Professional;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Opening of the patient's medical record, written after the triage. One per patient (id_patient is
 * UNIQUE).
 *
 * <p>Zero-Trust: the text fields arrive already encrypted by the client and are stored as opaque
 * BLOBs — the server never reads them.
 */
@Entity
@Table(name = "Anamnesis")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Anamnesis {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  @Column(name = "id_anamnesis")
  private Integer id;

  @OneToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "id_patient", nullable = false, unique = true, updatable = false)
  private Patient patient;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "id_professional", nullable = false, updatable = false)
  private Professional professional;

  @Column(name = "opening_date", nullable = false, updatable = false)
  private LocalDateTime openingDate;

  @Column(name = "family_history", columnDefinition = "BLOB")
  private byte[] familyHistory;

  @Column(name = "diagnostic_hypothesis", columnDefinition = "BLOB")
  private byte[] diagnosticHypothesis;

  @Column(name = "general_notes", columnDefinition = "BLOB")
  private byte[] generalNotes;

  @Column(name = "treatment_plan", columnDefinition = "BLOB")
  private byte[] treatmentPlan;

  @Column(name = "referrals", columnDefinition = "BLOB")
  private byte[] referrals;

  /** Complaints ticked from the Anamnesis_Complaints catalog. */
  @OneToMany(mappedBy = "anamnesis", cascade = CascadeType.ALL, orphanRemoval = true)
  private List<AnamnesisComplaint> complaints;

  /** Emotions ticked from the Anamnesis_Emotions catalog. */
  @OneToMany(mappedBy = "anamnesis", cascade = CascadeType.ALL, orphanRemoval = true)
  private List<AnamnesisEmotion> emotions;
}

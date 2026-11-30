package com.unisantos.clinica_api.medicalrecord;

import com.unisantos.clinica_api.anamnesis.AnamnesisMapper;
import com.unisantos.clinica_api.anamnesis.AnamnesisRepository;
import com.unisantos.clinica_api.appointment.AppointmentMapper;
import com.unisantos.clinica_api.audit.AuditService;
import com.unisantos.clinica_api.common.exception.PermissionDeniedException;
import com.unisantos.clinica_api.common.exception.ResourceNotFoundException;
import com.unisantos.clinica_api.patient.Patient;
import com.unisantos.clinica_api.patient.PatientRepository;
import com.unisantos.clinica_api.security.permissions.ClinicalAccessService;
import com.unisantos.clinica_api.security.permissions.PermissionService;
import com.unisantos.clinica_api.session.SessionRepository;
import com.unisantos.clinica_api.triage.TriageMapper;
import com.unisantos.clinica_api.triage.TriageRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Medical record rules from permissions-matrix.md section 2.9: the linked psychologist and the
 * coordinator see everything; the secretary sees only the administrative part (status, linked
 * psychologist, session dates), never clinical content.
 */
@Service
@Transactional
public class MedicalRecordService {

  private final PatientRepository patientRepository;
  private final TriageRepository triageRepository;
  private final AnamnesisRepository anamnesisRepository;
  private final SessionRepository sessionRepository;
  private final TriageMapper triageMapper;
  private final AnamnesisMapper anamnesisMapper;
  private final AppointmentMapper appointmentMapper;
  private final PermissionService permissionService;
  private final ClinicalAccessService clinicalAccessService;
  private final AuditService auditService;

  public MedicalRecordService(
      PatientRepository patientRepository,
      TriageRepository triageRepository,
      AnamnesisRepository anamnesisRepository,
      SessionRepository sessionRepository,
      TriageMapper triageMapper,
      AnamnesisMapper anamnesisMapper,
      AppointmentMapper appointmentMapper,
      PermissionService permissionService,
      ClinicalAccessService clinicalAccessService,
      AuditService auditService) {
    this.patientRepository = patientRepository;
    this.triageRepository = triageRepository;
    this.anamnesisRepository = anamnesisRepository;
    this.sessionRepository = sessionRepository;
    this.triageMapper = triageMapper;
    this.anamnesisMapper = anamnesisMapper;
    this.appointmentMapper = appointmentMapper;
    this.permissionService = permissionService;
    this.clinicalAccessService = clinicalAccessService;
    this.auditService = auditService;
  }

  /**
   * Assembles the record. Opening the full (clinical) record is written to the audit log, so the
   * clinic can always answer who looked at a patient's record and when.
   */
  public MedicalRecordDto getMedicalRecord(Long patientId, Long currentUserId) {
    Patient patient =
        patientRepository
            .findById(patientId)
            .orElseThrow(
                () -> new ResourceNotFoundException("Patient not found with id: " + patientId));

    boolean clinical = clinicalAccessService.canAccessPatient(patient, currentUserId);
    if (!clinical && !permissionService.isSecretary(currentUserId)) {
      throw new PermissionDeniedException(
          "Only the patient's psychologist, a coordinator or the secretary can open this record");
    }

    MedicalRecordDto.MedicalRecordDtoBuilder record =
        MedicalRecordDto.builder()
            .patientId(patient.getId())
            .professionalId(patient.getProfessionalId())
            .patientStatus(patient.getStatus() != null ? patient.getStatus().getStatusName() : null)
            .clinicalContentIncluded(clinical)
            .sessions(
                sessionRepository.findByPatientId(patientId).stream()
                    .map(appointmentMapper::toDto)
                    .toList());

    if (clinical) {
      record
          .triage(triageRepository.findByPatientId(patientId).map(triageMapper::toDto).orElse(null))
          .anamnesis(
              anamnesisRepository
                  .findByPatientId(patientId)
                  .map(anamnesisMapper::toDto)
                  .orElse(null));
      auditService.log("PATIENT_RECORD_VIEWED", patientId, currentUserId);
    }
    return record.build();
  }
}

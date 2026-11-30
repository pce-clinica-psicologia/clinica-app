package com.unisantos.clinica_api.triage;

import com.unisantos.clinica_api.audit.AuditService;
import com.unisantos.clinica_api.common.exception.PermissionDeniedException;
import com.unisantos.clinica_api.common.exception.ResourceNotFoundException;
import com.unisantos.clinica_api.common.exception.ValidationException;
import com.unisantos.clinica_api.patient.Patient;
import com.unisantos.clinica_api.patient.PatientRepository;
import com.unisantos.clinica_api.security.permissions.ClinicalAccessService;
import com.unisantos.clinica_api.security.permissions.PermissionService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Triage rules from permissions-matrix.md section 2.6: the psychologist creates, edits and views
 * the triage of their own linked patients, the coordinator of any patient, the secretary never.
 * There is no delete (CFP/LGPD retention).
 */
@Service
@Transactional
public class TriageService {

  private static final String RESOURCE = "triage";

  private final TriageRepository triageRepository;
  private final TriageFactory triageFactory;
  private final TriageMapper triageMapper;
  private final TriageValidator triageValidator;
  private final PatientRepository patientRepository;
  private final PermissionService permissionService;
  private final ClinicalAccessService clinicalAccessService;
  private final AuditService auditService;

  public TriageService(
      TriageRepository triageRepository,
      TriageFactory triageFactory,
      TriageMapper triageMapper,
      TriageValidator triageValidator,
      PatientRepository patientRepository,
      PermissionService permissionService,
      ClinicalAccessService clinicalAccessService,
      AuditService auditService) {
    this.triageRepository = triageRepository;
    this.triageFactory = triageFactory;
    this.triageMapper = triageMapper;
    this.triageValidator = triageValidator;
    this.patientRepository = patientRepository;
    this.permissionService = permissionService;
    this.clinicalAccessService = clinicalAccessService;
    this.auditService = auditService;
  }

  public TriageDto createTriage(TriageDto dto, Long currentUserId) {
    if (!permissionService.canCreate(RESOURCE, currentUserId)) {
      throw new PermissionDeniedException("User does not have permission to create triages");
    }
    triageValidator.validateForCreation(dto);
    Patient patient = findPatient(dto.getPatientId());
    clinicalAccessService.requireAccessToPatient(patient, currentUserId);
    if (triageRepository.existsByPatientId(patient.getId())) {
      throw new ValidationException("This patient already has a triage — edit the existing one");
    }
    Triage saved = triageRepository.save(triageFactory.create(dto, patient));
    auditService.log("TRIAGE_CREATED", saved.getId().longValue(), currentUserId);
    return triageMapper.toDto(saved);
  }

  public TriageDto updateTriage(Integer triageId, TriageDto dto, Long currentUserId) {
    if (!permissionService.canUpdate(RESOURCE, currentUserId, triageId.longValue())) {
      throw new PermissionDeniedException("User does not have permission to edit triages");
    }
    triageValidator.validateForUpdate(dto);
    Triage triage = findTriage(triageId);
    clinicalAccessService.requireAccessToPatient(triage.getPatient(), currentUserId);
    Triage saved = triageRepository.save(triageFactory.update(triage, dto));
    auditService.log("TRIAGE_UPDATED", saved.getId().longValue(), currentUserId);
    return triageMapper.toDto(saved);
  }

  @Transactional(readOnly = true)
  public TriageDto getTriage(Integer triageId, Long currentUserId) {
    requireRead(currentUserId);
    Triage triage = findTriage(triageId);
    clinicalAccessService.requireAccessToPatient(triage.getPatient(), currentUserId);
    return triageMapper.toDto(triage);
  }

  @Transactional(readOnly = true)
  public TriageDto getTriageByPatient(Long patientId, Long currentUserId) {
    requireRead(currentUserId);
    Patient patient = findPatient(patientId);
    clinicalAccessService.requireAccessToPatient(patient, currentUserId);
    return triageRepository
        .findByPatientId(patientId)
        .map(triageMapper::toDto)
        .orElseThrow(
            () -> new ResourceNotFoundException("No triage found for patient id: " + patientId));
  }

  /** Coordinator sees every triage; psychologist only those of their linked patients. */
  @Transactional(readOnly = true)
  public Page<TriageDto> getTriages(Long currentUserId, Pageable pageable) {
    requireRead(currentUserId);
    Page<Triage> triages =
        permissionService.isPsychologist(currentUserId)
            ? triageRepository.findByLinkedProfessionalUserId(currentUserId, pageable)
            : triageRepository.findAll(pageable);
    return triages.map(triageMapper::toDto);
  }

  private void requireRead(Long currentUserId) {
    if (!permissionService.canRead(RESOURCE, currentUserId, null)) {
      throw new PermissionDeniedException("User does not have permission to view triages");
    }
  }

  private Patient findPatient(Long patientId) {
    return patientRepository
        .findById(patientId)
        .orElseThrow(
            () -> new ResourceNotFoundException("Patient not found with id: " + patientId));
  }

  private Triage findTriage(Integer triageId) {
    return triageRepository
        .findById(triageId)
        .orElseThrow(() -> new ResourceNotFoundException("Triage not found with id: " + triageId));
  }
}

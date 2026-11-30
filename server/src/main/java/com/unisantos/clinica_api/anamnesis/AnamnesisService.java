package com.unisantos.clinica_api.anamnesis;

import com.unisantos.clinica_api.audit.AuditService;
import com.unisantos.clinica_api.common.exception.PermissionDeniedException;
import com.unisantos.clinica_api.common.exception.ResourceNotFoundException;
import com.unisantos.clinica_api.common.exception.ValidationException;
import com.unisantos.clinica_api.patient.Patient;
import com.unisantos.clinica_api.patient.PatientRepository;
import com.unisantos.clinica_api.security.permissions.ClinicalAccessService;
import com.unisantos.clinica_api.security.permissions.PermissionService;
import com.unisantos.clinica_api.triage.TriageRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Anamnesis rules from permissions-matrix.md section 2.7: same access as the triage (linked
 * psychologist or coordinator, never the secretary) and no delete.
 */
@Service
@Transactional
public class AnamnesisService {

  private static final String RESOURCE = "anamnesis";

  private final AnamnesisRepository anamnesisRepository;
  private final AnamnesisFactory anamnesisFactory;
  private final AnamnesisMapper anamnesisMapper;
  private final AnamnesisValidator anamnesisValidator;
  private final PatientRepository patientRepository;
  private final TriageRepository triageRepository;
  private final PermissionService permissionService;
  private final ClinicalAccessService clinicalAccessService;
  private final AuditService auditService;

  public AnamnesisService(
      AnamnesisRepository anamnesisRepository,
      AnamnesisFactory anamnesisFactory,
      AnamnesisMapper anamnesisMapper,
      AnamnesisValidator anamnesisValidator,
      PatientRepository patientRepository,
      TriageRepository triageRepository,
      PermissionService permissionService,
      ClinicalAccessService clinicalAccessService,
      AuditService auditService) {
    this.anamnesisRepository = anamnesisRepository;
    this.anamnesisFactory = anamnesisFactory;
    this.anamnesisMapper = anamnesisMapper;
    this.anamnesisValidator = anamnesisValidator;
    this.patientRepository = patientRepository;
    this.triageRepository = triageRepository;
    this.permissionService = permissionService;
    this.clinicalAccessService = clinicalAccessService;
    this.auditService = auditService;
  }

  /**
   * Opens the medical record. The clinic's flow is triage first, record after, so a patient who was
   * never triaged cannot have an anamnesis yet.
   */
  public AnamnesisDto createAnamnesis(AnamnesisDto dto, Long currentUserId) {
    if (!permissionService.canCreate(RESOURCE, currentUserId)) {
      throw new PermissionDeniedException("User does not have permission to create anamneses");
    }
    anamnesisValidator.validateForCreation(dto);
    Patient patient = findPatient(dto.getPatientId());
    clinicalAccessService.requireAccessToPatient(patient, currentUserId);
    if (!triageRepository.existsByPatientId(patient.getId())) {
      throw new ValidationException("The patient must be triaged before the anamnesis");
    }
    if (anamnesisRepository.existsByPatientId(patient.getId())) {
      throw new ValidationException(
          "This patient already has an anamnesis — edit the existing one");
    }
    Anamnesis saved = anamnesisRepository.save(anamnesisFactory.create(dto, patient));
    auditService.log("ANAMNESIS_CREATED", saved.getId().longValue(), currentUserId);
    return anamnesisMapper.toDto(saved);
  }

  public AnamnesisDto updateAnamnesis(Integer anamnesisId, AnamnesisDto dto, Long currentUserId) {
    if (!permissionService.canUpdate(RESOURCE, currentUserId, anamnesisId.longValue())) {
      throw new PermissionDeniedException("User does not have permission to edit anamneses");
    }
    Anamnesis anamnesis = findAnamnesis(anamnesisId);
    clinicalAccessService.requireAccessToPatient(anamnesis.getPatient(), currentUserId);
    Anamnesis saved = anamnesisRepository.save(anamnesisFactory.update(anamnesis, dto));
    auditService.log("ANAMNESIS_UPDATED", saved.getId().longValue(), currentUserId);
    return anamnesisMapper.toDto(saved);
  }

  @Transactional(readOnly = true)
  public AnamnesisDto getAnamnesis(Integer anamnesisId, Long currentUserId) {
    requireRead(currentUserId);
    Anamnesis anamnesis = findAnamnesis(anamnesisId);
    clinicalAccessService.requireAccessToPatient(anamnesis.getPatient(), currentUserId);
    return anamnesisMapper.toDto(anamnesis);
  }

  @Transactional(readOnly = true)
  public AnamnesisDto getAnamnesisByPatient(Long patientId, Long currentUserId) {
    requireRead(currentUserId);
    Patient patient = findPatient(patientId);
    clinicalAccessService.requireAccessToPatient(patient, currentUserId);
    return anamnesisRepository
        .findByPatientId(patientId)
        .map(anamnesisMapper::toDto)
        .orElseThrow(
            () -> new ResourceNotFoundException("No anamnesis found for patient id: " + patientId));
  }

  /** Coordinator sees every anamnesis; psychologist only those of their linked patients. */
  @Transactional(readOnly = true)
  public Page<AnamnesisDto> getAnamneses(Long currentUserId, Pageable pageable) {
    requireRead(currentUserId);
    Page<Anamnesis> anamneses =
        permissionService.isPsychologist(currentUserId)
            ? anamnesisRepository.findByLinkedProfessionalUserId(currentUserId, pageable)
            : anamnesisRepository.findAll(pageable);
    return anamneses.map(anamnesisMapper::toDto);
  }

  private void requireRead(Long currentUserId) {
    if (!permissionService.canRead(RESOURCE, currentUserId, null)) {
      throw new PermissionDeniedException("User does not have permission to view anamneses");
    }
  }

  private Patient findPatient(Long patientId) {
    return patientRepository
        .findById(patientId)
        .orElseThrow(
            () -> new ResourceNotFoundException("Patient not found with id: " + patientId));
  }

  private Anamnesis findAnamnesis(Integer anamnesisId) {
    return anamnesisRepository
        .findById(anamnesisId)
        .orElseThrow(
            () -> new ResourceNotFoundException("Anamnesis not found with id: " + anamnesisId));
  }
}

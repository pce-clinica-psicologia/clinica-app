package com.unisantos.clinica_api.anamnesis;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

/** Catalog of complaints that can be ticked on an anamnesis. */
@Repository
public interface AnamnesisComplaintsRepository
    extends JpaRepository<AnamnesisComplaints, Integer> {}

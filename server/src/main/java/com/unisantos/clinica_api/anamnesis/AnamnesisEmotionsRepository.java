package com.unisantos.clinica_api.anamnesis;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

/** Catalog of emotions that can be ticked on an anamnesis. */
@Repository
public interface AnamnesisEmotionsRepository extends JpaRepository<AnamnesisEmotions, Integer> {}

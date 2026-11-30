package com.unisantos.clinica_api.domain;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface SessionStatusRepository extends JpaRepository<SessionStatus, Integer> {

  Optional<SessionStatus> findByStatusName(String statusName);
}

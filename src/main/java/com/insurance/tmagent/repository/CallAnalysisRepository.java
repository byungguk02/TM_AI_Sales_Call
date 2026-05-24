package com.insurance.tmagent.repository;

import com.insurance.tmagent.domain.CallAnalysis;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface CallAnalysisRepository extends JpaRepository<CallAnalysis, Long> {

    Optional<CallAnalysis> findByCallId(Long callId);
}

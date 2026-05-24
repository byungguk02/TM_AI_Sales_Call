package com.insurance.tmagent.repository;

import com.insurance.tmagent.domain.ConsultationLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ConsultationLogRepository extends JpaRepository<ConsultationLog, Long> {

    List<ConsultationLog> findByCallIdOrderBySequenceNoAsc(Long callId);

    long countByCallId(Long callId);
}

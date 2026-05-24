package com.insurance.tmagent.repository;

import com.insurance.tmagent.domain.KeypadLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface KeypadLogRepository extends JpaRepository<KeypadLog, Long> {

    List<KeypadLog> findByCallIdOrderBySequenceNoAsc(Long callId);

    long countByCallId(Long callId);
}

package com.insurance.tmagent.repository;

import com.insurance.tmagent.domain.SttResult;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface SttResultRepository extends JpaRepository<SttResult, Long> {
    
    Optional<SttResult> findByRecordingFileId(Long recordingFileId);
}

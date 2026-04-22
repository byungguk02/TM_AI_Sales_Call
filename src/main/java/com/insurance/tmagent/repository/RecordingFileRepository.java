package com.insurance.tmagent.repository;

import com.insurance.tmagent.domain.RecordingFile;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface RecordingFileRepository extends JpaRepository<RecordingFile, Long> {
    
    List<RecordingFile> findByCustomerId(Long customerId);
    
    List<RecordingFile> findByStatus(RecordingFile.ProcessingStatus status);
    
    List<RecordingFile> findByCustomerIdOrderByRecordedAtDesc(Long customerId);
}

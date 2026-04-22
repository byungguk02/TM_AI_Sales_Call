package com.insurance.tmagent.repository;

import com.insurance.tmagent.domain.AnalysisResult;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface AnalysisResultRepository extends JpaRepository<AnalysisResult, Long> {
    
    Optional<AnalysisResult> findBySttResultId(Long sttResultId);
    
    List<AnalysisResult> findByConsultationIntent(AnalysisResult.ConsultationIntent intent);
    
    List<AnalysisResult> findByCallbackRequiredTrue();
    
    @Query("SELECT ar FROM AnalysisResult ar WHERE ar.callbackRequired = true ORDER BY ar.callbackPriority ASC")
    List<AnalysisResult> findCallbackRequiredOrderByPriority();
}

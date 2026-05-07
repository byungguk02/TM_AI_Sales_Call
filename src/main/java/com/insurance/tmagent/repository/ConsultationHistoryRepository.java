package com.insurance.tmagent.repository;

import com.insurance.tmagent.domain.ConsultationHistory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ConsultationHistoryRepository extends JpaRepository<ConsultationHistory, Long> {

    List<ConsultationHistory> findByCustomerIdOrderByConsultedAtDesc(String customerId);

    @Query("select h from ConsultationHistory h join fetch h.customer order by h.consultedAt desc")
    List<ConsultationHistory> findAllWithCustomer();
}

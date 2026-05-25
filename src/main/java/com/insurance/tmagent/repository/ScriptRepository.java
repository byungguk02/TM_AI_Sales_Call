package com.insurance.tmagent.repository;

import com.insurance.tmagent.domain.Customer.InsuranceType;
import com.insurance.tmagent.domain.Script;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ScriptRepository extends JpaRepository<Script, Long> {
    List<Script> findAllByOrderByCategoryAscTitleAsc();
    List<Script> findByEnabledTrueOrderByCategoryAscTitleAsc();
    Optional<Script> findTopByInsuranceTypeAndCategoryAndEnabledTrue(InsuranceType insuranceType, String category);
}

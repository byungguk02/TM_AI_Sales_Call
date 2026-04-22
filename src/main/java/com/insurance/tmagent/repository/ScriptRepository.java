package com.insurance.tmagent.repository;

import com.insurance.tmagent.domain.Script;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ScriptRepository extends JpaRepository<Script, Long> {
    List<Script> findAllByOrderByCategoryAscTitleAsc();
    List<Script> findByEnabledTrueOrderByCategoryAscTitleAsc();
}

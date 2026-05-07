package com.insurance.tmagent.repository;

import com.insurance.tmagent.domain.Customer;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CustomerRepository extends JpaRepository<Customer, String> {

    List<Customer> findByNameContaining(String name);

    List<Customer> findByPhone(String phone);

    List<Customer> findByPartnerName(String partnerName);

    boolean existsByPhone(String phone);

    /** 가장 큰 ID를 조회 (T0000007 같은 문자열) */
    @Query("select max(c.id) from Customer c")
    Optional<String> findMaxId();
}
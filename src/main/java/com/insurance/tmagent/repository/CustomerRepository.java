package com.insurance.tmagent.repository;

import com.insurance.tmagent.domain.Customer;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface CustomerRepository extends JpaRepository<Customer, Long> {
    
    List<Customer> findByNameContaining(String name);
    
    List<Customer> findByPhone(String phone);
    
    List<Customer> findByInsuranceType(String insuranceType);
}

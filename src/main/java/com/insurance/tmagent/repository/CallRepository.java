package com.insurance.tmagent.repository;

import com.insurance.tmagent.domain.Call;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface CallRepository extends JpaRepository<Call, Long> {

    List<Call> findByCustomerIdOrderByStartedAtDesc(String customerId);

    @Query("select c from Call c join fetch c.customer order by c.startedAt desc")
    List<Call> findAllWithCustomer();
}

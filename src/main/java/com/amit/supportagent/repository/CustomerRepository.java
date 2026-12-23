
package com.amit.supportagent.repository;

import com.amit.supportagent.entity.Customer;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface CustomerRepository extends JpaRepository<Customer, Long> {

    Optional<Customer> findByUserId(Long userId);

    Optional<Customer> findByUserEmail(String email);

    boolean existsByUserId(Long userId);
}

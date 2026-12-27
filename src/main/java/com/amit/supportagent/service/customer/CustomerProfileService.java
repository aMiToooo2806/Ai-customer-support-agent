package com.amit.supportagent.service.customer;

import com.amit.supportagent.dto.customer.CustomerProfileResponse;
import com.amit.supportagent.dto.customer.UpdateCustomerProfileRequest;
import com.amit.supportagent.entity.Customer;
import com.amit.supportagent.exception.ResourceNotFoundException;
import com.amit.supportagent.repository.CustomerRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CustomerProfileService {

    private final CustomerRepository customerRepository;

    public CustomerProfileService(CustomerRepository customerRepository) {
        this.customerRepository = customerRepository;
    }

    @Transactional(readOnly = true)
    public CustomerProfileResponse getCustomerProfile(Long userId) {

        // Find the customer profile belonging to the authenticated user.
        Customer customer = customerRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Customer profile not found"
                ));

        // Convert the entity into a response DTO.
        return new CustomerProfileResponse(
                customer.getId(),
                customer.getUser().getId(),
                customer.getFirstName(),
                customer.getLastName(),
                customer.getUser().getEmail(),
                customer.getPhone(),
                customer.getCreatedAt()
        );
    }

    @Transactional
    public CustomerProfileResponse updateCustomerProfile(
            Long userId,
            UpdateCustomerProfileRequest request) {

        Customer customer = customerRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Customer profile not found"));

        customer.setFirstName(request.getFirstName());
        customer.setLastName(request.getLastName());
        customer.setPhone(request.getPhone());

        return new CustomerProfileResponse(
                customer.getId(),
                customer.getUser().getId(),
                customer.getFirstName(),
                customer.getLastName(),
                customer.getUser().getEmail(),
                customer.getPhone(),
                customer.getCreatedAt()
        );
    }
}

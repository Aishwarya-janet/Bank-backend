package com.bank.bank_backend.service;

import com.bank.bank_backend.dto.user.UserProfileResponse;
import com.bank.bank_backend.entity.User;
import com.bank.bank_backend.exception.ResourceNotFoundException;
import com.bank.bank_backend.repository.BankEmployeeRepository;
import com.bank.bank_backend.repository.CustomerRepository;
import com.bank.bank_backend.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserProfileService {

    private final UserRepository userRepository;
    private final CustomerRepository customerRepository;
    private final BankEmployeeRepository employeeRepository;

    public UserProfileService(UserRepository userRepository, CustomerRepository customerRepository,
                              BankEmployeeRepository employeeRepository) {
        this.userRepository = userRepository;
        this.customerRepository = customerRepository;
        this.employeeRepository = employeeRepository;
    }

    // readOnly transaction: the lazy branch is loaded inside it (open-in-view is off)
    @Transactional(readOnly = true)
    public UserProfileResponse getProfile(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        var customer = customerRepository.findByUser_Id(userId);
        if (customer.isPresent()) {
            var c = customer.get();
            return new UserProfileResponse(user.getId(), user.getUsername(), user.getEmail(),
                    user.getRole().name(), user.getStatus().name(),
                    c.getId(), c.getFirstName() + " " + c.getLastName(), c.getPhone(),
                    c.getBranch().getBranchName(), c.getKycStatus().name(), null, null);
        }
        var employee = employeeRepository.findByUser_Id(userId);
        if (employee.isPresent()) {
            var e = employee.get();
            return new UserProfileResponse(user.getId(), user.getUsername(), user.getEmail(),
                    user.getRole().name(), user.getStatus().name(),
                    null, e.getFirstName() + " " + e.getLastName(), null,
                    e.getBranch().getBranchName(), null, e.getId(), e.getDesignation());
        }
        return new UserProfileResponse(user.getId(), user.getUsername(), user.getEmail(),
                user.getRole().name(), user.getStatus().name(), null, "Administrator", null, null, null, null, null);
    }
}
package com.cpd.hotewl_system.auth_service_api.repo;

import com.cpd.hotewl_system.auth_service_api.entity.Otp;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface OtpRepo extends JpaRepository<Otp, String> {
    Optional<Otp> findBySystemUserUserId(String userId);
}

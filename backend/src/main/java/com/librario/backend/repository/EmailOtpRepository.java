package com.librario.backend.repository;

import com.librario.backend.model.EmailOtp;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EmailOtpRepository extends JpaRepository<EmailOtp, Long> {
    Optional<EmailOtp> findTopByEmailIgnoreCaseAndPurposeAndUsedFalseOrderByIdDesc(String email, String purpose);

    void deleteByEmailIgnoreCase(String email);
}

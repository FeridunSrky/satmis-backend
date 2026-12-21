package com.satmis.user;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface PhoneVerificationCodeRepository extends JpaRepository<PhoneVerificationCode, Long> {

    Optional<PhoneVerificationCode> findByUserId(Long userId);
}

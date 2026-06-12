package com.dispatch.repository;

import com.dispatch.entity.SmsCode;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface SmsCodeRepository extends JpaRepository<SmsCode, Long> {
    Optional<SmsCode> findTopByPhoneAndUsedOrderByCreatedAtDesc(String phone, Integer used);
}

package com.dispatch.repository;

import com.dispatch.entity.TeamsConfig;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface TeamsConfigRepository extends JpaRepository<TeamsConfig, Long> {
    Optional<TeamsConfig> findByConfigKey(String configKey);
}

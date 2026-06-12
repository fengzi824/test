package com.dispatch.repository;

import com.dispatch.entity.ProcessLog;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ProcessLogRepository extends JpaRepository<ProcessLog, Long> {
    List<ProcessLog> findByRequestIdOrderByCreatedAtAsc(Long requestId);
}

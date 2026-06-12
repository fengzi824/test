package com.dispatch.repository;

import com.dispatch.entity.ApprovalRecord;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ApprovalRecordRepository extends JpaRepository<ApprovalRecord, Long> {
    List<ApprovalRecord> findByApproverIdOrderByApprovedAtDesc(Long approverId);
    List<ApprovalRecord> findByRequestIdOrderByApprovedAtAsc(Long requestId);
    Optional<ApprovalRecord> findTopByRequestIdAndApproverIdOrderByApprovedAtDesc(Long requestId, Long approverId);
}

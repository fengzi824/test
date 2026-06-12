package com.dispatch.repository;

import com.dispatch.entity.DispatchRequest;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.List;

public interface DispatchRequestRepository extends JpaRepository<DispatchRequest, Long>, JpaSpecificationExecutor<DispatchRequest> {
    List<DispatchRequest> findByApplicantIdOrderByCreatedAtDesc(Long applicantId);
    List<DispatchRequest> findByApplicantIdAndStatusOrderByCreatedAtDesc(Long applicantId, String status);
    List<DispatchRequest> findByApproverIdAndStatusOrderBySubmittedAtDesc(Long approverId, String status);
    List<DispatchRequest> findByStatusOrderBySubmittedAtDesc(String status);
}

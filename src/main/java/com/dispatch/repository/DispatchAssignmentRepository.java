package com.dispatch.repository;

import com.dispatch.entity.DispatchAssignment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface DispatchAssignmentRepository extends JpaRepository<DispatchAssignment, Long> {
    Optional<DispatchAssignment> findByRequestId(Long requestId);

    @Query("""
        SELECT a FROM DispatchAssignment a
        WHERE a.vehicleId = :vehicleId
        AND a.requestId IN (
            SELECT r.id FROM DispatchRequest r
            WHERE r.status = 'DISPATCHED'
            AND r.startTime < :endTime
            AND (r.returnTime IS NULL OR r.returnTime > :startTime OR r.tripType = 'ONE_WAY')
            AND (:excludeRequestId IS NULL OR r.id <> :excludeRequestId)
        )
        """)
    List<DispatchAssignment> findConflicts(@Param("vehicleId") Long vehicleId,
                                         @Param("startTime") LocalDateTime startTime,
                                         @Param("endTime") LocalDateTime endTime,
                                         @Param("excludeRequestId") Long excludeRequestId);
}

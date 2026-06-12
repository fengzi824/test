package com.dispatch.service;

import com.dispatch.common.BusinessException;
import com.dispatch.common.RequestStatus;
import com.dispatch.dto.ApprovalDTO;
import com.dispatch.dto.AssignDTO;
import com.dispatch.dto.RequestFormDTO;
import com.dispatch.entity.*;
import com.dispatch.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Service
@RequiredArgsConstructor
public class DispatchRequestService {

    private final DispatchRequestRepository requestRepository;
    private final EmployeeRepository employeeRepository;
    private final DepartmentRepository departmentRepository;
    private final ApprovalRecordRepository approvalRecordRepository;
    private final ProcessLogRepository processLogRepository;
    private final VehicleRepository vehicleRepository;
    private final DriverRepository driverRepository;
    private final DispatchAssignmentRepository assignmentRepository;
    private final TeamsNotifyService teamsNotifyService;

    @Transactional
    public Map<String, Object> saveRequest(Long applicantId, RequestFormDTO dto) {
        Employee applicant = getActiveEmployee(applicantId);
        DispatchRequest request;
        if (dto.getId() != null) {
            request = requestRepository.findById(dto.getId())
                    .orElseThrow(() -> new BusinessException("申请不存在"));
            if (!request.getApplicantId().equals(applicantId)) {
                throw new BusinessException("无权操作此申请");
            }
            if (!RequestStatus.DRAFT.equals(request.getStatus()) && !RequestStatus.REJECTED.equals(request.getStatus())) {
                throw new BusinessException("当前状态不可编辑");
            }
        } else {
            request = new DispatchRequest();
            request.setRequestNo(generateRequestNo());
            request.setApplicantId(applicantId);
            request.setStatus(RequestStatus.DRAFT);
            request.setCreatedAt(LocalDateTime.now());
        }
        fillRequest(request, dto);
        request.setUpdatedAt(LocalDateTime.now());

        if (Boolean.TRUE.equals(dto.getSubmit())) {
            prepareSubmit(request, applicant);
        }
        request = requestRepository.save(request);

        if (Boolean.TRUE.equals(dto.getSubmit())) {
            String submitRemark = Boolean.TRUE.equals(request.getUrgent()) ? "提交派车申请（加急）" : "提交派车申请";
            addLog(request.getId(), "SUBMIT", applicant.getId(), applicant.getEmpName(), submitRemark);
            Employee approver = employeeRepository.findById(applicant.getManagerId()).orElse(null);
            if (approver != null) {
                teamsNotifyService.sendApprovalNotify(request, approver, applicant);
            }
        }
        return buildDetail(request.getId(), applicantId, "EMPLOYEE");
    }

    private void prepareSubmit(DispatchRequest request, Employee applicant) {
        validateForm(request);
        if (applicant.getManagerId() == null) {
            throw new BusinessException("未找到直属领导，请联系管理员同步组织架构");
        }
        request.setApproverId(applicant.getManagerId());
        request.setStatus(RequestStatus.PENDING_APPROVAL);
        request.setSubmittedAt(LocalDateTime.now());
        request.setRejectReason(null);
    }

    @Transactional
    public Map<String, Object> withdraw(Long requestId, Long applicantId) {
        DispatchRequest request = getRequest(requestId);
        if (!request.getApplicantId().equals(applicantId)) {
            throw new BusinessException("无权操作");
        }
        if (!RequestStatus.PENDING_APPROVAL.equals(request.getStatus())) {
            throw new BusinessException("仅待审批状态可撤回");
        }
        request.setStatus(RequestStatus.CANCELLED);
        request.setUpdatedAt(LocalDateTime.now());
        Employee applicant = getActiveEmployee(applicantId);
        addLog(requestId, "CANCEL", applicantId, applicant.getEmpName(), "申请人撤回");
        requestRepository.save(request);
        return buildDetail(requestId, applicantId, "EMPLOYEE");
    }

    @Transactional
    public Map<String, Object> approve(Long requestId, Long approverId, ApprovalDTO dto) {
        DispatchRequest request = getRequest(requestId);
        if (!RequestStatus.PENDING_APPROVAL.equals(request.getStatus())) {
            throw new BusinessException("该申请已审批，不可重复操作");
        }
        if (!request.getApproverId().equals(approverId)) {
            throw new BusinessException("您不是该申请的审批人");
        }
        Employee approver = getActiveEmployee(approverId);
        Employee applicant = getActiveEmployee(request.getApplicantId());

        ApprovalRecord record = new ApprovalRecord();
        record.setRequestId(requestId);
        record.setApproverId(approverId);
        record.setChannel(dto.getChannel() != null ? dto.getChannel() : "MINIPROGRAM");
        record.setApprovedAt(LocalDateTime.now());

        if (Boolean.TRUE.equals(dto.getApproved())) {
            record.setResult("APPROVED");
            record.setComment(dto.getComment());
            request.setStatus(RequestStatus.PENDING_DISPATCH);
            addLog(requestId, "APPROVE", approverId, approver.getEmpName(), dto.getComment());
            teamsNotifyService.sendPendingDispatchNotify(request, applicant);
        } else {
            if (dto.getComment() == null || dto.getComment().isBlank()) {
                throw new BusinessException("驳回必须填写原因");
            }
            record.setResult("REJECTED");
            record.setComment(dto.getComment());
            request.setStatus(RequestStatus.REJECTED);
            request.setRejectReason(dto.getComment());
            addLog(requestId, "REJECT", approverId, approver.getEmpName(), dto.getComment());
        }
        approvalRecordRepository.save(record);
        request.setUpdatedAt(LocalDateTime.now());
        requestRepository.save(request);
        teamsNotifyService.sendApprovalResult(request, applicant, Boolean.TRUE.equals(dto.getApproved()));
        return buildDetail(requestId, approverId, "LEADER");
    }

    @Transactional
    public Map<String, Object> assign(AssignDTO dto, Long assignerId) {
        DispatchRequest request = getRequest(dto.getRequestId());
        if (!RequestStatus.PENDING_DISPATCH.equals(request.getStatus())) {
            throw new BusinessException("该申请不在待派车状态");
        }
        Vehicle vehicle = vehicleRepository.findById(dto.getVehicleId())
                .orElseThrow(() -> new BusinessException("车辆不存在"));
        if (!"AVAILABLE".equals(vehicle.getStatus())) {
            throw new BusinessException("车辆当前不可用");
        }
        Driver driver = driverRepository.findById(dto.getDriverId())
                .orElseThrow(() -> new BusinessException("司机不存在"));
        if (!"ACTIVE".equals(driver.getStatus())) {
            throw new BusinessException("司机当前不可用");
        }

        LocalDateTime endTime = "ROUND_TRIP".equals(request.getTripType()) && request.getReturnTime() != null
                ? request.getReturnTime() : request.getStartTime().plusHours(4);
        List<DispatchAssignment> conflicts = assignmentRepository.findConflicts(
                dto.getVehicleId(), request.getStartTime(), endTime, dto.getRequestId());
        if (!conflicts.isEmpty()) {
            throw new BusinessException("该车辆在所选用车时段已有派车记录，请更换车辆");
        }

        DispatchAssignment assignment = new DispatchAssignment();
        assignment.setRequestId(dto.getRequestId());
        assignment.setVehicleId(dto.getVehicleId());
        assignment.setDriverId(dto.getDriverId());
        assignment.setAssignerId(assignerId);
        assignment.setRemark(dto.getRemark());
        assignment.setAssignedAt(LocalDateTime.now());
        assignmentRepository.save(assignment);

        request.setStatus(RequestStatus.DISPATCHED);
        request.setUpdatedAt(LocalDateTime.now());
        requestRepository.save(request);

        Employee assigner = employeeRepository.findById(assignerId).orElse(null);
        String assignerName = assigner != null ? assigner.getEmpName() : "行政";
        addLog(dto.getRequestId(), "ASSIGN", assignerId, assignerName, dto.getRemark());

        Employee applicant = getActiveEmployee(request.getApplicantId());
        teamsNotifyService.sendDispatchNotify(request, applicant);
        return buildDetail(dto.getRequestId(), assignerId, "ADMIN");
    }

    public List<Map<String, Object>> listMyRequests(Long applicantId, String status) {
        List<DispatchRequest> list = status == null || status.isBlank() || "ALL".equals(status)
                ? requestRepository.findByApplicantIdOrderByCreatedAtDesc(applicantId)
                : requestRepository.findByApplicantIdAndStatusOrderByCreatedAtDesc(applicantId, status);
        return list.stream().map(this::buildSummary).toList();
    }

    public List<Map<String, Object>> listPendingApprovals(Long approverId) {
        return requestRepository.findByApproverIdAndStatusOrderBySubmittedAtDesc(approverId, RequestStatus.PENDING_APPROVAL)
                .stream()
                .sorted(urgentFirstThenSubmittedDesc())
                .map(this::buildSummary)
                .toList();
    }

    public List<Map<String, Object>> listDoneApprovals(Long approverId) {
        return approvalRecordRepository.findByApproverIdOrderByApprovedAtDesc(approverId)
                .stream().map(r -> {
                    DispatchRequest req = requestRepository.findById(r.getRequestId()).orElse(null);
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("approvalId", r.getId());
                    m.put("requestId", r.getRequestId());
                    m.put("result", r.getResult());
                    m.put("comment", r.getComment());
                    m.put("approvedAt", r.getApprovedAt());
                    m.put("channel", r.getChannel());
                    if (req != null) {
                        m.put("requestNo", req.getRequestNo());
                        m.put("destination", req.getDestination());
                        m.put("startTime", req.getStartTime());
                        m.put("urgent", Boolean.TRUE.equals(req.getUrgent()));
                        Employee applicant = employeeRepository.findById(req.getApplicantId()).orElse(null);
                        m.put("applicantName", applicant != null ? applicant.getEmpName() : "");
                    }
                    return m;
                }).toList();
    }

    public List<Map<String, Object>> listPendingDispatch() {
        return requestRepository.findByStatusOrderBySubmittedAtDesc(RequestStatus.PENDING_DISPATCH)
                .stream()
                .sorted(urgentFirstThenSubmittedDesc())
                .map(this::buildSummary)
                .toList();
    }

    public List<Map<String, Object>> listAllRequests(String status, String keyword, String startDate, String endDate) {
        Specification<DispatchRequest> spec = (root, query, cb) -> {
            List<jakarta.persistence.criteria.Predicate> preds = new ArrayList<>();
            if (status != null && !status.isBlank()) {
                preds.add(cb.equal(root.get("status"), status));
            }
            if (keyword != null && !keyword.isBlank()) {
                String like = "%" + keyword + "%";
                preds.add(cb.or(
                        cb.like(root.get("requestNo"), like),
                        cb.like(root.get("destination"), like),
                        cb.like(root.get("origin"), like)
                ));
            }
            return cb.and(preds.toArray(new jakarta.persistence.criteria.Predicate[0]));
        };
        return requestRepository.findAll(spec).stream()
                .sorted(urgentFirstThenCreatedDesc())
                .map(this::buildSummary).toList();
    }

    public Map<String, Object> getDetail(Long requestId, Long userId, String userType) {
        return buildDetail(requestId, userId, userType);
    }

    public int countPendingApprovals(Long approverId) {
        return requestRepository.findByApproverIdAndStatusOrderBySubmittedAtDesc(approverId, RequestStatus.PENDING_APPROVAL).size();
    }

    private Map<String, Object> buildDetail(Long requestId, Long userId, String userType) {
        DispatchRequest request = getRequest(requestId);
        Map<String, Object> map = buildSummary(request);

        Employee applicant = employeeRepository.findById(request.getApplicantId()).orElse(null);
        if (applicant != null) {
            map.put("applicantName", applicant.getEmpName());
            map.put("applicantEmpNo", applicant.getEmpNo());
            map.put("applicantPhone", applicant.getPhone());
            departmentRepository.findById(applicant.getDeptId()).ifPresent(d -> map.put("deptName", d.getDeptName()));
        }
        if (request.getApproverId() != null) {
            employeeRepository.findById(request.getApproverId()).ifPresent(a -> map.put("approverName", a.getEmpName()));
        }
        map.put("rejectReason", request.getRejectReason());
        map.put("processLogs", buildProcessTimeline(requestId));
        map.put("canWithdraw", "EMPLOYEE".equals(userType) && RequestStatus.PENDING_APPROVAL.equals(request.getStatus())
                && request.getApplicantId().equals(userId));
        map.put("canApprove", "LEADER".equals(userType) && RequestStatus.PENDING_APPROVAL.equals(request.getStatus())
                && request.getApproverId().equals(userId));

        if ("LEADER".equals(userType)) {
            approvalRecordRepository.findTopByRequestIdAndApproverIdOrderByApprovedAtDesc(requestId, userId)
                    .ifPresent(r -> {
                        Map<String, Object> myApproval = new LinkedHashMap<>();
                        myApproval.put("result", r.getResult());
                        myApproval.put("comment", r.getComment());
                        myApproval.put("approvedAt", r.getApprovedAt());
                        myApproval.put("channel", r.getChannel());
                        map.put("myApproval", myApproval);
                    });
        }

        assignmentRepository.findByRequestId(requestId).ifPresent(a -> {
            Map<String, Object> dispatch = new LinkedHashMap<>();
            vehicleRepository.findById(a.getVehicleId()).ifPresent(v -> {
                dispatch.put("plateNo", v.getPlateNo());
                dispatch.put("vehicleType", v.getVehicleType());
            });
            driverRepository.findById(a.getDriverId()).ifPresent(d -> {
                dispatch.put("driverName", d.getDriverName());
                dispatch.put("driverPhone", d.getPhone());
            });
            dispatch.put("remark", a.getRemark());
            dispatch.put("assignedAt", a.getAssignedAt());
            map.put("dispatchResult", dispatch);
        });
        return map;
    }

    private List<Map<String, Object>> buildProcessTimeline(Long requestId) {
        return processLogRepository.findByRequestIdOrderByCreatedAtAsc(requestId).stream().map(l -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("action", l.getAction());
            m.put("operatorName", l.getOperatorName());
            m.put("remark", l.getRemark());
            m.put("createdAt", l.getCreatedAt());
            m.put("actionLabel", actionLabel(l.getAction()));
            return m;
        }).toList();
    }

    private String actionLabel(String action) {
        return switch (action) {
            case "SUBMIT" -> "提交申请";
            case "APPROVE" -> "领导审批通过";
            case "REJECT" -> "领导驳回";
            case "ASSIGN" -> "行政派车";
            case "CANCEL" -> "撤回申请";
            default -> action;
        };
    }

    private Map<String, Object> buildSummary(DispatchRequest r) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", r.getId());
        m.put("requestNo", r.getRequestNo());
        m.put("applicantId", r.getApplicantId());
        m.put("approverId", r.getApproverId());
        m.put("startTime", r.getStartTime());
        m.put("origin", r.getOrigin());
        m.put("destination", r.getDestination());
        m.put("passengerCount", r.getPassengerCount());
        m.put("purpose", r.getPurpose());
        m.put("vehicleType", r.getVehicleType());
        m.put("vehicleTypeLabel", vehicleTypeLabel(r.getVehicleType()));
        m.put("tripType", r.getTripType());
        m.put("tripTypeLabel", "ROUND_TRIP".equals(r.getTripType()) ? "往返" : "单程");
        m.put("returnTime", r.getReturnTime());
        m.put("status", r.getStatus());
        m.put("statusLabel", statusLabel(r.getStatus()));
        m.put("urgent", Boolean.TRUE.equals(r.getUrgent()));
        m.put("submittedAt", r.getSubmittedAt());
        m.put("createdAt", r.getCreatedAt());
        employeeRepository.findById(r.getApplicantId()).ifPresent(e -> m.put("applicantName", e.getEmpName()));
        return m;
    }

    private void fillRequest(DispatchRequest request, RequestFormDTO dto) {
        request.setStartTime(dto.getStartTime());
        request.setOrigin(dto.getOrigin());
        request.setDestination(dto.getDestination());
        request.setPassengerCount(dto.getPassengerCount());
        request.setPurpose(dto.getPurpose());
        request.setVehicleType(dto.getVehicleType());
        request.setTripType(dto.getTripType());
        request.setReturnTime(dto.getReturnTime());
        request.setUrgent(Boolean.TRUE.equals(dto.getUrgent()));
    }

    private Comparator<DispatchRequest> urgentFirstThenSubmittedDesc() {
        return Comparator
                .comparing((DispatchRequest r) -> Boolean.TRUE.equals(r.getUrgent()) ? 0 : 1)
                .thenComparing(DispatchRequest::getSubmittedAt, Comparator.nullsLast(Comparator.reverseOrder()));
    }

    private Comparator<DispatchRequest> urgentFirstThenCreatedDesc() {
        return Comparator
                .comparing((DispatchRequest r) -> Boolean.TRUE.equals(r.getUrgent()) ? 0 : 1)
                .thenComparing(DispatchRequest::getCreatedAt, Comparator.nullsLast(Comparator.reverseOrder()));
    }

    private void validateForm(DispatchRequest request) {
        if (request.getStartTime().isBefore(LocalDateTime.now().minusMinutes(5))) {
            throw new BusinessException("用车开始时间不能早于当前时间");
        }
        if ("ROUND_TRIP".equals(request.getTripType())) {
            if (request.getReturnTime() == null) {
                throw new BusinessException("往返行程必须填写返程时间");
            }
            if (!request.getReturnTime().isAfter(request.getStartTime())) {
                throw new BusinessException("返程时间必须晚于出发时间");
            }
        }
    }

    private void addLog(Long requestId, String action, Long operatorId, String operatorName, String remark) {
        ProcessLog log = new ProcessLog();
        log.setRequestId(requestId);
        log.setAction(action);
        log.setOperatorId(operatorId);
        log.setOperatorName(operatorName);
        log.setRemark(remark);
        log.setCreatedAt(LocalDateTime.now());
        processLogRepository.save(log);
    }

    private DispatchRequest getRequest(Long id) {
        return requestRepository.findById(id).orElseThrow(() -> new BusinessException("申请不存在"));
    }

    private Employee getActiveEmployee(Long id) {
        Employee e = employeeRepository.findById(id).orElseThrow(() -> new BusinessException("员工不存在"));
        if (e.getStatus() != null && e.getStatus() == 0) {
            throw new BusinessException("员工账号已停用");
        }
        return e;
    }

    private String generateRequestNo() {
        String prefix = "DR" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        long count = requestRepository.count() + 1;
        return prefix + String.format("%04d", count);
    }

    private String statusLabel(String status) {
        return switch (status) {
            case RequestStatus.DRAFT -> "草稿";
            case RequestStatus.PENDING_APPROVAL -> "待审批";
            case RequestStatus.REJECTED -> "已驳回";
            case RequestStatus.PENDING_DISPATCH -> "待派车";
            case RequestStatus.DISPATCHED -> "已派车";
            case RequestStatus.CANCELLED -> "已取消";
            default -> status;
        };
    }

    private String vehicleTypeLabel(String type) {
        return switch (type) {
            case "SEDAN" -> "轿车";
            case "BUSINESS" -> "商务车";
            case "VAN" -> "大巴";
            case "ANY" -> "不限";
            default -> type;
        };
    }
}

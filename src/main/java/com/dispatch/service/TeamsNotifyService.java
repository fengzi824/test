package com.dispatch.service;

import com.dispatch.entity.DispatchRequest;
import com.dispatch.entity.Employee;
import com.dispatch.entity.MessageLog;
import com.dispatch.repository.MessageLogRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

/**
 * Teams 通知服务（本期模拟实现，记录消息日志，预留 Graph API 对接）
 */
@Service
@RequiredArgsConstructor
public class TeamsNotifyService {

    private final MessageLogRepository messageLogRepository;

    public void sendApprovalNotify(DispatchRequest request, Employee approver, Employee applicant) {
        String urgentTag = Boolean.TRUE.equals(request.getUrgent()) ? "【加急】" : "";
        String content = String.format("%s【派车审批】%s 提交了用车申请，目的地：%s，时间：%s",
                urgentTag, applicant.getEmpName(), request.getDestination(), request.getStartTime());
        logMessage("TEAMS", approver.getTeamsUserId() != null ? approver.getTeamsUserId() : approver.getEmpNo(),
                "APPROVAL_NOTIFY", content, request.getId());
    }

    public void sendApprovalResult(DispatchRequest request, Employee applicant, boolean approved) {
        String content = approved ? "您的派车申请已通过审批，等待行政派车" : "您的派车申请已被驳回：" + request.getRejectReason();
        logMessage("TEAMS", applicant.getTeamsUserId() != null ? applicant.getTeamsUserId() : applicant.getEmpNo(),
                "APPROVAL_RESULT", content, request.getId());
    }

    public void sendDispatchNotify(DispatchRequest request, Employee applicant) {
        String content = "您的派车申请已分配车辆，请登录小程序查看司机信息";
        logMessage("WECHAT", applicant.getWxOpenId() != null ? applicant.getWxOpenId() : applicant.getEmpNo(),
                "DISPATCH_RESULT", content, request.getId());
    }

    public void sendPendingDispatchNotify(DispatchRequest request, Employee applicant) {
        String urgentTag = Boolean.TRUE.equals(request.getUrgent()) ? "【加急】" : "";
        String content = String.format("%s【待派车】%s 的申请已审批通过，请及时派车", urgentTag, applicant.getEmpName());
        logMessage("TEAMS", "ADMIN_CHANNEL", "PENDING_DISPATCH", content, request.getId());
    }

    private void logMessage(String channel, String receiver, String type, String content, Long requestId) {
        MessageLog log = new MessageLog();
        log.setChannel(channel);
        log.setReceiver(receiver);
        log.setMessageType(type);
        log.setContent(content);
        log.setStatus("SUCCESS");
        log.setRelatedRequestId(requestId);
        log.setCreatedAt(LocalDateTime.now());
        messageLogRepository.save(log);
    }
}

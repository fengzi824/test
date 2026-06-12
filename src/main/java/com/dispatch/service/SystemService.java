package com.dispatch.service;

import com.dispatch.entity.MessageLog;
import com.dispatch.entity.SyncLog;
import com.dispatch.entity.SysUser;
import com.dispatch.entity.TeamsConfig;
import com.dispatch.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class SystemService {

    private final TeamsConfigRepository teamsConfigRepository;
    private final SyncLogRepository syncLogRepository;
    private final MessageLogRepository messageLogRepository;
    private final SysUserRepository sysUserRepository;
    private final EmployeeRepository employeeRepository;

    public Map<String, String> getTeamsConfig() {
        return teamsConfigRepository.findAll().stream()
                .collect(Collectors.toMap(TeamsConfig::getConfigKey, c -> c.getConfigValue() != null ? c.getConfigValue() : ""));
    }

    @Transactional
    public void saveTeamsConfig(Map<String, String> configs) {
        configs.forEach((key, value) -> teamsConfigRepository.findByConfigKey(key).ifPresentOrElse(c -> {
            c.setConfigValue(value);
            c.setUpdatedAt(LocalDateTime.now());
            teamsConfigRepository.save(c);
        }, () -> {
            TeamsConfig c = new TeamsConfig();
            c.setConfigKey(key);
            c.setConfigValue(value);
            c.setUpdatedAt(LocalDateTime.now());
            teamsConfigRepository.save(c);
        }));
    }

    @Transactional
    public SyncLog triggerOrgSync() {
        SyncLog log = new SyncLog();
        log.setSyncType("ORG_FULL");
        log.setStatus("SUCCESS");
        log.setTotalCount((int) employeeRepository.count());
        log.setChangeCount(0);
        log.setStartedAt(LocalDateTime.now());
        log.setFinishedAt(LocalDateTime.now());
        log.setCreatedAt(LocalDateTime.now());
        return syncLogRepository.save(log);
    }

    public List<SyncLog> listSyncLogs() {
        return syncLogRepository.findAll(Sort.by(Sort.Direction.DESC, "createdAt"));
    }

    public List<MessageLog> listMessageLogs(String status) {
        if (status == null || status.isBlank()) {
            return messageLogRepository.findAll(Sort.by(Sort.Direction.DESC, "createdAt"));
        }
        return messageLogRepository.findAll((root, query, cb) -> cb.equal(root.get("status"), status),
                Sort.by(Sort.Direction.DESC, "createdAt"));
    }

    public List<SysUser> listAdminUsers() {
        return sysUserRepository.findAll();
    }
}

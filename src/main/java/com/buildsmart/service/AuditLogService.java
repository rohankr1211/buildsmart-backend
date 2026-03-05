package com.buildsmart.service;

import com.buildsmart.entity.AuditLog;
import com.buildsmart.repository.AuditLogRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AuditLogService {

    private final AuditLogRepository auditLogRepository;

    public void log(String action, String actorEmail, String entityType, Long entityId, String details) {
        AuditLog log = AuditLog.builder()
                .action(action)
                .actorEmail(actorEmail)
                .entityType(entityType)
                .entityId(entityId)
                .details(details)
                .build();
        auditLogRepository.save(log);
    }
}


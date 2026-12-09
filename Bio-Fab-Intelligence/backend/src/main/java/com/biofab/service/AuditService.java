package com.biofab.service;

import com.biofab.domain.entity.AuditLog;
import com.biofab.domain.entity.User;
import com.biofab.repository.AuditLogRepository;
import com.biofab.repository.UserRepository;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

@Service
public class AuditService {

    private final AuditLogRepository auditLogRepository;
    private final UserRepository userRepository;

    public AuditService(AuditLogRepository auditLogRepository, UserRepository userRepository) {
        this.auditLogRepository = auditLogRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public void log(String actor, String action, String entityType, String entityId, String details) {
        AuditLog log = new AuditLog();
        log.setActor(actor == null ? "SYSTEM" : actor);
        log.setAction(action);
        log.setEntityType(entityType);
        log.setEntityId(entityId);
        log.setDetails(details);
        if (actor != null) {
            userRepository.findByUsername(actor).ifPresent(u -> log.setUser(u));
        }
        ServletRequestAttributes attrs = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        if (attrs != null) {
            log.setIpAddress(attrs.getRequest().getRemoteAddr());
            String ua = attrs.getRequest().getHeader("User-Agent");
            if (ua != null && ua.length() > 255) {
                ua = ua.substring(0, 255);
            }
            log.setUserAgent(ua);
        }
        auditLogRepository.save(log);
    }
}

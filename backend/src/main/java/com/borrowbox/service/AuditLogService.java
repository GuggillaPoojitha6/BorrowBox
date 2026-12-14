package com.borrowbox.service;

import com.borrowbox.dto.CommonDtos;
import com.borrowbox.dto.ProductDtos;
import com.borrowbox.entity.AuditLog;
import com.borrowbox.entity.User;
import com.borrowbox.repository.AuditLogRepository;
import com.borrowbox.repository.UserRepository;
import com.borrowbox.security.SecurityUtils;
import com.borrowbox.util.DtoMapper;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuditLogService {

    private final AuditLogRepository auditLogRepository;
    private final UserRepository userRepository;
    private final DtoMapper dtoMapper;

    public AuditLogService(AuditLogRepository auditLogRepository, UserRepository userRepository, DtoMapper dtoMapper) {
        this.auditLogRepository = auditLogRepository;
        this.userRepository = userRepository;
        this.dtoMapper = dtoMapper;
    }

    @Transactional
    public void record(String action, String targetType, Long targetId, String details) {
        Long actorId = SecurityUtils.getCurrentUserIdOrNull();
        String actorEmail = null;
        if (actorId != null) {
            actorEmail = userRepository.findById(actorId).map(User::getEmail).orElse(null);
        }
        AuditLog log = new AuditLog();
        log.setActorId(actorId);
        log.setActorEmail(actorEmail);
        log.setAction(action);
        log.setTargetType(targetType);
        log.setTargetId(targetId);
        log.setDetails(details);
        auditLogRepository.save(log);
    }

    @Transactional(readOnly = true)
    public ProductDtos.PagedResponse<CommonDtos.AuditLogDto> getAuditLogs(int page, int size) {
        Page<AuditLog> logs = auditLogRepository.findAllByOrderByCreatedAtDesc(
                PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 50)));
        return new ProductDtos.PagedResponse<>(
                logs.getContent().stream().map(dtoMapper::toAuditLogDto).toList(),
                logs.getNumber(),
                logs.getSize(),
                logs.getTotalElements(),
                logs.getTotalPages(),
                logs.hasNext()
        );
    }
}

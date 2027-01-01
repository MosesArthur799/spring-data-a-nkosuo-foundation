package com.nkosuo.foundation.dto;

import com.nkosuo.foundation.model.ImportAudit;
import java.time.LocalDateTime;

public record ImportView(
        Long id,
        String batchRef,
        int rowCount,
        String status,
        LocalDateTime startedAt,
        String importedBy,
        String failureReason) {

    public static ImportView from(ImportAudit audit) {
        return new ImportView(
                audit.getId(),
                audit.getBatchRef(),
                audit.getRowCount(),
                audit.getStatus(),
                audit.getStartedAt(),
                audit.getImportedBy(),
                audit.getFailureReason());
    }
}

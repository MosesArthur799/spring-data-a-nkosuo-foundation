package com.nkosuo.foundation.service;

import com.nkosuo.foundation.dto.ImportView;
import com.nkosuo.foundation.repository.ImportAuditRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ImportHistoryService {

    private static final int PAGE_SIZE = 20;
    private static final Sort NEWEST_FIRST = Sort.by(Sort.Direction.DESC, "id");

    private final ImportAuditRepository audits;

    public ImportHistoryService(ImportAuditRepository audits) {
        this.audits = audits;
    }

    @Transactional(readOnly = true)
    public Page<ImportView> findPage(int pageNumber) {
        return audits.findAll(PageRequest.of(pageNumber, PAGE_SIZE, NEWEST_FIRST))
                .map(ImportView::from);
    }
}

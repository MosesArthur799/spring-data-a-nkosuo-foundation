package com.nkosuo.foundation.dto;

import java.math.BigDecimal;

public record ImportRow(Long donorId, BigDecimal amount, String reference) {

    public ImportRow(Long donorId, long wholeAmount, String reference) {
        this(donorId, BigDecimal.valueOf(wholeAmount), reference);
    }
}

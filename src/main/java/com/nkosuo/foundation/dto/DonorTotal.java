package com.nkosuo.foundation.dto;

import java.io.Serializable;
import java.math.BigDecimal;

// Serializable, because Redis stores the cached dashboard figures as bytes.
public record DonorTotal(String donorName, long donationCount, BigDecimal totalAmount)
        implements Serializable {
}

package com.nkosuo.foundation.dto;

import java.math.BigDecimal;

public record DonorTotal(String donorName, long donationCount, BigDecimal totalAmount) {
}

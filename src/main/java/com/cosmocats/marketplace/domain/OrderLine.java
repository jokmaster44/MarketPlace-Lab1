package com.cosmocats.marketplace.domain;

import java.math.BigDecimal;

public record OrderLine(long productId, BigDecimal unitPrice) {
}

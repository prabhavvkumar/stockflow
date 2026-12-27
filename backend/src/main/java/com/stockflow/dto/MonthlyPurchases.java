package com.stockflow.dto;

import java.math.BigDecimal;

public record MonthlyPurchases(int year, int month, long orderCount, BigDecimal totalAmount) {
}

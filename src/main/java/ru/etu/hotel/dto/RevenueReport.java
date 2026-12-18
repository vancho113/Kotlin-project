package ru.etu.hotel.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record RevenueReport(LocalDate from, LocalDate to, BigDecimal totalPayments) {
}

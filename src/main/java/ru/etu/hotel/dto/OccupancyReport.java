package ru.etu.hotel.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record OccupancyReport(LocalDate from, LocalDate to, BigDecimal averageOccupancyPercent,
                              List<OccupancyDay> days) {
}

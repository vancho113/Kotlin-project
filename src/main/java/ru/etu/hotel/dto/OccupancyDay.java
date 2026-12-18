package ru.etu.hotel.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record OccupancyDay(LocalDate date, int occupiedRooms, int totalRooms, BigDecimal occupancyPercent) {
}

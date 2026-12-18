package ru.etu.hotel.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record BookingExtraRequest(@NotNull Long extraId, @Min(1) int quantity) {
}

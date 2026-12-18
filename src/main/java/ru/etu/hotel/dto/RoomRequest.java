package ru.etu.hotel.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

public record RoomRequest(
        @NotBlank @Size(max = 10) String number,
        @PositiveOrZero int floor,
        @NotNull Long categoryId,
        @Size(max = 1000) String description) {
}

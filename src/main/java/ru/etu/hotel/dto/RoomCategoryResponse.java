package ru.etu.hotel.dto;

import java.math.BigDecimal;
import ru.etu.hotel.model.entity.RoomCategory;

public record RoomCategoryResponse(Long id, String name, String description, BigDecimal basePricePerNight,
                                   int capacity) {

    public static RoomCategoryResponse from(RoomCategory category) {
        return new RoomCategoryResponse(category.getId(), category.getName(), category.getDescription(),
                category.getBasePricePerNight(), category.getCapacity());
    }
}

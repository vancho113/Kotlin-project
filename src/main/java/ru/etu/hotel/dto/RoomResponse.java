package ru.etu.hotel.dto;

import java.math.BigDecimal;
import ru.etu.hotel.model.entity.Room;
import ru.etu.hotel.model.enums.RoomStatus;

public record RoomResponse(
        Long id,
        String number,
        int floor,
        Long categoryId,
        String categoryName,
        int capacity,
        BigDecimal pricePerNight,
        RoomStatus status,
        String description) {

    public static RoomResponse from(Room room) {
        return new RoomResponse(room.getId(), room.getNumber(), room.getFloor(), room.getCategory().getId(),
                room.getCategory().getName(), room.getCategory().getCapacity(),
                room.getCategory().getBasePricePerNight(), room.getStatus(), room.getDescription());
    }
}

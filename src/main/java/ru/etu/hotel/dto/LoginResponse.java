package ru.etu.hotel.dto;

import ru.etu.hotel.model.enums.Role;

public record LoginResponse(String message, Long userId, String username, Role role) {
}

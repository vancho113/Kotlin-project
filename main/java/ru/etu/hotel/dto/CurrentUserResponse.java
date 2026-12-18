package ru.etu.hotel.dto;

import java.util.List;

public record CurrentUserResponse(String username, List<String> authorities, String sessionId) {
}

package ru.etu.hotel.dto;

import java.util.Date;

public record ActiveSessionResponse(String username, String sessionId, Date lastRequest, boolean expired) {
}

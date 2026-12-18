package ru.etu.hotel.dto;

import ru.etu.hotel.model.entity.AppUser;
import ru.etu.hotel.model.enums.Role;

public record UserResponse(Long id, String username, Role role, boolean enabled, Long employeeId) {

    public static UserResponse from(AppUser user) {
        return new UserResponse(user.getId(), user.getUsername(), user.getRole(), user.isEnabled(),
                user.getEmployee() == null ? null : user.getEmployee().getId());
    }
}

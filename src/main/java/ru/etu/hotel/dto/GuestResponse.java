package ru.etu.hotel.dto;

import java.time.LocalDate;
import ru.etu.hotel.model.entity.Guest;
import ru.etu.hotel.model.enums.LoyaltyLevel;

public record GuestResponse(
        Long id,
        String firstName,
        String lastName,
        String fullName,
        String phone,
        String email,
        String passportNumber,
        LocalDate birthDate,
        String notes,
        int completedStays,
        LoyaltyLevel loyaltyLevel) {

    public static GuestResponse from(Guest guest) {
        return new GuestResponse(guest.getId(), guest.getFirstName(), guest.getLastName(), guest.getFullName(),
                guest.getPhone(), guest.getEmail(), guest.getPassportNumber(), guest.getBirthDate(),
                guest.getNotes(), guest.getCompletedStays(), guest.getLoyaltyLevel());
    }
}

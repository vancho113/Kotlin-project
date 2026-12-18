package ru.etu.hotel.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

public record GuestRequest(
        @NotBlank @Size(max = 100) String firstName,
        @NotBlank @Size(max = 100) String lastName,
        @Pattern(regexp = "^\\+?[0-9\\- ()]{5,20}$", message = "некорректный номер телефона") String phone,
        @Email String email,
        @NotBlank @Size(max = 30) String passportNumber,
        @Past LocalDate birthDate,
        @Size(max = 1000) String notes) {
}

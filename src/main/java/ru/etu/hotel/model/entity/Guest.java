package ru.etu.hotel.model.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.LocalDate;
import ru.etu.hotel.model.enums.LoyaltyLevel;

/**
 * Гость (клиент) отеля.
 */
@Entity
@Table(name = "guests")
public class Guest extends Person {

    @Column(name = "passport_number", nullable = false, unique = true, length = 30)
    private String passportNumber;

    @Column(name = "birth_date")
    private LocalDate birthDate;

    @Column(length = 1000)
    private String notes;

    /** Количество завершённых проживаний — основа программы лояльности. */
    @Column(name = "completed_stays", nullable = false)
    private int completedStays;

    protected Guest() {
    }

    public Guest(String firstName, String lastName, String phone, String email, String passportNumber) {
        super(firstName, lastName, phone, email);
        this.passportNumber = passportNumber;
    }

    @Override
    public String getDisplayName() {
        LoyaltyLevel level = getLoyaltyLevel();
        return level == LoyaltyLevel.NONE ? getFullName() : getFullName() + " (" + level + ")";
    }

    public LoyaltyLevel getLoyaltyLevel() {
        return LoyaltyLevel.forStays(completedStays);
    }

    /** Вызывается при выезде гостя. */
    public void registerCompletedStay() {
        completedStays++;
    }

    public String getPassportNumber() {
        return passportNumber;
    }

    public void setPassportNumber(String passportNumber) {
        this.passportNumber = passportNumber;
    }

    public LocalDate getBirthDate() {
        return birthDate;
    }

    public void setBirthDate(LocalDate birthDate) {
        this.birthDate = birthDate;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }

    public int getCompletedStays() {
        return completedStays;
    }
}

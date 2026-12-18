package ru.etu.hotel.model.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.time.LocalDate;
import ru.etu.hotel.model.enums.EmployeePosition;

/**
 * Сотрудник отеля (горничная, администратор, техник...).
 */
@Entity
@Table(name = "employees")
public class Employee extends Person {

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private EmployeePosition position;

    @Column(name = "hire_date")
    private LocalDate hireDate;

    @Column(nullable = false)
    private boolean active = true;

    protected Employee() {
    }

    public Employee(String firstName, String lastName, String phone, String email, EmployeePosition position) {
        super(firstName, lastName, phone, email);
        this.position = position;
    }

    @Override
    public String getDisplayName() {
        return getFullName() + " — " + position;
    }

    /** Может ли сотрудник получать задачи по уборке. */
    public boolean canClean() {
        return active && position == EmployeePosition.HOUSEKEEPER;
    }

    public EmployeePosition getPosition() {
        return position;
    }

    public void setPosition(EmployeePosition position) {
        this.position = position;
    }

    public LocalDate getHireDate() {
        return hireDate;
    }

    public void setHireDate(LocalDate hireDate) {
        this.hireDate = hireDate;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }
}

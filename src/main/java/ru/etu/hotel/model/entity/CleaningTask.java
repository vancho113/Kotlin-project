package ru.etu.hotel.model.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.time.LocalDateTime;
import ru.etu.hotel.exception.BusinessRuleException;
import ru.etu.hotel.model.enums.CleaningStatus;
import ru.etu.hotel.model.enums.CleaningType;

/**
 * Задача по уборке номера — элемент графика уборки.
 */
@Entity
@Table(name = "cleaning_tasks")
public class CleaningTask extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "room_id", nullable = false)
    private Room room;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "assigned_employee_id")
    private Employee assignedTo;

    @Column(name = "scheduled_date", nullable = false)
    private LocalDate scheduledDate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private CleaningType type;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private CleaningStatus status = CleaningStatus.SCHEDULED;

    @Column(length = 1000)
    private String notes;

    @Column(name = "started_at")
    private LocalDateTime startedAt;

    @Column(name = "completed_at")
    private LocalDateTime completedAt;

    protected CleaningTask() {
    }

    public CleaningTask(Room room, LocalDate scheduledDate, CleaningType type) {
        this.room = room;
        this.scheduledDate = scheduledDate;
        this.type = type;
    }

    public void assignTo(Employee employee) {
        if (status != CleaningStatus.SCHEDULED) {
            throw new BusinessRuleException("Назначить исполнителя можно только для запланированной уборки");
        }
        if (!employee.canClean()) {
            throw new BusinessRuleException(employee.getFullName() + " не может выполнять уборку");
        }
        this.assignedTo = employee;
    }

    public void start(LocalDateTime now) {
        if (status != CleaningStatus.SCHEDULED) {
            throw new BusinessRuleException("Начать можно только запланированную уборку");
        }
        if (assignedTo == null) {
            throw new BusinessRuleException("Сначала назначьте горничную");
        }
        status = CleaningStatus.IN_PROGRESS;
        startedAt = now;
    }

    /** Завершение уборки делает «грязный» номер снова доступным. */
    public void complete(LocalDateTime now) {
        if (status != CleaningStatus.IN_PROGRESS) {
            throw new BusinessRuleException("Завершить можно только начатую уборку");
        }
        status = CleaningStatus.DONE;
        completedAt = now;
        room.markCleaned();
    }

    public void cancel() {
        if (status == CleaningStatus.DONE) {
            throw new BusinessRuleException("Нельзя отменить выполненную уборку");
        }
        status = CleaningStatus.CANCELLED;
    }

    public int getDurationMinutes() {
        return type.getDurationMinutes();
    }

    public Room getRoom() {
        return room;
    }

    public Employee getAssignedTo() {
        return assignedTo;
    }

    public LocalDate getScheduledDate() {
        return scheduledDate;
    }

    public CleaningType getType() {
        return type;
    }

    public CleaningStatus getStatus() {
        return status;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }

    public LocalDateTime getStartedAt() {
        return startedAt;
    }

    public LocalDateTime getCompletedAt() {
        return completedAt;
    }
}

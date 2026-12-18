package ru.etu.hotel.model.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import ru.etu.hotel.exception.BusinessRuleException;
import ru.etu.hotel.model.enums.RoomStatus;

/**
 * Номер отеля.
 */
@Entity
@Table(name = "rooms")
public class Room extends BaseEntity {

    @Column(nullable = false, unique = true, length = 10)
    private String number;

    @Column(nullable = false)
    private int floor;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "category_id", nullable = false)
    private RoomCategory category;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private RoomStatus status = RoomStatus.AVAILABLE;

    @Column(length = 1000)
    private String description;

    protected Room() {
    }

    public Room(String number, int floor, RoomCategory category) {
        this.number = number;
        this.floor = floor;
        this.category = category;
    }

    /** Можно ли в принципе бронировать номер (не на ремонте). */
    public boolean isBookable() {
        return status != RoomStatus.MAINTENANCE;
    }

    /** Заселение гостя: номер должен быть чистым и свободным. */
    public void occupy() {
        if (status != RoomStatus.AVAILABLE) {
            throw new BusinessRuleException("Номер " + number + " не готов к заселению (статус " + status + ")");
        }
        status = RoomStatus.OCCUPIED;
    }

    /** Выезд гостя: номер требует уборки. */
    public void release() {
        status = RoomStatus.DIRTY;
    }

    /** Уборка завершена. Номер на ремонте остаётся на ремонте, занятый — занятым. */
    public void markCleaned() {
        if (status == RoomStatus.DIRTY) {
            status = RoomStatus.AVAILABLE;
        }
    }

    public void startMaintenance() {
        if (status == RoomStatus.OCCUPIED) {
            throw new BusinessRuleException("Нельзя закрыть на ремонт номер, в котором живёт гость");
        }
        status = RoomStatus.MAINTENANCE;
    }

    public void finishMaintenance() {
        if (status == RoomStatus.MAINTENANCE) {
            status = RoomStatus.DIRTY;
        }
    }

    public String getNumber() {
        return number;
    }

    public void setNumber(String number) {
        this.number = number;
    }

    public int getFloor() {
        return floor;
    }

    public void setFloor(int floor) {
        this.floor = floor;
    }

    public RoomCategory getCategory() {
        return category;
    }

    public void setCategory(RoomCategory category) {
        this.category = category;
    }

    public RoomStatus getStatus() {
        return status;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }
}

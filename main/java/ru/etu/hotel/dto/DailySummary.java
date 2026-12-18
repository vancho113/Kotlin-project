package ru.etu.hotel.dto;

import java.time.LocalDate;
import java.util.List;

/**
 * Сводка для ресепшена на день: заезды, выезды, проживающие, номера и уборки.
 */
public record DailySummary(
        LocalDate date,
        List<BookingShort> arrivals,
        List<BookingShort> departures,
        int guestsInHouse,
        long availableRooms,
        long dirtyRooms,
        long roomsInMaintenance,
        long openCleaningTasks,
        Double averageRating) {

    public record BookingShort(Long bookingId, String roomNumber, String guestName) {
    }
}

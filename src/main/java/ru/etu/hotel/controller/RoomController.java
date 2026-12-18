package ru.etu.hotel.controller;

import java.time.LocalDate;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import ru.etu.hotel.dto.ReviewResponse;
import ru.etu.hotel.dto.RoomRequest;
import ru.etu.hotel.dto.RoomResponse;
import ru.etu.hotel.model.enums.RoomStatus;
import ru.etu.hotel.service.ReviewService;
import ru.etu.hotel.service.RoomService;

@RestController
@RequestMapping("/api/rooms")
public class RoomController extends AbstractCrudController<RoomRequest, RoomResponse> {

    private final RoomService roomService;
    private final ReviewService reviewService;

    public RoomController(RoomService roomService, ReviewService reviewService) {
        super(roomService);
        this.roomService = roomService;
        this.reviewService = reviewService;
    }

    /** Свободные номера на даты: {@code /api/rooms/available?checkIn=2026-10-01&checkOut=2026-10-05&guests=2}. */
    @GetMapping("/available")
    public List<RoomResponse> available(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate checkIn,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate checkOut,
            @RequestParam(defaultValue = "1") int guests) {
        return roomService.findAvailable(checkIn, checkOut, guests);
    }

    @GetMapping("/by-status")
    public List<RoomResponse> byStatus(@RequestParam RoomStatus status) {
        return roomService.findByStatus(status);
    }

    @PostMapping("/{id}/maintenance/start")
    public RoomResponse startMaintenance(@PathVariable Long id) {
        return roomService.startMaintenance(id);
    }

    @PostMapping("/{id}/maintenance/finish")
    public RoomResponse finishMaintenance(@PathVariable Long id) {
        return roomService.finishMaintenance(id);
    }

    @GetMapping("/{id}/reviews")
    public List<ReviewResponse> reviews(@PathVariable Long id) {
        roomService.getEntity(id);
        return reviewService.findByRoom(id);
    }
}

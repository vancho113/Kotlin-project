package ru.etu.hotel.controller;

import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import ru.etu.hotel.dto.BookingResponse;
import ru.etu.hotel.dto.GuestRequest;
import ru.etu.hotel.dto.GuestResponse;
import ru.etu.hotel.service.BookingService;
import ru.etu.hotel.service.GuestService;

@RestController
@RequestMapping("/api/guests")
public class GuestController extends AbstractCrudController<GuestRequest, GuestResponse> {

    private final GuestService guestService;
    private final BookingService bookingService;

    public GuestController(GuestService guestService, BookingService bookingService) {
        super(guestService);
        this.guestService = guestService;
        this.bookingService = bookingService;
    }

    /** Поиск гостей по части фамилии. */
    @GetMapping("/search")
    public List<GuestResponse> search(@RequestParam String lastName) {
        return guestService.searchByLastName(lastName);
    }

    /** История бронирований гостя. */
    @GetMapping("/{id}/bookings")
    public List<BookingResponse> bookings(@PathVariable Long id) {
        guestService.getEntity(id); // 404, если гостя нет
        return bookingService.findAll(null, id);
    }
}

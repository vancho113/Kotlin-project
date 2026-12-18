package ru.etu.hotel.controller;

import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import ru.etu.hotel.dto.HotelExtraRequest;
import ru.etu.hotel.dto.HotelExtraResponse;
import ru.etu.hotel.service.HotelExtraService;

/**
 * Каталог дополнительных услуг.
 */
@RestController
@RequestMapping("/api/extras")
public class HotelExtraController extends AbstractCrudController<HotelExtraRequest, HotelExtraResponse> {

    private final HotelExtraService extraService;

    public HotelExtraController(HotelExtraService extraService) {
        super(extraService);
        this.extraService = extraService;
    }

    @GetMapping("/active")
    public List<HotelExtraResponse> active() {
        return extraService.findActive();
    }
}

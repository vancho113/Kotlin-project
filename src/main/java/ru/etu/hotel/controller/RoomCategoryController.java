package ru.etu.hotel.controller;

import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import ru.etu.hotel.dto.RoomCategoryRequest;
import ru.etu.hotel.dto.RoomCategoryResponse;
import ru.etu.hotel.service.RoomCategoryService;

@RestController
@RequestMapping("/api/room-categories")
public class RoomCategoryController extends AbstractCrudController<RoomCategoryRequest, RoomCategoryResponse> {

    public RoomCategoryController(RoomCategoryService service) {
        super(service);
    }
}

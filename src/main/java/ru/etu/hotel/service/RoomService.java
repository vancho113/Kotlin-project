package ru.etu.hotel.service;

import java.time.LocalDate;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.etu.hotel.dto.RoomRequest;
import ru.etu.hotel.dto.RoomResponse;
import ru.etu.hotel.exception.BusinessRuleException;
import ru.etu.hotel.model.entity.Room;
import ru.etu.hotel.model.enums.BookingStatus;
import ru.etu.hotel.model.enums.RoomStatus;
import ru.etu.hotel.model.value.StayPeriod;
import ru.etu.hotel.repository.BookingRepository;
import ru.etu.hotel.repository.RoomRepository;

@Service
public class RoomService extends AbstractCrudService<Room, RoomRequest, RoomResponse> {

    private final RoomRepository roomRepository;
    private final RoomCategoryService categoryService;
    private final BookingRepository bookingRepository;

    public RoomService(RoomRepository roomRepository, RoomCategoryService categoryService,
                       BookingRepository bookingRepository) {
        super(roomRepository, "Номер");
        this.roomRepository = roomRepository;
        this.categoryService = categoryService;
        this.bookingRepository = bookingRepository;
    }

    /** Поиск свободных номеров на даты для указанного количества гостей. */
    @Transactional(readOnly = true)
    public List<RoomResponse> findAvailable(LocalDate checkIn, LocalDate checkOut, int guests) {
        StayPeriod period = new StayPeriod(checkIn, checkOut); // валидирует даты
        return roomRepository.findAvailable(period.getCheckInDate(), period.getCheckOutDate(), guests,
                        BookingStatus.BLOCKING).stream()
                .map(RoomResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<RoomResponse> findByStatus(RoomStatus status) {
        return roomRepository.findByStatusOrderByNumber(status).stream().map(RoomResponse::from).toList();
    }

    @Transactional
    public RoomResponse startMaintenance(Long id) {
        Room room = getEntity(id);
        room.startMaintenance();
        return RoomResponse.from(room);
    }

    @Transactional
    public RoomResponse finishMaintenance(Long id) {
        Room room = getEntity(id);
        room.finishMaintenance();
        return RoomResponse.from(room);
    }

    @Override
    protected Room createEntity(RoomRequest request) {
        if (roomRepository.existsByNumber(request.number())) {
            throw new BusinessRuleException("Номер " + request.number() + " уже существует");
        }
        Room room = new Room(request.number(), request.floor(), categoryService.getEntity(request.categoryId()));
        room.setDescription(request.description());
        return room;
    }

    @Override
    protected void updateEntity(Room room, RoomRequest request) {
        if (!room.getNumber().equals(request.number()) && roomRepository.existsByNumber(request.number())) {
            throw new BusinessRuleException("Номер " + request.number() + " уже существует");
        }
        room.setNumber(request.number());
        room.setFloor(request.floor());
        room.setCategory(categoryService.getEntity(request.categoryId()));
        room.setDescription(request.description());
    }

    @Override
    protected void beforeDelete(Room room) {
        if (room.getStatus() == RoomStatus.OCCUPIED) {
            throw new BusinessRuleException("Нельзя удалить номер, в котором живёт гость");
        }
        if (bookingRepository.existsByRoomId(room.getId())) {
            throw new BusinessRuleException(
                    "У номера есть история бронирований — вместо удаления переведите его на ремонт");
        }
    }

    @Override
    protected RoomResponse toResponse(Room room) {
        return RoomResponse.from(room);
    }
}

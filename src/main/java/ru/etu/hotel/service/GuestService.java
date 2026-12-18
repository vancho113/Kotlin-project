package ru.etu.hotel.service;

import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.etu.hotel.dto.GuestRequest;
import ru.etu.hotel.dto.GuestResponse;
import ru.etu.hotel.exception.BusinessRuleException;
import ru.etu.hotel.model.entity.Guest;
import ru.etu.hotel.repository.BookingRepository;
import ru.etu.hotel.repository.GuestRepository;

@Service
public class GuestService extends AbstractCrudService<Guest, GuestRequest, GuestResponse> {

    private final GuestRepository guestRepository;
    private final BookingRepository bookingRepository;

    public GuestService(GuestRepository guestRepository, BookingRepository bookingRepository) {
        super(guestRepository, "Гость");
        this.guestRepository = guestRepository;
        this.bookingRepository = bookingRepository;
    }

    @Transactional(readOnly = true)
    public List<GuestResponse> searchByLastName(String lastNamePart) {
        return guestRepository.findByLastNameContainingIgnoreCaseOrderByLastName(lastNamePart).stream()
                .map(GuestResponse::from)
                .toList();
    }

    @Override
    protected Guest createEntity(GuestRequest request) {
        if (guestRepository.existsByPassportNumber(request.passportNumber())) {
            throw new BusinessRuleException("Гость с паспортом " + request.passportNumber() + " уже существует");
        }
        Guest guest = new Guest(request.firstName(), request.lastName(), request.phone(), request.email(),
                request.passportNumber());
        guest.setBirthDate(request.birthDate());
        guest.setNotes(request.notes());
        return guest;
    }

    @Override
    protected void updateEntity(Guest guest, GuestRequest request) {
        if (!guest.getPassportNumber().equals(request.passportNumber())
                && guestRepository.existsByPassportNumber(request.passportNumber())) {
            throw new BusinessRuleException("Гость с паспортом " + request.passportNumber() + " уже существует");
        }
        guest.setFirstName(request.firstName());
        guest.setLastName(request.lastName());
        guest.setPhone(request.phone());
        guest.setEmail(request.email());
        guest.setPassportNumber(request.passportNumber());
        guest.setBirthDate(request.birthDate());
        guest.setNotes(request.notes());
    }

    @Override
    protected void beforeDelete(Guest guest) {
        if (bookingRepository.existsByGuestId(guest.getId())) {
            throw new BusinessRuleException("Нельзя удалить гостя, у которого есть бронирования");
        }
    }

    @Override
    protected GuestResponse toResponse(Guest guest) {
        return GuestResponse.from(guest);
    }
}

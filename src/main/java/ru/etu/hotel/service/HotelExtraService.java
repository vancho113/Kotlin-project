package ru.etu.hotel.service;

import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.etu.hotel.dto.HotelExtraRequest;
import ru.etu.hotel.dto.HotelExtraResponse;
import ru.etu.hotel.exception.BusinessRuleException;
import ru.etu.hotel.model.entity.HotelExtra;
import ru.etu.hotel.repository.HotelExtraRepository;

@Service
public class HotelExtraService extends AbstractCrudService<HotelExtra, HotelExtraRequest, HotelExtraResponse> {

    private final HotelExtraRepository extraRepository;

    public HotelExtraService(HotelExtraRepository extraRepository) {
        super(extraRepository, "Дополнительная услуга");
        this.extraRepository = extraRepository;
    }

    @Transactional(readOnly = true)
    public List<HotelExtraResponse> findActive() {
        return extraRepository.findByActiveTrueOrderByName().stream().map(HotelExtraResponse::from).toList();
    }

    @Override
    protected HotelExtra createEntity(HotelExtraRequest request) {
        if (extraRepository.existsByName(request.name())) {
            throw new BusinessRuleException("Услуга «" + request.name() + "» уже существует");
        }
        HotelExtra extra = new HotelExtra(request.name(), request.description(), request.price(),
                request.chargeType());
        if (request.active() != null) {
            extra.setActive(request.active());
        }
        return extra;
    }

    @Override
    protected void updateEntity(HotelExtra extra, HotelExtraRequest request) {
        if (!extra.getName().equals(request.name()) && extraRepository.existsByName(request.name())) {
            throw new BusinessRuleException("Услуга «" + request.name() + "» уже существует");
        }
        extra.setName(request.name());
        extra.setDescription(request.description());
        extra.setPrice(request.price());
        extra.setChargeType(request.chargeType());
        if (request.active() != null) {
            extra.setActive(request.active());
        }
    }

    @Override
    protected HotelExtraResponse toResponse(HotelExtra extra) {
        return HotelExtraResponse.from(extra);
    }
}

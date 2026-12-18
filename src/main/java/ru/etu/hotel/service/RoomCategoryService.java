package ru.etu.hotel.service;

import org.springframework.stereotype.Service;
import ru.etu.hotel.dto.RoomCategoryRequest;
import ru.etu.hotel.dto.RoomCategoryResponse;
import ru.etu.hotel.exception.BusinessRuleException;
import ru.etu.hotel.model.entity.RoomCategory;
import ru.etu.hotel.repository.RoomCategoryRepository;
import ru.etu.hotel.repository.RoomRepository;

@Service
public class RoomCategoryService extends AbstractCrudService<RoomCategory, RoomCategoryRequest, RoomCategoryResponse> {

    private final RoomCategoryRepository categoryRepository;
    private final RoomRepository roomRepository;

    public RoomCategoryService(RoomCategoryRepository categoryRepository, RoomRepository roomRepository) {
        super(categoryRepository, "Категория номера");
        this.categoryRepository = categoryRepository;
        this.roomRepository = roomRepository;
    }

    @Override
    protected RoomCategory createEntity(RoomCategoryRequest request) {
        if (categoryRepository.existsByName(request.name())) {
            throw new BusinessRuleException("Категория «" + request.name() + "» уже существует");
        }
        return new RoomCategory(request.name(), request.description(), request.basePricePerNight(),
                request.capacity());
    }

    @Override
    protected void updateEntity(RoomCategory category, RoomCategoryRequest request) {
        if (!category.getName().equals(request.name()) && categoryRepository.existsByName(request.name())) {
            throw new BusinessRuleException("Категория «" + request.name() + "» уже существует");
        }
        category.setName(request.name());
        category.setDescription(request.description());
        category.setBasePricePerNight(request.basePricePerNight());
        category.setCapacity(request.capacity());
    }

    @Override
    protected void beforeDelete(RoomCategory category) {
        if (roomRepository.existsByCategoryId(category.getId())) {
            throw new BusinessRuleException("Нельзя удалить категорию, к которой относятся номера");
        }
    }

    @Override
    protected RoomCategoryResponse toResponse(RoomCategory category) {
        return RoomCategoryResponse.from(category);
    }
}

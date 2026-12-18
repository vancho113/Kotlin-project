package ru.etu.hotel.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.etu.hotel.model.entity.RoomCategory;

public interface RoomCategoryRepository extends JpaRepository<RoomCategory, Long> {

    boolean existsByName(String name);
}

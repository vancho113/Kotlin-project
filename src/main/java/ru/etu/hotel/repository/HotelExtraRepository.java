package ru.etu.hotel.repository;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import ru.etu.hotel.model.entity.HotelExtra;

public interface HotelExtraRepository extends JpaRepository<HotelExtra, Long> {

    List<HotelExtra> findByActiveTrueOrderByName();

    boolean existsByName(String name);
}

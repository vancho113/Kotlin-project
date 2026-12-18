package ru.etu.hotel.repository;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import ru.etu.hotel.model.entity.Guest;

public interface GuestRepository extends JpaRepository<Guest, Long> {

    Optional<Guest> findByPassportNumber(String passportNumber);

    boolean existsByPassportNumber(String passportNumber);

    List<Guest> findByLastNameContainingIgnoreCaseOrderByLastName(String lastNamePart);
}

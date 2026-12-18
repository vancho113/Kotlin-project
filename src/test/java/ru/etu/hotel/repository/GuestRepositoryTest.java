package ru.etu.hotel.repository;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import ru.etu.hotel.model.entity.Guest;

@DataJpaTest
class GuestRepositoryTest {

    @Autowired
    private GuestRepository guestRepository;

    @BeforeEach
    void setUp() {
        guestRepository.save(new Guest("Алексей", "Смирнов", null, null, "4510 000001"));
        guestRepository.save(new Guest("Елена", "Смирнова", null, null, "4510 000002"));
        guestRepository.save(new Guest("Дмитрий", "Морозов", null, null, "4510 000003"));
    }

    @Test
    void basicCrudMethodsWork() {
        Guest guest = guestRepository.findByPassportNumber("4510 000003").orElseThrow();
        assertThat(guest.getId()).isNotNull();
        assertThat(guest.getCreatedAt()).isNotNull();

        guestRepository.delete(guest);

        assertThat(guestRepository.findById(guest.getId())).isEmpty();
        assertThat(guestRepository.findAll()).hasSize(2);
    }

    @Test
    void searchByLastNameIgnoresCase() {
        assertThat(guestRepository.findByLastNameContainingIgnoreCaseOrderByLastName("СМИРН"))
                .extracting(Guest::getLastName)
                .containsExactly("Смирнов", "Смирнова");
    }

    @Test
    void checksPassportExistence() {
        assertThat(guestRepository.existsByPassportNumber("4510 000001")).isTrue();
        assertThat(guestRepository.existsByPassportNumber("0000 000000")).isFalse();
    }
}

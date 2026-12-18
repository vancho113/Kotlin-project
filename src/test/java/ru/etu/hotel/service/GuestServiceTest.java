package ru.etu.hotel.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import ru.etu.hotel.TestData;
import ru.etu.hotel.dto.GuestRequest;
import ru.etu.hotel.dto.GuestResponse;
import ru.etu.hotel.exception.BusinessRuleException;
import ru.etu.hotel.exception.NotFoundException;
import ru.etu.hotel.model.entity.Guest;
import ru.etu.hotel.repository.BookingRepository;
import ru.etu.hotel.repository.GuestRepository;

@ExtendWith(MockitoExtension.class)
class GuestServiceTest {

    @Mock
    private GuestRepository guestRepository;
    @Mock
    private BookingRepository bookingRepository;
    @InjectMocks
    private GuestService guestService;

    private static GuestRequest request(String lastName, String passport) {
        return new GuestRequest("Иван", lastName, null, null, passport, null, null);
    }

    @Test
    void findAllReturnsAllGuests() {
        when(guestRepository.findAll()).thenReturn(List.of(TestData.guest(1L), TestData.guest(2L)));

        assertThat(guestService.findAll()).extracting(GuestResponse::id).containsExactly(1L, 2L);
    }

    @Test
    void findByIdFailsForUnknownGuest() {
        when(guestRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> guestService.findById(99L))
                .isInstanceOf(NotFoundException.class)
                .hasMessageContaining("99");
    }

    @Test
    void createRejectsDuplicatePassport() {
        when(guestRepository.existsByPassportNumber("4510 123456")).thenReturn(true);

        assertThatThrownBy(() -> guestService.create(request("Иванов", "4510 123456")))
                .isInstanceOf(BusinessRuleException.class);
        verify(guestRepository, never()).save(any());
    }

    @Test
    void updateChangesFields() {
        Guest guest = TestData.guest(1L);
        when(guestRepository.findById(1L)).thenReturn(Optional.of(guest));
        when(guestRepository.save(guest)).thenReturn(guest);

        GuestResponse response = guestService.update(1L, request("Петров", guest.getPassportNumber()));

        assertThat(response.lastName()).isEqualTo("Петров");
    }

    @Test
    void guestWithBookingsCannotBeDeleted() {
        when(guestRepository.findById(1L)).thenReturn(Optional.of(TestData.guest(1L)));
        when(bookingRepository.existsByGuestId(1L)).thenReturn(true);

        assertThatThrownBy(() -> guestService.delete(1L)).isInstanceOf(BusinessRuleException.class);
        verify(guestRepository, never()).delete(any());
    }

    @Test
    void guestWithoutBookingsIsDeleted() {
        Guest guest = TestData.guest(1L);
        when(guestRepository.findById(1L)).thenReturn(Optional.of(guest));

        guestService.delete(1L);

        verify(guestRepository).delete(guest);
    }
}

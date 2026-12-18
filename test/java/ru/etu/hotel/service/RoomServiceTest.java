package ru.etu.hotel.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static ru.etu.hotel.TestData.MONDAY;

import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import ru.etu.hotel.TestData;
import ru.etu.hotel.dto.RoomRequest;
import ru.etu.hotel.dto.RoomResponse;
import ru.etu.hotel.exception.BusinessRuleException;
import ru.etu.hotel.model.entity.Room;
import ru.etu.hotel.model.enums.RoomStatus;
import ru.etu.hotel.repository.BookingRepository;
import ru.etu.hotel.repository.RoomRepository;

@ExtendWith(MockitoExtension.class)
class RoomServiceTest {

    @Mock
    private RoomRepository roomRepository;
    @Mock
    private RoomCategoryService categoryService;
    @Mock
    private BookingRepository bookingRepository;
    @InjectMocks
    private RoomService roomService;

    private final Room room = TestData.room(1L, "101", 3000, 2);

    @Test
    void createTakesPriceAndCapacityFromCategory() {
        when(categoryService.getEntity(1L)).thenReturn(TestData.category(3000, 2));
        when(roomRepository.save(any(Room.class))).thenAnswer(invocation -> invocation.getArgument(0));

        RoomResponse response = roomService.create(new RoomRequest("105", 1, 1L, null));

        assertThat(response.number()).isEqualTo("105");
        assertThat(response.capacity()).isEqualTo(2);
        assertThat(response.status()).isEqualTo(RoomStatus.AVAILABLE);
    }

    @Test
    void createRejectsDuplicateNumber() {
        when(roomRepository.existsByNumber("101")).thenReturn(true);

        assertThatThrownBy(() -> roomService.create(new RoomRequest("101", 1, 1L, null)))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void findAvailableValidatesDates() {
        assertThatThrownBy(() -> roomService.findAvailable(MONDAY, MONDAY, 1))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void occupiedRoomCannotBeDeletedOrRepaired() {
        room.occupy();
        when(roomRepository.findById(1L)).thenReturn(Optional.of(room));

        assertThatThrownBy(() -> roomService.delete(1L)).isInstanceOf(BusinessRuleException.class);
        assertThatThrownBy(() -> roomService.startMaintenance(1L)).isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void roomWithBookingHistoryCannotBeDeleted() {
        when(roomRepository.findById(1L)).thenReturn(Optional.of(room));
        when(bookingRepository.existsByRoomId(1L)).thenReturn(true);

        assertThatThrownBy(() -> roomService.delete(1L)).isInstanceOf(BusinessRuleException.class);
        verify(roomRepository, never()).delete(any());
    }

    @Test
    void roomNeedsCleaningAfterMaintenance() {
        when(roomRepository.findById(1L)).thenReturn(Optional.of(room));

        assertThat(roomService.startMaintenance(1L).status()).isEqualTo(RoomStatus.MAINTENANCE);
        assertThat(roomService.finishMaintenance(1L).status()).isEqualTo(RoomStatus.DIRTY);
    }
}

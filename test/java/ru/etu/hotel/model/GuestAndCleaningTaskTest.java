package ru.etu.hotel.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static ru.etu.hotel.TestData.MONDAY;

import org.junit.jupiter.api.Test;
import ru.etu.hotel.TestData;
import ru.etu.hotel.exception.BusinessRuleException;
import ru.etu.hotel.model.entity.CleaningTask;
import ru.etu.hotel.model.entity.Employee;
import ru.etu.hotel.model.entity.Guest;
import ru.etu.hotel.model.entity.Room;
import ru.etu.hotel.model.enums.CleaningStatus;
import ru.etu.hotel.model.enums.CleaningType;
import ru.etu.hotel.model.enums.EmployeePosition;
import ru.etu.hotel.model.enums.LoyaltyLevel;
import ru.etu.hotel.model.enums.RoomStatus;

class GuestAndCleaningTaskTest {

    @Test
    void loyaltyLevelGrowsWithStays() {
        Guest guest = TestData.guest(1L);
        assertThat(guest.getLoyaltyLevel()).isEqualTo(LoyaltyLevel.NONE);

        for (int i = 0; i < 3; i++) {
            guest.registerCompletedStay();
        }
        assertThat(guest.getLoyaltyLevel()).isEqualTo(LoyaltyLevel.SILVER);

        for (int i = 0; i < 7; i++) {
            guest.registerCompletedStay();
        }
        assertThat(guest.getLoyaltyLevel()).isEqualTo(LoyaltyLevel.GOLD);
    }

    @Test
    void completedCleaningMakesDirtyRoomAvailable() {
        Room room = TestData.room(1L, "101", 1000, 2);
        room.release(); // после выезда — DIRTY
        CleaningTask task = new CleaningTask(room, MONDAY, CleaningType.CHECKOUT);

        task.assignTo(TestData.housekeeper(1L, "Иванова"));
        task.start(MONDAY.atTime(12, 0));
        task.complete(MONDAY.atTime(12, 45));

        assertThat(task.getStatus()).isEqualTo(CleaningStatus.DONE);
        assertThat(room.getStatus()).isEqualTo(RoomStatus.AVAILABLE);
    }

    @Test
    void onlyHousekeeperCanBeAssigned() {
        CleaningTask task = new CleaningTask(TestData.room(1L, "101", 1000, 2), MONDAY, CleaningType.DAILY);
        Employee technician = new Employee("Игорь", "Кузнецов", null, null, EmployeePosition.TECHNICIAN);

        assertThatThrownBy(() -> task.assignTo(technician)).isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void cannotStartWithoutAssignee() {
        CleaningTask task = new CleaningTask(TestData.room(1L, "101", 1000, 2), MONDAY, CleaningType.DAILY);

        assertThatThrownBy(() -> task.start(MONDAY.atTime(10, 0))).isInstanceOf(BusinessRuleException.class);
    }
}

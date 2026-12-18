package ru.etu.hotel.repository;

import java.time.LocalDate;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import ru.etu.hotel.model.entity.CleaningTask;
import ru.etu.hotel.model.enums.CleaningStatus;
import ru.etu.hotel.model.enums.CleaningType;

public interface CleaningTaskRepository extends JpaRepository<CleaningTask, Long> {

    @Query("select t from CleaningTask t where t.scheduledDate = :date order by t.room.number")
    List<CleaningTask> findByDate(@Param("date") LocalDate date);

    @Query("""
            select t from CleaningTask t
            where t.assignedTo.id = :employeeId and t.scheduledDate = :date
            order by t.room.number
            """)
    List<CleaningTask> findByEmployeeAndDate(@Param("employeeId") Long employeeId, @Param("date") LocalDate date);

    boolean existsByRoomIdAndScheduledDateAndTypeAndStatusNot(Long roomId, LocalDate date,
                                                               CleaningType type, CleaningStatus status);

    long countByScheduledDateAndStatusIn(LocalDate date, List<CleaningStatus> statuses);
}

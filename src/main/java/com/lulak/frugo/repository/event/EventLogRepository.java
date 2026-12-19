package com.lulak.frugo.repository.event;

import com.lulak.frugo.dto.event.AdminEventLogListDto;
import com.lulak.frugo.model.event.EventLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import org.springframework.data.repository.query.Param;

public interface EventLogRepository extends JpaRepository<EventLog, Long> {

    @Query("""
        SELECT new com.lulak.frugo.dto.event.AdminEventLogListDto(
            el.id,
            el.reference,
            eld.code,
            el.startedAt,
            el.finishedAt,
            el.status,
            CONCAT(e.firstName, ' ', e.lastName),
            el.description 
        )
        FROM EventLog el
        JOIN el.eventLogDefinition eld
        LEFT JOIN el.employee e
        WHERE (:id IS NULL OR el.id = :id)
          AND (:eventCode IS NULL OR LOWER(eld.code) LIKE LOWER(CONCAT('%', :eventCode, '%')))
          AND (:employeeName IS NULL OR LOWER(CONCAT(COALESCE(e.firstName, ''), ' ', COALESCE(e.lastName, ''))) LIKE LOWER(CONCAT('%', :employeeName, '%')))
          AND (:description IS NULL OR LOWER(el.description) LIKE LOWER(CONCAT('%', :description, '%')))
        ORDER BY el.id DESC 
    """)
    List<AdminEventLogListDto> getAllEventLogs(@Param("id") Long id,
                                               @Param("eventCode") String eventCode,
                                               @Param("employeeName") String employeeName,
                                               @Param("description") String description);
}

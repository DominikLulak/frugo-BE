package com.lulak.frugo.repository.referenceData;

import com.lulak.frugo.dto.referenceData.AdminShiftDto;
import com.lulak.frugo.model.employee.Shift;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface ShiftRepository extends JpaRepository<Shift, Integer> {

    @Query("""
        SELECT new com.lulak.frugo.dto.referenceData.AdminShiftDto(
            s.id,
            s.code,
            s.description
        )
        FROM Shift s
        WHERE (:code IS NULL OR LOWER(s.code) LIKE LOWER(CONCAT('%', :code, '%')))
          AND (:description IS NULL OR LOWER(s.description) LIKE LOWER(CONCAT('%', :description, '%')))
        ORDER BY s.id
    """)
    List<AdminShiftDto> getAllShifts(@org.springframework.data.repository.query.Param("code") String code,
                                     @org.springframework.data.repository.query.Param("description") String description);
}

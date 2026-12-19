package com.lulak.frugo.repository.referenceData;

import com.lulak.frugo.dto.referenceData.AdminStatusDto;
import com.lulak.frugo.model.Status;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface StatusRepository extends JpaRepository<Status, Integer> {

    @Query("""
        SELECT new com.lulak.frugo.dto.referenceData.AdminStatusDto(
            s.id,
            s.code,
            s.name,
            s.description
        )
        FROM Status s
        WHERE (:code IS NULL OR LOWER(s.code) LIKE LOWER(CONCAT('%', :code, '%')))
          AND (:name IS NULL OR LOWER(s.name) LIKE LOWER(CONCAT('%', :name, '%')))
          AND (:description IS NULL OR LOWER(s.description) LIKE LOWER(CONCAT('%', :description, '%')))
        ORDER BY s.id
    """)
    List<AdminStatusDto> getAllStatuses(@org.springframework.data.repository.query.Param("code") String code,
                                        @org.springframework.data.repository.query.Param("name") String name,
                                        @org.springframework.data.repository.query.Param("description") String description);

    Optional<Status> findByCode(String code);
}

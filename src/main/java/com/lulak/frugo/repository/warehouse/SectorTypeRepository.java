package com.lulak.frugo.repository.warehouse;

import com.lulak.frugo.dto.warehouse.AdminWarehouseSectorTypeDto;
import com.lulak.frugo.model.warehouse.SectorType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface SectorTypeRepository extends JpaRepository<SectorType, Integer> {

    @Query("""
        SELECT new com.lulak.frugo.dto.warehouse.AdminWarehouseSectorTypeDto(
            st.id,
            st.code,
            st.name,
            st.description
        )
        FROM SectorType st
        WHERE (:code IS NULL OR LOWER(st.code) LIKE LOWER(CONCAT('%', :code, '%')))
          AND (:name IS NULL OR LOWER(st.name) LIKE LOWER(CONCAT('%', :name, '%')))
          AND (:description IS NULL OR LOWER(st.description) LIKE LOWER(CONCAT('%', :description, '%')))
        ORDER BY st.id
    """)
    List<AdminWarehouseSectorTypeDto> getAllSectorTypes(@org.springframework.data.repository.query.Param("code") String code,
                                                        @org.springframework.data.repository.query.Param("name") String name,
                                                        @org.springframework.data.repository.query.Param("description") String description);

    boolean existsByCode(String sectorTypeCode);

    boolean existsByName(String sectorTypeName);

    boolean existsByCodeAndIdNot(String sectorTypeCode, Integer sectorTypeId);

    boolean existsByNameAndIdNot(String sectorTypeName, Integer sectorTypeId);
}

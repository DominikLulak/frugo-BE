package com.lulak.frugo.repository.warehouse;

import com.lulak.frugo.dto.warehouse.AdminWarehouseListDto;
import com.lulak.frugo.dto.warehouse.AdminWarehouseLocationListDto;
import com.lulak.frugo.dto.warehouse.AdminWarehouseSectorDetailDto;
import com.lulak.frugo.dto.warehouse.AdminWarehouseSectorListDto;
import com.lulak.frugo.model.warehouse.Warehouse;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface WarehouseRepository extends JpaRepository<Warehouse, Integer> {

    @Query("""
        SELECT new com.lulak.frugo.dto.warehouse.AdminWarehouseListDto(
            w.id,
            w.code,
            w.name,
            w.description
        )
        FROM Warehouse w
        WHERE (:code IS NULL OR LOWER(w.code) LIKE LOWER(CONCAT('%', :code, '%')))
          AND (:name IS NULL OR LOWER(w.name) LIKE LOWER(CONCAT('%', :name, '%')))
          AND (:description IS NULL OR LOWER(w.description) LIKE LOWER(CONCAT('%', :description, '%')))
        ORDER BY w.id
    """)
    List<AdminWarehouseListDto> getAllWarehouses(@Param("code") String code,
                                                 @Param("name") String name,
                                                 @Param("description") String description);

    @Query("""
        SELECT new com.lulak.frugo.dto.warehouse.AdminWarehouseSectorListDto(
            s.id,
            s.code,
            s.name,
            st.id,
            st.code,
            st.name,
            s.description
        )
        FROM Sector s
        JOIN s.type st
        WHERE s.warehouse.id = :warehouseId
        ORDER BY s.id
    """)
    List<AdminWarehouseSectorListDto> getWarehouseSectors(
            @Param("warehouseId") Integer warehouseId
    );

    @Query("""
        SELECT new com.lulak.frugo.dto.warehouse.AdminWarehouseLocationListDto(
            l.id,
            l.code,
            l.aisle,
            l.rack,
            l.level,
            l.position,
            l.canBeOrdered,
            l.terminal
        )
        FROM Location l
        WHERE l.sector.id = :sectorId
        ORDER BY l.id
    """)
    List<AdminWarehouseLocationListDto> getSectorLocations(
            @Param("sectorId") Integer sectorId
    );

    boolean existsByCode(String code);

    boolean existsByName(String name);

    boolean existsByCodeAndIdNot(String code, Integer warehouseId);

    boolean existsByNameAndIdNot(String name, Integer warehouseId);
}

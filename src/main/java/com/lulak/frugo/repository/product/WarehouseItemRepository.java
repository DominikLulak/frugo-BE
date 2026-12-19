package com.lulak.frugo.repository.product;

import com.lulak.frugo.dto.product.AdminWarehouseItemDetailDto;
import com.lulak.frugo.model.product.WarehouseItem;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface WarehouseItemRepository extends JpaRepository<WarehouseItem, Integer>, WarehouseItemSearchRepository {

    boolean existsByLocation_Id(Integer locationId);

    @Query("""
        SELECT new com.lulak.frugo.dto.product.AdminWarehouseItemDetailDto(
            w.id,
            c.code,
            pt.name,
            p.name,
            p.productCode,
            pallet.palletNumber,
            w.etiNumber,
            packaging.code,
            w.quantityPerPackage,
            subpackaging.code,
            w.quantityPerSubpackage,
            w.quantity,
            w.allocatedQuantity,
            (w.quantity - w.allocatedQuantity),
            country.code,
            w.receivedAt,
            w.expirationDate,
            wh.code,
            l.code,
            l.terminal
        )
        FROM WarehouseItem w
        JOIN w.product p
        JOIN p.productType pt
        JOIN pt.category c
        JOIN w.packagingType packaging
        LEFT JOIN w.subpackageType subpackaging
        JOIN w.countryOfOrigin country
        JOIN w.location l
        JOIN l.sector s
        JOIN s.warehouse wh
        LEFT JOIN PalletWarehouseItem pwi
            ON pwi.warehouseItem.id = w.id
        LEFT JOIN pwi.pallet pallet
        
        WHERE w.id = :id
    """)
    AdminWarehouseItemDetailDto getWarehouseItemDetail(
            @Param("id") Integer id
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT wi
        FROM WarehouseItem wi
        WHERE wi.product.id = :productId
            AND wi.location.canBeOrdered = true
            AND wi.quantity > wi.allocatedQuantity
            AND wi.expirationDate >= CURRENT_DATE 
        ORDER BY 
            wi.expirationDate ASC,
            wi.receivedAt ASC,
            wi.id ASC
    """)
    List<WarehouseItem> findAvailableItemsForAllocation(
            @Param("productId") Integer productId
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT wi
        FROM WarehouseItem wi
        WHERE wi.etiNumber = :etiNumber
    """)
    Optional<WarehouseItem> findByEtiNumberForUpdate(
            @Param("etiNumber") String etiNumber
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT wi
        FROM WarehouseItem wi
        WHERE wi.id = :id
    """)
    Optional<WarehouseItem> findByIdForUpdate(
            @Param("id") Integer id
    );
}

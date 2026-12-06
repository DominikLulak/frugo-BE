package com.lulak.frugo.repository.pallet;

import com.lulak.frugo.dto.pallet.AdminPalletWarehouseItemDto;
import com.lulak.frugo.model.pallet.PalletWarehouseItem;
import com.lulak.frugo.model.pallet.PalletWarehouseItemId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface PalletWarehouseItemRepository extends JpaRepository<PalletWarehouseItem, PalletWarehouseItemId> {

    @Query("""
        SELECT new com.lulak.frugo.dto.pallet.AdminPalletWarehouseItemDto(
            wi.product.productCode,
            wi.product.productType.category.code,
            wi.product.productType.name,
            wi.product.name,
            wi.etiNumber,
            wi.quantity
        )
        FROM PalletWarehouseItem pwi
        JOIN pwi.warehouseItem wi
        WHERE pwi.pallet.id = :palletId
    """)
    List<AdminPalletWarehouseItemDto> getPalletItems(
            @Param("palletId") Integer palletId
    );


    @Query("""
        SELECT new com.lulak.frugo.dto.pallet.AdminPalletWarehouseItemDto(
            p.productCode,
            c.code,
            pt.name,
            p.name,
            wi.etiNumber,
            wi.quantity
        )
        FROM PalletWarehouseItem pwi
        JOIN pwi.warehouseItem.product p
        JOIN p.productType.category c
        JOIN p.productType pt
        JOIN pwi.warehouseItem wi
        WHERE pwi.pallet.id = :id
    """)
    List<AdminPalletWarehouseItemDto> findByPalletId(
            @Param("id") Integer id
    );


    boolean existsByWarehouseItem_Id(Integer warehouseItemId);

    List<PalletWarehouseItem> findAllByPallet_Id(Integer id);
}

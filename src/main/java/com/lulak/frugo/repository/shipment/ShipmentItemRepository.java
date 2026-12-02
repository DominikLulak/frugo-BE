package com.lulak.frugo.repository.shipment;

import com.lulak.frugo.dto.shipment.AdminShipmentItemDto;
import com.lulak.frugo.model.shipment.ShipmentItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import javax.swing.text.html.Option;
import java.util.List;
import java.util.Optional;

public interface ShipmentItemRepository extends JpaRepository<ShipmentItem, Integer> {

    @Query("""
        SELECT NEW com.lulak.frugo.dto.shipment.AdminShipmentItemDto(
            si.pallet.id,
            si.pallet.palletNumber,
            si.pallet.closed,
            si.status.code
        )
        FROM ShipmentItem si
        WHERE si.shipment.id = :shipmentId
    """)
    List<AdminShipmentItemDto> getShipmentPallet(
            @Param("shipmentId")Integer shipmentId
    );

    @Query("""
        SELECT si
        FROM ShipmentItem si
        JOIN FETCH si.shipment s
        JOIN FETCH s.order
        WHERE si.pallet.id = :palletId
    """)
    Optional<ShipmentItem> findByPalletIdWithShipmentAndOrder(
            @Param("palletId") Integer palletId
    );

    boolean existsByPallet_Id(Integer palletId);

    Optional<ShipmentItem> findByPallet_Id(Integer palletId);

    List<ShipmentItem> findAllByShipment_Id(Integer shipmentId);
}

package com.lulak.frugo.repository.shipment;

import com.lulak.frugo.dto.shipment.AdminShipmentListDto;
import com.lulak.frugo.model.shipment.Shipment;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface ShipmentRepository extends JpaRepository<Shipment, Integer> {

    @Query("""
        SELECT new com.lulak.frugo.dto.shipment.AdminShipmentListDto(
            s.id,
            s.shipmentNumber,
            s.order.orderNumber,
            s.status.code
        )
        FROM Shipment s
        WHERE
            (
                COALESCE(:shipmentNumber, '') = ''
                OR s.shipmentNumber LIKE CONCAT('%', COALESCE(:shipmentNumber, ''), '%') 
            )
        
        AND (
            COALESCE(:orderNumber, '') = ''
            OR s.order.orderNumber LIKE CONCAT('%', COALESCE(:orderNumber, ''), '%') 
        )
        
        AND (
            COALESCE(:statusCode, '') = ''
            OR s.status.code = COALESCE(:statusCode, '') 
        )
    """)
    List<AdminShipmentListDto> getFiltered(
            @Param("shipmentNumber") String shipmentNumber,
            @Param("orderNumber") String orderNumber,
            @Param("statusCode") String statusCode
    );

    @Query("""
        SELECT s
        FROM Shipment s
        WHERE s.id = :id
    """)
    Shipment findShipmentById(
            @Param("id") Integer id
    );

    Optional<Shipment> findByOrder_Id(Integer orderId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT s
        FROM Shipment s
        WHERE s.id = :shipmentId
    """)
    Optional<Shipment> findByIdForUpdate(
            @Param("shipmentId") Integer shipmentId
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT s
        FROM Shipment s
        WHERE s.order.id = :orderId
    """)
    Optional<Shipment> findByOrderIdForUpdate(
            @Param("orderId") Integer orderId
    );

    @Query("""
        SELECT new com.lulak.frugo.dto.shipment.AdminShipmentListDto(
            s.id,
            s.shipmentNumber,
            s.order.orderNumber,
            s.status.code
        )
        FROM Shipment s
        WHERE s.status.code = :statusCode
          AND (
                s.processingEmployee IS NULL
                OR s.processingLockExpiresAt IS NULL
                OR s.processingLockExpiresAt <= :now
                OR s.processingEmployee.id = :employeeId
          )
        ORDER BY s.id ASC
    """)
    List<AdminShipmentListDto> findAvailableForProcessing(
            @Param("statusCode") String statusCode,
            @Param("employeeId") Integer employeeId,
            @Param("now") LocalDateTime now
    );
}

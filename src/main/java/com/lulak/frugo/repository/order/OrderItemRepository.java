package com.lulak.frugo.repository.order;

import com.lulak.frugo.dto.order.AdminOrderItemDetailDto;
import com.lulak.frugo.dto.order.picking.PickingTaskDto;
import com.lulak.frugo.model.order.OrderItem;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface OrderItemRepository extends JpaRepository<OrderItem, Integer> {

    @Query("""
        SELECT new com.lulak.frugo.dto.order.AdminOrderItemDetailDto(
            oi.id,
            wi.product.id,
            wi.id,
            wi.product.productCode,
            oi.order.orderNumber,
            wi.product.productType.category.code,
            wi.product.productType.name,
            wi.product.name,
            wi.etiNumber,
            oi.quantity,
            oi.pickedQuantity,
            oi.status.code
        )
        FROM OrderItem oi
        JOIN oi.warehouseItem wi
        WHERE oi.order.id = :orderId
        ORDER BY oi.id
    """)
    List<AdminOrderItemDetailDto> getOrderItems(
            @Param("orderId") Integer orderId
    );

    Optional<OrderItem> findByIdAndOrderId(
            Integer itemId,
            Integer orderId
    );

    void deleteByOrderId(Integer orderId);

    boolean existsByOrderIdAndPickedQuantityGreaterThan(
            Integer orderId,
            Integer pickedQuantity
    );

    boolean existsByOrderIdAndWarehouseItemProductId(
            Integer orderId,
            Integer productId
    );

    List<OrderItem> findAllByOrderIdAndWarehouseItemProductId(
            Integer orderId,
            Integer productId
    );

    long countByOrderId(Integer orderId);

    List<OrderItem> findAllByOrderId(Integer orderId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT oi
        FROM OrderItem oi
        WHERE oi.id = :itemId
            AND oi.order.id = :orderId
    """)
    Optional<OrderItem> findByIdAndOrderIdForUpdate(
            @Param("itemId") Integer itemId,
            @Param("orderId") Integer orderId
    );

    @Query("""
        SELECT new com.lulak.frugo.dto.order.picking.PickingTaskDto(
            oi.id,
            wi.id,
            wi.etiNumber,
            wi.quantity,
            product.id,
            product.productCode,
            product.name,
            category.code,
            warehouse.code,
            sector.code,
            location.code,
            location.aisle,
            location.rack,
            location.level,
            location.position,
            oi.quantity,
            oi.pickedQuantity,
            oi.quantity - oi.pickedQuantity,
            wi.quantityPerPackage
        )
        FROM OrderItem oi
        JOIN oi.warehouseItem wi
        JOIN wi.product product
        JOIN product.productType productType
        JOIN productType.category category
        JOIN wi.location location
        JOIN location.sector sector
        JOIN sector.warehouse warehouse
        WHERE oi.order.id = :orderId
            AND oi.pickedQuantity < oi.quantity
        ORDER BY 
            warehouse.code,
            sector.code,
            location.aisle,
            location.rack,
            location.level,
            location.position,
            oi.id
    """)
    List<PickingTaskDto> findPendingPickingTasks(
            @Param("orderId") Integer orderId
    );

    @Query("""
    SELECT new com.lulak.frugo.dto.order.picking.PickingTaskDto(
        oi.id,
        wi.id,
        wi.etiNumber,
        wi.quantity,
        product.id,
        product.productCode,
        product.name,
        category.code,
        warehouse.code,
        sector.code,
        location.code,
        location.aisle,
        location.rack,
        location.level,
        location.position,
        oi.quantity,
        oi.pickedQuantity,
        oi.quantity - oi.pickedQuantity,
        wi.quantityPerPackage
    )
    FROM OrderItem oi
    JOIN oi.warehouseItem wi
    JOIN wi.product product
    JOIN product.productType productType
    JOIN productType.category category
    JOIN wi.location location
    JOIN location.sector sector
    JOIN sector.warehouse warehouse
    WHERE oi.order.id = :orderId
    ORDER BY
        warehouse.code,
        sector.code,
        location.aisle,
        location.rack,
        location.level,
        location.position,
        oi.id
""")
    List<PickingTaskDto> findAllPickingTasks(
            @Param("orderId") Integer orderId
    );
}

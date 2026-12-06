package com.lulak.frugo.repository.order;

import com.lulak.frugo.dto.order.AdminOrderListDto;
import com.lulak.frugo.model.order.Order;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.time.LocalDateTime;

public interface OrderRepository extends JpaRepository<Order, Integer> {

    @Query("""
        SELECT new com.lulak.frugo.dto.order.AdminOrderListDto(
            o.id,
            o.orderNumber,
            o.customer.name,
            o.createdAt,
            o.status.code
        )
        FROM Order o
        WHERE
            (
                COALESCE(:orderNumber, '') = ''
                OR o.orderNumber LIKE CONCAT('%', COALESCE(:orderNumber, ''), '%')
            )
    
        AND (
            COALESCE(:customerName, '') = ''
            OR LOWER(o.customer.name)
                LIKE LOWER(CONCAT('%', COALESCE(:customerName, ''), '%'))
        )
    
        AND (
            COALESCE(:statusCode, '') = ''
            OR o.status.code = COALESCE(:statusCode, '')
        )
        ORDER BY o.id
    """)
    List<AdminOrderListDto> getFilteredOrders(
            @Param("orderNumber") String orderNumber,
            @Param("customerName") String customerName,
            @Param("statusCode") String statusCode

    );

    @Query("""
        SELECT o
        FROM Order o
        WHERE o.id = :id
    """)
    Order findOrderById(
            @Param("id") Integer id
    );

    boolean existsByCustomerId(Integer customerId);

    @Query("""
        SELECT o
        FROM Order o
        WHERE o.status.code = :statusCode
          AND (
                o.pickingEmployee IS NULL
                OR o.pickingLockExpiresAt IS NULL
                OR o.pickingLockExpiresAt <= :now
                OR o.pickingEmployee.id = :employeeId
          )
        ORDER BY o.createdAt ASC
    """)
    List<Order> findAvailableForPicking(
            @Param("statusCode") String statusCode,
            @Param("employeeId") Integer employeeId,
            @Param("now") LocalDateTime now
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT o
        FROM Order o
        WHERE o.id = :id
    """)
    Optional<Order> findByIdForUpdate(
            @Param("id") Integer id
    );
}

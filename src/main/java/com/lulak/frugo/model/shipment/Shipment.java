package com.lulak.frugo.model.shipment;

import com.lulak.frugo.model.Status;
import com.lulak.frugo.model.order.Order;
import com.lulak.frugo.model.employee.Employee;
import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "shipment")
public class Shipment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(nullable = false, unique = true)
    private String shipmentNumber;

    @ManyToOne
    @JoinColumn(name = "order_id", nullable = false, unique = true)
    private Order order;

    @ManyToOne
    @JoinColumn(name = "status_id", nullable = false)
    private Status status;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "processing_employee_id")
    private Employee processingEmployee;

    @Column(name = "processing_lock_expires_at")
    private LocalDateTime processingLockExpiresAt;

    public Integer getId(){ return id; }

    public String getShipmentNumber(){ return shipmentNumber; }
    public void setShipmentNumber(String shipmentNumber){ this.shipmentNumber = shipmentNumber; }

    public Order getOrder(){ return order; }
    public void setOrder(Order order){ this.order = order; }

    public Status getStatus(){ return status; }
    public void setStatus(Status status){ this.status = status; }

    public Employee getProcessingEmployee(){ return processingEmployee; }
    public void setProcessingEmployee(Employee processingEmployee){ this.processingEmployee = processingEmployee; }

    public LocalDateTime getProcessingLockExpiresAt(){ return processingLockExpiresAt; }
    public void setProcessingLockExpiresAt(LocalDateTime processingLockExpiresAt){ this.processingLockExpiresAt = processingLockExpiresAt; }
}

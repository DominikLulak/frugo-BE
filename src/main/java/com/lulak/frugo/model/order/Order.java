package com.lulak.frugo.model.order;

import com.lulak.frugo.model.customer.Customer;
import com.lulak.frugo.model.Status;
import com.lulak.frugo.model.employee.Employee;
import jakarta.persistence.*;

import java.time.LocalDateTime;
import java.util.List;

@Entity
@Table(name = "orders")
public class Order {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(name = "order_number", nullable = false, unique = true)
    private String orderNumber;

    @ManyToOne
    @JoinColumn(name = "customer_id", nullable = false)
    private Customer customer;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @ManyToOne
    @JoinColumn(name = "status_id", nullable = false)
    private Status status;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "picking_employee_id")
    private Employee pickingEmployee;

    @Column(name = "picking_lock_expires_at")
    private LocalDateTime pickingLockExpiresAt;

    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL)
    private List<OrderItem> items;

    public Integer getId(){ return id; }

    public String getOrderNumber(){ return orderNumber; }
    public void setOrderNumber(String orderNumber){ this.orderNumber = orderNumber; }

    public Customer getCustomer(){ return customer; }
    public void setCustomer(Customer customer){ this.customer = customer; }

    public LocalDateTime getCreatedAt(){ return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt){ this.createdAt = createdAt; }

    public Status getStatus(){ return status; }
    public void setStatus(Status status){ this.status = status; }

    public Employee getPickingEmployee(){ return pickingEmployee; }
    public void setPickingEmployee(Employee pickingEmployee){ this.pickingEmployee = pickingEmployee; }

    public LocalDateTime getPickingLockExpiresAt(){ return pickingLockExpiresAt; }
    public void setPickingLockExpiresAt(LocalDateTime pickingLockExpiresAt){ this.pickingLockExpiresAt = pickingLockExpiresAt; }

    public List<OrderItem> getItems(){ return items; }
    public void setItems(List<OrderItem> items){ this.items = items; }
}

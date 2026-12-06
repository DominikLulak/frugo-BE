package com.lulak.frugo.controller.admin;

import com.lulak.frugo.dto.order.picking.*;
import com.lulak.frugo.service.order.picking.OrderPickingService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;
import java.util.List;

@RestController
@RequestMapping("/api/admin/order-picking")
@CrossOrigin("*")
public class AdminOrderPickingController {

    private final OrderPickingService orderPickingService;

    public AdminOrderPickingController(
            OrderPickingService orderPickingService
    ) {
        this.orderPickingService = orderPickingService;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('ORDERS_PICK')")
    public List<PickingOrderListDto> getReleasedOrders(){
        return orderPickingService.getReleasedOrder();
    }

    @PostMapping("/{orderId}/claim")
    @PreAuthorize("hasAuthority('ORDERS_PICK')")
    public ResponseEntity<Void> claimOrder(
            @PathVariable Integer orderId
    ){
        orderPickingService.claimOrder(orderId);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{orderId}/claim/heartbeat")
    @PreAuthorize("hasAuthority('ORDERS_PICK')")
    public ResponseEntity<Void> renewOrderClaim(
            @PathVariable Integer orderId
    ){
        orderPickingService.renewOrderClaim(orderId);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{orderId}/claim")
    @PreAuthorize("hasAuthority('ORDERS_PICK')")
    public ResponseEntity<Void> releaseOrderClaim(
            @PathVariable Integer orderId
    ){
        orderPickingService.releaseOrderClaim(orderId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{orderId}")
    @PreAuthorize("hasAuthority('ORDERS_PICK')")
    public OrderPickingDetailDto getPickingDetail(
            @PathVariable Integer orderId
    ){
        return orderPickingService.getPickingDetail(orderId);
    }

    @PostMapping("/{orderId}/items")
    @PreAuthorize("hasAuthority('ORDERS_PICK')")
    public PickingOrderItemResultDto pickItem(
            @PathVariable Integer orderId,
            @Valid @RequestBody PickingOrderItemRequestDto request
    ){
        return orderPickingService.pickItem(orderId, request);
    }

    @PostMapping("/{orderId}/pallets")
    @PreAuthorize("hasAuthority('ORDERS_PICK')")
    public ResponseEntity<PickingPalletDto> createAdditionalPallet(
            @PathVariable Integer orderId
    ){
        PickingPalletDto pallet =
                orderPickingService.createAdditionalPallet(orderId);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(pallet);
    }

    @PatchMapping("/{orderId}/pallets/{palletId}/close")
    @PreAuthorize("hasAuthority('ORDERS_PICK')")
    public PickingPalletDto closePallet(
            @PathVariable Integer orderId,
            @PathVariable Integer palletId
    ){
        return orderPickingService.closePallet(orderId, palletId);
    }

    @PostMapping("/{orderId}/finish")
    @PreAuthorize("hasAuthority('ORDERS_PICK')")
    public ResponseEntity<Void> finishPicking(
            @PathVariable Integer orderId
    ){
        orderPickingService.finishPicking(orderId);
        return ResponseEntity.noContent().build();
    }
}

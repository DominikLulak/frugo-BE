package com.lulak.frugo.controller.admin;

import com.lulak.frugo.dto.product.AdminWarehouseItemDetailDto;
import com.lulak.frugo.dto.product.StockItemSearchPageDto;
import com.lulak.frugo.dto.product.StockItemSearchRequestDto;
import com.lulak.frugo.dto.product.transactions.MoveStockItemDto;
import com.lulak.frugo.dto.product.transactions.SplitStockItemDto;
import com.lulak.frugo.model.product.WarehouseItem;
import com.lulak.frugo.service.product.AdminWarehouseItemService;
import com.lulak.frugo.service.product.transactions.WarehouseItemMovementService;
import com.lulak.frugo.service.product.transactions.WarehouseItemSplitService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import javax.validation.Valid;

@RestController
@RequestMapping("/api/admin/products/stock")
@CrossOrigin("*")
public class AdminWarehouseItemController {

    private final AdminWarehouseItemService adminWarehouseItemService;
    private final WarehouseItemMovementService warehouseItemMovementService;
    private final WarehouseItemSplitService warehouseItemSplitService;

    public AdminWarehouseItemController(
            AdminWarehouseItemService adminWarehouseItemService,
            WarehouseItemMovementService warehouseItemMovementService,
            WarehouseItemSplitService warehouseItemSplitService
    ){
        this.adminWarehouseItemService = adminWarehouseItemService;
        this.warehouseItemMovementService = warehouseItemMovementService;
        this.warehouseItemSplitService = warehouseItemSplitService;
    }

    @PostMapping("/search")
    @PreAuthorize("hasAuthority('STOCKS_READ')")
    public StockItemSearchPageDto searchWarehouseItems(@RequestBody StockItemSearchRequestDto request){
        try {
            return adminWarehouseItemService.searchWarehouseItems(request);
        } catch (IllegalArgumentException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ex.getMessage());
        }
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('STOCKS_READ')")
    public AdminWarehouseItemDetailDto getWarehouseItemDetail(
            @PathVariable Integer id
    ){
        return adminWarehouseItemService.getWarehouseItemDetail(id);
    }

    @PostMapping("/move")
    @PreAuthorize("hasAuthority('STOCKS_MOVE')")
    public void moveWarehouseItem(
            @RequestBody MoveStockItemDto dto
    ){
        warehouseItemMovementService.moveWarehouseItem(dto);
    }

    @PostMapping("/split")
    @PreAuthorize("hasAuthority('STOCKS_SPLIT')")
    public ResponseEntity<WarehouseItem> splitWarehouseItem(
            @Valid @RequestBody SplitStockItemDto dto
    ){
        WarehouseItem newWarehouseItem = warehouseItemSplitService.splitWarehouseItem(dto);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(newWarehouseItem);
    }
}

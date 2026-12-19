package com.lulak.frugo.service.product;

import com.lulak.frugo.dto.product.AdminWarehouseItemDetailDto;
import com.lulak.frugo.dto.product.StockItemSearchPageDto;
import com.lulak.frugo.dto.product.StockItemSearchRequestDto;
import com.lulak.frugo.repository.product.WarehouseItemRepository;
import org.springframework.stereotype.Service;


@Service
public class AdminWarehouseItemService {

    private final WarehouseItemRepository warehouseItemRepository;

    public AdminWarehouseItemService(
            WarehouseItemRepository warehouseItemRepository
    ){
        this.warehouseItemRepository = warehouseItemRepository;
    }

    public StockItemSearchPageDto searchWarehouseItems(StockItemSearchRequestDto request){
        int page = request.page() == null ? 0 : request.page();
        int size = request.size() == null ? 50 : request.size();
        if (page < 0 || size < 1 || size > 100) {
            throw new IllegalArgumentException("Stránka musí být nezáporná a velikost stránky 1 až 100.");
        }
        return warehouseItemRepository.search(request.query(), page, size);
    }

    public AdminWarehouseItemDetailDto getWarehouseItemDetail(Integer id){

        AdminWarehouseItemDetailDto warehouseItem =
                warehouseItemRepository.getWarehouseItemDetail(id);

        if(warehouseItem == null){
            throw new RuntimeException(
                    "Warehouse item not found: " + id
            );
        }

        return warehouseItem;
    }
}

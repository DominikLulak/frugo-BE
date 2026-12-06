package com.lulak.frugo.dto.pdf;

import com.lulak.frugo.dto.pallet.AdminPalletWarehouseItemDto;

import java.util.List;

public class ShipmentPdfPalletDto {

    private final String palletNumber;
    private final String statusCode;
    private final String locationPath;
    private final List<AdminPalletWarehouseItemDto> items;

    public ShipmentPdfPalletDto(
            String palletNumber,
            String statusCode,
            String locationPath,
            List<AdminPalletWarehouseItemDto> items
    ) {
        this.palletNumber = palletNumber;
        this.statusCode = statusCode;
        this.locationPath = locationPath;
        this.items = items;
    }

    public String getPalletNumber() { return palletNumber; }
    public String getStatusCode() { return statusCode; }
    public String getLocationPath() { return locationPath; }
    public List<AdminPalletWarehouseItemDto> getItems() { return items; }
}

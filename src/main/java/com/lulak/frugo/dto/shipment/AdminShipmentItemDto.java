package com.lulak.frugo.dto.shipment;

public class AdminShipmentItemDto {

    private Integer palletId;
    private String palletNumber;
    private Boolean palletClosed;
    private String statusCode;
    private Integer locationId;
    private String warehouseCode;
    private String sectorCode;
    private String locationCode;

    public AdminShipmentItemDto(
            Integer palletId,
            String palletNumber,
            Boolean palletClosed,
            String statusCode,
            Integer locationId,
            String warehouseCode,
            String sectorCode,
            String locationCode
    ){
        this.palletId = palletId;
        this.palletNumber = palletNumber;
        this.palletClosed = palletClosed;
        this.statusCode = statusCode;
        this.locationId = locationId;
        this.warehouseCode = warehouseCode;
        this.sectorCode = sectorCode;
        this.locationCode = locationCode;
    }

    public Integer getPalletId(){ return palletId; }
    public String getPalletNumber(){ return palletNumber; }
    public Boolean getPalletClosed(){ return palletClosed; }
    public String getStatusCode(){ return statusCode; }
    public Integer getLocationId(){ return locationId; }
    public String getWarehouseCode(){ return warehouseCode; }
    public String getSectorCode(){ return sectorCode; }
    public String getLocationCode(){ return locationCode; }
}

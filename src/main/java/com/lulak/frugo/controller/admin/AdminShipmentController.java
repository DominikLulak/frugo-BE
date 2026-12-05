package com.lulak.frugo.controller.admin;

import com.lulak.frugo.dto.shipment.AdminShipmentDetailDto;
import com.lulak.frugo.dto.shipment.AdminShipmentListDto;
import com.lulak.frugo.service.shipment.AdminShipmentService;
import com.lulak.frugo.service.shipment.ShipmentPdfService;
import com.lulak.frugo.service.shipment.ShipmentProcessingService;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.nio.charset.StandardCharsets;

@RestController
@RequestMapping("/api/admin/shipments")
@CrossOrigin("*")
public class AdminShipmentController {

    private final AdminShipmentService adminShipmentService;
    private final ShipmentProcessingService shipmentProcessingService;
    private final ShipmentPdfService shipmentPdfService;

    public AdminShipmentController(
            AdminShipmentService adminShipmentService,
            ShipmentProcessingService shipmentProcessingService,
            ShipmentPdfService shipmentPdfService
    ){
        this.adminShipmentService = adminShipmentService;
        this.shipmentProcessingService = shipmentProcessingService;
        this.shipmentPdfService = shipmentPdfService;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('SHIPMENTS_READ')")
    public List<AdminShipmentListDto> getShipments(
            @RequestParam(required = false) String shipmentNumber,
            @RequestParam(required = false) String orderNumber,
            @RequestParam(required = false) String statusCode
    ){
        return adminShipmentService.getFilteredShipments(
                shipmentNumber,
                orderNumber,
                statusCode
        );
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyAuthority('SHIPMENTS_READ', 'SHIPMENTS_PROCESS')")
    public AdminShipmentDetailDto getShipmentDetail(
            @PathVariable Integer id
    ){
        return adminShipmentService.getShipmentDetail(id);
    }

    @GetMapping("/{id}/pdf")
    @PreAuthorize("hasAuthority('SHIPMENTS_READ')")
    public ResponseEntity<byte[]> generateShipmentPdf(
            @PathVariable Integer id
    ){
        byte[] pdf = shipmentPdfService.generateShipmentPdf(id);
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_PDF);
        headers.setContentDisposition(ContentDisposition.attachment()
                .filename("shipment-" + id + ".pdf", StandardCharsets.UTF_8)
                .build());
        return new ResponseEntity<>(pdf, headers, HttpStatus.OK);
    }

    @GetMapping("/packing")
    @PreAuthorize("hasAuthority('SHIPMENTS_PROCESS')")
    public List<AdminShipmentListDto> getShipmentsToPack(){
        return shipmentProcessingService.getShipmentsToPack();
    }

    @GetMapping("/loading")
    @PreAuthorize("hasAuthority('SHIPMENTS_PROCESS')")
    public List<AdminShipmentListDto> getShipmentsToLoad(){
        return shipmentProcessingService.getShipmentsToLoad();
    }

    @GetMapping("/packing/{shipmentId}")
    @PreAuthorize("hasAuthority('SHIPMENTS_PROCESS')")
    public AdminShipmentDetailDto getPackingDetail(
            @PathVariable Integer shipmentId
    ){
        shipmentProcessingService.requirePackingClaim(shipmentId);
        return adminShipmentService.getShipmentDetail(shipmentId);
    }

    @GetMapping("/loading/{shipmentId}")
    @PreAuthorize("hasAuthority('SHIPMENTS_PROCESS')")
    public AdminShipmentDetailDto getLoadingDetail(
            @PathVariable Integer shipmentId
    ){
        shipmentProcessingService.requireLoadingClaim(shipmentId);
        return adminShipmentService.getShipmentDetail(shipmentId);
    }

    @PostMapping("/packing/{shipmentId}/claim")
    @PreAuthorize("hasAuthority('SHIPMENTS_PROCESS')")
    public ResponseEntity<Void> claimPacking(
            @PathVariable Integer shipmentId
    ){
        shipmentProcessingService.claimPacking(shipmentId);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/packing/{shipmentId}/claim/heartbeat")
    @PreAuthorize("hasAuthority('SHIPMENTS_PROCESS')")
    public ResponseEntity<Void> renewPackingClaim(
            @PathVariable Integer shipmentId
    ){
        shipmentProcessingService.renewPackingClaim(shipmentId);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/packing/{shipmentId}/claim")
    @PreAuthorize("hasAuthority('SHIPMENTS_PROCESS')")
    public ResponseEntity<Void> releasePackingClaim(
            @PathVariable Integer shipmentId
    ){
        shipmentProcessingService.releasePackingClaim(shipmentId);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/loading/{shipmentId}/claim")
    @PreAuthorize("hasAuthority('SHIPMENTS_PROCESS')")
    public ResponseEntity<Void> claimLoading(
            @PathVariable Integer shipmentId
    ){
        shipmentProcessingService.claimLoading(shipmentId);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/loading/{shipmentId}/claim/heartbeat")
    @PreAuthorize("hasAuthority('SHIPMENTS_PROCESS')")
    public ResponseEntity<Void> renewLoadingClaim(
            @PathVariable Integer shipmentId
    ){
        shipmentProcessingService.renewLoadingClaim(shipmentId);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/loading/{shipmentId}/claim")
    @PreAuthorize("hasAuthority('SHIPMENTS_PROCESS')")
    public ResponseEntity<Void> releaseLoadingClaim(
            @PathVariable Integer shipmentId
    ){
        shipmentProcessingService.releaseLoadingClaim(shipmentId);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{shipmentId}/pallets/{palletId}/pack")
    @PreAuthorize("hasAuthority('SHIPMENTS_PROCESS')")
    public ResponseEntity<Void> confirmPalletPacked(
            @PathVariable Integer shipmentId,
            @PathVariable Integer palletId
    ){
        shipmentProcessingService.confirmPalletPacked(shipmentId, palletId);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{shipmentId}/pallets/{palletId}/load")
    @PreAuthorize("hasAuthority('SHIPMENTS_PROCESS')")
    public ResponseEntity<Void> confirmPalletLoaded(
            @PathVariable Integer shipmentId,
            @PathVariable Integer palletId
    ){
        shipmentProcessingService.confirmPalletLoaded(shipmentId, palletId);
        return ResponseEntity.noContent().build();
    }
}

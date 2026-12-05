package com.lulak.frugo.service.shipment;

import com.lulak.frugo.dto.pdf.ShipmentPdfPalletDto;
import com.lulak.frugo.dto.shipment.AdminShipmentDetailDto;
import com.lulak.frugo.dto.shipment.AdminShipmentItemDto;
import com.lulak.frugo.model.shipment.Shipment;
import com.lulak.frugo.repository.pallet.PalletWarehouseItemRepository;
import com.lulak.frugo.repository.shipment.ShipmentRepository;
import com.lulak.frugo.service.pdf.PdfGeneratorService;
import com.lulak.frugo.service.pdf.QrCodeGeneratorService;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;

import java.util.List;

@Service
public class ShipmentPdfService {

    private final AdminShipmentService adminShipmentService;
    private final ShipmentRepository shipmentRepository;
    private final PalletWarehouseItemRepository palletWarehouseItemRepository;
    private final PdfGeneratorService pdfGeneratorService;
    private final QrCodeGeneratorService qrCodeGeneratorService;
    private final TemplateEngine templateEngine;

    public ShipmentPdfService(
            AdminShipmentService adminShipmentService,
            ShipmentRepository shipmentRepository,
            PalletWarehouseItemRepository palletWarehouseItemRepository,
            PdfGeneratorService pdfGeneratorService,
            QrCodeGeneratorService qrCodeGeneratorService,
            TemplateEngine templateEngine
    ) {
        this.adminShipmentService = adminShipmentService;
        this.shipmentRepository = shipmentRepository;
        this.palletWarehouseItemRepository = palletWarehouseItemRepository;
        this.pdfGeneratorService = pdfGeneratorService;
        this.qrCodeGeneratorService = qrCodeGeneratorService;
        this.templateEngine = templateEngine;
    }

    @Transactional
    public byte[] generateShipmentPdf(Integer shipmentId) {
        AdminShipmentDetailDto shipmentDetails =
                adminShipmentService.getShipmentDetail(shipmentId);
        Shipment shipment = shipmentRepository.findById(shipmentId)
                .orElseThrow(() -> new IllegalArgumentException("Shipment not found " + shipmentId));

        var customer = shipment.getOrder().getCustomer();
        String customerAddress = customer.getStreet() + " " + customer.getHouseNumber()
                + ", " + customer.getPostalCode() + " " + customer.getCity()
                + ", " + customer.getCountry().getName();

        List<ShipmentPdfPalletDto> pallets = shipmentDetails.getPallets().stream()
                .map(this::toPdfPallet)
                .toList();

        Context context = new Context();
        context.setVariable("shipment", shipmentDetails);
        context.setVariable("customerName", customer.getName());
        context.setVariable("customerAddress", customerAddress);
        context.setVariable("pallets", pallets);
        context.setVariable("qrCode", qrCodeGeneratorService.generateDataUri(
                shipmentDetails.getShipmentNumber(), 250, 250
        ));

        String html = templateEngine.process("shipment", context);
        return pdfGeneratorService.generatedPdf(html);
    }

    private ShipmentPdfPalletDto toPdfPallet(AdminShipmentItemDto pallet) {
        String locationPath = pallet.getWarehouseCode()
                + ";" + pallet.getSectorCode()
                + ";" + pallet.getLocationCode();

        return new ShipmentPdfPalletDto(
                pallet.getPalletNumber(),
                pallet.getStatusCode(),
                locationPath,
                palletWarehouseItemRepository.getPalletItems(pallet.getPalletId())
        );
    }
}

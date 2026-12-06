package com.lulak.frugo.service.pdf;

import com.lulak.frugo.model.pallet.Pallet;
import com.lulak.frugo.model.product.WarehouseItem;
import com.lulak.frugo.model.warehouse.Location;
import com.lulak.frugo.repository.pallet.PalletRepository;
import com.lulak.frugo.repository.product.WarehouseItemRepository;
import com.lulak.frugo.repository.warehouse.LocationRepository;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;

@Service
public class QrLabelPdfService {

    private final LocationRepository locationRepository;
    private final WarehouseItemRepository warehouseItemRepository;
    private final PalletRepository palletRepository;
    private final QrCodeGeneratorService qrCodeGeneratorService;
    private final PdfGeneratorService pdfGeneratorService;
    private final TemplateEngine templateEngine;

    public QrLabelPdfService(
            LocationRepository locationRepository,
            WarehouseItemRepository warehouseItemRepository,
            PalletRepository palletRepository,
            QrCodeGeneratorService qrCodeGeneratorService,
            PdfGeneratorService pdfGeneratorService,
            TemplateEngine templateEngine
    ) {
        this.locationRepository = locationRepository;
        this.warehouseItemRepository = warehouseItemRepository;
        this.palletRepository = palletRepository;
        this.qrCodeGeneratorService = qrCodeGeneratorService;
        this.pdfGeneratorService = pdfGeneratorService;
        this.templateEngine = templateEngine;
    }

    @Transactional
    public byte[] generateLocationLabel(Integer locationId) {
        Location location = locationRepository.findById(locationId)
                .orElseThrow(() -> new IllegalArgumentException("Location not found " + locationId));
        String content = location.getSector().getWarehouse().getCode()
                + ";" + location.getSector().getCode()
                + ";" + location.getCode();
        return generateLabel(content);
    }

    @Transactional
    public byte[] generateWarehouseItemLabel(Integer warehouseItemId) {
        WarehouseItem item = warehouseItemRepository.findById(warehouseItemId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Warehouse item not found " + warehouseItemId
                ));
        return generateLabel(item.getEtiNumber());
    }

    @Transactional
    public byte[] generatePalletLabel(Integer palletId) {
        Pallet pallet = palletRepository.findById(palletId)
                .orElseThrow(() -> new IllegalArgumentException("Pallet not found " + palletId));
        return generateLabel(pallet.getPalletNumber());
    }

    private byte[] generateLabel(String content) {
        Context context = new Context();
        context.setVariable("qrContent", content);
        context.setVariable("qrCode", qrCodeGeneratorService.generateDataUri(content, 350, 350));
        return pdfGeneratorService.generatedPdf(templateEngine.process("qr-label", context));
    }
}

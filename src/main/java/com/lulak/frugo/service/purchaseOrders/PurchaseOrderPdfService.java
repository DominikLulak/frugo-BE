package com.lulak.frugo.service.purchaseOrders;

import com.lulak.frugo.dto.purchaseOrders.list.AdminPurchaseOrderDetailDto;
import com.lulak.frugo.dto.purchaseOrders.list.AdminPurchaseOrderItemDto;
import com.lulak.frugo.service.pdf.PdfGeneratorService;
import com.lulak.frugo.service.pdf.QrCodeGeneratorService;
import org.springframework.stereotype.Service;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;

import java.time.format.DateTimeFormatter;

@Service
public class PurchaseOrderPdfService {

    private final AdminPurchaseOrderService purchaseOrderService;
    private final PdfGeneratorService pdfGeneratorService;
    private final TemplateEngine templateEngine;
    private final QrCodeGeneratorService qrCodeGeneratorService;

    public PurchaseOrderPdfService(
            AdminPurchaseOrderService purchaseOrderService,
            PdfGeneratorService pdfGeneratorService,
            TemplateEngine templateEngine,
            QrCodeGeneratorService qrCodeGeneratorService
    ){
        this.purchaseOrderService = purchaseOrderService;
        this.pdfGeneratorService = pdfGeneratorService;
        this.templateEngine = templateEngine;
        this.qrCodeGeneratorService = qrCodeGeneratorService;
    }

    public byte[] generatePurchaseOrderPdf(Integer purchaseOrderId){
        AdminPurchaseOrderDetailDto purchaseOrder =
                purchaseOrderService.getPurchaseOrderDetail(purchaseOrderId);

        String qrCode = qrCodeGeneratorService.generateDataUri(
                purchaseOrder.getPurchaseOrderNumber(),
                250,
                250
        );

        int totalQuantity = 0;
        int totalReceivedQuantity = 0;

        for(AdminPurchaseOrderItemDto item : purchaseOrder.getItems()){
            totalQuantity += item.getQuantity();
            totalReceivedQuantity += item.getReceivedQuantity();
        }

        int totalRemainingQuantity = totalQuantity - totalReceivedQuantity;

        Context context = new Context();

        context.setVariable("purchaseOrder", purchaseOrder);
        context.setVariable("qrCode", qrCode);

        context.setVariable("totalQuantity", totalQuantity);
        context.setVariable("totalReceivedQuantity", totalReceivedQuantity);
        context.setVariable("totalRemainingQuantity", totalRemainingQuantity);

        context.setVariable("createdAt", purchaseOrder.getCreatedAt().format(
                DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm")
        ));

        String html = templateEngine.process("purchase-order", context);

        return pdfGeneratorService.generatedPdf(html);
    }

}

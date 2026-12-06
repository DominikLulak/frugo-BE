package com.lulak.frugo.service.order;

import com.lulak.frugo.dto.order.OrderDetailDto;
import com.lulak.frugo.model.order.Order;
import com.lulak.frugo.repository.order.OrderRepository;
import com.lulak.frugo.service.pdf.PdfGeneratorService;
import com.lulak.frugo.service.pdf.QrCodeGeneratorService;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;

import java.time.format.DateTimeFormatter;

@Service
public class OrderPdfService {

    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");

    private final AdminOrderService adminOrderService;
    private final OrderRepository orderRepository;
    private final PdfGeneratorService pdfGeneratorService;
    private final QrCodeGeneratorService qrCodeGeneratorService;
    private final TemplateEngine templateEngine;

    public OrderPdfService(
            AdminOrderService adminOrderService,
            OrderRepository orderRepository,
            PdfGeneratorService pdfGeneratorService,
            QrCodeGeneratorService qrCodeGeneratorService,
            TemplateEngine templateEngine
    ) {
        this.adminOrderService = adminOrderService;
        this.orderRepository = orderRepository;
        this.pdfGeneratorService = pdfGeneratorService;
        this.qrCodeGeneratorService = qrCodeGeneratorService;
        this.templateEngine = templateEngine;
    }

    @Transactional
    public byte[] generateOrderPdf(Integer orderId) {
        OrderDetailDto orderDetails = adminOrderService.getOrderDetail(orderId);
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new IllegalArgumentException("Order not found " + orderId));

        var customer = order.getCustomer();
        String customerAddress = customer.getStreet() + " " + customer.getHouseNumber()
                + ", " + customer.getPostalCode() + " " + customer.getCity()
                + ", " + customer.getCountry().getName();
        int totalQuantity = orderDetails.getItems().stream()
                .mapToInt(item -> item.getQuantity())
                .sum();
        int totalPickedQuantity = orderDetails.getItems().stream()
                .mapToInt(item -> item.getPickedQuantity())
                .sum();

        Context context = new Context();
        context.setVariable("order", orderDetails);
        context.setVariable("items", orderDetails.getItems());
        context.setVariable("customerAddress", customerAddress);
        context.setVariable("customerCompanyId", customer.getCompanyId());
        context.setVariable("createdAtText", orderDetails.getCreatedAt().format(DATE_FORMAT));
        context.setVariable("totalQuantity", totalQuantity);
        context.setVariable("totalPickedQuantity", totalPickedQuantity);
        context.setVariable("qrCode", qrCodeGeneratorService.generateDataUri(
                orderDetails.getOrderNumber(), 250, 250
        ));

        String html = templateEngine.process("order", context);
        return pdfGeneratorService.generatedPdf(html);
    }
}

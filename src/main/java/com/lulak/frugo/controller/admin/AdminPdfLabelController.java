package com.lulak.frugo.controller.admin;

import com.lulak.frugo.service.pdf.QrLabelPdfService;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;

@RestController
@RequestMapping("/api/admin/pdf-labels")
@CrossOrigin("*")
public class AdminPdfLabelController {

    private final QrLabelPdfService qrLabelPdfService;

    public AdminPdfLabelController(QrLabelPdfService qrLabelPdfService) {
        this.qrLabelPdfService = qrLabelPdfService;
    }

    @GetMapping("/locations/{id}.pdf")
    @PreAuthorize("hasAuthority('WAREHOUSE_READ')")
    public ResponseEntity<byte[]> getLocationLabel(@PathVariable Integer id) {
        return pdfResponse(qrLabelPdfService.generateLocationLabel(id), "location-label-" + id + ".pdf");
    }

    @GetMapping("/warehouse-items/{id}.pdf")
    @PreAuthorize("hasAuthority('STOCKS_READ')")
    public ResponseEntity<byte[]> getWarehouseItemLabel(@PathVariable Integer id) {
        return pdfResponse(qrLabelPdfService.generateWarehouseItemLabel(id), "warehouse-item-label-" + id + ".pdf");
    }

    @GetMapping("/pallets/{id}.pdf")
    @PreAuthorize("hasAuthority('STOCKS_READ')")
    public ResponseEntity<byte[]> getPalletLabel(@PathVariable Integer id) {
        return pdfResponse(qrLabelPdfService.generatePalletLabel(id), "pallet-label-" + id + ".pdf");
    }

    private ResponseEntity<byte[]> pdfResponse(byte[] pdf, String filename) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_PDF);
        headers.setContentDisposition(ContentDisposition.attachment()
                .filename(filename, StandardCharsets.UTF_8)
                .build());
        return new ResponseEntity<>(pdf, headers, HttpStatus.OK);
    }
}

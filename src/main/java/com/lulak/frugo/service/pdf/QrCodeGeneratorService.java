package com.lulak.frugo.service.pdf;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.qrcode.QRCodeWriter;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.util.Base64;

@Service
public class QrCodeGeneratorService {

    public String generateDataUri(String content, int width, int height) {
        try {
            var matrix = new QRCodeWriter().encode(
                    content,
                    BarcodeFormat.QR_CODE,
                    width,
                    height
            );
            ByteArrayOutputStream output = new ByteArrayOutputStream();
            MatrixToImageWriter.writeToStream(matrix, "PNG", output);
            return "data:image/png;base64," + Base64.getEncoder()
                    .encodeToString(output.toByteArray());
        } catch (Exception exception) {
            throw new IllegalStateException("QR code generation failed", exception);
        }
    }
}

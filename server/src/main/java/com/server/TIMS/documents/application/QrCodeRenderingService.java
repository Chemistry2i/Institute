package com.server.TIMS.documents.application;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.MultiFormatWriter;
import com.google.zxing.WriterException;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel;
import org.springframework.stereotype.Service;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Map;

@Service
public class QrCodeRenderingService {
    public byte[] qrPng(String payload, int size) {
        if (payload == null || payload.isBlank()) {
            throw new IllegalArgumentException("QR payload must not be blank");
        }
        return png(payload, BarcodeFormat.QR_CODE, size, size,
            Map.of(EncodeHintType.MARGIN, 2, EncodeHintType.ERROR_CORRECTION, ErrorCorrectionLevel.M));
    }

    public byte[] code128Png(String payload, int width, int height) {
        if (payload == null || payload.isBlank()) {
            throw new IllegalArgumentException("Barcode payload must not be blank");
        }
        return png(payload, BarcodeFormat.CODE_128, width, height,
            Map.of(EncodeHintType.MARGIN, 8));
    }

    private byte[] png(String payload, BarcodeFormat format, int width, int height,
                       Map<EncodeHintType, ?> hints) {
        try {
            BitMatrix matrix = new MultiFormatWriter().encode(payload, format, width, height, hints);
            BufferedImage image = new BufferedImage(matrix.getWidth(), matrix.getHeight(), BufferedImage.TYPE_INT_RGB);
            for (int x = 0; x < matrix.getWidth(); x++) {
                for (int y = 0; y < matrix.getHeight(); y++) {
                    image.setRGB(x, y, matrix.get(x, y) ? 0x000000 : 0xFFFFFF);
                }
            }
            try (ByteArrayOutputStream output = new ByteArrayOutputStream()) {
                if (!ImageIO.write(image, "PNG", output)) {
                    throw new IllegalStateException("PNG encoder is unavailable");
                }
                return output.toByteArray();
            }
        } catch (WriterException | IOException exception) {
            throw new IllegalStateException("Verification code image could not be generated", exception);
        }
    }
}

package com.justiceassist.utils;

import net.sourceforge.tess4j.Tesseract;
import net.sourceforge.tess4j.TesseractException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;

@Component
public class OCRUtil {

    private static final Logger logger = LoggerFactory.getLogger(OCRUtil.class);

    @Value("${tesseract.datapath}")
    private String tessDataPath;

    @Value("${tesseract.language}")
    private String tessLanguage;

    private Tesseract getTesseract() {
        Tesseract tesseract = new Tesseract();
        tesseract.setDatapath(tessDataPath);
        tesseract.setLanguage(tessLanguage);
        tesseract.setPageSegMode(1); // Automatic page segmentation with OSD
        tesseract.setOcrEngineMode(1); // LSTM only
        return tesseract;
    }

    public String extractTextFromImage(String imagePath) {
        try {
            File imageFile = new File(imagePath);
            if (!imageFile.exists()) {
                logger.error("Image file not found: {}", imagePath);
                return "";
            }

            Tesseract tesseract = getTesseract();
            String result = tesseract.doOCR(imageFile);
            logger.info("OCR extracted {} characters from image", result.length());
            return result.trim();
        } catch (TesseractException e) {
            logger.error("OCR failed for image {}: {}", imagePath, e.getMessage());
            return "";
        }
    }

    public String extractTextFromImage(BufferedImage image) {
        try {
            Tesseract tesseract = getTesseract();
            String result = tesseract.doOCR(image);
            logger.info("OCR extracted {} characters from buffered image", result.length());
            return result.trim();
        } catch (TesseractException e) {
            logger.error("OCR failed for buffered image: {}", e.getMessage());
            return "";
        }
    }

    public String extractTextFromImageBytes(byte[] imageBytes) {
        try {
            BufferedImage image = ImageIO.read(new java.io.ByteArrayInputStream(imageBytes));
            if (image == null) {
                logger.error("Could not read image from bytes");
                return "";
            }
            return extractTextFromImage(image);
        } catch (IOException e) {
            logger.error("Failed to read image bytes: {}", e.getMessage());
            return "";
        }
    }
}

package com.justiceassist.utils;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.rendering.PDFRenderer;
import org.apache.pdfbox.text.PDFTextStripper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

@Component
public class PDFUtil {

    private static final Logger logger = LoggerFactory.getLogger(PDFUtil.class);

    private final OCRUtil ocrUtil;

    public PDFUtil(OCRUtil ocrUtil) {
        this.ocrUtil = ocrUtil;
    }

    public String extractTextFromPdf(String pdfPath) {
        try {
            File pdfFile = new File(pdfPath);
            if (!pdfFile.exists()) {
                logger.error("PDF file not found: {}", pdfPath);
                return "";
            }

            try (PDDocument document = Loader.loadPDF(pdfFile)) {
                PDFTextStripper stripper = new PDFTextStripper();
                String text = stripper.getText(document);
                
                // If text extraction yields little/no content, try OCR
                if (text.trim().length() < 50) {
                    logger.info("PDF text extraction yielded minimal content, attempting OCR fallback");
                    text = extractTextUsingOCR(document);
                }
                
                logger.info("Extracted {} characters from PDF", text.length());
                return text.trim();
            }
        } catch (IOException e) {
            logger.error("Failed to extract text from PDF {}: {}", pdfPath, e.getMessage());
            return "";
        }
    }

    private String extractTextUsingOCR(PDDocument document) {
        StringBuilder ocrText = new StringBuilder();
        try {
            PDFRenderer pdfRenderer = new PDFRenderer(document);
            int pageCount = document.getNumberOfPages();
            
            for (int page = 0; page < Math.min(pageCount, 20); page++) { // Limit to 20 pages for performance
                BufferedImage pageImage = pdfRenderer.renderImageWithDPI(page, 300);
                String pageText = ocrUtil.extractTextFromImage(pageImage);
                ocrText.append(pageText).append("\n\n");
            }
        } catch (IOException e) {
            logger.error("OCR fallback failed: {}", e.getMessage());
        }
        return ocrText.toString();
    }

    public List<BufferedImage> convertPdfToImages(String pdfPath, int dpi) {
        List<BufferedImage> images = new ArrayList<>();
        try {
            File pdfFile = new File(pdfPath);
            try (PDDocument document = Loader.loadPDF(pdfFile)) {
                PDFRenderer pdfRenderer = new PDFRenderer(document);
                int pageCount = document.getNumberOfPages();
                
                for (int page = 0; page < pageCount; page++) {
                    BufferedImage image = pdfRenderer.renderImageWithDPI(page, dpi);
                    images.add(image);
                }
            }
        } catch (IOException e) {
            logger.error("Failed to convert PDF to images: {}", e.getMessage());
        }
        return images;
    }

    public int getPageCount(String pdfPath) {
        try {
            File pdfFile = new File(pdfPath);
            try (PDDocument document = Loader.loadPDF(pdfFile)) {
                return document.getNumberOfPages();
            }
        } catch (IOException e) {
            logger.error("Failed to get page count: {}", e.getMessage());
            return 0;
        }
    }
}

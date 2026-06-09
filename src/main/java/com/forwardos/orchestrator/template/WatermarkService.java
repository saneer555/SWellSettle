package com.forwardos.orchestrator.template;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.springframework.stereotype.Service;

import java.nio.file.Path;

@Service
public class WatermarkService {
    public void applyWatermark(Path pdfPath, String watermarkText) throws Exception {
        try (PDDocument doc = PDDocument.load(pdfPath.toFile())) {
            for (PDPage page : doc.getPages()) {
                try (PDPageContentStream cs = new PDPageContentStream(doc, page, PDPageContentStream.AppendMode.APPEND, true, true)) {
                    cs.beginText();
                    cs.setFont(PDType1Font.HELVETICA_BOLD, 50);
                    cs.setNonStrokingColor(200,200,200);
                    cs.newLineAtOffset(100, 400);
                    cs.showText(watermarkText);
                    cs.endText();
                }
            }
            doc.save(pdfPath.toFile());
        }
    }
}
package com.forwardos.orchestrator.template;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.graphics.state.PDExtendedGraphicsState;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.io.File;
import java.nio.file.Path;

@Service
public class WatermarkService {
    private static final Logger log = LoggerFactory.getLogger(WatermarkService.class);

    public void applyWatermark(Path pdfPath, String watermarkText) throws Exception {
        File f = pdfPath.toFile();
        try (PDDocument doc = PDDocument.load(f)) {
            for (PDPage page : doc.getPages()) {
                PDRectangle rect = page.getMediaBox();
                try (PDPageContentStream cs = new PDPageContentStream(doc, page, PDPageContentStream.AppendMode.APPEND, true, true)) {
                    PDExtendedGraphicsState gs = new PDExtendedGraphicsState();
                    gs.setNonStrokingAlphaConstant(0.2f);
                    cs.setGraphicsStateParameters(gs);
                    cs.beginText();
                    cs.setFont(PDType1Font.HELVETICA_BOLD, 60);
                    cs.setTextMatrix(1, 0, 0, 1, rect.getWidth()/4, rect.getHeight()/2);
                    cs.showText(watermarkText);
                    cs.endText();
                }
            }
            doc.save(f);
            log.info("Applied watermark to {}", pdfPath);
        }
    }
}

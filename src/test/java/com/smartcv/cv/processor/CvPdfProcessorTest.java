package com.smartcv.cv.processor;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.web.server.ResponseStatusException;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class CvPdfProcessorTest {

    @TempDir
    Path tempDir;

    private final CvPdfProcessor processor = new CvPdfProcessor();

    @Test
    void extractsTextAndPageCountFromValidPdf() throws Exception {
        Path pdf = tempDir.resolve("valid-cv.pdf");
        createPdfWithText(pdf, "CV Java Developer");

        PdfExtractionResult result = processor.extract(pdf);

        assertEquals(1, result.pageCount());
        assertTrue(result.extractedText().contains("CV Java Developer"));
    }

    @Test
    void rejectsPdfWithoutExtractableText() throws Exception {
        Path pdf = tempDir.resolve("image-only.pdf");

        try (PDDocument document = new PDDocument()) {
            document.addPage(new PDPage());
            document.save(pdf.toFile());
        }

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> processor.extract(pdf)
        );

        assertEquals(422, exception.getStatusCode().value());
    }

    @Test
    void rejectsFileWithoutPdfSignature() throws Exception {
        Path file = tempDir.resolve("not-a-pdf.pdf");
        Files.writeString(file, "This is not a PDF");

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> processor.extract(file)
        );

        assertEquals(415, exception.getStatusCode().value());
    }

    private void createPdfWithText(Path target, String text) throws Exception {
        try (PDDocument document = new PDDocument()) {
            PDPage page = new PDPage();
            document.addPage(page);

            try (PDPageContentStream content =
                         new PDPageContentStream(document, page)) {
                content.beginText();
                content.setFont(
                        new PDType1Font(Standard14Fonts.FontName.HELVETICA),
                        12
                );
                content.newLineAtOffset(50, 700);
                content.showText(text);
                content.endText();
            }

            document.save(target.toFile());
        }
    }
}

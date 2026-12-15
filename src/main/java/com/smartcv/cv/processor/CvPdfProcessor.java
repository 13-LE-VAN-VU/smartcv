package com.smartcv.cv.processor;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Đọc và trích xuất văn bản từ PDF bằng Apache PDFBox 3.
 *
 * Không thực hiện OCR. PDF không có văn bản có thể trích xuất sẽ bị từ chối.
 */
@Component
public class CvPdfProcessor {

    public PdfExtractionResult extract(Path pdfPath) {
        validatePdfSignature(pdfPath);

        try (PDDocument document = Loader.loadPDF(pdfPath.toFile())) {
            if (document.isEncrypted()) {
                throw new ResponseStatusException(
                        HttpStatus.UNPROCESSABLE_ENTITY,
                        "PDF được bảo vệ bằng mật khẩu hoặc mã hóa, không thể xử lý."
                );
            }

            int pageCount = document.getNumberOfPages();

            if (pageCount <= 0) {
                throw new ResponseStatusException(
                        HttpStatus.UNPROCESSABLE_ENTITY,
                        "PDF không có trang hợp lệ."
                );
            }

            PDFTextStripper stripper = new PDFTextStripper();
            String rawText = stripper.getText(document);
            String cleanedText = cleanText(rawText);

            if (cleanedText.isBlank()) {
                throw new ResponseStatusException(
                        HttpStatus.UNPROCESSABLE_ENTITY,
                        "Không trích xuất được văn bản từ PDF. "
                                + "CV dạng ảnh hoặc PDF rỗng hiện chưa được hỗ trợ OCR."
                );
            }

            return new PdfExtractionResult(cleanedText, pageCount);

        } catch (ResponseStatusException exception) {
            throw exception;
        } catch (IOException exception) {
            throw new ResponseStatusException(
                    HttpStatus.UNPROCESSABLE_ENTITY,
                    "File PDF bị lỗi, không hợp lệ hoặc không thể đọc.",
                    exception
            );
        }
    }

    /**
     * Kiểm tra chữ ký PDF để loại sớm file không phải PDF.
     * Đây chỉ là một lớp kiểm tra; PDFBox vẫn phải phân tích cấu trúc file.
     */
    private void validatePdfSignature(Path pdfPath) {
        try (var inputStream = Files.newInputStream(pdfPath)) {
            byte[] header = inputStream.readNBytes(5);
            String signature = new String(header, StandardCharsets.US_ASCII);

            if (!"%PDF-".equals(signature)) {
                throw new ResponseStatusException(
                        HttpStatus.UNSUPPORTED_MEDIA_TYPE,
                        "Nội dung file không phải PDF hợp lệ."
                );
            }
        } catch (IOException exception) {
            throw new ResponseStatusException(
                    HttpStatus.UNPROCESSABLE_ENTITY,
                    "Không thể đọc file PDF đã tải lên.",
                    exception
            );
        }
    }

    /**
     * Chuẩn hóa văn bản nhưng vẫn giữ xuống dòng để không làm mất cấu trúc CV.
     */
    private String cleanText(String text) {
        if (text == null || text.isBlank()) {
            return "";
        }

        return text
                .replace("\u0000", "")
                .replace('\u00A0', ' ')
                .replace("\r\n", "\n")
                .replace('\r', '\n')
                .replaceAll("[\\t\\x0B\\f ]+", " ")
                .replaceAll(" *\\n *", "\n")
                .replaceAll("\\n{3,}", "\n\n")
                .trim();
    }
}

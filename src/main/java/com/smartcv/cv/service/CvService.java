package com.smartcv.cv.service;

import com.smartcv.cv.dto.CvResponse;
import com.smartcv.cv.processor.CvPdfProcessor;
import com.smartcv.cv.processor.PdfExtractionResult;
import com.smartcv.cv.storage.CvStorageService;
import com.smartcv.persistence.entity.account.User;
import com.smartcv.persistence.entity.cv.Cv;
import com.smartcv.persistence.entity.cv.CvExtractionStatus;
import com.smartcv.persistence.repository.account.UserRepository;
import com.smartcv.persistence.repository.cv.CvRepository;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.nio.file.Path;
import java.util.List;
import java.util.Locale;


/**
 * Nghiệp vụ quản lý CV.
 *
 * Mọi thao tác đọc, tải xuống và xóa đều truy vấn theo đồng thời CV ID
 * và User ID lấy từ phiên đăng nhập.
 */
@Service
public class CvService {

    private static final int MAX_FILE_NAME_LENGTH = 255;

    private final CvRepository cvRepository;
    private final UserRepository userRepository;
    private final CvStorageService storageService;
    private final CvPdfProcessor pdfProcessor;
    private final long maxFileSizeBytes;

    public CvService(
            CvRepository cvRepository,
            UserRepository userRepository,
            CvStorageService storageService,
            CvPdfProcessor pdfProcessor,
            @Value("${smartcv.cv.max-file-size-bytes:10485760}") long maxFileSizeBytes
    ) {
        this.cvRepository = cvRepository;
        this.userRepository = userRepository;
        this.storageService = storageService;
        this.pdfProcessor = pdfProcessor;
        this.maxFileSizeBytes = maxFileSizeBytes;
    }

    @Transactional
    public CvResponse upload(Long userId, MultipartFile file) {
        validateUpload(file);

        User owner = userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED,
                        "Không tìm thấy tài khoản đang đăng nhập."
                ));

        String originalFileName = normalizeFileName(file.getOriginalFilename());
        Path storedPath = storageService.store(file);

        try {
            PdfExtractionResult extraction =
                    pdfProcessor.extract(storedPath);

            Cv cv = new Cv(
                    owner,
                    originalFileName,
                    storedPath.toString(),
                    file.getSize(),
                    CvExtractionStatus.COMPLETED
            );

            cv.markExtractionCompleted(
                    extraction.extractedText(),
                    extraction.pageCount()
            );

            Cv savedCv = cvRepository.save(cv);

            // Nếu transaction DB rollback sau khi phương thức kết thúc,
            // xóa file vật lý để tránh file mồ côi.
            registerRollbackCleanup(storedPath);

            return CvResponse.from(savedCv);

        } catch (RuntimeException exception) {
            try {
                storageService.delete(storedPath);
            } catch (RuntimeException cleanupException) {
                exception.addSuppressed(cleanupException);
            }
            throw exception;
        }
    }

    @Transactional(readOnly = true)
    public List<CvResponse> getMyCvs(Long userId) {
        return cvRepository.findAllByUser_IdOrderByUploadedAtDesc(userId)
                .stream()
                .map(CvResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public CvResponse getMyCv(Long userId, Long cvId) {
        return CvResponse.from(findOwnedCv(userId, cvId));
    }

    @Transactional(readOnly = true)
    public Path getMyCvFile(Long userId, Long cvId) {
        Cv cv = findOwnedCv(userId, cvId);
        return storageService.getExistingFile(cv.getStoragePath());
    }

    @Transactional
    public void deleteMyCv(Long userId, Long cvId) {
        Cv cv = findOwnedCv(userId, cvId);
        Path storedPath = storageService.resolveStoredPath(cv.getStoragePath());

        cvRepository.delete(cv);

        // Chỉ xóa file sau khi transaction DB commit thành công.
        registerAfterCommit(() -> {
            try {
                storageService.delete(storedPath);
            } catch (RuntimeException exception) {
                // Bản ghi DB đã được xóa; không làm sai trạng thái HTTP.
                System.getLogger(CvService.class.getName()).log(
                        System.Logger.Level.ERROR,
                        "Không thể xóa file CV sau khi DB commit: " + storedPath,
                        exception
                );
            }
        });
    }

    private Cv findOwnedCv(Long userId, Long cvId) {
        return cvRepository.findByIdAndUser_Id(cvId, userId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Không tìm thấy CV hoặc bạn không có quyền truy cập."
                ));
    }

    private void validateUpload(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Vui lòng chọn file PDF cần tải lên."
            );
        }

        if (file.getSize() > maxFileSizeBytes) {
            throw new ResponseStatusException(
                    HttpStatus.PAYLOAD_TOO_LARGE,
                    "Dung lượng CV vượt quá giới hạn cho phép."
            );
        }

        String originalName = file.getOriginalFilename();

        if (originalName == null
                || !originalName.toLowerCase(Locale.ROOT).endsWith(".pdf")) {
            throw new ResponseStatusException(
                    HttpStatus.UNSUPPORTED_MEDIA_TYPE,
                    "Chỉ chấp nhận file có phần mở rộng .pdf."
            );
        }

        String contentType = file.getContentType();

        if (contentType == null
                || !"application/pdf".equalsIgnoreCase(contentType.trim())) {
            throw new ResponseStatusException(
                    HttpStatus.UNSUPPORTED_MEDIA_TYPE,
                    "Content-Type của file phải là application/pdf."
            );
        }
    }

    /**
     * Chỉ lưu tên file gốc để hiển thị; loại bỏ đường dẫn do trình duyệt gửi.
     */
    private String normalizeFileName(String originalName) {
        String normalized = originalName.replace('\\', '/');
        int lastSlash = normalized.lastIndexOf('/');

        if (lastSlash >= 0) {
            normalized = normalized.substring(lastSlash + 1);
        }

        normalized = normalized.replaceAll("[\\p{Cntrl}]", "").trim();

        if (normalized.isBlank()
                || normalized.length() > MAX_FILE_NAME_LENGTH) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Tên file không hợp lệ hoặc vượt quá 255 ký tự."
            );
        }

        return normalized;
    }

    private void registerRollbackCleanup(Path path) {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            return;
        }

        TransactionSynchronizationManager.registerSynchronization(
                new TransactionSynchronization() {
                    @Override
                    public void afterCompletion(int status) {
                        if (status == STATUS_ROLLED_BACK) {
                            try {
                                storageService.delete(path);
                            } catch (RuntimeException ignored) {
                                // Không che mất lỗi rollback gốc.
                            }
                        }
                    }
                }
        );
    }

    private void registerAfterCommit(Runnable action) {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            action.run();
            return;
        }

        TransactionSynchronizationManager.registerSynchronization(
                new TransactionSynchronization() {
                    @Override
                    public void afterCommit() {
                        action.run();
                    }
                }
        );
    }
}


package com.smartcv.cv.storage;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

/**
 * Quản lý file CV trên ổ đĩa.
 *
 * Tên file vật lý luôn là UUID, không sử dụng tên file do người dùng cung cấp.
 * Thư mục lưu trữ nằm ngoài static resources nên không thể truy cập trực tiếp
 * bằng URL tĩnh.
 */
@Service
public class CvStorageService {

    private static final System.Logger LOGGER =
            System.getLogger(CvStorageService.class.getName());

    private final Path storageDirectory;

    public CvStorageService(
            @Value("${smartcv.cv.storage-directory}") String storageDirectory
    ) {
        this.storageDirectory = Path.of(storageDirectory)
                .toAbsolutePath()
                .normalize();

        LOGGER.log(
                System.Logger.Level.INFO,
                "[CV-STORAGE] Configured directory: {0}",
                this.storageDirectory
        );
    }

    /**
     * Lưu file PDF vào thư mục lưu trữ.
     */
    public Path store(MultipartFile multipartFile) {
        Path target = null;

        try {
            LOGGER.log(
                    System.Logger.Level.INFO,
                    "[CV-STORAGE] Starting file storage."
            );

            LOGGER.log(
                    System.Logger.Level.INFO,
                    "[CV-STORAGE] Directory: {0}",
                    storageDirectory
            );

            LOGGER.log(
                    System.Logger.Level.INFO,
                    "[CV-STORAGE] Directory exists before: {0}",
                    Files.exists(storageDirectory)
            );

            // Tạo thư mục nếu chưa tồn tại.
            Files.createDirectories(storageDirectory);

            LOGGER.log(
                    System.Logger.Level.INFO,
                    "[CV-STORAGE] Directory exists after: {0}",
                    Files.exists(storageDirectory)
            );

            // Tạo tên file ngẫu nhiên, không sử dụng tên file gốc.
            target = storageDirectory
                    .resolve(UUID.randomUUID() + ".pdf")
                    .normalize();

            LOGGER.log(
                    System.Logger.Level.INFO,
                    "[CV-STORAGE] Target file: {0}",
                    target
            );

            // Kiểm tra file phải nằm trong thư mục lưu trữ.
            if (!target.startsWith(storageDirectory)) {
                throw new ResponseStatusException(
                        HttpStatus.INTERNAL_SERVER_ERROR,
                        "Đường dẫn lưu trữ không hợp lệ."
                );
            }

            LOGGER.log(
                    System.Logger.Level.INFO,
                    "[CV-STORAGE] Copying uploaded file..."
            );

            // Sao chép nội dung file vào ổ đĩa.
            try (var inputStream = multipartFile.getInputStream()) {
                Files.copy(inputStream, target);
            }

            LOGGER.log(
                    System.Logger.Level.INFO,
                    "[CV-STORAGE] File saved successfully: {0}",
                    target
            );

            return target;

        } catch (ResponseStatusException exception) {
            LOGGER.log(
                    System.Logger.Level.ERROR,
                    "[CV-STORAGE] ResponseStatusException: "
                            + exception.getMessage(),
                    exception
            );

            deletePartialFile(target);
            throw exception;

        } catch (IOException exception) {
            LOGGER.log(
                    System.Logger.Level.ERROR,
                    "[CV-STORAGE] IOException while storing file.",
                    exception
            );

            deletePartialFile(target);

            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "Không thể lưu file CV trên máy chủ.",
                    exception
            );
        }
    }

    /**
     * Chỉ cho phép truy cập file nằm bên trong thư mục CV đã cấu hình.
     */
    public Path resolveStoredPath(String storedPath) {
        try {
            Path path = Path.of(storedPath)
                    .toAbsolutePath()
                    .normalize();

            if (!path.startsWith(storageDirectory)) {
                throw new ResponseStatusException(
                        HttpStatus.INTERNAL_SERVER_ERROR,
                        "Đường dẫn file CV không hợp lệ."
                );
            }

            return path;

        } catch (ResponseStatusException exception) {
            throw exception;

        } catch (RuntimeException exception) {
            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "Không thể xác định đường dẫn file CV.",
                    exception
            );
        }
    }

    /**
     * Lấy file CV nếu file thực sự tồn tại.
     */
    public Path getExistingFile(String storedPath) {
        Path path = resolveStoredPath(storedPath);

        if (!Files.isRegularFile(path)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "File CV không còn tồn tại trên hệ thống."
            );
        }

        return path;
    }

    /**
     * Xóa file CV.
     */
    public void delete(Path path) {
        if (path == null) {
            return;
        }

        Path normalized = path.toAbsolutePath().normalize();

        if (!normalized.startsWith(storageDirectory)) {
            throw new IllegalArgumentException(
                    "Từ chối xóa file nằm ngoài thư mục CV."
            );
        }

        try {
            Files.deleteIfExists(normalized);

        } catch (IOException exception) {
            throw new IllegalStateException(
                    "Không thể xóa file CV khỏi ổ đĩa.",
                    exception
            );
        }
    }

    /**
     * Xóa file chưa hoàn tất khi xảy ra lỗi trong quá trình lưu.
     */
    private void deletePartialFile(Path path) {
        if (path == null) {
            return;
        }

        try {
            Files.deleteIfExists(path);

        } catch (IOException exception) {
            LOGGER.log(
                    System.Logger.Level.WARNING,
                    "[CV-STORAGE] Could not delete partial file: " + path,
                    exception
            );
        }
    }
}

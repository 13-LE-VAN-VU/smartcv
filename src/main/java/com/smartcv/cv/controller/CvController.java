package com.smartcv.cv.controller;

import com.smartcv.cv.dto.CvResponse;
import com.smartcv.cv.service.CvService;
import com.smartcv.security.CustomUserDetails;

import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.List;

@RestController
@RequestMapping("/api/cvs")
public class CvController {

    private final CvService cvService;

    public CvController(CvService cvService) {
        this.cvService = cvService;
    }

    /**
     * Upload CV PDF.
     * Multipart field name: file
     */
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<CvResponse> upload(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @RequestParam("file") MultipartFile file
    ) {
        CvResponse response = cvService.upload(
                userDetails.getUserId(),
                file
        );

        return ResponseEntity.status(201).body(response);
    }

    /**
     * Danh sách CV của tài khoản hiện tại.
     */
    @GetMapping
    public ResponseEntity<List<CvResponse>> getMyCvs(
            @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        return ResponseEntity.ok(
                cvService.getMyCvs(userDetails.getUserId())
        );
    }

    /**
     * Chi tiết metadata của một CV thuộc tài khoản hiện tại.
     */
    @GetMapping("/{cvId}")
    public ResponseEntity<CvResponse> getMyCv(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable Long cvId
    ) {
        return ResponseEntity.ok(
                cvService.getMyCv(userDetails.getUserId(), cvId)
        );
    }

    /**
     * Tải file PDF gốc. Service kiểm tra quyền sở hữu trước khi đọc file.
     */
    @GetMapping("/{cvId}/download")
    public ResponseEntity<Resource> download(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable Long cvId
    ) {
        CvResponse cv = cvService.getMyCv(
                userDetails.getUserId(),
                cvId
        );

        Path path = cvService.getMyCvFile(
                userDetails.getUserId(),
                cvId
        );

        ContentDisposition disposition = ContentDisposition.attachment()
                .filename(cv.fileName(), StandardCharsets.UTF_8)
                .build();

        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .contentLength(path.toFile().length())
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                .body(new FileSystemResource(path));
    }

    /**
     * Xóa CV của tài khoản hiện tại.
     */
    @DeleteMapping("/{cvId}")
    public ResponseEntity<Void> delete(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable Long cvId
    ) {
        cvService.deleteMyCv(userDetails.getUserId(), cvId);
        return ResponseEntity.noContent().build();
    }
}

package com.smartcv.analysis.pipeline;

/**
 * Kết quả gửi một Analysis vào Executor.
 */
public enum AnalysisDispatchResult {

    // Đã gửi thành công vào Executor.
    SUBMITTED,

    // Analysis đã được đăng ký trong JVM hiện tại.
    ALREADY_REGISTERED,

    // Cấu trúc 7 Task không hợp lệ.
    INVALID_TASK_STRUCTURE,

    // Executor từ chối vì không còn sức chứa.
    EXECUTOR_REJECTED,

    // Dispatcher chưa được mở.
    DISABLED,

    // Có lỗi khác khi gửi công việc.
    SUBMISSION_FAILED
}
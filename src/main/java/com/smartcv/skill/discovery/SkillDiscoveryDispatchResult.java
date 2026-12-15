package com.smartcv.skill.discovery;

/**
 * Kết quả gửi một Skill Discovery Run vào Executor.
 *
 * Enum này chỉ mô tả kết quả dispatch,
 * không đại diện cho trạng thái lưu trong Database.
 */
public enum SkillDiscoveryDispatchResult {

    /**
     * Đã gửi tác vụ thành công vào Executor.
     */
    SUBMITTED,

    /**
     * Analysis đã được đăng ký trong Dispatcher
     * và chưa hoàn tất xử lý trong JVM hiện tại.
     */
    ALREADY_REGISTERED,

    /**
     * Discovery Run đã được worker khác bắt đầu.
     */
    ALREADY_STARTED,

    /**
     * Discovery Run đã ở trạng thái kết thúc.
     */
    TERMINAL,

    /**
     * Discovery Run đã bị bỏ qua.
     */
    SKIPPED,

    /**
     * Analysis không đủ điều kiện Discovery.
     */
    NOT_ELIGIBLE,

    /**
     * Skill Discovery đang bị vô hiệu hóa.
     */
    DISABLED,

    /**
     * Executor từ chối nhận tác vụ.
     */
    EXECUTOR_REJECTED,

    /**
     * Có lỗi khác khi gửi tác vụ vào Executor.
     */
    SUBMISSION_FAILED
}

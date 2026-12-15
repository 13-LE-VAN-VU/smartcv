
/**
 * auth-common.js
 *
 * Module dùng chung cho Login và Register.
 *
 * Phụ thuộc:
 * - csrf.js
 *
 * Chức năng:
 * - Gửi HTTP request đến Backend.
 * - Tự động thêm CSRF Token.
 * - Duy trì HTTP Session.
 * - Đọc và xử lý response.
 * - Chuẩn hóa lỗi HTTP.
 */

(function (window) {
    "use strict";

    /**
     * Lỗi API được chuẩn hóa.
     */
    class AuthApiError extends Error {
        constructor(message, status, data = null) {
            super(message);

            this.name = "AuthApiError";
            this.status = status;
            this.data = data;
        }
    }

    /**
     * Thông báo lỗi mặc định theo HTTP Status.
     *
     * Có thể ghi đè bằng errorMessages
     * khi gọi request().
     */
    const DEFAULT_ERROR_MESSAGES = {
        400: "Dữ liệu không hợp lệ. Vui lòng kiểm tra lại.",
        401: "Email/Username hoặc mật khẩu không chính xác.",
        403: "Yêu cầu bị từ chối. Vui lòng tải lại trang và thử lại.",
        404: "Không tìm thấy tài nguyên được yêu cầu.",
        409: "Thông tin đăng ký đã tồn tại.",
        413: "Dữ liệu gửi lên vượt quá giới hạn cho phép.",
        415: "Định dạng dữ liệu không được hỗ trợ.",
        429: "Bạn đã gửi quá nhiều yêu cầu. Vui lòng thử lại sau.",
        500: "Máy chủ gặp lỗi. Vui lòng thử lại sau.",
        502: "Máy chủ hiện không phản hồi đúng cách.",
        503: "Dịch vụ hiện không khả dụng. Vui lòng thử lại sau."
    };

    /**
     * Đọc response từ Backend.
     *
     * Hỗ trợ:
     * - JSON
     * - Response rỗng (204)
     * - Response không phải JSON
     *
     * @param {Response} response
     * @returns {Promise<*>}
     */
    async function readResponse(response) {
        if (response.status === 204) {
            return null;
        }

        const responseText = await response.text();

        if (!responseText) {
            return null;
        }

        const contentType = response.headers.get("content-type") || "";

        if (contentType.includes("application/json")) {
            try {
                return JSON.parse(responseText);
            } catch (error) {
                return responseText;
            }
        }

        return responseText;
    }

    /**
     * Lấy thông báo lỗi phù hợp.
     *
     * Không mặc định Backend luôn trả về trường message.
     *
     * @param {number} status
     * @param {Object} errorMessages
     * @returns {string}
     */
    function getErrorMessage(status, errorMessages = {}) {
        return errorMessages[status]
            || DEFAULT_ERROR_MESSAGES[status]
            || "Đã xảy ra lỗi. Vui lòng thử lại sau.";
    }

    /**
     * Gửi request đến Backend.
     *
     * Ví dụ:
     *
     * AuthCommon.request("/api/auth/login", {
     *     method: "POST",
     *     body: {
     *         identifier: "user@example.com",
     *         password: "password"
     *     }
     * });
     *
     * @param {string} url
     * @param {Object} options
     * @returns {Promise<*>}
     */
    async function request(url, options = {}) {
        const {
            method = "GET",
            body,
            headers = {},
            errorMessages = {}
        } = options;

        const normalizedMethod = method.toUpperCase();

        const requestHeaders = new Headers(headers);

        requestHeaders.set("Accept", "application/json");

        // Chỉ thêm Content-Type khi có body JSON.
        let requestBody;

        if (body !== undefined && body !== null) {
            requestHeaders.set("Content-Type", "application/json");
            requestBody = JSON.stringify(body);
        }

        // Các request thay đổi dữ liệu phải có CSRF Token.
        const requiresCsrf = ![
            "GET",
            "HEAD",
            "OPTIONS"
        ].includes(normalizedMethod);

        if (requiresCsrf) {
            if (!window.Csrf) {
                throw new Error(
                    "CSRF module chưa được tải. Hãy kiểm tra thứ tự script."
                );
            }

            const csrfHeaders = window.Csrf.getHeaders();

            Object.entries(csrfHeaders).forEach(([key, value]) => {
                requestHeaders.set(key, value);
            });
        }

        let response;

        try {
            response = await fetch(url, {
                method: normalizedMethod,
                headers: requestHeaders,
                body: requestBody,
                credentials: "same-origin"
            });
        } catch (error) {
            // Lỗi kết nối, không phải lỗi HTTP từ Backend.
            throw new AuthApiError(
                "Không thể kết nối đến máy chủ. Vui lòng kiểm tra kết nối và thử lại.",
                0
            );
        }

        const responseData = await readResponse(response);

        if (!response.ok) {
            const message = getErrorMessage(
                response.status,
                errorMessages
            );

            throw new AuthApiError(
                message,
                response.status,
                responseData
            );
        }

        return responseData;
    }

    // Công khai API dùng chung.
    window.AuthCommon = {
        request,
        getErrorMessage,
        AuthApiError
    };

})(window);

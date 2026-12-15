/**
 * csrf.js
 * Quản lý CSRF Token cho các request đến Spring Security.
 *
 * Cookie: XSRF-TOKEN
 * Header: X-XSRF-TOKEN
 */

(function (window) {
    "use strict";

    const CSRF_COOKIE_NAME = "XSRF-TOKEN";
    const CSRF_HEADER_NAME = "X-XSRF-TOKEN";

    /**
     * Đọc giá trị cookie theo tên.
     *
     * @param {string} name
     * @returns {string|null}
     */
    function getCookie(name) {
        const cookies = document.cookie.split(";");

        for (const cookie of cookies) {
            const trimmedCookie = cookie.trim();
            const separatorIndex = trimmedCookie.indexOf("=");

            if (separatorIndex === -1) {
                continue;
            }

            const cookieName = trimmedCookie.substring(0, separatorIndex);
            const cookieValue = trimmedCookie.substring(separatorIndex + 1);

            if (cookieName === name) {
                try {
                    return decodeURIComponent(cookieValue);
                } catch (error) {
                    return cookieValue;
                }
            }
        }

        return null;
    }

    /**
     * Lấy CSRF Token hiện tại.
     *
     * @returns {string|null}
     */
    function getToken() {
        return getCookie(CSRF_COOKIE_NAME);
    }

    /**
     * Tạo header CSRF cho request.
     *
     * Luôn đọc token mới nhất từ cookie,
     * tránh sử dụng token cũ sau khi đăng nhập.
     *
     * @returns {Object}
     */
    function getHeaders() {
        const token = getToken();

        if (!token) {
            throw new Error(
                "Không tìm thấy CSRF Token. Hãy tải lại trang và thử lại."
            );
        }

        return {
            [CSRF_HEADER_NAME]: token
        };
    }

    // Công khai các hàm để những file JavaScript khác sử dụng.
    window.Csrf = {
        getToken,
        getHeaders
    };

})(window);

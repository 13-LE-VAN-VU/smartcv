
/**
 * login.js
 *
 * Xử lý giao diện và chức năng đăng nhập SmartCV AI.
 *
 * Phụ thuộc:
 * - csrf.js
 * - auth-common.js
 * - auth-state.js
 *
 * API:
 * POST /api/auth/login
 * GET  /api/users/me (thông qua AuthState)
 */

(function () {
    "use strict";

    // ==========================================
    // 1. KIỂM TRA CÁC MODULE PHỤ THUỘC
    // ==========================================

    if (
        typeof window.AuthCommon === "undefined" ||
        typeof window.AuthState === "undefined"
    ) {
        console.error(
            "Không tìm thấy AuthCommon hoặc AuthState. " +
            "Kiểm tra thứ tự nạp các file JavaScript."
        );
        return;
    }

    // ==========================================
    // 2. LẤY CÁC PHẦN TỬ HTML
    // ==========================================

    const loginForm = document.getElementById("loginForm");

    const identifierInput = document.getElementById("identifier");
    const passwordInput = document.getElementById("password");

    const identifierError = document.getElementById("identifierError");
    const passwordError = document.getElementById("passwordError");

    const loginMessage = document.getElementById("loginMessage");

    const loginButton = document.getElementById("loginButton");
    const togglePassword = document.getElementById("togglePassword");

    const forgotPassword = document.getElementById("forgotPassword");
    const googleLogin = document.getElementById("googleLogin");
    const appleLogin = document.getElementById("appleLogin");

    // Dừng nếu HTML không đúng cấu trúc.
    if (
        !loginForm ||
        !identifierInput ||
        !passwordInput ||
        !loginButton ||
        !loginMessage
    ) {
        console.error(
            "Login form không đầy đủ các phần tử cần thiết."
        );
        return;
    }

    // ==========================================
    // 3. HÀM HIỂN THỊ THÔNG BÁO
    // ==========================================

    function showFieldError(element, message) {
        if (!element) return;

        element.textContent = message;
        element.style.display = message ? "block" : "none";
    }

    function showMessage(message, type = "error") {
        loginMessage.textContent = message;
        loginMessage.style.display = message ? "block" : "none";

        loginMessage.dataset.type = type;
    }

    function clearErrors() {
        showFieldError(identifierError, "");
        showFieldError(passwordError, "");
        showMessage("");
    }

    // ==========================================
    // 4. KIỂM TRA DỮ LIỆU FORM
    // ==========================================

    function validateForm() {
        clearErrors();

        const identifier = identifierInput.value.trim();
        const password = passwordInput.value;

        let isValid = true;

        if (!identifier) {
            showFieldError(
                identifierError,
                "Vui lòng nhập Email hoặc Username."
            );

            isValid = false;
        }

        if (!password) {
            showFieldError(
                passwordError,
                "Vui lòng nhập mật khẩu."
            );

            isValid = false;
        }

        return isValid;
    }

    // ==========================================
    // 5. HIỆN / ẨN MẬT KHẨU
    // ==========================================

    if (togglePassword) {
        togglePassword.addEventListener("click", function () {
            const isPasswordHidden =
                passwordInput.type === "password";

            passwordInput.type = isPasswordHidden
                ? "text"
                : "password";

            togglePassword.textContent = isPasswordHidden
                ? "Ẩn"
                : "Hiện";

            togglePassword.setAttribute(
                "aria-label",
                isPasswordHidden ? "Ẩn mật khẩu" : "Hiện mật khẩu"
            );

            togglePassword.setAttribute(
                "aria-pressed",
                String(isPasswordHidden)
            );
        });
    }

    // ==========================================
    // 6. TRẠNG THÁI NÚT ĐĂNG NHẬP
    // ==========================================

    function setLoading(isLoading) {
        loginButton.disabled = isLoading;

        const buttonText = loginButton.querySelector("span");

        if (buttonText) {
            buttonText.textContent = isLoading
                ? "Đang đăng nhập..."
                : "Đăng nhập";
        }

        loginButton.setAttribute(
            "aria-busy",
            String(isLoading)
        );
    }

    // ==========================================
    // 7. XỬ LÝ LỖI TỪ BACKEND
    // ==========================================

    function handleLoginError(error) {
        if (error.status === 400) {
            showMessage(
                "Dữ liệu đăng nhập không hợp lệ. Vui lòng kiểm tra lại."
            );
            return;
        }

        if (error.status === 401) {
            showMessage(
                "Email/Username hoặc mật khẩu không chính xác."
            );
            return;
        }

        if (error.status === 403) {
            showMessage(
                "Yêu cầu bị từ chối. Vui lòng tải lại trang và thử lại."
            );
            return;
        }

        if (error.status === 0) {
            showMessage(
                "Không thể kết nối đến máy chủ. Vui lòng thử lại."
            );
            return;
        }

        showMessage(
            error.message || "Đã xảy ra lỗi. Vui lòng thử lại sau."
        );
    }

    // ==========================================
    // 8. GỬI REQUEST ĐĂNG NHẬP
    // ==========================================

    async function login(identifier, password) {
        return window.AuthCommon.request("/api/auth/login", {
            method: "POST",

            body: {
                identifier: identifier,
                password: password
            },

            errorMessages: {
                400: "Thông tin đăng nhập không hợp lệ.",
                401: "Email/Username hoặc mật khẩu không chính xác.",
                403: "Phiên bảo mật không hợp lệ. Vui lòng tải lại trang."
            }
        });
    }

    // ==========================================
    // 9. XÁC MINH SESSION SAU ĐĂNG NHẬP
    // ==========================================

    async function verifyAuthentication() {
        const result = await window.AuthState.checkSession();

        if (result.status === "authenticated") {
            return result.user;
        }

        if (result.status === "unauthenticated") {
            showMessage(
                "Đăng nhập chưa được xác nhận. Vui lòng thử lại."
            );

            return null;
        }

        showMessage(
            "Không thể xác minh trạng thái đăng nhập. " +
            "Vui lòng kiểm tra kết nối và thử lại."
        );

        return null;
    }

    // ==========================================
    // 10. SỰ KIỆN SUBMIT FORM
    // ==========================================

    loginForm.addEventListener("submit", async function (event) {
        event.preventDefault();

        if (loginButton.disabled) {
            return;
        }

        if (!validateForm()) {
            return;
        }

        const identifier = identifierInput.value.trim();

        // Không trim mật khẩu.
        const password = passwordInput.value;

        setLoading(true);
        showMessage("");

        try {
            const response = await login(identifier, password);

            // Kiểm tra response từ API đăng nhập.
            if (!response || !response.id) {
                throw new Error(
                    "Phản hồi đăng nhập không hợp lệ từ máy chủ."
                );
            }

            // Xác minh HTTP Session thực tế.
            const currentUser = await verifyAuthentication();

            if (!currentUser) {
                return;
            }

            const displayName =
                currentUser.username || currentUser.email;

            // Xóa mật khẩu khỏi form sau khi đăng nhập thành công.
            passwordInput.value = "";

            // Điều hướng theo vai trò tài khoản.
            const role = String(currentUser.role || "").toUpperCase();

            if (role === "ADMIN") {
                window.location.replace("/admin-dashboard.html");
            } else if (role === "USER") {
                window.location.replace("/dashboard.html");
            } else {
                showMessage("Vai trò tài khoản không hợp lệ. Vui lòng liên hệ quản trị viên.");
            }

        } catch (error) {
            console.error("Login error:", error);

            if (error.status !== undefined) {
                handleLoginError(error);
            } else {
                showMessage(
                    error.message || "Không thể xử lý yêu cầu đăng nhập."
                );
            }

        } finally {
            setLoading(false);
        }
    });

    // ==========================================
    // 11. XÓA LỖI KHI NGƯỜI DÙNG NHẬP LẠI
    // ==========================================

    identifierInput.addEventListener("input", function () {
        showFieldError(identifierError, "");
        showMessage("");
    });

    passwordInput.addEventListener("input", function () {
        showFieldError(passwordError, "");
        showMessage("");
    });

    // ==========================================
    // 12. CÁC CHỨC NĂNG CHƯA TRIỂN KHAI
    // ==========================================

    function showUnavailableMessage(event, featureName) {
        event.preventDefault();

        showMessage(
            `Chức năng ${featureName} hiện chưa được triển khai.`,
            "info"
        );
    }

    if (forgotPassword) {
        forgotPassword.addEventListener("click", function (event) {
            showUnavailableMessage(event, "quên mật khẩu");
        });
    }

    if (googleLogin) {
        googleLogin.addEventListener("click", function (event) {
            showUnavailableMessage(event, "đăng nhập Google");
        });
    }

    if (appleLogin) {
        appleLogin.addEventListener("click", function (event) {
            showUnavailableMessage(event, "đăng nhập Apple");
        });
    }

})();

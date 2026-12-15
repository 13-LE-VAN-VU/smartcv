
/**
 * register.js
 *
 * Xử lý đăng ký tài khoản SmartCV AI.
 *
 * Phụ thuộc:
 * - csrf.js
 * - auth-common.js
 * - auth-state.js
 *
 * Chức năng:
 * - Kiểm tra dữ liệu đăng ký.
 * - Kiểm tra điều khoản sử dụng.
 * - Gửi POST /api/auth/register.
 * - Xử lý lỗi từ Backend.
 * - Xác minh session sau khi đăng ký.
 * - Đồng bộ trạng thái đăng nhập với AuthState.
 */

(function () {
    "use strict";

    // ==========================================
    // 1. KIỂM TRA THƯ VIỆN PHỤ THUỘC
    // ==========================================

    const authCommon = window.AuthCommon;
    const authState = window.AuthState;

    if (!authCommon || !authState) {
        console.error(
            "Register: Thiếu AuthCommon hoặc AuthState."
        );
        return;
    }


    // ==========================================
    // 2. LẤY CÁC PHẦN TỬ HTML
    // ==========================================

    const registerForm = document.getElementById("registerForm");

    if (!registerForm) {
        return;
    }

    const fullNameInput = document.getElementById("fullName");
    const emailInput = document.getElementById("email");
    const passwordInput = document.getElementById("password");

    const agreeTermsInput = document.getElementById("agreeTerms");

    const togglePasswordButton =
        document.getElementById("togglePassword");

    const registerButton =
        document.getElementById("registerButton");

    const registerMessage =
        document.getElementById("registerMessage");

    const fullNameError =
        document.getElementById("fullNameError");

    const emailError =
        document.getElementById("emailError");

    const passwordError =
        document.getElementById("passwordError");

    const termsError =
        document.getElementById("termsError");


    // Kiểm tra các phần tử HTML bắt buộc.
    const requiredElements = [
        fullNameInput,
        emailInput,
        passwordInput,
        agreeTermsInput,
        togglePasswordButton,
        registerButton,
        registerMessage,
        fullNameError,
        emailError,
        passwordError,
        termsError
    ];

    if (requiredElements.some(element => !element)) {
        console.error(
            "Register: Không tìm thấy đầy đủ các phần tử HTML cần thiết."
        );
        return;
    }


    // ==========================================
    // 3. CẤU HÌNH
    // ==========================================

    const API_REGISTER = "/api/auth/register";

    const MIN_PASSWORD_LENGTH = 8;
    const MAX_PASSWORD_BYTES = 72;
    const MAX_FULL_NAME_LENGTH = 100;

    const USERNAME_REGEX = /^[a-z0-9._]{4,30}$/;

    // Trạng thái đăng ký thành công ở Backend.
    let registrationSuccessful = false;


    // ==========================================
    // 4. HÀM HIỂN THỊ THÔNG BÁO
    // ==========================================

    function showMessage(message, type = "info") {
        registerMessage.textContent = message;
        registerMessage.dataset.type = type;
        registerMessage.hidden = false;
    }

    function clearMessage() {
        registerMessage.textContent = "";
        registerMessage.removeAttribute("data-type");
        registerMessage.hidden = true;
    }

    function showFieldError(element, message) {
        element.textContent = message;
    }

    function clearFieldError(element) {
        element.textContent = "";
    }

    function clearAllErrors() {
        clearFieldError(fullNameError);
        clearFieldError(emailError);
        clearFieldError(passwordError);
        clearFieldError(termsError);
        clearMessage();
    }


    // ==========================================
    // 5. HÀM KIỂM TRA DỮ LIỆU
    // ==========================================

    /**
     * Kiểm tra họ và tên.
     */
    function validateFullName() {
        const fullName = fullNameInput.value.trim();

        if (!fullName) {
            showFieldError(
                fullNameError,
                "Vui lòng nhập họ và tên."
            );
            return false;
        }

        if (fullName.length > MAX_FULL_NAME_LENGTH) {
            showFieldError(
                fullNameError,
                "Họ và tên không được vượt quá 100 ký tự."
            );
            return false;
        }

        clearFieldError(fullNameError);
        return true;
    }


    /**
     * Kiểm tra email và điều kiện tạo username.
     */
    function validateEmail() {
        const email = emailInput.value.trim().toLowerCase();

        if (!email) {
            showFieldError(
                emailError,
                "Vui lòng nhập email."
            );
            return false;
        }

        emailInput.value = email;

        if (!emailInput.checkValidity()) {
            showFieldError(
                emailError,
                "Email không đúng định dạng."
            );
            return false;
        }

        const atIndex = email.indexOf("@");

        if (atIndex === -1) {
            showFieldError(
                emailError,
                "Email không đúng định dạng."
            );
            return false;
        }

        const localPart = email.substring(0, atIndex);

        if (!USERNAME_REGEX.test(localPart)) {
            showFieldError(
                emailError,
                "Phần trước @ phải có 4–30 ký tự, chỉ gồm chữ thường, chữ số, dấu chấm hoặc dấu gạch dưới."
            );
            return false;
        }

        clearFieldError(emailError);
        return true;
    }


    /**
     * Kiểm tra mật khẩu.
     *
     * - Tối thiểu 8 Unicode code points.
     * - Tối đa 72 byte UTF-8.
     */
    function validatePassword() {
        const password = passwordInput.value;

        if (!password.trim()) {
            showFieldError(
                passwordError,
                "Vui lòng nhập mật khẩu."
            );
            return false;
        }

        const characterCount = Array.from(password).length;

        if (characterCount < MIN_PASSWORD_LENGTH) {
            showFieldError(
                passwordError,
                "Mật khẩu phải có ít nhất 8 ký tự."
            );
            return false;
        }

        const byteCount = new TextEncoder().encode(password).length;

        if (byteCount > MAX_PASSWORD_BYTES) {
            showFieldError(
                passwordError,
                "Mật khẩu không được vượt quá 72 byte UTF-8."
            );
            return false;
        }

        clearFieldError(passwordError);
        return true;
    }


    /**
     * Kiểm tra điều khoản sử dụng.
     */
    function validateTerms() {
        if (!agreeTermsInput.checked) {
            showFieldError(
                termsError,
                "Bạn cần đồng ý với điều khoản sử dụng và chính sách bảo mật."
            );
            return false;
        }

        clearFieldError(termsError);
        return true;
    }


    /**
     * Kiểm tra toàn bộ form.
     */
    function validateForm() {
        const isFullNameValid = validateFullName();
        const isEmailValid = validateEmail();
        const isPasswordValid = validatePassword();
        const areTermsAccepted = validateTerms();

        return (
            isFullNameValid &&
            isEmailValid &&
            isPasswordValid &&
            areTermsAccepted
        );
    }


    // ==========================================
    // 6. TRẠNG THÁI NÚT ĐĂNG KÝ
    // ==========================================

    function setLoading(isLoading) {
        registerButton.disabled = isLoading;

        const buttonText = registerButton.querySelector("span");

        if (buttonText) {
            buttonText.textContent = isLoading
                ? "Đang tạo tài khoản..."
                : "Tạo tài khoản";
        }

        registerButton.setAttribute(
            "aria-busy",
            String(isLoading)
        );
    }


    /**
     * Khóa form sau khi Backend đã tạo tài khoản.
     *
     * Không cho gửi đăng ký lần thứ hai.
     */
    function lockFormAfterSuccess() {
        registrationSuccessful = true;

        registerForm.querySelectorAll("input, button").forEach(
            function (element) {
                element.disabled = true;
            }
        );

        const buttonText = registerButton.querySelector("span");

        if (buttonText) {
            buttonText.textContent = "Đăng ký thành công";
        }

        registerButton.disabled = true;

        registerButton.setAttribute(
            "aria-busy",
            "false"
        );
    }


    // ==========================================
    // 7. XỬ LÝ LỖI API
    // ==========================================

    function getRegisterErrorMessage(error) {
        if (!(error instanceof authCommon.AuthApiError)) {
            return error.message || "Đã xảy ra lỗi. Vui lòng thử lại.";
        }

        switch (error.status) {
            case 0:
                return error.message;

            case 400:
                return "Thông tin đăng ký không hợp lệ. Vui lòng kiểm tra họ tên, email và mật khẩu.";

            case 401:
                return "Không thể xác thực tài khoản. Vui lòng thử lại.";

            case 403:
                return "Phiên làm việc không hợp lệ hoặc CSRF Token đã hết hạn. Vui lòng tải lại trang.";

            case 409:
                return "Email đã được sử dụng. Vui lòng sử dụng email khác.";

            case 500:
            case 502:
            case 503:
                return "Máy chủ đang gặp sự cố. Vui lòng thử lại sau.";

            default:
                return authCommon.getErrorMessage(error.status);
        }
    }


    // ==========================================
    // 8. XÁC MINH SESSION SAU ĐĂNG KÝ
    // ==========================================

    /**
     * Backend tự động đăng nhập sau khi đăng ký.
     *
     * Sử dụng AuthState.checkSession() để:
     * - Gọi GET /api/users/me.
     * - Kiểm tra session hiện tại.
     * - Cập nhật trạng thái authenticated.
     * - Đối chiếu tài khoản vừa đăng ký.
     */
    async function verifyAuthentication(expectedUserId) {
        const state = await authState.checkSession();

        if (state.status !== authState.STATUS.AUTHENTICATED) {
            return {
                success: false,
                message:
                    "Tài khoản đã được tạo nhưng không thể xác minh phiên đăng nhập. Vui lòng đăng nhập lại."
            };
        }

        if (
            !state.user ||
            String(state.user.id) !== String(expectedUserId)
        ) {
            return {
                success: false,
                message:
                    "Tài khoản đã được tạo nhưng thông tin phiên đăng nhập không khớp. Vui lòng đăng nhập lại."
            };
        }

        return {
            success: true,
            user: state.user
        };
    }


    // ==========================================
    // 9. GỬI YÊU CẦU ĐĂNG KÝ
    // ==========================================

    async function handleRegister(event) {
        event.preventDefault();

        if (registrationSuccessful) {
            return;
        }

        clearAllErrors();

        if (!validateForm()) {
            return;
        }

        const requestData = {
            fullName: fullNameInput.value.trim(),
            email: emailInput.value.trim().toLowerCase(),
            password: passwordInput.value
        };

        setLoading(true);

        try {
            // ----------------------------------
            // 9.1. Gửi yêu cầu đăng ký
            // ----------------------------------

            const response = await authCommon.request(
                API_REGISTER,
                {
                    method: "POST",
                    body: requestData
                }
            );

            if (!response || !response.id) {
                throw new Error(
                    "Backend không trả về thông tin tài khoản hợp lệ."
                );
            }

            // ----------------------------------
            // 9.2. Đánh dấu đăng ký thành công
            // ----------------------------------

            // Backend đã tạo tài khoản.
            // Không cho phép gửi lại form.
            lockFormAfterSuccess();

            // Xóa mật khẩu khỏi giao diện.
            passwordInput.value = "";

            // ----------------------------------
            // 9.3. Xác minh session
            // ----------------------------------

            const authenticationResult =
                await verifyAuthentication(response.id);

            if (!authenticationResult.success) {
                showMessage(
                    "Đăng ký thành công! " +
                    authenticationResult.message,
                    "error"
                );

                console.warn(
                    "Register: Không xác minh được session."
                );

                return;
            }

            // ----------------------------------
            // 9.4. Thông báo thành công
            // ----------------------------------

            showMessage(
                "Đăng ký và đăng nhập thành công! Username: " +
                authenticationResult.user.username,
                "success"
            );

            console.log(
                "Register successful:",
                authState.getState()
            );

        } catch (error) {
            showMessage(
                getRegisterErrorMessage(error),
                "error"
            );

            console.error("Register error:", error);

        } finally {
            // Nếu đăng ký thất bại thì mở lại nút.
            // Nếu đã tạo tài khoản thì giữ form bị khóa.
            if (!registrationSuccessful) {
                setLoading(false);
            }
        }
    }


    // ==========================================
    // 10. HIỆN / ẨN MẬT KHẨU
    // ==========================================

    function togglePasswordVisibility() {
        const isPasswordHidden =
            passwordInput.type === "password";

        passwordInput.type = isPasswordHidden
            ? "text"
            : "password";

        togglePasswordButton.textContent =
            isPasswordHidden ? "Ẩn" : "Hiện";

        togglePasswordButton.setAttribute(
            "aria-label",
            isPasswordHidden ? "Ẩn mật khẩu" : "Hiện mật khẩu"
        );

        togglePasswordButton.setAttribute(
            "aria-pressed",
            String(isPasswordHidden)
        );
    }


    // ==========================================
    // 11. XÓA LỖI KHI NGƯỜI DÙNG NHẬP LẠI
    // ==========================================

    fullNameInput.addEventListener("input", function () {
        clearFieldError(fullNameError);
        clearMessage();
    });

    emailInput.addEventListener("input", function () {
        clearFieldError(emailError);
        clearMessage();
    });

    passwordInput.addEventListener("input", function () {
        clearFieldError(passwordError);
        clearMessage();
    });

    agreeTermsInput.addEventListener("change", function () {
        clearFieldError(termsError);
    });


    // ==========================================
    // 12. GẮN SỰ KIỆN
    // ==========================================

    registerForm.addEventListener("submit", handleRegister);

    togglePasswordButton.addEventListener(
        "click",
        togglePasswordVisibility
    );

})();

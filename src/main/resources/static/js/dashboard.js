
/**
 * dashboard.js
 *
 * Quản lý Dashboard SmartCV AI.
 *
 * Phụ thuộc:
 * - csrf.js
 * - auth-common.js
 * - auth-state.js
 */

(() => {
    "use strict";

    const SELECTORS = {
        loading: "#loadingState",
        error: "#errorState",
        errorMessage: "#errorMessage",
        content: "#dashboardContent",

        headerUsername: "#headerUsername",
        headerRole: "#headerRole",
        userAvatar: "#userAvatar",
        welcomeUsername: "#welcomeUsername",

        accountUsername: "#accountUsername",
        accountEmail: "#accountEmail",
        accountRole: "#accountRole",
        accountId: "#accountId",

        logoutButton: "#logoutButton",
        retryButton: "#retryButton",

        logoutDialog: "#logoutDialog",
        cancelLogoutButton: "#cancelLogoutButton",
        confirmLogoutButton: "#confirmLogoutButton",
        logoutError: "#logoutError"
    };

    const ROLE_LABELS = {
        USER: "USER ACCOUNT",
        ADMIN: "ADMIN ACCOUNT"
    };

    let elements = {};

    function initializeElements() {
        for (const [key, selector] of Object.entries(SELECTORS)) {
            elements[key] = document.querySelector(selector);
        }
    }

    function showLoading() {
        elements.loading.hidden = false;
        elements.error.hidden = true;
        elements.content.hidden = true;
    }

    function showError(message) {
        elements.loading.hidden = true;
        elements.error.hidden = false;
        elements.content.hidden = true;

        elements.errorMessage.textContent =
            message || "Không thể xác minh phiên đăng nhập.";
    }

    function showDashboard() {
        elements.loading.hidden = true;
        elements.error.hidden = true;
        elements.content.hidden = false;
    }

    function renderUser(user) {
        if (!user || !user.id || !user.role) {
            throw new Error("Dữ liệu tài khoản không hợp lệ.");
        }

        const username = user.username || "User";
        const email = user.email || "Chưa cập nhật";
        const role = String(user.role).toUpperCase();

        elements.headerUsername.textContent = username;
        elements.headerRole.textContent =
            ROLE_LABELS[role] || role;

        elements.userAvatar.textContent =
            username.charAt(0).toUpperCase();

        elements.welcomeUsername.textContent = username;

        elements.accountUsername.textContent = username;
        elements.accountEmail.textContent = email;
        elements.accountRole.textContent = role;
        elements.accountId.textContent = String(user.id);
    }

    async function verifySession() {
        showLoading();

        try {
            if (!window.AuthState) {
                throw new Error(
                    "AuthState chưa được tải. Kiểm tra thứ tự nạp JavaScript."
                );
            }

            await window.AuthState.checkSession();

            const state = window.AuthState.getState();

            if (state.status === window.AuthState.STATUS.UNAUTHENTICATED) {
                window.location.replace("/login.html");
                return;
            }

            if (state.status === window.AuthState.STATUS.ERROR) {
                showError(
                    state.error?.message ||
                    "Không thể kết nối đến máy chủ để xác minh tài khoản."
                );
                return;
            }

            if (
                state.status !== window.AuthState.STATUS.AUTHENTICATED ||
                !state.user
            ) {
                showError("Trạng thái phiên đăng nhập không hợp lệ.");
                return;
            }

            renderUser(state.user);
            showDashboard();

        } catch (error) {
            console.error("Dashboard initialization failed:", error);

            showError(
                error.message ||
                "Đã xảy ra lỗi khi tải thông tin tài khoản."
            );
        }
    }

    function openLogoutDialog() {
        elements.logoutError.hidden = true;
        elements.logoutError.textContent = "";

        elements.confirmLogoutButton.disabled = false;
        elements.confirmLogoutButton.textContent = "Đăng xuất";

        elements.logoutDialog.showModal();
    }

    function closeLogoutDialog() {
        elements.logoutDialog.close();
    }

    async function handleLogout() {
        if (!window.AuthState) {
            elements.logoutError.textContent =
                "Không thể khởi tạo chức năng đăng xuất.";

            elements.logoutError.hidden = false;
            return;
        }

        elements.confirmLogoutButton.disabled = true;
        elements.cancelLogoutButton.disabled = true;
        elements.confirmLogoutButton.textContent = "Đang đăng xuất...";

        elements.logoutError.hidden = true;

        try {
            await window.AuthState.logout();

            window.location.replace("/login.html");

        } catch (error) {
            console.error("Logout failed:", error);

            elements.logoutError.textContent =
                error.message || "Đăng xuất thất bại. Vui lòng thử lại.";

            elements.logoutError.hidden = false;

            elements.confirmLogoutButton.disabled = false;
            elements.cancelLogoutButton.disabled = false;
            elements.confirmLogoutButton.textContent = "Thử lại";
        }
    }

    function bindEvents() {
        elements.logoutButton.addEventListener(
            "click",
            openLogoutDialog
        );

        elements.cancelLogoutButton.addEventListener(
            "click",
            closeLogoutDialog
        );

        elements.confirmLogoutButton.addEventListener(
            "click",
            handleLogout
        );

        elements.retryButton.addEventListener(
            "click",
            verifySession
        );

        // Click vùng nền bên ngoài hộp thoại để đóng.
        elements.logoutDialog.addEventListener("click", function (event) {
            if (event.target === elements.logoutDialog) {
                closeLogoutDialog();
            }
        });
    }

    function initialize() {
        initializeElements();
        bindEvents();
        verifySession();
    }

    document.addEventListener("DOMContentLoaded", initialize);
})();

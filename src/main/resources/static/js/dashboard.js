/**
 * dashboard.js
 * Quản lý Dashboard và cập nhật họ tên tài khoản hiện tại.
 * Phụ thuộc: csrf.js, auth-common.js, auth-state.js.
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
        accountFullName: "#accountFullName",
        accountUsername: "#accountUsername",
        accountEmail: "#accountEmail",
        accountRole: "#accountRole",
        accountId: "#accountId",
        fullNameForm: "#fullNameForm",
        fullNameInput: "#fullNameInput",
        fullNameError: "#fullNameError",
        fullNameStatus: "#fullNameStatus",
        editFullNameButton: "#editFullNameButton",
        saveFullNameButton: "#saveFullNameButton",
        cancelFullNameButton: "#cancelFullNameButton",
        logoutButton: "#logoutButton",
        retryButton: "#retryButton",
        logoutDialog: "#logoutDialog",
        cancelLogoutButton: "#cancelLogoutButton",
        confirmLogoutButton: "#confirmLogoutButton",
        logoutError: "#logoutError"
    };

    const ROLE_LABELS = { USER: "USER ACCOUNT", ADMIN: "ADMIN ACCOUNT" };
    const MAX_FULL_NAME_LENGTH = 100;
    let elements = {};
    let currentUser = null;
    let originalFullName = "";
    let isSavingFullName = false;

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
        elements.errorMessage.textContent = message || "Không thể xác minh phiên đăng nhập.";
    }

    function showDashboard() {
        elements.loading.hidden = true;
        elements.error.hidden = true;
        elements.content.hidden = false;
    }

    function displayName(user) {
        return (user.fullName || "").trim() || user.username || "User";
    }

    function renderUser(user) {
        if (!user || !user.id || !user.role) {
            throw new Error("Dữ liệu tài khoản không hợp lệ.");
        }

        currentUser = { ...user };
        originalFullName = (user.fullName || "").trim();
        const username = user.username || "User";
        const fullName = displayName(user);
        const email = user.email || "Chưa cập nhật";
        const role = String(user.role).toUpperCase();

        elements.headerUsername.textContent = fullName;
        elements.headerRole.textContent = ROLE_LABELS[role] || role;
        elements.userAvatar.textContent = Array.from(fullName)[0].toUpperCase();
        elements.welcomeUsername.textContent = fullName;
        elements.accountFullName.textContent = originalFullName || "Chưa cập nhật";
        elements.accountUsername.textContent = username;
        elements.accountEmail.textContent = email;
        elements.accountRole.textContent = role;
        elements.accountId.textContent = String(user.id);
        resetFullNameForm();
    }

    async function verifySession() {
        showLoading();
        try {
            if (!window.AuthState) {
                throw new Error("AuthState chưa được tải. Kiểm tra thứ tự nạp JavaScript.");
            }

            await window.AuthState.checkSession();
            const authState = window.AuthState.getState();

            if (authState.status === window.AuthState.STATUS.UNAUTHENTICATED) {
                window.location.replace("/login.html");
                return;
            }
            if (authState.status === window.AuthState.STATUS.ERROR) {
                showError(authState.error?.message || "Không thể kết nối đến máy chủ để xác minh tài khoản.");
                return;
            }
            if (authState.status !== window.AuthState.STATUS.AUTHENTICATED || !authState.user) {
                showError("Trạng thái phiên đăng nhập không hợp lệ.");
                return;
            }

            renderUser(authState.user);
            showDashboard();
        } catch (error) {
            console.error("Dashboard initialization failed:", error);
            showError(error.message || "Đã xảy ra lỗi khi tải thông tin tài khoản.");
        }
    }

    function setProfileMessage(type, message) {
        elements.fullNameError.hidden = type !== "error";
        elements.fullNameStatus.hidden = type !== "success";
        elements.fullNameError.textContent = type === "error" ? message : "";
        elements.fullNameStatus.textContent = type === "success" ? message : "";
        elements.fullNameInput.setAttribute("aria-invalid", String(type === "error"));
    }

    function updateFullNameButtons() {
        const dirty = elements.fullNameInput.value.trim() !== originalFullName;
        const editing = !elements.fullNameInput.disabled;
        elements.saveFullNameButton.disabled = !editing || !dirty || isSavingFullName;
        elements.cancelFullNameButton.disabled = !editing || isSavingFullName;
        elements.editFullNameButton.disabled = editing || isSavingFullName;
    }

    function resetFullNameForm() {
        elements.fullNameInput.value = originalFullName;
        elements.fullNameInput.disabled = true;
        elements.fullNameInput.hidden = true;
        elements.editFullNameButton.hidden = false;
        elements.saveFullNameButton.hidden = true;
        elements.cancelFullNameButton.hidden = true;
        setProfileMessage("", "");
        updateFullNameButtons();
    }

    function beginEditFullName() {
        if (isSavingFullName) return;
        setProfileMessage("", "");
        elements.fullNameInput.disabled = false;
        elements.fullNameInput.hidden = false;
        elements.editFullNameButton.hidden = true;
        elements.saveFullNameButton.hidden = false;
        elements.cancelFullNameButton.hidden = false;
        elements.fullNameInput.focus();
        elements.fullNameInput.select();
        updateFullNameButtons();
    }

    function cancelEditFullName() {
        if (isSavingFullName) return;
        resetFullNameForm();
    }

    async function saveFullName(event) {
        event.preventDefault();
        if (isSavingFullName || !currentUser) return;

        const fullName = elements.fullNameInput.value.trim();
        if (!fullName) {
            setProfileMessage("error", "Họ và tên không được để trống.");
            elements.fullNameInput.focus();
            return;
        }
        if (fullName.length > MAX_FULL_NAME_LENGTH) {
            setProfileMessage("error", "Họ và tên không được vượt quá 100 ký tự.");
            elements.fullNameInput.focus();
            return;
        }
        if (fullName === originalFullName) {
            updateFullNameButtons();
            return;
        }

        isSavingFullName = true;
        elements.saveFullNameButton.textContent = "Đang lưu...";
        elements.fullNameInput.disabled = true;
        updateFullNameButtons();
        setProfileMessage("", "");

        try {
            const updatedUser = await window.AuthCommon.request("/api/users/me", {
                method: "PUT",
                body: { fullName }
            });

            if (!updatedUser || Number(updatedUser.id) !== Number(currentUser.id)) {
                throw new Error("Phản hồi cập nhật hồ sơ không hợp lệ. Hãy tải lại trang để kiểm tra.");
            }

            currentUser = { ...currentUser, ...updatedUser };
            originalFullName = updatedUser.fullName || fullName;
            window.AuthState.updateUser(updatedUser);
            elements.accountFullName.textContent = originalFullName;
            const visibleName = displayName(currentUser);
            elements.headerUsername.textContent = visibleName;
            elements.welcomeUsername.textContent = visibleName;
            elements.userAvatar.textContent = Array.from(visibleName)[0].toUpperCase();
            resetFullNameForm();
            setProfileMessage("success", "Họ và tên đã được cập nhật.");
        } catch (error) {
            if (error.status === 401) {
                window.location.replace("/login.html");
                return;
            }
            elements.fullNameInput.disabled = false;
            setProfileMessage("error", error.message || "Không thể cập nhật họ và tên. Vui lòng thử lại.");
        } finally {
            isSavingFullName = false;
            elements.saveFullNameButton.textContent = "Lưu";
            updateFullNameButtons();
        }
    }

    function openLogoutDialog() {
        elements.logoutError.hidden = true;
        elements.logoutError.textContent = "";
        elements.confirmLogoutButton.disabled = false;
        elements.cancelLogoutButton.disabled = false;
        elements.confirmLogoutButton.textContent = "Đăng xuất";
        elements.logoutDialog.showModal();
    }

    function closeLogoutDialog() {
        elements.logoutDialog.close();
    }

    async function handleLogout() {
        if (!window.AuthState) {
            elements.logoutError.textContent = "Không thể khởi tạo chức năng đăng xuất.";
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
            elements.logoutError.textContent = error.message || "Đăng xuất thất bại. Vui lòng thử lại.";
            elements.logoutError.hidden = false;
            elements.confirmLogoutButton.disabled = false;
            elements.cancelLogoutButton.disabled = false;
            elements.confirmLogoutButton.textContent = "Thử lại";
        }
    }

    function bindEvents() {
        elements.logoutButton.addEventListener("click", openLogoutDialog);
        elements.cancelLogoutButton.addEventListener("click", closeLogoutDialog);
        elements.confirmLogoutButton.addEventListener("click", handleLogout);
        elements.retryButton.addEventListener("click", verifySession);
        elements.fullNameForm.addEventListener("submit", saveFullName);
        elements.editFullNameButton.addEventListener("click", beginEditFullName);
        elements.cancelFullNameButton.addEventListener("click", cancelEditFullName);
        elements.fullNameInput.addEventListener("input", () => {
            setProfileMessage("", "");
            updateFullNameButtons();
        });

        elements.logoutDialog.addEventListener("click", event => {
            if (event.target === elements.logoutDialog) closeLogoutDialog();
        });
    }

    function initialize() {
        initializeElements();
        bindEvents();
        verifySession();
    }

    document.addEventListener("DOMContentLoaded", initialize);
})();

/**
 * cvs.js
 * Quản lý giao diện CV và kết nối với CV Management API.
 *
 * Phụ thuộc: csrf.js, auth-common.js, auth-state.js
 * API: /api/cvs
 */
(() => {
    "use strict";

    const API = "/api/cvs";
    const MAX_FILE_SIZE = 10 * 1024 * 1024;
    const ALLOWED_STATUS = Object.freeze({
        COMPLETED: "COMPLETED",
        FAILED: "FAILED"
    });

    const $ = (selector) => document.querySelector(selector);

    const el = {
        pageLoading: $("#pageLoading"),
        pageError: $("#pageError"),
        pageErrorMessage: $("#pageErrorMessage"),
        retrySessionButton: $("#retrySessionButton"),
        content: $("#cvContent"),
        headerUsername: $("#headerUsername"),
        headerRole: $("#headerRole"),
        userAvatar: $("#userAvatar"),

        alertRegion: $("#alertRegion"),
        uploadForm: $("#uploadForm"),
        fileInput: $("#cvFileInput"),
        dropZone: $("#dropZone"),
        chooseFileButton: $("#chooseFileButton"),
        emptyChooseButton: $("#emptyChooseButton"),
        selectedFile: $("#selectedFile"),
        selectedFileName: $("#selectedFileName"),
        selectedFileSize: $("#selectedFileSize"),
        removeSelectedFile: $("#removeSelectedFile"),
        uploadButton: $("#uploadButton"),
        uploadHint: $("#uploadHint"),

        totalCvCount: $("#totalCvCount"),
        completedCount: $("#completedCount"),
        failedCount: $("#failedCount"),

        refreshButton: $("#refreshButton"),
        searchInput: $("#cvSearchInput"),
        listCountLabel: $("#listCountLabel"),
        listLoading: $("#listLoading"),
        cvList: $("#cvList"),
        emptyState: $("#emptyState"),
        noSearchResults: $("#noSearchResults"),
        listError: $("#listError"),
        listErrorMessage: $("#listErrorMessage"),
        retryListButton: $("#retryListButton"),

        detailPlaceholder: $("#detailPlaceholder"),
        detailContent: $("#detailContent"),
        detailFileName: $("#detailFileName"),
        detailStatus: $("#detailStatus"),
        detailFileSize: $("#detailFileSize"),
        detailPageCount: $("#detailPageCount"),
        detailUploadedAt: $("#detailUploadedAt"),
        detailCvId: $("#detailCvId"),
        detailExtractionError: $("#detailExtractionError"),
        detailExtractionErrorText: $("#detailExtractionErrorText"),
        downloadButton: $("#downloadButton"),
        deleteButton: $("#deleteButton"),

        logoutButton: $("#logoutButton"),
        logoutDialog: $("#logoutDialog"),
        cancelLogoutButton: $("#cancelLogoutButton"),
        confirmLogoutButton: $("#confirmLogoutButton"),
        logoutError: $("#logoutError"),

        deleteDialog: $("#deleteDialog"),
        deleteFileName: $("#deleteFileName"),
        deleteError: $("#deleteError"),
        cancelDeleteButton: $("#cancelDeleteButton"),
        confirmDeleteButton: $("#confirmDeleteButton"),

        sessionDialog: $("#sessionDialog"),
        sessionLoginButton: $("#sessionLoginButton")
    };

    const state = {
        user: null,
        cvs: [],
        selectedCvId: null,
        selectedFile: null,
        searchTerm: "",
        isLoading: false,
        isUploading: false,
        isDeleting: false,
        isDownloading: false,
        sessionExpired: false,
        alerts: new Map(),
        nextAlertId: 1
    };

    function escapeHtml(value) {
        return String(value ?? "").replace(/[&<>"']/g, (char) => ({
            "&": "&amp;",
            "<": "&lt;",
            ">": "&gt;",
            '"': "&quot;",
            "'": "&#039;"
        })[char]);
    }

    function formatBytes(bytes) {
        const value = Number(bytes);
        if (!Number.isFinite(value) || value < 0) return "Không xác định";
        if (value < 1024) return `${value} B`;
        if (value < 1024 * 1024) return `${(value / 1024).toFixed(1)} KB`;
        return `${(value / (1024 * 1024)).toFixed(2)} MB`;
    }

    function formatDate(value) {
        if (!value) return "Không xác định";
        const date = new Date(value);
        if (Number.isNaN(date.getTime())) return "Không xác định";
        return new Intl.DateTimeFormat("vi-VN", {
            day: "2-digit", month: "2-digit", year: "numeric",
            hour: "2-digit", minute: "2-digit"
        }).format(date);
    }

    function normalizeCv(raw) {
        if (!raw || typeof raw !== "object") {
            throw new Error("Dữ liệu CV từ máy chủ không hợp lệ.");
        }

        const status = String(raw.extractionStatus || "").toUpperCase();
        if (!Object.values(ALLOWED_STATUS).includes(status)) {
            throw new Error(`Trạng thái trích xuất CV không được hỗ trợ: ${status || "trống"}.`);
        }

        const id = Number(raw.id);
        if (!Number.isInteger(id) || id <= 0) {
            throw new Error("Mã CV không hợp lệ trong dữ liệu phản hồi.");
        }

        return {
            id,
            fileName: String(raw.fileName || "CV không có tên"),
            fileSizeBytes: Number(raw.fileSizeBytes ?? 0),
            pageCount: raw.pageCount == null ? null : Number(raw.pageCount),
            extractionStatus: status,
            extractionErrorCode: raw.extractionErrorCode || null,
            uploadedAt: raw.uploadedAt || null
        };
    }

    function getStatusLabel(status) {
        return status === ALLOWED_STATUS.COMPLETED ? "Hoàn tất" : "Thất bại";
    }

    function statusMarkup(status) {
        const completed = status === ALLOWED_STATUS.COMPLETED;
        return `<span class="status-chip ${completed ? "status-completed" : "status-failed"}">
            <span class="status-dot"></span>${getStatusLabel(status)}
        </span>`;
    }

    function showAlert(type, title, message, actionLabel = "", action = null, autoDismiss = false) {
        const id = state.nextAlertId++;
        const alert = { id, type, title, message, actionLabel, action };
        state.alerts.set(id, alert);
        renderAlerts();

        if (autoDismiss) {
            window.setTimeout(() => {
                state.alerts.delete(id);
                renderAlerts();
            }, 8000);
        }
        return id;
    }

    function dismissAlert(id) {
        state.alerts.delete(id);
        renderAlerts();
    }

    function renderAlerts() {
        const alerts = [...state.alerts.values()].slice(-3);
        el.alertRegion.innerHTML = alerts.map((alert) => `
            <article class="cv-alert alert-${alert.type}" role="alert">
                <div class="alert-copy">
                    <strong>${escapeHtml(alert.title)}</strong>
                    <p>${escapeHtml(alert.message)}</p>
                    ${alert.actionLabel ? `<button type="button" class="alert-action" data-alert-action="${alert.id}">${escapeHtml(alert.actionLabel)}</button>` : ""}
                </div>
                <button type="button" class="alert-close" data-alert-close="${alert.id}" aria-label="Đóng thông báo">×</button>
            </article>
        `).join("");
    }

    async function apiRequest(url, options = {}) {
        const method = String(options.method || "GET").toUpperCase();
        const headers = new Headers(options.headers || {});
        headers.set("Accept", options.accept || "application/json");

        const requestOptions = {
            method,
            headers,
            credentials: "same-origin"
        };

        if (options.body instanceof FormData) {
            requestOptions.body = options.body;
        } else if (options.body !== undefined) {
            headers.set("Content-Type", "application/json");
            requestOptions.body = JSON.stringify(options.body);
        }

        if (!["GET", "HEAD", "OPTIONS"].includes(method)) {
            if (!window.Csrf) {
                throw new Error("Không tìm thấy CSRF module. Vui lòng tải lại trang.");
            }
            Object.entries(window.Csrf.getHeaders()).forEach(([key, value]) => {
                headers.set(key, value);
            });
        }

        let response;
        try {
            response = await fetch(url, requestOptions);
        } catch {
            const error = new Error("Không thể kết nối đến máy chủ. Hãy kiểm tra kết nối mạng.");
            error.status = 0;
            throw error;
        }

        if (response.status === 401) {
            openSessionExpiredDialog();
            const error = new Error("Phiên đăng nhập đã hết hạn.");
            error.status = 401;
            throw error;
        }

        if (!response.ok) {
            let message = "";
            try {
                const data = await response.clone().json();
                message = data.message || data.detail || data.error || "";
            } catch {
                // Response có thể không phải JSON.
            }

            const defaults = {
                400: "Dữ liệu gửi lên không hợp lệ.",
                403: "Bạn không có quyền thực hiện thao tác này.",
                404: "Không tìm thấy hồ sơ CV.",
                413: "Tệp vượt quá giới hạn dung lượng cho phép.",
                415: "Định dạng tệp không được hỗ trợ.",
                500: "Máy chủ gặp lỗi khi xử lý yêu cầu."
            };
            const error = new Error(message || defaults[response.status] || `Yêu cầu thất bại (HTTP ${response.status}).`);
            error.status = response.status;
            throw error;
        }

        if (response.status === 204) return null;
        return response;
    }

    async function getJson(url) {
        const response = await apiRequest(url);
        return response.json();
    }

    function showPageLoading() {
        el.pageLoading.hidden = false;
        el.pageError.hidden = true;
        el.content.hidden = true;
    }

    function showPageError(message) {
        el.pageLoading.hidden = true;
        el.pageError.hidden = false;
        el.content.hidden = true;
        el.pageErrorMessage.textContent = message;
    }

    function showPageContent() {
        el.pageLoading.hidden = true;
        el.pageError.hidden = true;
        el.content.hidden = false;
    }

    function renderUser(user) {
        if (!user || !user.id || !user.role) {
            throw new Error("Thông tin tài khoản nhận được không hợp lệ.");
        }

        state.user = user;
        const username = user.username || "User";
        el.headerUsername.textContent = username;
        el.headerRole.textContent = `${String(user.role).toUpperCase()} ACCOUNT`;
        el.userAvatar.textContent = username.charAt(0).toUpperCase();
    }

    async function verifySession() {
        showPageLoading();

        if (!window.AuthState) {
            showPageError("AuthState chưa được tải. Kiểm tra thứ tự nạp JavaScript.");
            return;
        }

        await window.AuthState.checkSession();
        const auth = window.AuthState.getState();

        if (auth.status === window.AuthState.STATUS.UNAUTHENTICATED) {
            window.location.replace("/login.html");
            return;
        }

        if (auth.status === window.AuthState.STATUS.ERROR) {
            showPageError(auth.error?.message || "Không thể kết nối đến máy chủ để xác minh tài khoản.");
            return;
        }

        if (auth.status !== window.AuthState.STATUS.AUTHENTICATED || !auth.user) {
            showPageError("Trạng thái phiên đăng nhập không hợp lệ.");
            return;
        }

        try {
            renderUser(auth.user);
            showPageContent();
            await loadCvs();
        } catch (error) {
            console.error("CV page initialization error:", error);
            showAlert("error", "Không thể tải danh sách CV", error.message);
        }
    }

    function openSessionExpiredDialog() {
        if (state.sessionExpired) return;
        state.sessionExpired = true;
        if (el.sessionDialog && !el.sessionDialog.open) {
            el.sessionDialog.showModal();
        }
    }

    function selectFile(file) {
        if (!file) return;

        if (file.size === 0) {
            showAlert("error", "Tệp không hợp lệ", "Tệp bạn chọn đang trống.");
            return;
        }

        const isPdf = file.type === "application/pdf" || file.name.toLowerCase().endsWith(".pdf");
        if (!isPdf) {
            showAlert("error", "Sai định dạng tệp", "Vui lòng chọn CV có định dạng PDF.");
            return;
        }

        if (file.size > MAX_FILE_SIZE) {
            showAlert("error", "Tệp vượt quá dung lượng", "Dung lượng CV không được vượt quá 10 MB.");
            return;
        }

        state.selectedFile = file;
        el.selectedFileName.textContent = file.name;
        el.selectedFileSize.textContent = formatBytes(file.size);
        el.selectedFile.hidden = false;
        el.dropZone.classList.add("has-file");
        el.uploadButton.disabled = false;
        el.uploadHint.textContent = "Kiểm tra tên tệp và dung lượng trước khi tải lên.";
    }

    function clearSelectedFile() {
        state.selectedFile = null;
        el.fileInput.value = "";
        el.selectedFile.hidden = true;
        el.dropZone.classList.remove("has-file", "is-dragging");
        el.uploadButton.disabled = true;
        el.uploadButton.textContent = "Tải CV lên";
        el.uploadHint.textContent = "Tệp CV được lưu trong tài khoản của bạn.";
    }

    async function handleUpload(event) {
        event.preventDefault();
        if (!state.selectedFile || state.isUploading) return;

        state.isUploading = true;
        el.uploadButton.disabled = true;
        el.chooseFileButton.disabled = true;
        el.emptyChooseButton.disabled = true;
        el.uploadButton.textContent = "Đang tải lên...";

        const formData = new FormData();
        formData.append("file", state.selectedFile);

        try {
            const response = await apiRequest(API, {
                method: "POST",
                body: formData
            });
            const created = normalizeCv(await response.json());

            clearSelectedFile();
            await loadCvs({ preserveSelection: false, silent: true });
            state.selectedCvId = created.id;
            renderCvList();
            renderDetails();
            showAlert("success", "Tải CV thành công", `${created.fileName} đã được thêm vào thư viện CV.`, "", null, true);
        } catch (error) {
            if (error.status !== 401) {
                showAlert("error", "Không thể tải CV lên", error.message);
            }
        } finally {
            state.isUploading = false;
            el.chooseFileButton.disabled = false;
            el.emptyChooseButton.disabled = false;
            if (state.selectedFile) {
                el.uploadButton.disabled = false;
                el.uploadButton.textContent = "Thử tải lại";
            }
        }
    }

    async function loadCvs(options = {}) {
        const { preserveSelection = true, silent = false } = options;
        if (state.isLoading) return;

        state.isLoading = true;
        el.refreshButton.disabled = true;
        el.listError.hidden = true;
        if (!silent) {
            el.listLoading.hidden = false;
            el.cvList.hidden = true;
            el.emptyState.hidden = true;
            el.noSearchResults.hidden = true;
        }

        try {
            const data = await getJson(API);
            if (!Array.isArray(data)) {
                throw new Error("API danh sách CV không trả về một mảng dữ liệu hợp lệ.");
            }

            const cvs = data.map(normalizeCv).sort((a, b) => {
                const dateA = a.uploadedAt ? new Date(a.uploadedAt).getTime() : 0;
                const dateB = b.uploadedAt ? new Date(b.uploadedAt).getTime() : 0;
                return dateB - dateA || b.id - a.id;
            });

            state.cvs = cvs;
            if (!preserveSelection || !cvs.some((cv) => cv.id === state.selectedCvId)) {
                state.selectedCvId = cvs.length ? cvs[0].id : null;
            }

            renderStats();
            renderCvList();
            renderDetails();
        } catch (error) {
            console.error("Load CV list failed:", error);
            if (state.cvs.length === 0) {
                el.cvList.hidden = true;
                el.emptyState.hidden = true;
                el.listError.hidden = false;
            }
            el.listErrorMessage.textContent = error.message;
            if (state.cvs.length > 0) {
                showAlert("error", "Không thể làm mới danh sách", `${error.message} Dữ liệu đang hiển thị có thể chưa được cập nhật.`);
            }
        } finally {
            state.isLoading = false;
            el.refreshButton.disabled = false;
            el.listLoading.hidden = true;
            if (state.cvs.length > 0) el.cvList.hidden = false;
        }
    }

    function renderStats() {
        const completed = state.cvs.filter((cv) => cv.extractionStatus === ALLOWED_STATUS.COMPLETED).length;
        const failed = state.cvs.filter((cv) => cv.extractionStatus === ALLOWED_STATUS.FAILED).length;
        el.totalCvCount.textContent = String(state.cvs.length).padStart(2, "0");
        el.completedCount.textContent = String(completed);
        el.failedCount.textContent = String(failed);
    }

    function getFilteredCvs() {
        const keyword = state.searchTerm.trim().toLocaleLowerCase("vi");
        if (!keyword) return state.cvs;
        return state.cvs.filter((cv) => cv.fileName.toLocaleLowerCase("vi").includes(keyword));
    }

    function renderCvList() {
        const filtered = getFilteredCvs();
        el.listCountLabel.textContent = `${filtered.length} hồ sơ`;

        if (state.cvs.length === 0) {
            el.cvList.hidden = true;
            el.emptyState.hidden = false;
            el.noSearchResults.hidden = true;
            return;
        }

        el.emptyState.hidden = true;
        el.cvList.hidden = false;
        el.noSearchResults.hidden = filtered.length > 0;

        el.cvList.innerHTML = filtered.map((cv) => {
            const selected = cv.id === state.selectedCvId;
            return `
                <article class="cv-row ${selected ? "selected" : ""}" data-cv-row="${cv.id}">
                    <div class="cv-row-icon" aria-hidden="true">PDF</div>
                    <div class="cv-row-main">
                        <button type="button" class="cv-row-name" data-select-cv="${cv.id}">${escapeHtml(cv.fileName)}</button>
                        <div class="cv-row-meta">
                            <span>${escapeHtml(formatDate(cv.uploadedAt))}</span>
                            <span>${escapeHtml(formatBytes(cv.fileSizeBytes))}</span>
                            ${statusMarkup(cv.extractionStatus)}
                        </div>
                    </div>
                    <div class="cv-row-actions">
                        <button type="button" class="row-action download-row" data-download-cv="${cv.id}" aria-label="Tải ${escapeHtml(cv.fileName)}">↓</button>
                        <button type="button" class="row-action delete-row" data-delete-cv="${cv.id}" aria-label="Xóa ${escapeHtml(cv.fileName)}">×</button>
                    </div>
                </article>
            `;
        }).join("");
    }

    function renderDetails() {
        const cv = state.cvs.find((item) => item.id === state.selectedCvId);
        if (!cv) {
            el.detailPlaceholder.hidden = false;
            el.detailContent.hidden = true;
            return;
        }

        el.detailPlaceholder.hidden = true;
        el.detailContent.hidden = false;
        el.detailFileName.textContent = cv.fileName;
        el.detailStatus.innerHTML = statusMarkup(cv.extractionStatus);
        el.detailFileSize.textContent = formatBytes(cv.fileSizeBytes);
        el.detailPageCount.textContent = cv.pageCount == null ? "Không xác định" : `${cv.pageCount} trang`;
        el.detailUploadedAt.textContent = formatDate(cv.uploadedAt);
        el.detailCvId.textContent = `#${cv.id}`;

        const hasExtractionError = cv.extractionStatus === ALLOWED_STATUS.FAILED;
        el.detailExtractionError.hidden = !hasExtractionError;
        if (hasExtractionError) {
            el.detailExtractionErrorText.textContent = cv.extractionErrorCode
                ? `Mã lỗi: ${cv.extractionErrorCode}`
                : "Hệ thống không thể trích xuất nội dung từ tệp PDF này.";
        }
    }

    async function downloadCv(cvId) {
        if (state.isDownloading) return;
        const cv = state.cvs.find((item) => item.id === Number(cvId));
        if (!cv) return;

        state.isDownloading = true;
        setDownloadButtonsDisabled(true);

        try {
            const response = await apiRequest(`${API}/${cv.id}/download`, {
                headers: { "Accept": "application/pdf" },
                accept: "application/pdf"
            });
            const blob = await response.blob();
            const objectUrl = URL.createObjectURL(blob);
            const link = document.createElement("a");
            link.href = objectUrl;
            link.download = cv.fileName || `cv-${cv.id}.pdf`;
            document.body.appendChild(link);
            link.click();
            link.remove();
            URL.revokeObjectURL(objectUrl);
        } catch (error) {
            if (error.status !== 401) {
                showAlert("error", "Không thể tải CV xuống", error.message);
            }
        } finally {
            state.isDownloading = false;
            setDownloadButtonsDisabled(false);
        }
    }

    function setDownloadButtonsDisabled(disabled) {
        el.downloadButton.disabled = disabled;
        el.cvList.querySelectorAll("[data-download-cv]").forEach((button) => {
            button.disabled = disabled;
        });
        el.downloadButton.textContent = disabled ? "Đang tải xuống..." : "Tải xuống PDF";
    }

    function openDeleteDialog(cvId) {
        const cv = state.cvs.find((item) => item.id === Number(cvId));
        if (!cv || state.isDeleting) return;

        state.selectedCvId = cv.id;
        renderCvList();
        renderDetails();
        el.deleteFileName.textContent = cv.fileName;
        el.deleteError.hidden = true;
        el.deleteError.textContent = "";
        el.confirmDeleteButton.disabled = false;
        el.cancelDeleteButton.disabled = false;
        el.confirmDeleteButton.textContent = "Xóa CV";
        el.deleteDialog.dataset.cvId = String(cv.id);
        el.deleteDialog.showModal();
    }

    async function confirmDelete() {
        const cvId = Number(el.deleteDialog.dataset.cvId);
        const cv = state.cvs.find((item) => item.id === cvId);
        if (!cv || state.isDeleting) return;

        state.isDeleting = true;
        el.confirmDeleteButton.disabled = true;
        el.cancelDeleteButton.disabled = true;
        el.confirmDeleteButton.textContent = "Đang xóa...";

        try {
            await apiRequest(`${API}/${cvId}`, { method: "DELETE" });
            state.cvs = state.cvs.filter((item) => item.id !== cvId);
            state.selectedCvId = state.cvs.length ? state.cvs[0].id : null;
            el.deleteDialog.close();
            renderStats();
            renderCvList();
            renderDetails();
            showAlert("success", "Đã xóa CV", `${cv.fileName} đã được xóa khỏi thư viện.`, "", null, true);
        } catch (error) {
            if (error.status !== 401) {
                el.deleteError.textContent = error.message;
                el.deleteError.hidden = false;
            }
        } finally {
            state.isDeleting = false;
            el.confirmDeleteButton.disabled = false;
            el.cancelDeleteButton.disabled = false;
            el.confirmDeleteButton.textContent = "Thử lại";
        }
    }

    function openLogoutDialog() {
        el.logoutError.hidden = true;
        el.logoutError.textContent = "";
        el.confirmLogoutButton.disabled = false;
        el.cancelLogoutButton.disabled = false;
        el.confirmLogoutButton.textContent = "Đăng xuất";
        el.logoutDialog.showModal();
    }

    async function handleLogout() {
        el.confirmLogoutButton.disabled = true;
        el.cancelLogoutButton.disabled = true;
        el.confirmLogoutButton.textContent = "Đang đăng xuất...";
        el.logoutError.hidden = true;

        try {
            await window.AuthState.logout();
            window.location.replace("/login.html");
        } catch (error) {
            el.logoutError.textContent = error.message || "Đăng xuất thất bại. Vui lòng thử lại.";
            el.logoutError.hidden = false;
            el.confirmLogoutButton.disabled = false;
            el.cancelLogoutButton.disabled = false;
            el.confirmLogoutButton.textContent = "Thử lại";
        }
    }

    function bindEvents() {
        el.chooseFileButton.addEventListener("click", () => el.fileInput.click());
        el.emptyChooseButton.addEventListener("click", () => el.fileInput.click());
        el.dropZone.addEventListener("click", (event) => {
            if (event.target.closest("button")) return;
            el.fileInput.click();
        });
        el.dropZone.addEventListener("keydown", (event) => {
            if (event.key === "Enter" || event.key === " ") {
                event.preventDefault();
                el.fileInput.click();
            }
        });
        el.fileInput.addEventListener("change", () => {
            selectFile(el.fileInput.files?.[0]);
        });
        el.removeSelectedFile.addEventListener("click", clearSelectedFile);
        el.uploadForm.addEventListener("submit", handleUpload);

        ["dragenter", "dragover"].forEach((name) => {
            el.dropZone.addEventListener(name, (event) => {
                event.preventDefault();
                el.dropZone.classList.add("is-dragging");
            });
        });
        ["dragleave", "drop"].forEach((name) => {
            el.dropZone.addEventListener(name, (event) => {
                event.preventDefault();
                el.dropZone.classList.remove("is-dragging");
            });
        });
        el.dropZone.addEventListener("drop", (event) => {
            const file = event.dataTransfer?.files?.[0];
            selectFile(file);
        });

        el.refreshButton.addEventListener("click", () => loadCvs());
        el.retryListButton.addEventListener("click", () => loadCvs());
        el.searchInput.addEventListener("input", () => {
            state.searchTerm = el.searchInput.value;
            renderCvList();
        });

        el.cvList.addEventListener("click", (event) => {
            const selectButton = event.target.closest("[data-select-cv]");
            const downloadButton = event.target.closest("[data-download-cv]");
            const deleteButton = event.target.closest("[data-delete-cv]");

            if (selectButton) {
                state.selectedCvId = Number(selectButton.dataset.selectCv);
                renderCvList();
                renderDetails();
            } else if (downloadButton) {
                downloadCv(downloadButton.dataset.downloadCv);
            } else if (deleteButton) {
                openDeleteDialog(deleteButton.dataset.deleteCv);
            }
        });

        el.downloadButton.addEventListener("click", () => downloadCv(state.selectedCvId));
        el.deleteButton.addEventListener("click", () => openDeleteDialog(state.selectedCvId));
        el.confirmDeleteButton.addEventListener("click", confirmDelete);
        el.cancelDeleteButton.addEventListener("click", () => {
            if (!state.isDeleting) el.deleteDialog.close();
        });

        el.logoutButton.addEventListener("click", openLogoutDialog);
        el.cancelLogoutButton.addEventListener("click", () => el.logoutDialog.close());
        el.confirmLogoutButton.addEventListener("click", handleLogout);
        el.retrySessionButton.addEventListener("click", verifySession);
        el.sessionLoginButton.addEventListener("click", () => window.location.replace("/login.html"));

        el.alertRegion.addEventListener("click", (event) => {
            const closeButton = event.target.closest("[data-alert-close]");
            if (closeButton) {
                dismissAlert(Number(closeButton.dataset.alertClose));
                return;
            }

            const actionButton = event.target.closest("[data-alert-action]");
            if (actionButton) {
                const alert = state.alerts.get(Number(actionButton.dataset.alertAction));
                if (alert?.action) alert.action();
            }
        });

        el.logoutDialog.addEventListener("click", (event) => {
            if (event.target === el.logoutDialog) el.logoutDialog.close();
        });
        el.deleteDialog.addEventListener("click", (event) => {
            if (event.target === el.deleteDialog && !state.isDeleting) el.deleteDialog.close();
        });
        el.sessionDialog.addEventListener("cancel", (event) => event.preventDefault());
    }

    function initialize() {
        bindEvents();
        verifySession();
    }

    document.addEventListener("DOMContentLoaded", initialize);
})();

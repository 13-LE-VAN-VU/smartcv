/* =========================================================
   SMARTCV AI - ANALYSIS PAGE
   File: static/js/analysis.js

   Dependencies:
   - /js/csrf.js
   - /js/auth-common.js
   - /js/auth-state.js

   Backend APIs:
   - GET    /api/cvs
   - POST   /api/analyses
   - GET    /api/analyses/{analysisId}
   ========================================================= */

(() => {
    "use strict";

    /* =====================================================
       1. CONFIGURATION
       ===================================================== */

    const API = Object.freeze({
        CVS: "/api/cvs",
        ANALYSES: "/api/analyses",
        ANALYSIS_DETAIL: (id) =>
            `/api/analyses/${encodeURIComponent(id)}`
    });

    const CONFIG = Object.freeze({
        POLL_INTERVAL: 2500,
        CLIENT_TIMEOUT: 90_000,
        MAX_ALERTS: 3,
        MAX_JOB_TITLE_LENGTH: 255
    });

    const ANALYSIS_STATUS = Object.freeze({
        PENDING: "PENDING",
        RUNNING: "RUNNING",
        COMPLETED: "COMPLETED",
        PARTIAL: "PARTIAL",
        FAILED: "FAILED"
    });

    const TASK_STATUS = Object.freeze({
        PENDING: "PENDING",
        RUNNING: "RUNNING",
        COMPLETED: "COMPLETED",
        FAILED: "FAILED",
        SKIPPED: "SKIPPED",
        NOT_APPLICABLE: "NOT_APPLICABLE"
    });

    const CV_STATUS = Object.freeze({
        COMPLETED: "COMPLETED",
        FAILED: "FAILED",
        PENDING: "PENDING",
        PROCESSING: "PROCESSING"
    });

    const TASK_LABELS = Object.freeze({
        CV_STATISTICS: "Thống kê CV",
        SKILL_MATCHING: "Đối chiếu kỹ năng",
        SEMANTIC_MATCHING: "Đối chiếu ngữ nghĩa",
        CONTEXT_CLASSIFICATION: "Phân loại ngữ cảnh",
        ATS_EVALUATION: "Đánh giá ATS",
        SCORE_CALCULATION: "Tính điểm phù hợp",
        CV_IMPROVEMENT_SUGGESTION: "Đề xuất cải thiện CV"
    });

    const TASK_DESCRIPTIONS = Object.freeze({
        CV_STATISTICS:
            "Phân tích các thông tin và thống kê cơ bản trong CV.",

        SKILL_MATCHING:
            "Đối chiếu kỹ năng trong JD với nội dung CV.",

        SEMANTIC_MATCHING:
            "Kiểm tra các kỹ năng có quan hệ ngữ nghĩa.",

        CONTEXT_CLASSIFICATION:
            "Phân loại ngữ cảnh sử dụng kỹ năng trong CV.",

        ATS_EVALUATION:
            "Đánh giá các tiêu chí cơ bản của hệ thống ATS.",

        SCORE_CALCULATION:
            "Tính điểm phù hợp dựa trên các thành phần đã đánh giá.",

        CV_IMPROVEMENT_SUGGESTION:
            "Tổng hợp các đề xuất cải thiện CV."
    });

    const STATUS_LABELS = Object.freeze({
        PENDING: "Đang chờ",
        RUNNING: "Đang xử lý",
        COMPLETED: "Hoàn tất",
        PARTIAL: "Hoàn thành một phần",
        FAILED: "Thất bại",
        SKIPPED: "Đã bỏ qua",
        NOT_APPLICABLE: "Không áp dụng"
    });

    /* =====================================================
       2. DOM SELECTORS

       Các ID này là hợp đồng giữa analysis.html và
       analysis.js. Khi tạo analysis.html cần sử dụng
       thống nhất các ID bên dưới.
       ===================================================== */

    const SELECTORS = Object.freeze({
        // Authentication / page state
        loadingState: "#pageLoading",
        errorState: "#pageError",
        errorMessage: "#pageErrorMessage",
        retryButton: "#retryPageButton",
        analysisContent: "#analysisContent",

        headerUsername: "#headerUsername",
        headerRole: "#headerRole",
        userAvatar: "#userAvatar",

        // Logout and session
        logoutButton: "#logoutButton",
        logoutDialog: "#logoutDialog",
        cancelLogoutButton: "#cancelLogoutButton",
        confirmLogoutButton: "#confirmLogoutButton",
        logoutError: "#logoutError",
        sessionDialog: "#sessionExpiredDialog",

        // Alerts
        alertRegion: "#alertRegion",

        // Main views
        inputView: "#inputState",
        processingView: "#processingState",
        reportView: "#reportState",
        stepIndicatorInput: "#stepIndicatorInput",
        stepIndicatorProcessing: "#stepIndicatorProcessing",
        stepIndicatorReport: "#stepIndicatorReport",

        // CV selection
        cvLoading: "#cvListLoading",
        cvList: "#cvList",
        cvEmpty: "#cvEmptyState",
        cvErrorContainer: "#cvListError",
        cvError: "#cvListErrorMessage",
        cvRetryButton: "#retryCvListButton",
        selectedCvSummary: "#selectedCvSummary",
        selectedCvName: "#selectedCvName",
        selectedCvMeta: "#selectedCvMeta",

        // Form
        analysisForm: "#analysisForm",
        jobTitleInput: "#jobTitle",
        jdContentInput: "#jobDescription",
        jobTitleCounter: "#jobTitleCounter",
        jdCounter: "#jobDescriptionCounter",
        jobTitleError: "#jobTitleError",
        jdError: "#jobDescriptionError",
        analyzeButton: "#startAnalysisButton",

        // Readiness
        readinessStatus: "#readinessStatus",
        readinessChecklist: "#readinessChecklist",

        // Processing
        processingTitle: "#processingTitle",
        processingDescription: "#processingMessage",
        processingStatus: "#analysisStatusLabel",
        taskList: "#taskList",
        taskListEmpty: "#taskListEmpty",
        snapshotCvName: "#snapshotCvName",
        snapshotJobTitle: "#snapshotJobTitle",
        snapshotJdContent: "#snapshotJobDescription",
        timeoutPanel: "#timeoutPanel",
        waitMoreButton: "#continueWatchingButton",
        stopTrackingButton: "#stopWatchingButton",
        timeoutStopTrackingButton: "#timeoutStopWatchingButton",
        trackingStoppedMessage: "#trackingStoppedMessage",
        resumeTrackingButton: "#resumeTrackingButton",
        stopWatchingDialog: "#stopWatchingDialog",
        cancelStopWatchingButton: "#cancelStopWatchingButton",
        confirmStopWatchingButton: "#confirmStopWatchingButton",

        // Report overview
        reportStatus: "#reportStatusLabel",
        reportTotalScore: "#totalScore",
        reportScoreDescription: "#scoreDescription",
        reportJobTitle: "#reportJobTitle",
        reportCvName: "#reportCvName",
        reportPosition: "#reportPosition",
        reportCreatedAt: "#reportCreatedAt",
        reportSummaryTitle: "#reportSummaryTitle",
        reportSummaryMessage: "#reportSummaryMessage",

        // Report components
        scoreBreakdown: "#scoreBreakdown",
        matchedSkills: "#matchedSkills",
        relatedSkills: "#relatedSkills",
        missingSkills: "#missingSkills",
        matchedCount: "#matchedSkillsCount",
        relatedCount: "#relatedSkillsCount",
        missingCount: "#missingSkillsCount",
        matchedSkillsEmpty: "#matchedSkillsEmpty",
        relatedSkillsEmpty: "#relatedSkillsEmpty",
        missingSkillsEmpty: "#missingSkillsEmpty",
        atsResults: "#atsResults",
        atsResultsEmpty: "#atsResultsEmpty",
        suggestionsList: "#suggestionsList",
        suggestionsEmpty: "#suggestionsEmpty",
        reportTaskList: "#reportTaskList",

        // Report actions
        newAnalysisButton: "#newAnalysisButton"
    });

    let elements = {};

    /* =====================================================
       3. APPLICATION STATE
       ===================================================== */

    const state = {
        currentUser: null,

        cvs: [],
        selectedCvId: null,

        analysisId: null,
        analysisStatus: null,
        analysisDetail: null,

        snapshot: null,

        pollingTimer: null,
        timeoutTimer: null,

        pollingStartedAt: null,
        trackingStopped: false,
        isSubmitting: false,
        isLoadingCvs: false,

        alerts: []
    };

    /* =====================================================
       4. DOM HELPERS
       ===================================================== */

    function initializeElements() {
        for (const [key, selector] of Object.entries(SELECTORS)) {
            elements[key] = document.querySelector(selector);
        }
    }

    function getElement(key) {
        return elements[key] || null;
    }

    function setText(key, value) {
        const element = getElement(key);

        if (!element) {
            return;
        }

        element.textContent =
            value === null || value === undefined
                ? ""
                : String(value);
    }

    function setHidden(key, hidden) {
        const element = getElement(key);

        if (element) {
            element.hidden = Boolean(hidden);
        }
    }

    function setDisabled(key, disabled) {
        const element = getElement(key);

        if (element) {
            element.disabled = Boolean(disabled);
        }
    }

    function createElement(tag, className, text) {
        const element = document.createElement(tag);

        if (className) {
            element.className = className;
        }

        if (text !== undefined && text !== null) {
            element.textContent = String(text);
        }

        return element;
    }

    function clearElement(key) {
        const element = getElement(key);

        if (element) {
            element.replaceChildren();
        }
    }

    function normalizeStatus(value) {
        return String(value || "")
            .trim()
            .toUpperCase();
    }

    function isObject(value) {
        return value !== null
            && typeof value === "object"
            && !Array.isArray(value);
    }

    function getFirstValue(object, keys) {
        if (!isObject(object)) {
            return null;
        }

        for (const key of keys) {
            if (
                object[key] !== undefined
                && object[key] !== null
            ) {
                return object[key];
            }
        }

        return null;
    }

    function getNumber(value) {
        if (typeof value === "number" && Number.isFinite(value)) {
            return value;
        }

        if (typeof value === "string" && value.trim() !== "") {
            const number = Number(value);

            return Number.isFinite(number)
                ? number
                : null;
        }

        if (isObject(value)) {
            return getNumber(
                getFirstValue(value, ["score", "value", "points"])
            );
        }

        return null;
    }

    function formatScore(value) {
        const number = getNumber(value);

        if (number === null) {
            return "—";
        }

        return Number.isInteger(number)
            ? String(number)
            : number.toFixed(2);
    }

    function formatDate(value) {
        if (!value) {
            return "—";
        }

        const date = new Date(value);

        if (Number.isNaN(date.getTime())) {
            return String(value);
        }

        return new Intl.DateTimeFormat("vi-VN", {
            dateStyle: "medium",
            timeStyle: "short"
        }).format(date);
    }

    function formatFileSize(bytes) {
        const size = Number(bytes);

        if (!Number.isFinite(size) || size < 0) {
            return "Không rõ dung lượng";
        }

        if (size < 1024) {
            return `${size} B`;
        }

        if (size < 1024 * 1024) {
            return `${(size / 1024).toFixed(1)} KB`;
        }

        return `${(size / (1024 * 1024)).toFixed(2)} MB`;
    }

    function getCvStatusReason(cv) {
        const status = normalizeStatus(cv.extractionStatus);

        if (status === CV_STATUS.COMPLETED) {
            return "CV đã sẵn sàng để phân tích.";
        }

        if (status === CV_STATUS.FAILED) {
            return cv.extractionErrorCode
                ? `Trích xuất thất bại: ${cv.extractionErrorCode}`
                : "Không thể trích xuất nội dung CV.";
        }

        if (status === CV_STATUS.PENDING) {
            return "CV đang chờ xử lý.";
        }

        if (status === CV_STATUS.PROCESSING) {
            return "CV đang được trích xuất.";
        }

        return `CV chưa sẵn sàng (${status || "không xác định"}).`;
    }

    function getErrorStatus(error) {
        return Number.isInteger(error?.status)
            ? error.status
            : 0;
    }

    /* =====================================================
       5. ALERTS
       ===================================================== */

    function showAlert(message, type = "warning") {
        const region = getElement("alertRegion");

        if (!region) {
            console.warn(message);
            return;
        }

        const allowedTypes = ["success", "warning", "error"];

        const alertType = allowedTypes.includes(type)
            ? type
            : "warning";

        const alert = createElement(
            "div",
            `analysis-alert ${alertType}`
        );

        alert.setAttribute("role", "alert");

        const content = createElement(
            "span",
            "",
            message
        );

        const closeButton = createElement(
            "button",
            "alert-close",
            "×"
        );

        closeButton.type = "button";
        closeButton.setAttribute(
            "aria-label",
            "Đóng thông báo"
        );

        closeButton.addEventListener("click", () => {
            alert.remove();
        });

        alert.append(content, closeButton);

        region.prepend(alert);

        while (region.children.length > CONFIG.MAX_ALERTS) {
            region.lastElementChild.remove();
        }
    }

    /* =====================================================
       6. PAGE STATES
       ===================================================== */

    function showPageLoading() {
        setHidden("loadingState", false);
        setHidden("errorState", true);
        setHidden("analysisContent", true);
    }

    function showPageError(message) {
        setHidden("loadingState", true);
        setHidden("errorState", false);
        setHidden("analysisContent", true);

        setText(
            "errorMessage",
            message || "Không thể tải trang phân tích."
        );
    }

    function showPageContent() {
        setHidden("loadingState", true);
        setHidden("errorState", true);
        setHidden("analysisContent", false);
    }

    function showView(viewName) {
        const views = [
            "inputView",
            "processingView",
            "reportView"
        ];

        for (const view of views) {
            setHidden(view, view !== viewName);
        }

        updateStepIndicator(viewName);
    }

    function updateStepIndicator(viewName) {
        const stepMap = {
            inputView: 1,
            processingView: 2,
            reportView: 3
        };

        const currentStep = stepMap[viewName] || 1;

        const stepElements = [
            getElement("stepIndicatorInput"),
            getElement("stepIndicatorProcessing"),
            getElement("stepIndicatorReport")
        ];

        stepElements.forEach((step, index) => {
            if (!step) {
                return;
            }

            const number = index + 1;
            step.classList.toggle("active", number === currentStep);
            step.classList.toggle("completed", number < currentStep);
        });
    }

    /* =====================================================
       7. AUTHENTICATION
       ===================================================== */

    function renderUser(user) {
        if (!user || !user.id || !user.role) {
            throw new Error("Dữ liệu tài khoản không hợp lệ.");
        }

        state.currentUser = user;

        const username = user.username || "User";
        const role = String(user.role).toUpperCase();

        setText("headerUsername", username);
        setText("headerRole", `${role} ACCOUNT`);

        setText(
            "userAvatar",
            username.charAt(0).toUpperCase()
        );
    }

    async function verifySession() {
        showPageLoading();

        try {
            if (!window.AuthState) {
                throw new Error(
                    "AuthState chưa được tải. Kiểm tra thứ tự script."
                );
            }

            const authState = await window.AuthState.checkSession();

            if (
                authState.status
                === window.AuthState.STATUS.UNAUTHENTICATED
            ) {
                window.location.replace("/login.html");
                return false;
            }

            if (
                authState.status
                === window.AuthState.STATUS.ERROR
            ) {
                showPageError(
                    authState.error?.message
                    || "Không thể xác minh phiên đăng nhập."
                );

                return false;
            }

            if (
                authState.status
                !== window.AuthState.STATUS.AUTHENTICATED
                || !authState.user
            ) {
                showPageError(
                    "Trạng thái phiên đăng nhập không hợp lệ."
                );

                return false;
            }

            renderUser(authState.user);
            showPageContent();

            return true;

        } catch (error) {
            console.error("Session verification failed:", error);

            showPageError(
                error.message
                || "Không thể xác minh phiên đăng nhập."
            );

            return false;
        }
    }

    function showSessionExpired() {
        stopPolling();

        const dialog = getElement("sessionDialog");

        if (dialog && !dialog.open) {
            dialog.showModal();
        } else if (!dialog) {
            window.location.replace("/login.html");
        }
    }

    async function handleApiError(error) {
        const status = getErrorStatus(error);

        if (status === 401) {
            showSessionExpired();
            return;
        }

        if (status === 403) {
            showAlert(
                "Yêu cầu bị từ chối. Có thể CSRF Token đã hết hạn. Hãy tải lại trang.",
                "error"
            );

            return;
        }

        showAlert(
            error?.message || "Đã xảy ra lỗi khi giao tiếp với máy chủ.",
            "error"
        );
    }

    /* =====================================================
       8. LOGOUT
       ===================================================== */

    function openLogoutDialog() {
        const dialog = getElement("logoutDialog");

        if (!dialog) {
            return;
        }

        setHidden("logoutError", true);
        setDisabled("confirmLogoutButton", false);

        if (!dialog.open) {
            dialog.showModal();
        }
    }

    function closeLogoutDialog() {
        const dialog = getElement("logoutDialog");

        if (dialog?.open) {
            dialog.close();
        }
    }

    async function handleLogout() {
        setDisabled("confirmLogoutButton", true);
        setDisabled("cancelLogoutButton", true);
        setHidden("logoutError", true);

        try {
            await window.AuthState.logout();

            window.location.replace("/login.html");

        } catch (error) {
            console.error("Logout failed:", error);

            setText(
                "logoutError",
                error.message || "Đăng xuất thất bại."
            );

            setHidden("logoutError", false);

            setDisabled("confirmLogoutButton", false);
            setDisabled("cancelLogoutButton", false);
        }
    }

    /* =====================================================
       9. LOAD CV LIST
       ===================================================== */

    function normalizeCvList(response) {
        if (Array.isArray(response)) {
            return response;
        }

        if (isObject(response)) {
            if (Array.isArray(response.content)) {
                return response.content;
            }

            if (Array.isArray(response.items)) {
                return response.items;
            }

            if (Array.isArray(response.data)) {
                return response.data;
            }
        }

        throw new Error(
            "Dữ liệu danh sách CV từ máy chủ không hợp lệ."
        );
    }

    function renderCvList() {
        const list = getElement("cvList");

        if (!list) {
            return;
        }

        list.replaceChildren();

        const validCvs = state.cvs.filter((cv) => {
            return cv
                && cv.id !== null
                && cv.id !== undefined;
        });

        if (validCvs.length === 0) {
            setHidden("cvEmpty", false);
            setHidden("cvList", true);
            setHidden("selectedCvSummary", true);

            updateReadiness();
            return;
        }

        setHidden("cvEmpty", true);
        setHidden("cvList", false);

        validCvs.forEach((cv) => {
            const isCompleted =
                normalizeStatus(cv.extractionStatus)
                === CV_STATUS.COMPLETED;

            const isSelected =
                String(state.selectedCvId) === String(cv.id);

            const label = createElement(
                "label",
                "cv-option"
            );

            if (!isCompleted) {
                label.classList.add("disabled");
            }

            if (isSelected) {
                label.classList.add("selected");
            }

            const radio = document.createElement("input");

            radio.type = "radio";
            radio.name = "selectedCv";
            radio.value = String(cv.id);
            radio.checked = isSelected;
            radio.disabled = !isCompleted;

            radio.addEventListener("change", () => {
                if (!radio.checked) {
                    return;
                }

                state.selectedCvId = cv.id;

                renderCvList();
                updateSelectedCvSummary();
                updateReadiness();
            });

            const content = createElement(
                "div",
                "cv-option-content"
            );

            const fileName = createElement(
                "strong",
                "cv-option-name",
                cv.fileName || `CV #${cv.id}`
            );

            const meta = createElement(
                "span",
                "cv-option-meta",
                [
                    formatFileSize(cv.fileSizeBytes),
                    cv.pageCount
                        ? `${cv.pageCount} trang`
                        : null,
                    cv.uploadedAt
                        ? formatDate(cv.uploadedAt)
                        : null
                ].filter(Boolean).join(" · ")
            );

            const status = createElement(
                "span",
                "cv-option-status"
            );

            const extractionStatus =
                normalizeStatus(cv.extractionStatus);

            status.textContent =
                STATUS_LABELS[extractionStatus]
                || extractionStatus
                || "Không xác định";

            if (!isCompleted) {
                status.classList.add(
                    extractionStatus === CV_STATUS.FAILED
                        ? "failed"
                        : "pending"
                );

                const reason = createElement(
                    "span",
                    "cv-option-meta",
                    getCvStatusReason(cv)
                );

                content.append(
                    fileName,
                    meta,
                    status,
                    reason
                );
            } else {
                content.append(
                    fileName,
                    meta,
                    status
                );
            }

            label.append(radio, content);
            list.append(label);
        });

        updateSelectedCvSummary();
        updateReadiness();
    }

    async function loadCvList() {
        if (state.isLoadingCvs) {
            return;
        }

        state.isLoadingCvs = true;

        setHidden("cvLoading", false);
        setHidden("cvErrorContainer", true);
        setHidden("cvEmpty", true);
        setHidden("cvList", true);

        try {
            const response = await window.AuthCommon.request(
                API.CVS,
                {
                    method: "GET"
                }
            );

            state.cvs = normalizeCvList(response);

            // Nếu CV đã chọn không còn trong danh sách,
            // bỏ lựa chọn cũ.
            if (
                state.selectedCvId !== null
                && !state.cvs.some(
                    (cv) =>
                        String(cv.id)
                        === String(state.selectedCvId)
                )
            ) {
                state.selectedCvId = null;
            }

            renderCvList();

        } catch (error) {
            console.error("Loading CV list failed:", error);

            setHidden("cvList", true);
            setHidden("cvEmpty", true);

            setText(
                "cvError",
                error.message || "Không thể tải danh sách CV."
            );

            setHidden("cvErrorContainer", false);

            await handleApiError(error);

        } finally {
            state.isLoadingCvs = false;
            setHidden("cvLoading", true);
        }
    }

    function updateSelectedCvSummary() {
        const selectedCv = state.cvs.find(
            (cv) =>
                String(cv.id)
                === String(state.selectedCvId)
        );

        if (
            !selectedCv
            || normalizeStatus(selectedCv.extractionStatus)
                !== CV_STATUS.COMPLETED
        ) {
            setHidden("selectedCvSummary", true);
            return;
        }

        setText(
            "selectedCvName",
            selectedCv.fileName || `CV #${selectedCv.id}`
        );

        setText(
            "selectedCvMeta",
            `${formatFileSize(selectedCv.fileSizeBytes)} · ${selectedCv.pageCount || 0} trang`
        );

        setHidden("selectedCvSummary", false);
    }

    /* =====================================================
       10. FORM VALIDATION
       ===================================================== */

    function getFormValues() {
        return {
            cvId: state.selectedCvId,
            jobTitle: getElement("jobTitleInput")?.value.trim() || "",
            jdContent: getElement("jdContentInput")?.value.trim() || ""
        };
    }

    function validateForm() {
        const values = getFormValues();

        let valid = true;

        setHidden("jobTitleError", true);
        setHidden("jdError", true);

        getElement("jobTitleInput")?.classList.remove("invalid");
        getElement("jdContentInput")?.classList.remove("invalid");

        if (values.cvId === null || values.cvId === undefined) {
            showAlert("Vui lòng chọn một CV đã trích xuất thành công.");
            valid = false;
        }

        if (!values.jobTitle) {
            setText(
                "jobTitleError",
                "Vui lòng nhập vị trí công việc."
            );

            setHidden("jobTitleError", false);

            getElement("jobTitleInput")?.classList.add("invalid");

            valid = false;

        } else if (
            values.jobTitle.length
            > CONFIG.MAX_JOB_TITLE_LENGTH
        ) {
            setText(
                "jobTitleError",
                `Job Title không được vượt quá ${CONFIG.MAX_JOB_TITLE_LENGTH} ký tự.`
            );

            setHidden("jobTitleError", false);

            getElement("jobTitleInput")?.classList.add("invalid");

            valid = false;
        }

        if (!values.jdContent) {
            setText(
                "jdError",
                "Vui lòng nhập nội dung Job Description."
            );

            setHidden("jdError", false);

            getElement("jdContentInput")?.classList.add("invalid");

            valid = false;
        }

        return valid ? values : null;
    }

    function updateCharacterCounter() {
        const input = getElement("jdContentInput");

        if (!input) {
            return;
        }

        setText(
            "jdCounter",
            `${input.value.length.toLocaleString("vi-VN")} ký tự`
        );

        const jobTitleInput = getElement("jobTitleInput");
        if (jobTitleInput) {
            setText(
                "jobTitleCounter",
                `${jobTitleInput.value.length.toLocaleString("vi-VN")} / ${CONFIG.MAX_JOB_TITLE_LENGTH}`
            );
        }

        updateReadiness();
    }

    function updateReadiness() {
        const values = getFormValues();

        const hasCv =
            values.cvId !== null
            && values.cvId !== undefined;

        const hasJobTitle = values.jobTitle.length > 0;
        const hasJd = values.jdContent.length > 0;

        const checks = {
            cv: hasCv,
            jobTitle: hasJobTitle,
            jd: hasJd
        };

        const checklist = getElement("readinessChecklist");

        if (checklist) {
            checklist
                .querySelectorAll("[data-readiness]")
                .forEach((item) => {
                    const key = item.dataset.readiness;
                    item.classList.toggle(
                        "completed",
                        Boolean(checks[key])
                    );
                });
        }

        const ready = hasCv && hasJobTitle && hasJd;

        setText(
            "readinessStatus",
            ready
                ? "SẴN SÀNG PHÂN TÍCH"
                : "CẦN HOÀN THIỆN THÔNG TIN"
        );

        setDisabled(
            "analyzeButton",
            !ready || state.isSubmitting
        );
    }

    /* =====================================================
       11. CREATE ANALYSIS
       ===================================================== */

    async function createAnalysis(event) {
        event?.preventDefault();

        if (state.isSubmitting) {
            return;
        }

        const values = validateForm();

        if (!values) {
            return;
        }

        state.isSubmitting = true;

        setDisabled("analyzeButton", true);

        const selectedCv = state.cvs.find(
            (cv) =>
                String(cv.id) === String(values.cvId)
        );

        if (
            !selectedCv
            || normalizeStatus(selectedCv.extractionStatus)
                !== CV_STATUS.COMPLETED
        ) {
            showAlert(
                "CV đã chọn không còn đủ điều kiện phân tích. Hãy tải lại danh sách CV.",
                "error"
            );

            state.isSubmitting = false;
            updateReadiness();

            return;
        }

        // Lưu snapshot chỉ để hiển thị trong phiên hiện tại.
        // Backend vẫn là nơi tạo và lưu snapshot chính thức.
        state.snapshot = {
            cvId: values.cvId,
            cvName: selectedCv.fileName,
            jobTitle: values.jobTitle,
            jdContent: values.jdContent
        };

        try {
            showAlert(
                "Đang gửi yêu cầu tạo phân tích...",
                "warning"
            );

            const response = await window.AuthCommon.request(
                API.ANALYSES,
                {
                    method: "POST",
                    body: {
                        cvId: values.cvId,
                        jobTitle: values.jobTitle,
                        jdContent: values.jdContent
                    }
                }
            );

            if (
                !response
                || response.analysisId === undefined
                || response.analysisId === null
            ) {
                throw new Error(
                    "Máy chủ không trả về Analysis ID hợp lệ."
                );
            }

            state.analysisId = response.analysisId;
            state.analysisStatus = normalizeStatus(response.status);

            state.analysisDetail = null;
            state.trackingStopped = false;

            renderSnapshot();
            renderProcessingState();

            showView("processingView");

            startPolling();

        } catch (error) {
            console.error("Create analysis failed:", error);

            await handleCreateAnalysisError(error);

        } finally {
            state.isSubmitting = false;
            updateReadiness();
        }
    }

    async function handleCreateAnalysisError(error) {
        const status = getErrorStatus(error);

        if (status === 401) {
            showSessionExpired();
            return;
        }

        if (status === 403) {
            showAlert(
                "Không thể tạo phân tích. CSRF Token có thể đã hết hạn. Hãy tải lại trang.",
                "error"
            );

            return;
        }

        if (status === 404) {
            showAlert(
                "Không tìm thấy CV đã chọn. Hãy tải lại danh sách CV.",
                "error"
            );

            await loadCvList();
            return;
        }

        if (status === 400) {
            showAlert(
                error.message
                || "Thông tin gửi lên không hợp lệ. Hãy kiểm tra Job Title và JD.",
                "error"
            );

            return;
        }

        showAlert(
            error.message || "Không thể tạo phân tích.",
            "error"
        );
    }

    /* =====================================================
       12. SNAPSHOT DISPLAY
       ===================================================== */

    function renderSnapshot() {
        if (!state.snapshot) {
            return;
        }

        setText(
            "snapshotCvName",
            state.snapshot.cvName
        );

        setText(
            "snapshotJobTitle",
            state.snapshot.jobTitle
        );

        setText(
            "snapshotJdContent",
            state.snapshot.jdContent
        );
    }

    /* =====================================================
       13. PROCESSING STATE
       ===================================================== */

    function renderProcessingState() {
        const status = normalizeStatus(state.analysisStatus);

        setText(
            "processingTitle",
            status === ANALYSIS_STATUS.PENDING
                ? "Phân tích đang chờ xử lý"
                : "Đang phân tích CV của bạn"
        );

        setText(
            "processingDescription",
            "Hệ thống đang thực hiện các bước phân tích. Thời gian xử lý phụ thuộc vào dữ liệu và trạng thái của các tác vụ."
        );

        setText(
            "processingStatus",
            STATUS_LABELS[status] || status || "Đang xử lý"
        );

        renderSnapshot();

        if (state.analysisDetail) {
            renderTaskList(state.analysisDetail.tasks);
        }
    }

    function renderTaskList(tasks, targetKey = "taskList") {
        const list = getElement(targetKey);

        if (!list) {
            return;
        }

        list.replaceChildren();

        const empty = targetKey === "taskList"
            ? getElement("taskListEmpty")
            : null;

        if (!Array.isArray(tasks) || tasks.length === 0) {
            if (empty) {
                setHidden("taskListEmpty", false);
            } else {
                list.append(createElement(
                    "p",
                    "empty-hint",
                    "Máy chủ chưa trả về thông tin tác vụ."
                ));
            }
            return;
        }

        if (empty) {
            setHidden("taskListEmpty", true);
        }

        tasks.forEach((task) => {
            const taskType = normalizeStatus(
                getFirstValue(task, ["taskType", "type", "name"])
            );

            const taskStatus = normalizeStatus(task.status);

            const item = createElement(
                "div",
                "task-item"
            );

            item.classList.add(
                taskStatus.toLowerCase() || "pending"
            );

            const icon = createElement(
                "div",
                "task-icon",
                taskStatus === TASK_STATUS.COMPLETED
                    ? "✓"
                    : taskStatus === TASK_STATUS.FAILED
                        ? "!"
                        : taskStatus === TASK_STATUS.RUNNING
                            ? "…"
                            : "·"
            );

            const content = createElement(
                "div",
                "task-content"
            );

            const title = createElement(
                "strong",
                "",
                TASK_LABELS[taskType] || taskType || "Tác vụ"
            );

            const description = createElement(
                "small",
                "",
                TASK_DESCRIPTIONS[taskType]
                || "Trạng thái được cập nhật từ máy chủ."
            );

            content.append(title, description);

            const status = createElement(
                "span",
                "task-status",
                STATUS_LABELS[taskStatus] || taskStatus || "Không rõ"
            );

            item.append(icon, content, status);
            list.append(item);
        });
    }

    /* =====================================================
       14. POLLING ANALYSIS DETAIL

       GET /api/analyses/{analysisId} trả về đầy đủ
       thông tin chi tiết. Không gọi API liên tục quá dày.
       ===================================================== */

    function stopPolling() {
        if (state.pollingTimer) {
            clearTimeout(state.pollingTimer);
            state.pollingTimer = null;
        }

        if (state.timeoutTimer) {
            clearTimeout(state.timeoutTimer);
            state.timeoutTimer = null;
        }
    }

    function startPolling() {
        stopPolling();

        state.trackingStopped = false;
        state.pollingStartedAt = Date.now();

        setHidden("timeoutPanel", true);
        setHidden("trackingStoppedMessage", true);
        setHidden("resumeTrackingButton", true);

        scheduleNextPoll();

        state.timeoutTimer = setTimeout(() => {
            stopPolling();

            setHidden("timeoutPanel", false);

            setText(
                "processingDescription",
                "Việc theo dõi đã kéo dài hơn thời gian thông báo. Phân tích trên máy chủ có thể vẫn đang tiếp tục."
            );
        }, CONFIG.CLIENT_TIMEOUT);
    }

    function scheduleNextPoll() {
        if (state.trackingStopped || !state.analysisId) {
            return;
        }

        state.pollingTimer = setTimeout(async () => {
            await pollAnalysis();
        }, CONFIG.POLL_INTERVAL);
    }

    async function pollAnalysis() {
        if (state.trackingStopped || !state.analysisId) {
            return;
        }

        let detail;

        // =========================================
        // PHẦN 1: GỌI API
        // Chỉ bắt lỗi liên quan đến request/API.
        // =========================================
        try {
            detail = await window.AuthCommon.request(
                API.ANALYSIS_DETAIL(state.analysisId),
                {
                    method: "GET"
                }
            );

            if (!detail || typeof detail !== "object") {
                throw new Error(
                    "Dữ liệu phân tích từ máy chủ không hợp lệ."
                );
            }

        } catch (error) {
            console.error("Polling API request failed:", error);

            if (getErrorStatus(error) === 401) {
                showSessionExpired();
                return;
            }

            if (getErrorStatus(error) === 404) {
                stopPolling();

                showAlert(
                    "Không tìm thấy phân tích hoặc bạn không có quyền truy cập.",
                    "error"
                );

                return;
            }

            // Chỉ retry khi request/API thực sự gặp lỗi.
            setText(
                "processingDescription",
                "Chưa thể cập nhật trạng thái từ máy chủ. Hệ thống sẽ thử lại."
            );

            scheduleNextPoll();
            return;
        }

        // =========================================
        // PHẦN 2: CẬP NHẬT TRẠNG THÁI
        // =========================================
        state.analysisDetail = detail;
        state.analysisStatus = normalizeStatus(detail.status);

        const terminal = isTerminalStatus(state.analysisStatus);

        // =========================================
        // PHẦN 3: XỬ LÝ TRẠNG THÁI CUỐI CÙNG
        // =========================================
        if (terminal) {
            // Backend đã kết thúc: tuyệt đối không polling lại.
            stopPolling();

            try {
                renderTaskList(detail.tasks);

                if (
                    state.analysisStatus === ANALYSIS_STATUS.FAILED
                ) {
                    renderFailureState(detail);
                    return;
                }

                renderReport(detail);
                showView("reportView");

            } catch (renderError) {
                console.error(
                    "Rendering terminal analysis failed:",
                    renderError
                );

                // Backend hoàn thành nhưng frontend không dựng được báo cáo.
                setText(
                    "processingTitle",
                    "Phân tích đã hoàn tất nhưng không thể hiển thị báo cáo"
                );

                setText(
                    "processingDescription",
                    "Dữ liệu đã được máy chủ xử lý thành công. Giao diện báo cáo gặp lỗi JavaScript. Hãy kiểm tra Console để xác định nguyên nhân."
                );
            }

            return;
        }

        // =========================================
        // PHẦN 4: XỬ LÝ TRẠNG THÁI CHƯA KẾT THÚC
        // =========================================
        try {
            renderTaskList(detail.tasks);
            renderProcessingState();

        } catch (renderError) {
            console.error(
                "Rendering processing state failed:",
                renderError
            );

            setText(
                "processingDescription",
                "Không thể cập nhật giao diện tiến trình. Hệ thống vẫn đang theo dõi trạng thái xử lý."
            );
        }

        // Backend chưa hoàn thành nên tiếp tục theo dõi.
        scheduleNextPoll();
    }

    function isTerminalStatus(status) {
        return [
            ANALYSIS_STATUS.COMPLETED,
            ANALYSIS_STATUS.PARTIAL,
            ANALYSIS_STATUS.FAILED
        ].includes(normalizeStatus(status));
    }

    function renderFailureState(detail) {
        showView("processingView");

        setText(
            "processingTitle",
            "Phân tích thất bại"
        );

        setText(
            "processingDescription",
            "Máy chủ đã đánh dấu Analysis là FAILED. Không có báo cáo hoàn chỉnh để hiển thị."
        );

        setText(
            "processingStatus",
            STATUS_LABELS.FAILED
        );

        renderTaskList(detail.tasks);

        showAlert(
            "Phân tích thất bại. Bạn có thể bắt đầu một phân tích mới.",
            "error"
        );

        setHidden("timeoutPanel", true);
    }

    function waitMore() {
        setHidden("timeoutPanel", true);

        if (!state.analysisId) {
            return;
        }

        startPolling();
    }


    function openStopWatchingDialog() {
        const dialog = getElement("stopWatchingDialog");
        if (dialog && !dialog.open) {
            dialog.showModal();
        }
    }

    function closeStopWatchingDialog() {
        const dialog = getElement("stopWatchingDialog");
        if (dialog?.open) {
            dialog.close();
        }
    }

    function stopTracking() {
        stopPolling();

        state.trackingStopped = true;

        setHidden("timeoutPanel", true);
        setHidden("trackingStoppedMessage", false);
        setHidden("resumeTrackingButton", false);

        setText(
            "trackingStoppedMessage",
            "Bạn đã dừng theo dõi trên trình duyệt. Tiến trình phân tích trên máy chủ không bị hủy."
        );
    }

    function resumeTracking() {
        if (!state.analysisId) {
            return;
        }

        startPolling();

        setHidden("trackingStoppedMessage", true);
        setHidden("resumeTrackingButton", true);
    }

    /* =====================================================
       15. REPORT HELPERS
       ===================================================== */

    function getScores(detail) {
        return isObject(detail.scores)
            ? detail.scores
            : {};
    }

    function getScoreValue(scores, keys) {
        return getNumber(
            getFirstValue(scores, keys)
        );
    }

    function renderScoreBreakdown(detail) {
        const container = getElement("scoreBreakdown");
        if (!container) {
            return;
        }

        const scores = getScores(detail);
        const components = [
            {
                label: "Hard Skills",
                value: getScoreValue(scores, ["hardSkillScore", "hardSkillsScore"])
            },
            {
                label: "Related Skills",
                value: getScoreValue(scores, ["relatedSkillScore", "relatedSkillsScore"])
            },
            {
                label: "Soft Skills",
                value: getScoreValue(scores, ["softSkillScore", "softSkillsScore"])
            },
            {
                label: "ATS",
                value: getScoreValue(scores, ["atsScore"])
            }
        ];

        container.replaceChildren();

        components.forEach((component) => {
            const card = createElement("article", "score-component");
            const label = createElement("span", "", component.label);
            const value = createElement(
                "strong",
                "",
                component.value === null
                    ? "Chưa có dữ liệu"
                    : `${formatScore(component.value)} / 100`
            );
            const track = createElement("div", "score-track");
            const progress = createElement("span", "");

            progress.style.width = component.value === null
                ? "0%"
                : `${Math.min(100, Math.max(0, component.value))}%`;
            track.append(progress);
            card.append(label, value, track);
            container.append(card);
        });
    }

    /* =====================================================
       16. SKILLS REPORT

       Chỉ phân loại theo matchStatus do Backend trả về.
       Không suy luận từ tên kỹ năng hoặc skillType.
       ===================================================== */

    function getSkillName(skill) {
        return getFirstValue(skill, [
            "skillName",
            "name",
            "canonicalName",
            "displayName"
        ]) || "Kỹ năng chưa có tên";
    }

    function renderSkillGroup(containerKey, emptyKey, skills, isMissing = false) {
        const container = getElement(containerKey);
        const emptyState = getElement(emptyKey);

        if (!container) {
            return;
        }

        container.replaceChildren();

        if (!Array.isArray(skills) || skills.length === 0) {
            if (emptyState) {
                setHidden(emptyKey, false);
            }
            return;
        }

        if (emptyState) {
            setHidden(emptyKey, true);
        }

        skills.forEach((skill) => {
            const tag = createElement(
                "span",
                isMissing ? "skill-tag missing" : "skill-tag",
                getSkillName(skill)
            );

            const skillType = getFirstValue(skill, ["skillType", "type"]);
            const context = getFirstValue(skill, ["context"]);
            const evidence = getFirstValue(skill, ["evidenceText"]);
            const tooltip = [skillType, context, evidence]
                .filter(Boolean)
                .join(" · ");

            if (tooltip) {
                tag.title = String(tooltip);
            }

            container.append(tag);
        });
    }

    function renderSkillsReport(skills) {
        const groups = {
            MATCHED: [],
            RELATED: [],
            MISSING: []
        };

        if (Array.isArray(skills)) {
            skills.forEach((skill) => {
                const status = normalizeStatus(skill.matchStatus);
                if (Object.hasOwn(groups, status)) {
                    groups[status].push(skill);
                }
            });
        }

        renderSkillGroup("matchedSkills", "matchedSkillsEmpty", groups.MATCHED);
        renderSkillGroup("relatedSkills", "relatedSkillsEmpty", groups.RELATED);
        renderSkillGroup("missingSkills", "missingSkillsEmpty", groups.MISSING, true);

        setText("matchedCount", groups.MATCHED.length);
        setText("relatedCount", groups.RELATED.length);
        setText("missingCount", groups.MISSING.length);
    }

    /* =====================================================
       17. ATS REPORT
       ===================================================== */

    function renderAtsReport(results) {
        const container = getElement("atsResults");

        if (!container) {
            return;
        }

        container.replaceChildren();

        if (!Array.isArray(results) || results.length === 0) {
            setHidden("atsResultsEmpty", false);
            return;
        }

        setHidden("atsResultsEmpty", true);

        results.forEach((result) => {
            const status = normalizeStatus(result.result);

            const item = createElement(
                "div",
                "ats-item"
            );

            if (status === "WARN") {
                item.classList.add("warning");
            } else if (status === "FAIL") {
                item.classList.add("failed");
            }

            const indicator = createElement(
                "span",
                "ats-indicator"
            );

            const content = createElement(
                "div",
                "ats-content"
            );

            const title = createElement(
                "strong",
                "",
                getFirstValue(result, [
                    "criterionName",
                    "name",
                    "criterionCode"
                ]) || "Tiêu chí ATS"
            );

            const description = createElement(
                "p",
                "",
                getFirstValue(result, [
                    "explanation",
                    "description",
                    "message",
                    "details"
                ]) || STATUS_LABELS[status] || status
            );

            content.append(title, description);
            item.append(indicator, content);

            container.append(item);
        });
    }

    /* =====================================================
       18. SUGGESTIONS REPORT
       ===================================================== */

    function renderSuggestions(suggestions) {
        const container = getElement("suggestionsList");

        if (!container) {
            return;
        }

        container.replaceChildren();

        if (!Array.isArray(suggestions) || suggestions.length === 0) {
            setHidden("suggestionsEmpty", false);
            return;
        }

        setHidden("suggestionsEmpty", true);

        suggestions.forEach((suggestion, index) => {
            const item = createElement(
                "article",
                "suggestion-item"
            );

            const number = createElement(
                "span",
                "suggestion-number",
                String(index + 1).padStart(2, "0")
            );

            const content = createElement(
                "div",
                "suggestion-content"
            );

            const title = createElement(
                "strong",
                "",
                getFirstValue(suggestion, [
                    "type",
                    "title",
                    "suggestionTitle",
                    "suggestionType"
                ]) || "Đề xuất cải thiện"
            );

            const description = createElement(
                "p",
                "",
                getFirstValue(suggestion, [
                    "content",
                    "description",
                    "message",
                    "recommendation"
                ]) || "Chưa có nội dung chi tiết."
            );

            content.append(title, description);
            item.append(number, content);

            container.append(item);
        });
    }

    /* =====================================================
       19. RENDER COMPLETE REPORT
       ===================================================== */

    /**
     * Hiển thị thông tin tổng quan của báo cáo phân tích.
     * Dữ liệu đầu vào là response từ GET /api/analyses/{id}.
     */
    function renderReportOverview(detail) {
        if (!detail || typeof detail !== "object") {
            console.error("Invalid analysis detail:", detail);
            return;
        }

        const cv = detail.cv || {};
        const job = detail.job || {};
        const scores = detail.scores || {};

        const setElementText = (id, value) => {
            const element = document.getElementById(id);

            if (element) {
                element.textContent =
                    value !== null && value !== undefined && value !== ""
                        ? String(value)
                        : "—";
            }
        };

        // Match Score
        const totalScore = scores.totalScore;

        setElementText(
            "totalScore",
            totalScore !== null && totalScore !== undefined
                ? Number(totalScore).toFixed(2)
                : "—"
        );

        setElementText(
            "scoreDescription",
            totalScore !== null && totalScore !== undefined
                ? "Điểm đánh giá mức độ phù hợp giữa CV và Job Description."
                : "Chưa đủ dữ liệu để tính điểm tổng."
        );

        // Thông tin công việc
        setElementText("reportJobTitle", job.jobTitle);
        setElementText("reportPosition", job.jobTitle);

        // Thông tin CV
        setElementText("reportCvName", cv.fileName);

        // Thời gian phân tích
        let formattedDate = "—";

        if (detail.createdAt) {
            const date = new Date(detail.createdAt);

            if (!Number.isNaN(date.getTime())) {
                formattedDate = date.toLocaleString("vi-VN");
            }
        }

        setElementText("reportCreatedAt", formattedDate);

        // Trạng thái báo cáo
        setElementText("reportStatusLabel", detail.status);

        // Nội dung tổng quan
        setElementText("reportSummaryTitle", "Phân tích hoàn tất");

        const baseSummary = totalScore !== null && totalScore !== undefined
            ? `Hệ thống đã hoàn thành phân tích CV "${cv.fileName || "—"}" cho vị trí "${job.jobTitle || "—"}", với điểm phù hợp ${Number(totalScore).toFixed(2)}/100.`
            : "Hệ thống đã hoàn thành phân tích nhưng chưa có đủ dữ liệu để tính điểm tổng.";
        const warnings = Array.isArray(scores.warnings) ? scores.warnings.filter(Boolean) : [];
        setElementText(
            "reportSummaryMessage",
            warnings.length > 0
                ? baseSummary + " Cảnh báo: " + warnings.join(" ")
                : baseSummary
        );
    }

    function renderReport(detail) {
        renderReportOverview(detail);
        renderScoreBreakdown(detail);

        renderSkillsReport(detail.skills);
        renderAtsReport(detail.atsResults);
        renderSuggestions(detail.suggestions);
        renderTaskList(detail.tasks, "reportTaskList");

        setHidden("timeoutPanel", true);
        setHidden("trackingStoppedMessage", true);
        setHidden("resumeTrackingButton", true);
    }

    /* =====================================================
       20. RESET FOR NEW ANALYSIS
       ===================================================== */

    function resetAnalysisForm() {
        stopPolling();

        state.analysisId = null;
        state.analysisStatus = null;
        state.analysisDetail = null;
        state.snapshot = null;
        state.trackingStopped = false;

        if (getElement("analysisForm")) {
            getElement("analysisForm").reset();
        }

        setText("jobTitleError", "");
        setText("jdError", "");

        setHidden("jobTitleError", true);
        setHidden("jdError", true);

        getElement("jobTitleInput")?.classList.remove("invalid");
        getElement("jdContentInput")?.classList.remove("invalid");

        updateCharacterCounter();
        updateReadiness();

        showView("inputView");
    }

    function startNewAnalysis() {
        resetAnalysisForm();

        showAlert(
            "Nhập Job Title và JD mới để bắt đầu phân tích.",
            "success"
        );
    }

    function selectDifferentCv() {
        resetAnalysisForm();

        const list = getElement("cvList");

        if (list) {
            list.scrollIntoView({
                behavior: "smooth",
                block: "center"
            });
        }
    }

    /* =====================================================
       21. EVENT BINDING
       ===================================================== */

    function bindEvents() {
        getElement("logoutButton")
            ?.addEventListener("click", openLogoutDialog);

        getElement("cancelLogoutButton")
            ?.addEventListener("click", closeLogoutDialog);

        getElement("confirmLogoutButton")
            ?.addEventListener("click", handleLogout);

        getElement("retryButton")
            ?.addEventListener("click", initialize);

        getElement("cvRetryButton")
            ?.addEventListener("click", loadCvList);

        getElement("analysisForm")
            ?.addEventListener("submit", createAnalysis);

        getElement("jobTitleInput")
            ?.addEventListener("input", updateCharacterCounter);

        getElement("jdContentInput")
            ?.addEventListener("input", updateCharacterCounter);

        getElement("waitMoreButton")
            ?.addEventListener("click", waitMore);

        getElement("stopTrackingButton")
            ?.addEventListener("click", openStopWatchingDialog);

        getElement("timeoutStopTrackingButton")
            ?.addEventListener("click", openStopWatchingDialog);

        getElement("cancelStopWatchingButton")
            ?.addEventListener("click", closeStopWatchingDialog);

        getElement("confirmStopWatchingButton")
            ?.addEventListener("click", () => {
                closeStopWatchingDialog();
                stopTracking();
            });

        getElement("resumeTrackingButton")
            ?.addEventListener("click", resumeTracking);

        getElement("newAnalysisButton")
            ?.addEventListener("click", startNewAnalysis);

        // Logout dialog có thể đóng bằng click vùng nền.
        // Session dialog không được đóng theo cách này.
        getElement("logoutDialog")
            ?.addEventListener("click", (event) => {
                if (event.target === getElement("logoutDialog")) {
                    closeLogoutDialog();
                }
            });

        // Không cho đóng Session dialog bằng phím Escape.
        getElement("sessionDialog")
            ?.addEventListener("cancel", (event) => {
                event.preventDefault();
            });

        getElement("stopWatchingDialog")
            ?.addEventListener("cancel", (event) => {
                event.preventDefault();
                closeStopWatchingDialog();
            });
    }

    /* =====================================================
       22. RESTORE ANALYSIS FROM HISTORY
       ===================================================== */

    /**
     * Mở lại một lượt phân tích được chọn từ trang lịch sử.
     * Backend vẫn kiểm tra quyền sở hữu theo user đang đăng nhập.
     */
    async function restoreAnalysisFromQuery() {
        const analysisId = new URLSearchParams(window.location.search)
            .get("analysisId");

        if (!analysisId) {
            return;
        }

        if (!/^\d+$/.test(analysisId) || Number(analysisId) <= 0) {
            showAlert("Mã lượt phân tích không hợp lệ.", "error");
            return;
        }

        try {
            const detail = await window.AuthCommon.request(
                API.ANALYSIS_DETAIL(analysisId),
                { method: "GET" }
            );

            if (!detail || typeof detail !== "object") {
                throw new Error("Máy chủ không trả về dữ liệu phân tích hợp lệ.");
            }

            state.analysisId = detail.analysisId || Number(analysisId);
            state.analysisStatus = normalizeStatus(detail.status);
            state.analysisDetail = detail;
            state.trackingStopped = false;

            const cv = detail.cv || {};
            const job = detail.job || {};

            state.snapshot = {
                cvId: null,
                cvName: cv.fileName || "CV đã sử dụng",
                jobTitle: job.jobTitle || "Vị trí chưa xác định",
                jdContent: job.jdContent || ""
            };

            renderSnapshot();

            if (isTerminalStatus(state.analysisStatus)) {
                if (state.analysisStatus === ANALYSIS_STATUS.FAILED) {
                    renderFailureState(detail);
                    showView("processingView");
                } else {
                    renderReport(detail);
                    showView("reportView");
                }
                return;
            }

            renderTaskList(detail.tasks);
            renderProcessingState();
            showView("processingView");
            startPolling();

        } catch (error) {
            console.error("Restore analysis from history failed:", error);
            await handleApiError(error);
        }
    }

    /* =====================================================
       23. INITIALIZATION
       ===================================================== */

    async function initialize() {
        if (state.isLoadingCvs) {
            return;
        }

        initializeElements();

        const authenticated = await verifySession();

        if (!authenticated) {
            return;
        }

        bindEvents();

        updateCharacterCounter();
        updateReadiness();

        await loadCvList();
        await restoreAnalysisFromQuery();
    }

    document.addEventListener(
        "DOMContentLoaded",
        initialize
    );

})();
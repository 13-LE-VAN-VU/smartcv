(() => {
    "use strict";

    const API = "/api/analyses";
    const PAGE_SIZE = 10;
    const $ = (selector) => document.querySelector(selector);

    const el = {
        loading: $("#pageLoading"),
        error: $("#pageError"),
        errorMessage: $("#pageErrorMessage"),
        retry: $("#retryButton"),
        content: $("#historyContent"),
        headerUsername: $("#headerUsername"),
        headerRole: $("#headerRole"),
        avatar: $("#userAvatar"),
        total: $("#totalElements"),
        statusFilter: $("#statusFilter"),
        refresh: $("#refreshButton"),
        listLoading: $("#listLoading"),
        listError: $("#listError"),
        listErrorMessage: $("#listErrorMessage"),
        retryList: $("#retryListButton"),
        empty: $("#emptyState"),
        noFilterResults: $("#noFilterResults"),
        tableWrap: $("#historyTableWrap"),
        tableBody: $("#historyTableBody"),
        pagination: $("#pagination"),
        pageInfo: $("#pageInfo"),
        previous: $("#previousPageButton"),
        next: $("#nextPageButton"),
        logout: $("#logoutButton"),
        logoutDialog: $("#logoutDialog"),
        cancelLogout: $("#cancelLogoutButton"),
        confirmLogout: $("#confirmLogoutButton"),
        logoutError: $("#logoutError"),
        deleteDialog: $("#deleteDialog"),
        deleteMessage: $("#deleteMessage"),
        cancelDelete: $("#cancelDeleteButton"),
        confirmDelete: $("#confirmDeleteButton"),
        deleteError: $("#deleteError")
    };

    const state = {
        page: 0,
        totalPages: 0,
        items: [],
        totalElements: 0,
        loading: false,
        pendingDelete: null
    };

    const STATUS_LABELS = {
        PENDING: "Đang chờ",
        RUNNING: "Đang xử lý",
        COMPLETED: "Hoàn tất",
        PARTIAL: "Một phần",
        FAILED: "Thất bại"
    };

    function setPageState(mode, message = "") {
        el.loading.hidden = mode !== "loading";
        el.error.hidden = mode !== "error";
        el.content.hidden = mode !== "content";
        if (message) el.errorMessage.textContent = message;
    }

    function formatDate(value) {
        if (!value) return "—";
        const date = new Date(value);
        if (Number.isNaN(date.getTime())) return "—";
        return new Intl.DateTimeFormat("vi-VN", {
            day: "2-digit", month: "2-digit", year: "numeric",
            hour: "2-digit", minute: "2-digit"
        }).format(date);
    }

    function formatScore(value) {
        const number = Number(value);
        return value === null || value === undefined || !Number.isFinite(number)
            ? "—"
            : number.toFixed(2) + " / 100";
    }

    function statusMarkup(status) {
        const normalized = String(status || "").toUpperCase();
        const label = STATUS_LABELS[normalized] || "Không xác định";
        return { label, className: "status-" + normalized.toLowerCase() };
    }

    function openDeleteDialog(item) {
        state.pendingDelete = item;
        el.deleteMessage.textContent =
            "Bạn có chắc chắn muốn xóa lượt phân tích “"
            + (item.jobTitle || ("ANALYSIS #" + item.analysisId))
            + "”? Báo cáo và dữ liệu riêng của lượt này sẽ bị xóa. CV gốc vẫn được giữ lại.";
        el.deleteError.hidden = true;
        el.confirmDelete.disabled = false;
        el.cancelDelete.disabled = false;
        el.deleteDialog.showModal();
    }

    async function confirmDelete() {
        const item = state.pendingDelete;
        if (!item) return;

        el.confirmDelete.disabled = true;
        el.cancelDelete.disabled = true;
        el.deleteError.hidden = true;

        try {
            await window.AuthCommon.request(
                API + "/" + encodeURIComponent(item.analysisId),
                {
                    method: "DELETE",
                    errorMessages: {
                        404: "Lượt phân tích không tồn tại hoặc không thuộc tài khoản này.",
                        409: "Lượt phân tích đang được xử lý. Hãy thử xóa lại sau khi tiến trình kết thúc."
                    }
                }
            );

            el.deleteDialog.close();
            state.pendingDelete = null;
            await loadHistory();

            // Nếu vừa xóa phần tử cuối cùng của trang cuối,
            // chuyển về trang hợp lệ gần nhất.
            if (state.items.length === 0
                    && state.page > 0
                    && state.totalElements > 0) {
                state.page = Math.max(0, state.totalPages - 1);
                await loadHistory();
            }
        } catch (error) {
            if (error.status === 401) {
                window.location.replace("/login.html");
                return;
            }

            el.deleteError.textContent =
                error.message || "Không thể xóa lượt phân tích.";
            el.deleteError.hidden = false;
        } finally {
            el.confirmDelete.disabled = false;
            el.cancelDelete.disabled = false;
        }
    }

    function renderRows() {
        const filter = el.statusFilter.value;
        const visibleItems = state.items.filter(item =>
            filter === "ALL" || String(item.status).toUpperCase() === filter
        );

        el.tableBody.replaceChildren();
        el.tableWrap.hidden = visibleItems.length === 0;
        el.noFilterResults.hidden = visibleItems.length !== 0;
        el.empty.hidden = true;

        visibleItems.forEach(item => {
            const row = document.createElement("tr");
            const jobCell = document.createElement("td");
            const job = document.createElement("strong");
            job.className = "history-job";
            job.textContent = item.jobTitle || "Không có thông tin vị trí";
            const id = document.createElement("small");
            id.className = "history-id";
            id.textContent = "ANALYSIS #" + item.analysisId;
            jobCell.append(job, id);

            const cvCell = document.createElement("td");
            const cv = document.createElement("span");
            cv.className = "history-file";
            cv.textContent = item.cvFileName || "CV không còn khả dụng";
            cv.title = cv.textContent;
            cvCell.append(cv);

            const dateCell = document.createElement("td");
            dateCell.className = "history-date";
            dateCell.textContent = formatDate(item.createdAt);

            const statusCell = document.createElement("td");
            const status = statusMarkup(item.status);
            const chip = document.createElement("span");
            chip.className = "history-status " + status.className;
            chip.textContent = status.label;
            statusCell.append(chip);

            const scoreCell = document.createElement("td");
            scoreCell.className = "history-score" + (item.totalScore == null ? " missing" : "");
            scoreCell.textContent = formatScore(item.totalScore);

            const actionCell = document.createElement("td");
            actionCell.className = "history-actions";

            const link = document.createElement("a");
            link.className = "history-open";
            link.href = "/analysis.html?analysisId=" + encodeURIComponent(item.analysisId);
            link.textContent = "Xem chi tiết";

            const deleteButton = document.createElement("button");
            deleteButton.type = "button";
            deleteButton.className = "history-delete";
            deleteButton.textContent = "Xóa";
            deleteButton.setAttribute(
                "aria-label",
                "Xóa lượt phân tích " + item.analysisId
            );
            deleteButton.addEventListener("click", () => openDeleteDialog(item));

            actionCell.append(link, deleteButton);
            row.append(jobCell, cvCell, dateCell, statusCell, scoreCell, actionCell);
            el.tableBody.append(row);
        });
    }

    function renderPagination() {
        const current = state.totalPages === 0 ? 0 : state.page + 1;
        el.pageInfo.textContent = "Trang " + current + " / " + state.totalPages
            + " · " + state.totalElements + " lượt";
        el.previous.disabled = state.page <= 0;
        el.next.disabled = state.totalPages === 0 || state.page >= state.totalPages - 1;
        el.pagination.hidden = state.totalElements === 0;
    }

    function render() {
        el.total.textContent = String(state.totalElements);
        if (state.totalElements === 0) {
            el.tableWrap.hidden = true;
            el.noFilterResults.hidden = true;
            el.empty.hidden = false;
        } else {
            renderRows();
        }
        renderPagination();
    }

    async function loadHistory() {
        if (state.loading) return;
        state.loading = true;
        el.listLoading.hidden = false;
        el.listError.hidden = true;
        el.empty.hidden = true;
        el.noFilterResults.hidden = true;
        el.tableWrap.hidden = true;

        try {
            const data = await window.AuthCommon.request(
                API + "?page=" + state.page + "&size=" + PAGE_SIZE,
                { method: "GET" }
            );

            if (!data || !Array.isArray(data.items)) {
                throw new Error("Dữ liệu lịch sử từ máy chủ không đúng định dạng.");
            }

            state.totalPages = Number(data.totalPages ?? 0);
            state.totalElements = Number(data.totalElements ?? 0);

            if (state.totalPages > 0 && state.page >= state.totalPages) {
                state.page = state.totalPages - 1;
                const corrected = await window.AuthCommon.request(
                    API + "?page=" + state.page + "&size=" + PAGE_SIZE,
                    { method: "GET" }
                );
                if (!corrected || !Array.isArray(corrected.items)) {
                    throw new Error("Dữ liệu lịch sử từ máy chủ không đúng định dạng.");
                }
                state.items = corrected.items;
                state.page = Number(corrected.page ?? state.page);
                state.totalPages = Number(corrected.totalPages ?? 0);
                state.totalElements = Number(corrected.totalElements ?? 0);
            } else {
                state.items = data.items;
                state.page = Number(data.page ?? state.page);
            }

            render();
        } catch (error) {
            if (error.status === 401) {
                window.location.replace("/login.html");
                return;
            }
            el.listErrorMessage.textContent = error.message || "Không thể tải lịch sử phân tích.";
            el.listError.hidden = false;
        } finally {
            state.loading = false;
            el.listLoading.hidden = true;
        }
    }

    async function initialize() {
        setPageState("loading");
        try {
            const auth = await window.AuthState.checkSession();
            if (auth.status === window.AuthState.STATUS.UNAUTHENTICATED) {
                window.location.replace("/login.html");
                return;
            }
            if (auth.status !== window.AuthState.STATUS.AUTHENTICATED || !auth.user) {
                throw new Error(auth.error?.message || "Không thể xác minh phiên đăng nhập.");
            }

            const user = auth.user;
            const displayName = (user.fullName || "").trim() || user.username || "User";
            el.headerUsername.textContent = displayName;
            el.headerRole.textContent = String(user.role || "USER").toUpperCase() + " ACCOUNT";
            el.avatar.textContent = Array.from(displayName)[0].toUpperCase();
            setPageState("content");
            await loadHistory();
        } catch (error) {
            setPageState("error", error.message || "Không thể tải trang lịch sử.");
        }
    }

    function openLogoutDialog() {
        el.logoutError.hidden = true;
        el.confirmLogout.disabled = false;
        el.cancelLogout.disabled = false;
        el.logoutDialog.showModal();
    }

    async function confirmLogout() {
        el.confirmLogout.disabled = true;
        el.cancelLogout.disabled = true;
        el.logoutError.hidden = true;
        try {
            await window.AuthState.logout();
            window.location.replace("/login.html");
        } catch (error) {
            el.logoutError.textContent = error.message || "Đăng xuất thất bại.";
            el.logoutError.hidden = false;
            el.confirmLogout.disabled = false;
            el.cancelLogout.disabled = false;
        }
    }

    el.retry.addEventListener("click", initialize);
    el.refresh.addEventListener("click", () => loadHistory());
    el.retryList.addEventListener("click", () => loadHistory());
    el.statusFilter.addEventListener("change", renderRows);
    el.previous.addEventListener("click", () => {
        if (state.page > 0) { state.page--; loadHistory(); }
    });
    el.next.addEventListener("click", () => {
        if (state.page + 1 < state.totalPages) { state.page++; loadHistory(); }
    });
    el.logout.addEventListener("click", openLogoutDialog);
    el.cancelLogout.addEventListener("click", () => el.logoutDialog.close());
    el.confirmLogout.addEventListener("click", confirmLogout);
    el.cancelDelete.addEventListener("click", () => {
        state.pendingDelete = null;
        el.deleteDialog.close();
    });
    el.confirmDelete.addEventListener("click", confirmDelete);

    document.addEventListener("DOMContentLoaded", initialize);
})();

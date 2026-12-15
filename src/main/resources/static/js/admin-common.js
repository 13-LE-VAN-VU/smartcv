(() => {
    "use strict";
    const $ = (selector, root = document) => root.querySelector(selector);
    const state = { user: null, toastTimer: null };

    function showGate(loading, error, content, message) {
        loading.hidden = false;
        error.hidden = true;
        content.hidden = true;
        if (message) $("#adminGateMessage").textContent = message;
    }

    async function requireAdmin() {
        const loading = $("#adminLoading");
        const error = $("#adminGateError");
        const content = $("#adminPageContent");
        const forbidden = $("#adminForbidden");
        showGate(loading, error, content);
        if (forbidden) forbidden.hidden = true;
        try {
            if (!window.AuthState || !window.AuthCommon) throw new Error("Các module xác thực chưa được tải.");
            await window.AuthState.checkSession();
            const auth = window.AuthState.getState();
            if (auth.status === window.AuthState.STATUS.UNAUTHENTICATED) {
                window.location.replace("/login.html");
                return null;
            }
            if (auth.status === window.AuthState.STATUS.ERROR) throw new Error(auth.error?.message || "Không thể xác minh phiên đăng nhập.");
            if (auth.status !== window.AuthState.STATUS.AUTHENTICATED || !auth.user) throw new Error("Trạng thái xác thực không hợp lệ.");
            if (String(auth.user.role).toUpperCase() !== "ADMIN") {
                loading.hidden = true;
                error.hidden = true;
                content.hidden = true;
                if (forbidden) forbidden.hidden = false;
                return null;
            }
            state.user = auth.user;
            $("#adminUsername").textContent = auth.user.username || "Admin";
            $("#adminAvatar").textContent = (auth.user.username || "A").charAt(0).toUpperCase();
            loading.hidden = true;
            error.hidden = true;
            content.hidden = false;
            return auth.user;
        } catch (err) {
            loading.hidden = true;
            error.hidden = false;
            content.hidden = true;
            $("#adminGateMessage").textContent = err.message || "Không thể xác minh quyền Admin.";
            return null;
        }
    }

    async function api(url, options = {}) {
        try {
            return await window.AuthCommon.request(url, options);
        } catch (error) {
            if (error.status === 401) {
                window.location.replace("/login.html");
            } else if (error.status === 403) {
                const loading = $("#adminLoading");
                const gateError = $("#adminGateError");
                const content = $("#adminPageContent");
                const forbidden = $("#adminForbidden");
                if (loading) loading.hidden = true;
                if (gateError) gateError.hidden = true;
                if (content) content.hidden = true;
                if (forbidden) forbidden.hidden = false;
            }
            throw error;
        }
    }

    function queryString(params) {
        const query = new URLSearchParams();
        Object.entries(params || {}).forEach(([key, value]) => {
            if (value !== undefined && value !== null && String(value).trim() !== "") query.set(key, String(value).trim());
        });
        return query.toString();
    }

    function escapeHtml(value) {
        return String(value ?? "").replace(/[&<>"']/g, char => ({"&":"&amp;","<":"&lt;",">":"&gt;",'"':"&quot;","'":"&#39;"}[char]));
    }

    function formatDate(value, includeTime = false) {
        if (!value) return "—";
        const date = new Date(value);
        if (Number.isNaN(date.getTime())) return String(value);
        return new Intl.DateTimeFormat("vi-VN", includeTime ? {dateStyle:"short",timeStyle:"short"} : {dateStyle:"short"}).format(date);
    }

    function badge(value) {
        const text = String(value ?? "—");
        const cls = ({ACTIVE:"badge-green",APPROVED:"badge-green",SUCCESS:"badge-green",PENDING:"badge-amber",HARD:"badge-blue",SOFT:"badge-blue",INACTIVE:"badge-red",REJECTED:"badge-red",FAILED:"badge-red",MERGED:"badge-blue",UNKNOWN:"badge-amber"})[text] || "";
        return `<span class="badge ${cls}">${escapeHtml(text)}</span>`;
    }

    function setButtonLoading(button, loading, label = "Đang xử lý...") {
        if (!button) return;
        if (loading) {
            button.dataset.originalText = button.textContent;
            button.disabled = true;
            button.textContent = label;
        } else {
            button.disabled = false;
            button.textContent = button.dataset.originalText || button.textContent;
            delete button.dataset.originalText;
        }
    }

    function showToast(message, type = "success") {
        let toast = $("#adminToast");
        if (!toast) {
            toast = document.createElement("div");
            toast.id = "adminToast";
            toast.style.cssText = "position:fixed;right:18px;bottom:18px;z-index:1000;max-width:min(420px,calc(100vw - 36px));padding:13px 16px;border-radius:11px;box-shadow:0 12px 35px rgba(0,0,0,.18);font:600 12px system-ui;background:#10231C;color:#fff";
            document.body.appendChild(toast);
        }
        toast.style.background = type === "error" ? "#9E352A" : "#10231C";
        toast.textContent = message;
        toast.hidden = false;
        clearTimeout(state.toastTimer);
        state.toastTimer = setTimeout(() => { toast.hidden = true; }, 3500);
    }

    function bindLogout() {
        const modal = $("#logoutModal");
        $("#adminLogout")?.addEventListener("click", () => {
            $("#logoutError").hidden = true;
            modal.showModal();
        });
        const close = () => modal.close();
        $("#cancelLogout")?.addEventListener("click", close);
        $("#stayLoggedIn")?.addEventListener("click", close);
        $("#confirmLogout")?.addEventListener("click", async event => {
            const button = event.currentTarget;
            setButtonLoading(button, true, "Đang đăng xuất...");
            $("#logoutError").hidden = true;
            try {
                await window.AuthState.logout();
                window.location.replace("/login.html");
            } catch (err) {
                $("#logoutError").textContent = err.message || "Đăng xuất thất bại.";
                $("#logoutError").hidden = false;
                setButtonLoading(button, false);
            }
        });
        modal?.addEventListener("click", event => { if (event.target === modal) close(); });
    }

    async function init() {
        bindLogout();
        $("#adminGateRetry")?.addEventListener("click", async () => {
            const user = await requireAdmin();
            if (user) window.dispatchEvent(new CustomEvent("admin:ready", {detail: user}));
        });
        const user = await requireAdmin();
        if (user) window.dispatchEvent(new CustomEvent("admin:ready", {detail: user}));
        return user;
    }

    window.AdminCommon = Object.freeze({ $, api, init, requireAdmin, queryString, escapeHtml, formatDate, badge, setButtonLoading, showToast });
    document.addEventListener("DOMContentLoaded", init);
})();

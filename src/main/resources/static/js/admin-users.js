(() => {
    "use strict";

    const C = window.AdminCommon;
    const $ = C.$;
    const endpoint = "/api/admin/users";
    const state = { page: 0, size: 20, totalPages: 0, users: [] };

    function currentFilters() {
        return {
            q: $("#userSearch").value,
            status: $("#userStatusFilter").value,
            page: state.page,
            size: state.size
        };
    }

    async function loadUsers() {
        const table = $("#usersTable");
        const errorBox = $("#usersError");
        table.innerHTML = '<tr><td colspan="6" class="empty-cell">Đang tải dữ liệu...</td></tr>';
        errorBox.hidden = true;

        try {
            const data = await C.api(`${endpoint}?${C.queryString(currentFilters())}`);
            state.users = data.content || [];
            state.totalPages = data.totalPages || 0;
            renderUsers(data);
        } catch (error) {
            table.innerHTML = '<tr><td colspan="6" class="empty-cell">Không thể tải danh sách người dùng.</td></tr>';
            errorBox.textContent = error.message || "Đã xảy ra lỗi khi tải dữ liệu.";
            errorBox.hidden = false;
        }
    }

    function renderUsers(data) {
        const users = data.content || [];
        $("#usersTable").innerHTML = users.length
            ? users.map(user => {
                const statusBadge = user.status === "ACTIVE"
                    ? '<span class="badge badge-green">ACTIVE</span>'
                    : '<span class="badge badge-red">BLOCKED</span>';
                const actionLabel = user.status === "ACTIVE" ? "Khóa" : "Mở khóa";
                const actionClass = user.status === "ACTIVE" ? "btn-danger" : "btn-light";
                return `<tr>
                    <td>
                        <span class="primary-cell">${C.escapeHtml(user.fullName || "Chưa cập nhật")}</span>
                        <span class="secondary-cell">#${user.id} · ${C.escapeHtml(user.username)}</span>
                    </td>
                    <td>${C.escapeHtml(user.email)}</td>
                    <td>${C.badge(user.role)}</td>
                    <td>${statusBadge}</td>
                    <td>${C.formatDate(user.createdAt, true)}</td>
                    <td>
                        <div class="table-actions">
                            <button class="btn btn-light btn-small" data-view-user="${user.id}" type="button">Chi tiết</button>
                            <button class="btn ${actionClass} btn-small"
                                    data-change-status="${user.id}"
                                    data-current-status="${user.status}"
                                    type="button">${actionLabel}</button>
                        </div>
                    </td>
                </tr>`;
            }).join("")
            : '<tr><td colspan="6" class="empty-cell">Không tìm thấy tài khoản phù hợp.</td></tr>';

        const currentPage = Number(data.number || 0);
        const totalPages = Number(data.totalPages || 0);
        $("#usersPageInfo").textContent =
            `Trang ${currentPage + 1} / ${Math.max(totalPages, 1)} · ${data.totalElements || 0} người dùng`;
        $("#usersPrev").disabled = Boolean(data.first) || currentPage <= 0;
        $("#usersNext").disabled = Boolean(data.last) || totalPages === 0;
    }

    async function showUserDetails(userId) {
        try {
            const user = await C.api(`${endpoint}/${userId}`);
            $("#detailFullName").value = user.fullName || "Chưa cập nhật";
            $("#detailUsername").value = user.username || "";
            $("#detailEmail").value = user.email || "";
            $("#detailRole").value = user.role || "";
            $("#detailStatus").value = user.status || "";
            $("#detailCreatedAt").value = C.formatDate(user.createdAt, true);
            $("#detailUpdatedAt").value = C.formatDate(user.updatedAt, true);
            $("#userDetailModal").showModal();
        } catch (error) {
            C.showToast(error.message || "Không thể tải thông tin người dùng.", "error");
        }
    }

    async function changeStatus(userId, currentStatus) {
        const nextStatus = currentStatus === "ACTIVE" ? "BLOCKED" : "ACTIVE";
        const actionText = nextStatus === "BLOCKED" ? "khóa" : "mở khóa";
        if (!confirm(`Bạn có chắc chắn muốn ${actionText} tài khoản này?`)) return;

        try {
            await C.api(`${endpoint}/${userId}/status`, {
                method: "PATCH",
                body: { status: nextStatus }
            });
            C.showToast(nextStatus === "BLOCKED"
                ? "Đã khóa tài khoản người dùng."
                : "Đã mở khóa tài khoản người dùng.");
            await loadUsers();
        } catch (error) {
            C.showToast(error.message || "Không thể thay đổi trạng thái tài khoản.", "error");
        }
    }

    document.addEventListener("DOMContentLoaded", () => {
        $("#applyUserFilters").addEventListener("click", () => {
            state.page = 0;
            loadUsers();
        });
        $("#userSearch").addEventListener("keydown", event => {
            if (event.key === "Enter") {
                state.page = 0;
                loadUsers();
            }
        });
        $("#userStatusFilter").addEventListener("change", () => {
            state.page = 0;
            loadUsers();
        });
        $("#refreshUsers").addEventListener("click", loadUsers);
        $("#usersPrev").addEventListener("click", () => {
            if (state.page > 0) {
                state.page--;
                loadUsers();
            }
        });
        $("#usersNext").addEventListener("click", () => {
            if (state.page + 1 < state.totalPages) {
                state.page++;
                loadUsers();
            }
        });
        $("#usersTable").addEventListener("click", event => {
            const detailButton = event.target.closest("[data-view-user]");
            if (detailButton) {
                showUserDetails(Number(detailButton.dataset.viewUser));
                return;
            }
            const statusButton = event.target.closest("[data-change-status]");
            if (statusButton) {
                changeStatus(
                    Number(statusButton.dataset.changeStatus),
                    statusButton.dataset.currentStatus
                );
            }
        });
        $("#closeUserDetail").addEventListener("click", () => $("#userDetailModal").close());
        $("#userDetailModal").addEventListener("click", event => {
            if (event.target === $("#userDetailModal")) $("#userDetailModal").close();
        });
    });

    document.addEventListener("admin:ready", loadUsers, { once: true });
})();

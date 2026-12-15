(() => {
    "use strict";
    const C = window.AdminCommon, $ = C.$;
    const state = { page: 0, size: 20, totalPages: 0 };
    function params() { return { action: $("#historyAction").value, actor: $("#historyActor").value, skill: $("#historySkill").value, from: $("#historyFrom").value, to: $("#historyTo").value, result: $("#historyResult").value, page: state.page, size: state.size }; }
    async function loadHistory() {
        $("#historyError").hidden = true; $("#historyTable").innerHTML = '<tr><td colspan="6" class="empty-cell">Đang tải...</td></tr>';
        try {
            const data = await C.api(`/api/admin/review-history?${C.queryString(params())}`); state.totalPages = data.totalPages || 0;
            const rows = data.content || [];
            $("#historyTable").innerHTML = rows.length ? rows.map(item => `<tr><td>${C.formatDate(item.createdAt,true)}</td><td><span class="primary-cell">${C.escapeHtml(item.actorUsername || "—")}</span><span class="secondary-cell">${C.escapeHtml(item.actorFullName || "")}</span></td><td>${C.escapeHtml(String(item.actionType || "").replace("_DISCOVERED_SKILL", ""))}</td><td><span class="primary-cell">${C.escapeHtml(item.skillName || "—")}</span><span class="secondary-cell">#${item.discoveredSkillId ?? "—"}</span></td><td>${C.badge(item.result)}</td><td>${C.escapeHtml(item.reviewNote || item.description || "—")}</td></tr>`).join("") : '<tr><td colspan="6" class="empty-cell">Không có bản ghi phù hợp.</td></tr>';
            $("#historyPageInfo").textContent = `Trang ${data.number + 1} / ${Math.max(data.totalPages, 1)} · ${data.totalElements} bản ghi`;
            $("#historyPrev").disabled = data.first; $("#historyNext").disabled = data.last || data.totalPages === 0;
        } catch (error) { $("#historyError").textContent = error.message || "Không tải được lịch sử."; $("#historyError").hidden = false; $("#historyTable").innerHTML = '<tr><td colspan="6" class="empty-cell">Không thể tải dữ liệu.</td></tr>'; }
    }
    document.addEventListener("DOMContentLoaded", () => {
        $("#applyHistoryFilters").addEventListener("click", () => { state.page = 0; loadHistory(); });
        ["historyActor","historySkill"].forEach(id => $("#"+id).addEventListener("keydown", event => { if (event.key === "Enter") { state.page = 0; loadHistory(); } }));
        $("#historyPrev").addEventListener("click", () => { if (state.page > 0) { state.page--; loadHistory(); } });
        $("#historyNext").addEventListener("click", () => { if (state.page + 1 < state.totalPages) { state.page++; loadHistory(); } });
        window.addEventListener("admin:ready", loadHistory);
        setTimeout(() => { if (!$("#adminPageContent").hidden) loadHistory(); }, 0);
    });
})();

(() => {
    "use strict";
    const C = window.AdminCommon, $ = C.$, base = "/api/admin/discovered-skills";
    const state = { page: 0, size: 10, totalPages: 0, current: null, action: null };
    const params = () => ({ q: $("#suggestionSearch").value, status: $("#suggestionStatus").value, type: $("#suggestionType").value, page: state.page, size: state.size });
    async function loadSuggestions() {
        $("#suggestionsTable").innerHTML = '<tr><td colspan="6" class="empty-cell">Đang tải...</td></tr>';
        try { const data = await C.api(`${base}?${C.queryString(params())}`); state.totalPages = data.totalPages || 0; render(data); }
        catch (error) { $("#suggestionsTable").innerHTML = `<tr><td colspan="6" class="empty-cell">${C.escapeHtml(error.message || "Không tải được dữ liệu.")}</td></tr>`; }
    }
    function render(data) {
        const rows = data.content || [];
        $("#suggestionsTable").innerHTML = rows.length ? rows.map(item => `<tr><td><span class="primary-cell">${C.escapeHtml(item.skillName)}</span><span class="secondary-cell">#${item.id} · ${C.escapeHtml(item.normalizedName || "")}</span></td><td>${C.badge(item.suggestedType)}</td><td>${C.badge(item.status)}</td><td>${Number(item.occurrenceCount || 0)}</td><td>${C.formatDate(item.lastSeenAt, true)}</td><td><div class="table-actions"><button class="btn btn-light btn-small" data-detail="${item.id}" type="button">Chi tiết</button>${item.status === "PENDING" ? `<button class="btn btn-accent btn-small" data-review="approve" data-id="${item.id}" type="button">Approve</button><button class="btn btn-danger btn-small" data-review="reject" data-id="${item.id}" type="button">Reject</button><button class="btn btn-light btn-small" data-review="merge" data-id="${item.id}" type="button">Merge</button>` : ""}</div></td></tr>`).join("") : '<tr><td colspan="6" class="empty-cell">Không có đề xuất phù hợp.</td></tr>';
        $("#suggestionsPageInfo").textContent = `Trang ${data.number + 1} / ${Math.max(data.totalPages, 1)} · ${data.totalElements} đề xuất`;
        $("#suggestionsPrev").disabled = data.first; $("#suggestionsNext").disabled = data.last || data.totalPages === 0;
    }
    async function showDetail(id) {
        $("#detailSkillName").textContent = "Đang tải chi tiết..."; $("#detailSummary").textContent = ""; $("#occurrences").innerHTML = '<p class="inline-note">Đang tải...</p>'; $("#detailActions").innerHTML = ""; $("#suggestionDetailModal").showModal();
        try {
            const detail = await C.api(`${base}/${id}`); const skill = detail.skill; state.current = skill;
            $("#detailSkillName").textContent = skill.skillName;
            $("#detailSummary").innerHTML = `<strong>${C.escapeHtml(skill.skillName)}</strong> · ${C.badge(skill.suggestedType)} ${C.badge(skill.status)}<br><br>ID: ${skill.id}<br>Normalized: ${C.escapeHtml(skill.normalizedName || "—")}<br>Số lần xuất hiện: ${skill.occurrenceCount}<br>Lần đầu: ${C.formatDate(skill.firstSeenAt,true)}<br>Lần cuối: ${C.formatDate(skill.lastSeenAt,true)}<br>Ghi chú: ${C.escapeHtml(skill.reviewNote || "—")}`;
            const occurrences = detail.occurrences || [];
            $("#occurrences").innerHTML = occurrences.length ? occurrences.map(item => `<article class="occurrence"><div class="occurrence-head"><span>Analysis #${item.analysisId} · Occurrence #${item.id}</span><span>${C.formatDate(item.createdAt,true)}</span></div><p>${C.escapeHtml(item.skillNameSnapshot)} · ${C.escapeHtml(item.suggestedType)} · ${C.escapeHtml(item.source)}</p>${item.aiExplanation ? `<p>${C.escapeHtml(item.aiExplanation)}</p>` : ""}</article>`).join("") : '<p class="inline-note">Không có occurrence được trả về.</p>';
            $("#detailActions").innerHTML = skill.status === "PENDING" ? `<button class="btn btn-accent" data-detail-review="approve" type="button">Approve</button><button class="btn btn-danger" data-detail-review="reject" type="button">Reject</button><button class="btn btn-light" data-detail-review="merge" type="button">Merge</button>` : '<span class="inline-note">Đề xuất đã được xử lý; không thể review lại.</span>';
        } catch (error) { $("#detailSummary").textContent = error.message || "Không tải được chi tiết."; $("#occurrences").innerHTML = ""; }
    }
    async function loadActiveSkills() {
        const data = await C.api(`/api/admin/skills?status=ACTIVE&page=0&size=100`);
        const items = data.content || [];
        $("#mergeTarget").innerHTML = '<option value="">Chọn kỹ năng đích</option>' + items.map(item => `<option value="${item.id}">${C.escapeHtml(item.name)} (${C.escapeHtml(item.type)})</option>`).join("");
    }
    async function openReview(action, id) {
        state.action = action; state.current = { ...(state.current || {}), id };
        $("#reviewTitle").textContent = ({approve:"Approve đề xuất",reject:"Reject đề xuất",merge:"Merge vào Skill Dictionary"})[action];
        $("#approveFields").hidden = action !== "approve"; $("#mergeFields").hidden = action !== "merge"; $("#reviewNote").value = ""; $("#reviewError").hidden = true;
        $("#approveType").value = ""; $("#approveDescription").value = "";
        if (action === "merge") { $("#mergeTarget").innerHTML = '<option value="">Đang tải danh sách...</option>'; try { await loadActiveSkills(); } catch (error) { $("#reviewError").textContent = error.message; $("#reviewError").hidden = false; } }
        $("#reviewModal").showModal();
    }
    async function submitReview(event) {
        event.preventDefault(); const action = state.action, id = state.current?.id; const note = $("#reviewNote").value.trim() || null;
        let body = { reviewNote: note };
        if (action === "approve") { const skillType = $("#approveType").value; if (!skillType) { $("#reviewError").textContent = "Vui lòng chọn loại kỹ năng."; $("#reviewError").hidden = false; return; } body = { skillType, description: $("#approveDescription").value.trim() || null, reviewNote: note }; }
        if (action === "merge") { const targetSkillId = Number($("#mergeTarget").value); if (!targetSkillId) { $("#reviewError").textContent = "Vui lòng chọn kỹ năng đích."; $("#reviewError").hidden = false; return; } body = { targetSkillId, reviewNote: note }; }
        const button = $("#submitReview"); C.setButtonLoading(button,true);
        try { await C.api(`${base}/${id}/${action}`, { method:"POST", body }); $("#reviewModal").close(); $("#suggestionDetailModal").close(); C.showToast("Đã ghi nhận kết quả kiểm duyệt."); await loadSuggestions(); }
        catch (error) { $("#reviewError").textContent = error.message || "Không thể thực hiện review."; $("#reviewError").hidden = false; }
        finally { C.setButtonLoading(button,false); }
    }
    document.addEventListener("DOMContentLoaded", () => {
        $("#applySuggestionFilters").addEventListener("click", () => { state.page = 0; loadSuggestions(); });
        $("#suggestionSearch").addEventListener("keydown", e => { if (e.key === "Enter") { state.page = 0; loadSuggestions(); } });
        $("#suggestionsPrev").addEventListener("click", () => { if (state.page > 0) { state.page--; loadSuggestions(); } });
        $("#suggestionsNext").addEventListener("click", () => { if (state.page + 1 < state.totalPages) { state.page++; loadSuggestions(); } });
        $("#suggestionsTable").addEventListener("click", async event => { const detail = event.target.closest("[data-detail]"); const review = event.target.closest("[data-review]"); if (detail) await showDetail(detail.dataset.detail); if (review) await openReview(review.dataset.review, review.dataset.id); });
        $("#detailActions").addEventListener("click", async event => { const button = event.target.closest("[data-detail-review]"); if (button && state.current) { $("#suggestionDetailModal").close(); await openReview(button.dataset.detailReview, state.current.id); } });
        $("#reviewForm").addEventListener("submit", submitReview);
        document.querySelectorAll("[data-close]").forEach(button => button.addEventListener("click", () => $("#" + button.dataset.close).close()));
        window.addEventListener("admin:ready", loadSuggestions);
        setTimeout(() => { if (!$("#adminPageContent").hidden) loadSuggestions(); }, 0);
    });
})();

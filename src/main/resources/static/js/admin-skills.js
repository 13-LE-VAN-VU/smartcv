(() => {
    "use strict";
    const C = window.AdminCommon, $ = C.$;
    const state = { page: 0, size: 10, totalPages: 0, editingId: null, synonymSkillId: null, skills: [] };
    const endpoint = "/api/admin/skills";

    function filters() { return { q: $("#skillSearch").value, type: $("#skillTypeFilter").value, status: $("#skillStatusFilter").value, page: state.page, size: state.size }; }
    async function loadSkills() {
        $("#skillsTable").innerHTML = '<tr><td colspan="5" class="empty-cell">Đang tải dữ liệu...</td></tr>';
        try {
            const data = await C.api(`${endpoint}?${C.queryString(filters())}`);
            state.skills = data.content || []; state.totalPages = data.totalPages || 0;
            renderSkills(data);
        } catch (error) {
            $("#skillsTable").innerHTML = `<tr><td colspan="5" class="empty-cell">${C.escapeHtml(error.message || "Không tải được danh sách.")}</td></tr>`;
        }
    }
    function renderSkills(data) {
        const rows = data.content || [];
        $("#skillsTable").innerHTML = rows.length ? rows.map(skill => `<tr><td><span class="primary-cell">${C.escapeHtml(skill.name)}</span><span class="secondary-cell">#${skill.id}${skill.description ? ` · ${C.escapeHtml(skill.description)}` : ""}</span></td><td>${C.badge(skill.type)}</td><td>${C.badge(skill.status)}</td><td>${C.formatDate(skill.updatedAt || skill.createdAt, true)}</td><td><div class="table-actions"><button class="btn btn-light btn-small" data-edit="${skill.id}" type="button">Sửa</button><button class="btn btn-light btn-small" data-synonyms="${skill.id}" data-name="${C.escapeHtml(skill.name)}" type="button">Synonyms</button><button class="btn ${skill.status === "ACTIVE" ? "btn-danger" : "btn-light"} btn-small" data-toggle="${skill.id}" data-status="${skill.status}" type="button">${skill.status === "ACTIVE" ? "Ngừng dùng" : "Kích hoạt"}</button></div></td></tr>`).join("") : '<tr><td colspan="5" class="empty-cell">Không tìm thấy kỹ năng phù hợp.</td></tr>';
        $("#skillsPageInfo").textContent = `Trang ${data.number + 1} / ${Math.max(data.totalPages, 1)} · ${data.totalElements} kỹ năng`;
        $("#skillsPrev").disabled = data.first; $("#skillsNext").disabled = data.last || data.totalPages === 0;
    }
    function openSkillModal(skill = null) {
        state.editingId = skill?.id ?? null;
        $("#skillModalTitle").textContent = skill ? "Cập nhật kỹ năng" : "Thêm kỹ năng";
        $("#skillName").value = skill?.name || ""; $("#skillType").value = skill?.type || ""; $("#skillDescription").value = skill?.description || "";
        $("#skillFormError").hidden = true; $("#skillModal").showModal();
    }
    async function saveSkill(event) {
        event.preventDefault();
        const button = $("#saveSkillButton");
        const body = { name: $("#skillName").value.trim(), type: $("#skillType").value, description: $("#skillDescription").value.trim() || null };
        if (!body.name || !body.type) { $("#skillFormError").textContent = "Vui lòng nhập tên và chọn loại kỹ năng."; $("#skillFormError").hidden = false; return; }
        C.setButtonLoading(button, true);
        try {
            await C.api(state.editingId ? `${endpoint}/${state.editingId}` : endpoint, { method: state.editingId ? "PUT" : "POST", body });
            $("#skillModal").close(); C.showToast(state.editingId ? "Đã cập nhật kỹ năng." : "Đã thêm kỹ năng."); await loadSkills();
        } catch (error) { $("#skillFormError").textContent = error.message || "Không thể lưu kỹ năng."; $("#skillFormError").hidden = false; }
        finally { C.setButtonLoading(button, false); }
    }
    async function toggleStatus(id, current) {
        const next = current === "ACTIVE" ? "INACTIVE" : "ACTIVE";
        if (!confirm(`Xác nhận chuyển kỹ năng sang ${next}?`)) return;
        try { await C.api(`${endpoint}/${id}/status`, { method: "PATCH", body: { status: next } }); C.showToast("Đã cập nhật trạng thái."); await loadSkills(); }
        catch (error) { C.showToast(error.message || "Không thể cập nhật trạng thái.", "error"); }
    }
    async function openSynonyms(id, name) {
        state.synonymSkillId = id; $("#synonymTitle").textContent = `Synonyms · ${name}`; $("#newSynonym").value = ""; $("#synonymModal").showModal(); await loadSynonyms();
    }
    async function loadSynonyms() {
        $("#synonymsTable").innerHTML = '<tr><td colspan="3" class="empty-cell">Đang tải...</td></tr>';
        try {
            const items = await C.api(`${endpoint}/${state.synonymSkillId}/synonyms`);
            $("#synonymsTable").innerHTML = items.length ? items.map(item => `<tr><td>${C.escapeHtml(item.synonym)}</td><td>${C.escapeHtml(item.normalizedValue || "—")}</td><td><div class="table-actions"><button class="btn btn-light btn-small" data-synonym-edit="${item.id}" data-value="${C.escapeHtml(item.synonym)}" type="button">Sửa</button><button class="btn btn-danger btn-small" data-synonym-delete="${item.id}" type="button">Xóa</button></div></td></tr>`).join("") : '<tr><td colspan="3" class="empty-cell">Chưa có synonym.</td></tr>';
        } catch (error) { $("#synonymsTable").innerHTML = `<tr><td colspan="3" class="empty-cell">${C.escapeHtml(error.message)}</td></tr>`; }
    }
    async function addSynonym() {
        const synonym = $("#newSynonym").value.trim(); if (!synonym) { C.showToast("Nhập tên synonym trước khi thêm.", "error"); return; }
        try { await C.api(`${endpoint}/${state.synonymSkillId}/synonyms`, { method: "POST", body: { synonym } }); $("#newSynonym").value = ""; C.showToast("Đã thêm synonym."); await loadSynonyms(); }
        catch (error) { C.showToast(error.message || "Không thể thêm synonym.", "error"); }
    }
    async function editSynonym(id, oldValue) {
        const synonym = prompt("Nhập tên synonym mới:", oldValue); if (synonym === null || !synonym.trim()) return;
        try { await C.api(`${endpoint}/${state.synonymSkillId}/synonyms/${id}`, { method: "PUT", body: { synonym: synonym.trim() } }); C.showToast("Đã cập nhật synonym."); await loadSynonyms(); }
        catch (error) { C.showToast(error.message || "Không thể cập nhật synonym.", "error"); }
    }
    async function deleteSynonym(id) {
        if (!confirm("Xóa synonym này?")) return;
        try { await C.api(`${endpoint}/${state.synonymSkillId}/synonyms/${id}`, { method: "DELETE" }); C.showToast("Đã xóa synonym."); await loadSynonyms(); }
        catch (error) { C.showToast(error.message || "Không thể xóa synonym.", "error"); }
    }
    document.addEventListener("DOMContentLoaded", () => {
        $("#applySkillFilters").addEventListener("click", () => { state.page = 0; loadSkills(); });
        $("#skillSearch").addEventListener("keydown", e => { if (e.key === "Enter") { state.page = 0; loadSkills(); } });
        $("#skillsPrev").addEventListener("click", () => { if (state.page > 0) { state.page--; loadSkills(); } });
        $("#skillsNext").addEventListener("click", () => { if (state.page + 1 < state.totalPages) { state.page++; loadSkills(); } });
        $("#createSkillButton").addEventListener("click", () => openSkillModal());
        $("#skillForm").addEventListener("submit", saveSkill);
        $("#addSynonymButton").addEventListener("click", addSynonym);
        document.querySelectorAll("[data-close]").forEach(button => button.addEventListener("click", () => $("#" + button.dataset.close).close()));
        $("#skillsTable").addEventListener("click", async event => {
            const edit = event.target.closest("[data-edit]"); const synonyms = event.target.closest("[data-synonyms]"); const toggle = event.target.closest("[data-toggle]");
            if (edit) { const skill = state.skills.find(item => String(item.id) === edit.dataset.edit); if (skill) openSkillModal(skill); }
            if (synonyms) await openSynonyms(synonyms.dataset.synonyms, synonyms.dataset.name);
            if (toggle) await toggleStatus(toggle.dataset.toggle, toggle.dataset.status);
        });
        $("#synonymsTable").addEventListener("click", async event => {
            const edit = event.target.closest("[data-synonym-edit]"); const del = event.target.closest("[data-synonym-delete]");
            if (edit) await editSynonym(edit.dataset.synonymEdit, edit.dataset.value);
            if (del) await deleteSynonym(del.dataset.synonymDelete);
        });
        window.addEventListener("admin:ready", loadSkills);
        setTimeout(() => { if (!$("#adminPageContent").hidden) loadSkills(); }, 0);
    });
})();

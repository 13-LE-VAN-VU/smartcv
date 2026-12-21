(() => {
    "use strict";
    const C = window.AdminCommon, $ = C.$;
    const endpoint = "/api/admin/skill-relationships";
    const state = { relationships: [] };

    async function loadSkills() {
        const first = await C.api("/api/admin/skills?type=HARD&status=ACTIVE&page=0&size=100");
        const all = [...(first.content || [])];
        for (let page = 1; page < (first.totalPages || 0); page++) {
            const data = await C.api(`/api/admin/skills?type=HARD&status=ACTIVE&page=${page}&size=100`);
            all.push(...(data.content || []));
        }
        const options = all.map(skill => `<option value="${skill.id}">${C.escapeHtml(skill.name)}</option>`).join("");
        $("#requiredSkillId").innerHTML = '<option value="">Chọn kỹ năng JD</option>' + options;
        $("#candidateSkillId").innerHTML = '<option value="">Chọn kỹ năng CV</option>' + options;
    }

    async function loadRelationships() {
        $("#relationshipsTable").innerHTML = '<tr><td colspan="4" class="empty-cell">Đang tải...</td></tr>';
        try {
            const all = await C.api(endpoint);
            state.relationships = all || [];
            const filter = $("#relationshipStatusFilter").value;
            const rows = state.relationships.filter(item => !filter || item.status === filter);
            $("#relationshipsTable").innerHTML = rows.length ? rows.map(item => `
                <tr>
                    <td><span class="primary-cell">${C.escapeHtml(item.requiredSkillName)}</span></td>
                    <td><span class="primary-cell">${C.escapeHtml(item.candidateSkillName)}</span></td>
                    <td>${C.badge(item.status)}</td>
                    <td><button class="btn btn-light btn-small" data-toggle="${item.id}" data-status="${item.status}" type="button">${item.status === "ACTIVE" ? "Tắt" : "Bật"}</button></td>
                </tr>`).join("") : '<tr><td colspan="4" class="empty-cell">Chưa có quan hệ kỹ năng phù hợp.</td></tr>';
        } catch (error) {
            $("#relationshipsTable").innerHTML = `<tr><td colspan="4" class="empty-cell">${C.escapeHtml(error.message || "Không tải được danh mục.")}</td></tr>`;
        }
    }

    async function saveRelationship(event) {
        event.preventDefault();
        const requiredSkillId = Number($("#requiredSkillId").value);
        const candidateSkillId = Number($("#candidateSkillId").value);
        if (!requiredSkillId || !candidateSkillId || requiredSkillId === candidateSkillId) {
            $("#relationshipFormError").textContent = "Vui lòng chọn hai kỹ năng khác nhau.";
            $("#relationshipFormError").hidden = false;
            return;
        }
        const body = {
            requiredSkillId,
            candidateSkillId,
            relationshipType: "RELATED_TO",
            rationale: "Quan hệ kỹ năng được quản trị viên xác minh.",
            priority: 100
        };
        const button = $("#saveRelationshipButton");
        C.setButtonLoading(button, true);
        try {
            await C.api(endpoint, { method: "POST", body });
            $("#relationshipModal").close();
            C.showToast("Đã thêm quan hệ kỹ năng.");
            await loadRelationships();
        } catch (error) {
            $("#relationshipFormError").textContent = error.message || "Không thể lưu quan hệ.";
            $("#relationshipFormError").hidden = false;
        } finally {
            C.setButtonLoading(button, false);
        }
    }

    async function toggleStatus(id, current) {
        const next = current === "ACTIVE" ? "INACTIVE" : "ACTIVE";
        if (!confirm(`Xác nhận ${next === "ACTIVE" ? "bật" : "tắt"} quan hệ này?`)) return;
        try {
            await C.api(`${endpoint}/${id}/status`, { method: "PATCH", body: { status: next } });
            C.showToast("Đã cập nhật trạng thái.");
            await loadRelationships();
        } catch (error) {
            C.showToast(error.message || "Không thể cập nhật trạng thái.", "error");
        }
    }

    document.addEventListener("DOMContentLoaded", () => {
        $("#createRelationshipButton").addEventListener("click", () => {
            $("#relationshipForm").reset();
            $("#relationshipFormError").hidden = true;
            $("#relationshipModal").showModal();
        });
        $("#relationshipForm").addEventListener("submit", saveRelationship);
        $("#reloadRelationships").addEventListener("click", loadRelationships);
        $("#relationshipStatusFilter").addEventListener("change", loadRelationships);
        document.querySelectorAll("[data-close]").forEach(button =>
            button.addEventListener("click", () => $("#" + button.dataset.close).close()));
        $("#relationshipsTable").addEventListener("click", async event => {
            const toggle = event.target.closest("[data-toggle]");
            if (toggle) await toggleStatus(toggle.dataset.toggle, toggle.dataset.status);
        });
        window.addEventListener("admin:ready", async () => {
            try { await loadSkills(); await loadRelationships(); }
            catch (error) { C.showToast(error.message || "Không tải được dữ liệu quản trị.", "error"); }
        });
        if (!$("#adminPageContent").hidden) {
            loadSkills().then(loadRelationships).catch(error => C.showToast(error.message || "Không tải được dữ liệu.", "error"));
        }
    });
})();
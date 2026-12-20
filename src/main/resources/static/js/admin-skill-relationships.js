(() => {
    "use strict";
    const C = window.AdminCommon, $ = C.$;
    const endpoint = "/api/admin/skill-relationships";
    const state = { skills: [], relationships: [], editingId: null };

    async function loadSkills() {
        const first = await C.api("/api/admin/skills?type=HARD&status=ACTIVE&page=0&size=100");
        const all = [...(first.content || [])];
        for (let page = 1; page < (first.totalPages || 0); page++) {
            const data = await C.api(`/api/admin/skills?type=HARD&status=ACTIVE&page=${page}&size=100`);
            all.push(...(data.content || []));
        }
        state.skills = all;
        const options = all.map(skill => `<option value="${skill.id}">${C.escapeHtml(skill.name)} (#${skill.id})</option>`).join("");
        $("#requiredSkillId").innerHTML = '<option value="">Chọn kỹ năng JD</option>' + options;
        $("#candidateSkillId").innerHTML = '<option value="">Chọn kỹ năng CV</option>' + options;
    }

    async function loadRelationships() {
        $("#relationshipsTable").innerHTML = '<tr><td colspan="7" class="empty-cell">Đang tải...</td></tr>';
        try {
            const all = await C.api(endpoint);
            state.relationships = all || [];
            const filter = $("#relationshipStatusFilter").value;
            const rows = state.relationships.filter(item => !filter || item.status === filter);
            $("#relationshipsTable").innerHTML = rows.length ? rows.map(item => `
                <tr>
                    <td><span class="primary-cell">${C.escapeHtml(item.requiredSkillName)}</span><span class="secondary-cell">#${item.requiredSkillId}</span></td>
                    <td><span class="primary-cell">${C.escapeHtml(item.candidateSkillName)}</span><span class="secondary-cell">#${item.candidateSkillId}</span></td>
                    <td>${C.escapeHtml(item.relationshipType)}</td>
                    <td>${C.escapeHtml(item.rationale)}</td>
                    <td>${item.priority}</td>
                    <td>${C.badge(item.status)}</td>
                    <td><div class="table-actions">
                        <button class="btn btn-light btn-small" data-edit="${item.id}" type="button">Sửa</button>
                        <button class="btn btn-light btn-small" data-toggle="${item.id}" data-status="${item.status}" type="button">${item.status === "ACTIVE" ? "Ngừng dùng" : "Kích hoạt"}</button>
                        <button class="btn btn-danger btn-small" data-delete="${item.id}" type="button">Xóa</button>
                    </div></td>
                </tr>`).join("") : '<tr><td colspan="7" class="empty-cell">Chưa có quan hệ kỹ năng phù hợp.</td></tr>';
        } catch (error) {
            $("#relationshipsTable").innerHTML = `<tr><td colspan="7" class="empty-cell">${C.escapeHtml(error.message || "Không tải được danh mục.")}</td></tr>`;
        }
    }

    function openModal(item = null) {
        state.editingId = item?.id ?? null;
        $("#relationshipModalTitle").textContent = item ? "Cập nhật quan hệ kỹ năng" : "Thêm quan hệ kỹ năng";
        $("#requiredSkillId").value = item?.requiredSkillId || "";
        $("#candidateSkillId").value = item?.candidateSkillId || "";
        $("#requiredSkillId").disabled = Boolean(item);
        $("#candidateSkillId").disabled = Boolean(item);
        $("#relationshipType").value = item?.relationshipType || "RELATED_TO";
        $("#relationshipRationale").value = item?.rationale || "";
        $("#relationshipPriority").value = item?.priority ?? 100;
        $("#relationshipFormError").hidden = true;
        $("#relationshipModal").showModal();
    }

    async function saveRelationship(event) {
        event.preventDefault();
        const body = {
            requiredSkillId: Number($("#requiredSkillId").value),
            candidateSkillId: Number($("#candidateSkillId").value),
            relationshipType: $("#relationshipType").value.trim(),
            rationale: $("#relationshipRationale").value.trim(),
            priority: Number($("#relationshipPriority").value)
        };
        if (!body.requiredSkillId || !body.candidateSkillId || body.requiredSkillId === body.candidateSkillId
            || !body.relationshipType || !body.rationale || !Number.isInteger(body.priority) || body.priority < 1) {
            $("#relationshipFormError").textContent = "Kiểm tra các trường bắt buộc. Hai kỹ năng phải khác nhau và độ ưu tiên phải là số nguyên dương.";
            $("#relationshipFormError").hidden = false;
            return;
        }
        const button = $("#saveRelationshipButton");
        C.setButtonLoading(button, true);
        try {
            await C.api(state.editingId ? `${endpoint}/${state.editingId}` : endpoint, {
                method: state.editingId ? "PUT" : "POST", body
            });
            $("#relationshipModal").close();
            C.showToast(state.editingId ? "Đã cập nhật quan hệ." : "Đã thêm quan hệ.");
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
        if (!confirm(`Xác nhận chuyển quan hệ sang ${next}?`)) return;
        try {
            await C.api(`${endpoint}/${id}/status`, { method: "PATCH", body: { status: next } });
            C.showToast("Đã cập nhật trạng thái.");
            await loadRelationships();
        } catch (error) { C.showToast(error.message || "Không thể cập nhật trạng thái.", "error"); }
    }

    async function deleteRelationship(id) {
        if (!confirm("Xóa vĩnh viễn quan hệ kỹ năng này?")) return;
        try {
            await C.api(`${endpoint}/${id}`, { method: "DELETE" });
            C.showToast("Đã xóa quan hệ.");
            await loadRelationships();
        } catch (error) { C.showToast(error.message || "Không thể xóa quan hệ.", "error"); }
    }

    document.addEventListener("DOMContentLoaded", () => {
        $("#createRelationshipButton").addEventListener("click", () => openModal());
        $("#relationshipForm").addEventListener("submit", saveRelationship);
        $("#reloadRelationships").addEventListener("click", loadRelationships);
        $("#relationshipStatusFilter").addEventListener("change", loadRelationships);
        document.querySelectorAll("[data-close]").forEach(button =>
            button.addEventListener("click", () => $("#" + button.dataset.close).close()));
        $("#relationshipsTable").addEventListener("click", async event => {
            const edit = event.target.closest("[data-edit]");
            const toggle = event.target.closest("[data-toggle]");
            const del = event.target.closest("[data-delete]");
            if (edit) {
                const item = state.relationships.find(row => String(row.id) === edit.dataset.edit);
                if (item) openModal(item);
            }
            if (toggle) await toggleStatus(toggle.dataset.toggle, toggle.dataset.status);
            if (del) await deleteRelationship(del.dataset.delete);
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

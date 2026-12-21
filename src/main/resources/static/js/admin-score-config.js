(() => {
    "use strict";
    const C = window.AdminCommon, $ = C.$;
    const formatDate = value => {
        if (!value) return "—";
        const date = new Date(value);
        return Number.isNaN(date.getTime()) ? "—" : date.toLocaleString("vi-VN");
    };
    async function loadScoreConfig() {
        const error = $("#scoreConfigError");
        error.hidden = true;
        try {
            const config = await C.api("/api/admin/score-config");
            $("#hardSkillWeight").textContent = `${config.hardSkillWeight}%`;
            $("#relatedSkillWeight").textContent = `${config.relatedSkillWeight}%`;
            $("#softSkillWeight").textContent = `${config.softSkillWeight}%`;
            $("#atsWeight").textContent = `${config.atsWeight}%`;
            $("#scoreVersion").textContent = config.version;
            $("#scoreStatus").textContent = config.status;
            $("#scoreCreatedAt").textContent = formatDate(config.createdAt);
            $("#scoreActivatedAt").textContent = formatDate(config.activatedAt);
            const total = Number(config.hardSkillWeight) + Number(config.relatedSkillWeight)
                + Number(config.softSkillWeight) + Number(config.atsWeight);
            $("#scoreTotal").textContent = `${total.toFixed(2)}%`;
        } catch (exception) {
            error.textContent = exception.message || "Không thể tải cấu hình trọng số.";
            error.hidden = false;
        }
    }
    document.addEventListener("DOMContentLoaded", () => {
        window.addEventListener("admin:ready", loadScoreConfig);
        if (!$("#adminPageContent").hidden) loadScoreConfig();
    });
})();
(() => {
    "use strict";
    const C = window.AdminCommon;
    const $ = C.$;
    const number = value => new Intl.NumberFormat("vi-VN").format(Number(value || 0));

    async function loadDashboard() {
        $("#activityChart").innerHTML = '<p class="inline-note">Đang tải dữ liệu...</p>';
        $("#runStats").innerHTML = '<p class="inline-note">Đang tải dữ liệu...</p>';
        try {
            const [summary, runs, activity] = await Promise.all([
                C.api("/api/admin/dashboard/summary"),
                C.api("/api/admin/dashboard/discovery-runs"),
                C.api("/api/admin/dashboard/activity")
            ]);
            $("#totalSkills").textContent = number(summary.totalSkills);
            $("#hardSkills").textContent = number(summary.hardSkills);
            $("#softSkills").textContent = number(summary.softSkills);
            $("#pendingSuggestions").textContent = number(summary.pendingSuggestions);
            $("#totalRuns").textContent = number(runs.totalRuns);
            $("#catalogStats").innerHTML = [
                ["ACTIVE",summary.activeSkills], ["INACTIVE",summary.inactiveSkills],
                ["Đã APPROVE",summary.approvedSuggestions], ["Đã REJECT / MERGE",Number(summary.rejectedSuggestions||0)+Number(summary.mergedSuggestions||0)]
            ].map(([label,value]) => `<div class="metric-card"><div class="metric-label">${C.escapeHtml(label)}</div><div class="metric-value" style="font-size:23px">${number(value)}</div></div>`).join("");
            renderRuns(runs);
            renderActivity(activity);
        } catch (error) {
            C.showToast(error.message || "Không thể tải Dashboard.", "error");
            $("#activityChart").innerHTML = `<div class="alert">${C.escapeHtml(error.message || "Không thể tải dữ liệu hoạt động.")}</div>`;
        }
    }

    function renderRuns(runs) {
        const items = [["Pending",runs.pending,"badge-amber"],["Completed",runs.completed,"badge-green"],["Failed",runs.failed,"badge-red"],["Skipped",runs.skipped,"badge-blue"]];
        $("#runStats").innerHTML = items.map(([label,value,cls]) => `<div style="display:flex;align-items:center;justify-content:space-between;padding:10px 0;border-bottom:1px solid #E8E6DE"><span style="font-size:12px">${label}</span><span class="badge ${cls}">${number(value)}</span></div>`).join("");
    }

    function renderActivity(data) {
        $("#activityRange").textContent = `${C.formatDate(data.from)} – ${C.formatDate(data.to)}`;
        const rows = (data.activities || []).slice(-14);
        if (!rows.length) { $("#activityChart").innerHTML = '<p class="empty-cell">Chưa có dữ liệu hoạt động.</p>'; return; }
        const max = Math.max(1, ...rows.map(row => Number(row.total || 0)));
        $("#activityChart").innerHTML = rows.map(row => {
            const a = Number(row.approveCount || 0), r = Number(row.rejectCount || 0), m = Number(row.mergeCount || 0), total = Number(row.total || 0);
            const width = value => `${(value / max) * 100}%`;
            return `<div class="chart-row"><span class="chart-date">${C.formatDate(row.date)}</span><div class="chart-track" title="Approve ${a}, Reject ${r}, Merge ${m}"><i class="chart-segment chart-approve" style="width:${width(a)}"></i><i class="chart-segment chart-reject" style="width:${width(r)}"></i><i class="chart-segment chart-merge" style="width:${width(m)}"></i></div><strong class="chart-total">${total}</strong></div>`;
        }).join("");
    }

    document.addEventListener("DOMContentLoaded", () => {
        $("#refreshDashboard")?.addEventListener("click", loadDashboard);
        window.addEventListener("admin:ready", loadDashboard);
        if (window.AdminCommon) setTimeout(() => { if (!$("#adminPageContent").hidden) loadDashboard(); }, 0);
    });
})();

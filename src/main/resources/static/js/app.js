(() => {
    "use strict";

    const state = {
        user: null,
        currentView: null,
        studentProfile: null,
        jobs: [],
        applications: [],
        companies: [],
        adminJobs: [],
        adminStudents: [],
        adminApplications: []
    };

    const STUDENT_NAV = [
        { id: "student-dashboard", label: "Dashboard", icon: "&#9635;", title: "Student Dashboard", subtitle: "Placement readiness, offers, and recommended drives" },
        { id: "student-jobs", label: "Job Listings", icon: "&#128188;", title: "Campus Job Listings", subtitle: "Explore open roles and check your eligibility" },
        { id: "student-applications", label: "My Applications", icon: "&#128203;", title: "Application Tracking", subtitle: "Track status updates, interviews, and coordinator remarks" },
        { id: "student-profile", label: "Profile & Resume", icon: "&#128100;", title: "Student Profile & Resume", subtitle: "Manage personal details, skills, links, and resume" },
        { id: "student-academics", label: "Academic Details", icon: "&#127891;", title: "Academic Details", subtitle: "Keep your 10th, 12th, CGPA, and backlog records updated" }
    ];

    const ADMIN_NAV = [
        { id: "admin-dashboard", label: "Dashboard", icon: "&#9635;", title: "Admin Dashboard", subtitle: "Campus placement KPIs and live activity" },
        { id: "admin-companies", label: "Companies", icon: "&#127970;", title: "Company Management", subtitle: "Add, update, and manage recruiting partners" },
        { id: "admin-jobs", label: "Job Listings", icon: "&#128188;", title: "Job Listings Management", subtitle: "Post drives, set eligibility criteria, and manage openings" },
        { id: "admin-applications", label: "Applications", icon: "&#128203;", title: "Applications Review", subtitle: "Shortlist candidates, schedule interviews, and record selections" },
        { id: "admin-students", label: "Students", icon: "&#127891;", title: "Students Directory", subtitle: "View student profiles, CGPA, resumes, and placement status" },
        { id: "admin-reports", label: "Placement Reports", icon: "&#128202;", title: "Placement Reports & Statistics", subtitle: "Department analytics, company hiring metrics, and CSV export" }
    ];

    const DEPARTMENTS = [
        "Computer Science",
        "Information Technology",
        "Electronics",
        "Mechanical",
        "Civil",
        "Electrical"
    ];

    const $ = (sel) => document.querySelector(sel);
    const $$ = (sel) => Array.from(document.querySelectorAll(sel));

    function escapeHtml(val) {
        if (val === null || val === undefined) return "";
        return String(val)
            .replace(/&/g, "&amp;")
            .replace(/</g, "&lt;")
            .replace(/>/g, "&gt;")
            .replace(/"/g, "&quot;")
            .replace(/'/g, "&#39;");
    }

    function showToast(message, type = "info") {
        const container = $("#toast-container");
        const el = document.createElement("div");
        el.className = `toast ${type}`;
        el.textContent = message;
        container.appendChild(el);
        setTimeout(() => el.remove(), 4000);
    }

    async function api(url, options = {}) {
        const config = {
            credentials: "same-origin",
            headers: { ...(options.headers || {}) },
            ...options
        };
        if (config.body && !(config.body instanceof FormData) && !config.headers["Content-Type"]) {
            config.headers["Content-Type"] = "application/json";
        }
        const res = await fetch(url, config);
        const contentType = res.headers.get("content-type") || "";
        let data = null;
        if (contentType.includes("application/json")) {
            data = await res.json();
        } else if (!res.ok) {
            data = { message: await res.text() };
        }

        if (!res.ok) {
            if (res.status === 401 && state.user) {
                state.user = null;
                renderAuthShell();
            }
            const msg = data?.message || `Request failed (${res.status})`;
            const err = new Error(msg);
            err.status = res.status;
            err.fieldErrors = data?.errors || null;
            throw err;
        }
        return data;
    }

    function openModal(title, htmlContent) {
        $("#modal-title").textContent = title;
        $("#modal-body").innerHTML = htmlContent;
        $("#modal-backdrop").classList.remove("hidden");
    }

    function closeModal() {
        $("#modal-backdrop").classList.add("hidden");
        $("#modal-body").innerHTML = "";
    }

    function formatDate(dateStr) {
        if (!dateStr) return "—";
        const d = new Date(dateStr);
        if (Number.isNaN(d.getTime())) return escapeHtml(dateStr);
        return d.toLocaleDateString(undefined, { year: "numeric", month: "short", day: "numeric" });
    }

    function formatDateTime(dtStr) {
        if (!dtStr) return "—";
        const d = new Date(dtStr);
        if (Number.isNaN(d.getTime())) return escapeHtml(dtStr);
        return d.toLocaleString(undefined, {
            year: "numeric", month: "short", day: "numeric",
            hour: "2-digit", minute: "2-digit"
        });
    }

    function formatBytes(bytes) {
        if (!bytes) return "0 KB";
        if (bytes < 1024) return `${bytes} B`;
        if (bytes < 1024 * 1024) return `${(bytes / 1024).toFixed(1)} KB`;
        return `${(bytes / (1024 * 1024)).toFixed(2)} MB`;
    }

    function statusBadge(status) {
        const map = {
            APPLIED: ["Applied", "badge-neutral"],
            UNDER_REVIEW: ["Under Review", "badge-info"],
            SHORTLISTED: ["Shortlisted", "badge-primary"],
            INTERVIEW_SCHEDULED: ["Interview Scheduled", "badge-warning"],
            SELECTED: ["Selected", "badge-success"],
            REJECTED: ["Rejected", "badge-danger"],
            WITHDRAWN: ["Withdrawn", "badge-neutral"],
            OPEN: ["Open", "badge-success"],
            CLOSED: ["Closed", "badge-neutral"],
            FULL_TIME: ["Full-Time", "badge-primary"],
            INTERNSHIP: ["Internship", "badge-info"],
            PPO: ["PPO", "badge-warning"]
        };
        const [label, cls] = map[status] || [status, "badge-neutral"];
        return `<span class="badge ${cls}">${escapeHtml(label)}</span>`;
    }

    /* ================= AUTHENTICATION ================= */
    function initAuthEvents() {
        $$(".auth-tab").forEach((btn) => {
            btn.addEventListener("click", () => switchAuthTab(btn.dataset.authTab));
        });

        $("#fill-student-demo").addEventListener("click", () => {
            switchAuthTab("student-login");
            $("#student-login-email").value = "aarav@student.edu";
            $("#student-login-password").value = "Student@123";
        });

        $("#fill-admin-demo").addEventListener("click", () => {
            switchAuthTab("admin-login");
            $("#admin-login-email").value = "admin@placement.edu";
            $("#admin-login-password").value = "Admin@123";
        });

        $("#student-login-form").addEventListener("submit", async (e) => {
            e.preventDefault();
            hideAuthError();
            try {
                const user = await api("/api/auth/login", {
                    method: "POST",
                    body: JSON.stringify({
                        email: $("#student-login-email").value,
                        password: $("#student-login-password").value,
                        expectedRole: "STUDENT"
                    })
                });
                onAuthenticated(user);
            } catch (err) {
                showAuthError(err.message);
            }
        });

        $("#admin-login-form").addEventListener("submit", async (e) => {
            e.preventDefault();
            hideAuthError();
            try {
                const user = await api("/api/auth/login", {
                    method: "POST",
                    body: JSON.stringify({
                        email: $("#admin-login-email").value,
                        password: $("#admin-login-password").value,
                        expectedRole: "ADMIN"
                    })
                });
                onAuthenticated(user);
            } catch (err) {
                showAuthError(err.message);
            }
        });

        $("#student-register-form").addEventListener("submit", async (e) => {
            e.preventDefault();
            hideAuthError();
            try {
                const user = await api("/api/auth/register", {
                    method: "POST",
                    body: JSON.stringify({
                        fullName: $("#reg-fullname").value,
                        rollNumber: $("#reg-roll").value,
                        email: $("#reg-email").value,
                        department: $("#reg-department").value,
                        graduationYear: Number($("#reg-grad-year").value),
                        phone: $("#reg-phone").value || null,
                        password: $("#reg-password").value
                    })
                });
                showToast("Account created! Welcome to PlaceTrack.", "success");
                onAuthenticated(user);
            } catch (err) {
                showAuthError(err.message);
            }
        });
    }

    function switchAuthTab(tabId) {
        hideAuthError();
        $$(".auth-tab").forEach((t) => t.classList.toggle("active", t.dataset.authTab === tabId));
        $$(".auth-form").forEach((f) => f.classList.remove("active"));
        $(`#${tabId}-form`).classList.add("active");
    }

    function showAuthError(msg) {
        const banner = $("#auth-error-banner");
        banner.textContent = msg;
        banner.classList.remove("hidden");
    }

    function hideAuthError() {
        $("#auth-error-banner").classList.add("hidden");
    }

    function renderAuthShell() {
        $("#auth-view").classList.remove("hidden");
        $("#app-view").classList.add("hidden");
    }

    function onAuthenticated(user) {
        state.user = user;
        $("#auth-view").classList.add("hidden");
        $("#app-view").classList.remove("hidden");

        $("#user-fullname").textContent = user.fullName;
        $("#user-email").textContent = user.email;
        $("#user-avatar").textContent = (user.fullName || "U").trim().charAt(0).toUpperCase();
        $("#sidebar-role-badge").textContent = user.role === "ADMIN" ? "Admin Coordinator" : "Student Portal";

        const navItems = user.role === "ADMIN" ? ADMIN_NAV : STUDENT_NAV;
        $("#sidebar-nav").innerHTML = navItems.map((item) => `
            <button type="button" class="nav-item" data-view="${item.id}">
                <span class="nav-icon">${item.icon}</span>
                <span>${item.label}</span>
            </button>
        `).join("");

        $$(".nav-item").forEach((btn) => {
            btn.addEventListener("click", () => {
                navigate(btn.dataset.view);
                closeMobileSidebar();
            });
        });

        navigate(navItems[0].id);
    }

    function navigate(viewId) {
        state.currentView = viewId;
        const navList = state.user.role === "ADMIN" ? ADMIN_NAV : STUDENT_NAV;
        const meta = navList.find((i) => i.id === viewId) || navList[0];

        $$(".nav-item").forEach((b) => b.classList.toggle("active", b.dataset.view === viewId));
        $("#page-title").textContent = meta.title;
        $("#page-subtitle").textContent = meta.subtitle;
        $("#topbar-actions").innerHTML = "";
        $("#main-content").innerHTML = `<div class="card"><p>Loading...</p></div>`;

        switch (viewId) {
            case "student-dashboard": return renderStudentDashboard();
            case "student-jobs": return renderStudentJobs();
            case "student-applications": return renderStudentApplications();
            case "student-profile": return renderStudentProfile();
            case "student-academics": return renderStudentAcademics();
            case "admin-dashboard": return renderAdminDashboard();
            case "admin-companies": return renderAdminCompanies();
            case "admin-jobs": return renderAdminJobs();
            case "admin-applications": return renderAdminApplications();
            case "admin-students": return renderAdminStudents();
            case "admin-reports": return renderAdminReports();
        }
    }

    /* ================= STUDENT VIEWS ================= */
    async function renderStudentDashboard() {
        try {
            const d = await api("/api/student/dashboard");
            const container = $("#main-content");

            const offerHtml = d.placed ? `
                <div class="offer-banner">
                    <div>
                        <h3>Congratulations! You are Placed at ${escapeHtml(d.placedCompany)}</h3>
                        <p>Role: ${escapeHtml(d.placedRole)} &bull; Package: ${d.placedPackageLpa.toFixed(2)} LPA</p>
                    </div>
                    <span class="badge badge-success" style="background:#fff;color:#065f46;font-size:0.85rem;">Offer Confirmed</span>
                </div>
            ` : "";

            container.innerHTML = `
                ${offerHtml}
                <div class="kpi-grid">
                    <div class="kpi-card">
                        <span class="kpi-label">Current CGPA</span>
                        <span class="kpi-value">${d.cgpa != null ? d.cgpa.toFixed(2) : "—"}</span>
                        <span class="kpi-sub">Active Backlogs: ${d.activeBacklogs ?? 0}</span>
                    </div>
                    <div class="kpi-card">
                        <span class="kpi-label">Eligible Open Drives</span>
                        <span class="kpi-value">${d.eligibleJobsCount}</span>
                        <span class="kpi-sub">Out of ${d.openJobsCount} open jobs</span>
                    </div>
                    <div class="kpi-card">
                        <span class="kpi-label">Applications Sent</span>
                        <span class="kpi-value">${d.totalApplications}</span>
                        <span class="kpi-sub">Shortlisted / Interviews: ${d.shortlistedOrInterviewCount}</span>
                    </div>
                    <div class="kpi-card">
                        <span class="kpi-label">Profile Completion</span>
                        <span class="kpi-value">${d.profileCompletion}%</span>
                        <div class="progress-track" style="margin-top:0.35rem;">
                            <div class="progress-fill" style="width:${d.profileCompletion}%"></div>
                        </div>
                    </div>
                </div>

                <div class="grid-2">
                    <div class="card">
                        <div class="card-header">
                            <h2 class="card-title">Recommended Eligible Jobs</h2>
                            <button type="button" class="btn btn-secondary btn-sm" id="dash-browse-jobs">View All Jobs</button>
                        </div>
                        ${d.recommendedJobs.length === 0 ? `
                            <div class="empty-state">
                                <h3>No new eligible jobs right now</h3>
                                <p>Update your academic details or check back soon for new drives.</p>
                            </div>
                        ` : `
                            <div class="bar-list">
                                ${d.recommendedJobs.map((job) => `
                                    <div style="border:1px solid var(--border);border-radius:10px;padding:0.9rem;display:flex;justify-content:space-between;align-items:center;gap:0.75rem;flex-wrap:wrap;">
                                        <div>
                                            <div class="job-company">${escapeHtml(job.companyName)}</div>
                                            <div style="font-weight:700;">${escapeHtml(job.title)}</div>
                                            <div style="font-size:0.8rem;color:var(--text-muted);">${escapeHtml(job.salaryDisplay)} &bull; ${escapeHtml(job.location)} &bull; Deadline ${formatDate(job.applicationDeadline)}</div>
                                        </div>
                                        <button type="button" class="btn btn-primary btn-sm quick-apply-btn" data-job-id="${job.id}">Apply</button>
                                    </div>
                                `).join("")}
                            </div>
                        `}
                    </div>

                    <div class="card">
                        <div class="card-header">
                            <h2 class="card-title">Recent Applications</h2>
                            <button type="button" class="btn btn-secondary btn-sm" id="dash-view-apps">Track All</button>
                        </div>
                        ${d.recentApplications.length === 0 ? `
                            <div class="empty-state">
                                <h3>No applications yet</h3>
                                <p>Browse open job drives and submit your first application.</p>
                            </div>
                        ` : `
                            <div class="table-wrap">
                                <table>
                                    <thead>
                                        <tr><th>Company &amp; Role</th><th>Status</th><th>Applied</th></tr>
                                    </thead>
                                    <tbody>
                                        ${d.recentApplications.map((a) => `
                                            <tr>
                                                <td>
                                                    <strong>${escapeHtml(a.jobTitle)}</strong>
                                                    <div style="font-size:0.78rem;color:var(--text-light);">${escapeHtml(a.companyName)}</div>
                                                </td>
                                                <td>${statusBadge(a.status)}</td>
                                                <td>${formatDate(a.appliedAt)}</td>
                                            </tr>
                                        `).join("")}
                                    </tbody>
                                </table>
                            </div>
                        `}
                    </div>
                </div>
            `;

            $("#dash-browse-jobs")?.addEventListener("click", () => navigate("student-jobs"));
            $("#dash-view-apps")?.addEventListener("click", () => navigate("student-applications"));
            $$(".quick-apply-btn").forEach((btn) => {
                btn.addEventListener("click", async () => {
                    const job = await api(`/api/jobs/${btn.dataset.jobId}`);
                    openApplyModal(job, () => renderStudentDashboard());
                });
            });
        } catch (err) {
            $("#main-content").innerHTML = `<div class="alert alert-error">${escapeHtml(err.message)}</div>`;
        }
    }

    async function renderStudentJobs() {
        const container = $("#main-content");
        container.innerHTML = `
            <div class="filter-bar">
                <input type="search" id="job-search" class="search-input" placeholder="Search by role, company, location, or skill...">
                <select id="job-type-filter">
                    <option value="">All Role Types</option>
                    <option value="FULL_TIME">Full-Time</option>
                    <option value="INTERNSHIP">Internship</option>
                    <option value="PPO">PPO</option>
                </select>
                <label class="checkbox-inline">
                    <input type="checkbox" id="job-eligible-only">
                    <span>Eligible for me only</span>
                </label>
            </div>
            <div id="jobs-list-wrap"></div>
        `;

        const loadJobs = async () => {
            const q = encodeURIComponent($("#job-search").value.trim());
            const type = $("#job-type-filter").value;
            const eligibleOnly = $("#job-eligible-only").checked;
            let url = `/api/jobs?eligibleOnly=${eligibleOnly}`;
            if (q) url += `&q=${q}`;
            if (type) url += `&roleType=${type}`;

            const jobs = await api(url);
            state.jobs = jobs;
            const wrap = $("#jobs-list-wrap");
            if (jobs.length === 0) {
                wrap.innerHTML = `<div class="card empty-state"><h3>No matching job listings</h3><p>Try clearing filters or unchecking "Eligible for me only".</p></div>`;
                return;
            }
            wrap.innerHTML = `<div class="jobs-grid">${jobs.map(renderJobCard).join("")}</div>`;

            $$(".view-job-btn").forEach((btn) => {
                btn.addEventListener("click", () => {
                    const job = state.jobs.find((j) => j.id === Number(btn.dataset.id));
                    openJobDetailsModal(job, loadJobs);
                });
            });
            $$(".apply-job-btn").forEach((btn) => {
                btn.addEventListener("click", () => {
                    const job = state.jobs.find((j) => j.id === Number(btn.dataset.id));
                    openApplyModal(job, loadJobs);
                });
            });
        };

        $("#job-search").addEventListener("input", loadJobs);
        $("#job-type-filter").addEventListener("change", loadJobs);
        $("#job-eligible-only").addEventListener("change", loadJobs);
        await loadJobs();
    }

    function renderJobCard(job) {
        const skills = (job.requiredSkills || "").split(",").map((s) => s.trim()).filter(Boolean).slice(0, 4);
        let actionBtn = "";
        if (job.alreadyApplied) {
            actionBtn = statusBadge(job.applicationStatus);
        } else if (job.eligible) {
            actionBtn = `<button type="button" class="btn btn-primary btn-sm apply-job-btn" data-id="${job.id}">Apply Now</button>`;
        } else {
            actionBtn = `<span class="badge badge-danger" title="${escapeHtml(job.eligibilityMessage)}">Not Eligible</span>`;
        }

        return `
            <div class="job-card">
                <div>
                    <div class="job-card-top">
                        <div>
                            <div class="job-company">${escapeHtml(job.companyName)} &bull; ${escapeHtml(job.companyIndustry)}</div>
                            <h3 class="job-title">${escapeHtml(job.title)}</h3>
                        </div>
                        <div style="display:flex;flex-direction:column;align-items:flex-end;gap:0.3rem;">
                            ${statusBadge(job.roleType)}
                            ${statusBadge(job.status)}
                        </div>
                    </div>
                    <div class="job-meta-list" style="margin-top:0.75rem;">
                        <span><strong>Package:</strong> ${escapeHtml(job.salaryDisplay)}</span>
                        <span><strong>Location:</strong> ${escapeHtml(job.location)}</span>
                        <span><strong>Min CGPA:</strong> ${job.minCgpa.toFixed(1)}</span>
                        <span><strong>Deadline:</strong> ${formatDate(job.applicationDeadline)}</span>
                    </div>
                    ${!job.eligible && !job.alreadyApplied ? `<div class="alert alert-error" style="margin-top:0.75rem;margin-bottom:0;padding:0.45rem 0.7rem;font-size:0.78rem;">${escapeHtml(job.eligibilityMessage)}</div>` : ""}
                    ${skills.length ? `<div class="skill-tags" style="margin-top:0.75rem;">${skills.map((s) => `<span class="skill-tag">${escapeHtml(s)}</span>`).join("")}</div>` : ""}
                </div>
                <div class="job-card-footer">
                    <button type="button" class="btn btn-secondary btn-sm view-job-btn" data-id="${job.id}">View Details</button>
                    ${actionBtn}
                </div>
            </div>
        `;
    }

    function openJobDetailsModal(job, onApplied) {
        openModal(`${job.title} — ${job.companyName}`, `
            <div style="display:flex;gap:0.5rem;flex-wrap:wrap;margin-bottom:1rem;">
                ${statusBadge(job.roleType)}
                ${statusBadge(job.status)}
                ${job.eligible ? `<span class="badge badge-success">You are Eligible</span>` : `<span class="badge badge-danger">${escapeHtml(job.eligibilityMessage)}</span>`}
            </div>
            <div class="form-grid-2" style="margin-bottom:1rem;font-size:0.88rem;">
                <div><strong>Package:</strong> ${escapeHtml(job.salaryDisplay)}</div>
                <div><strong>Location:</strong> ${escapeHtml(job.location)}</div>
                <div><strong>Min CGPA:</strong> ${job.minCgpa.toFixed(2)}</div>
                <div><strong>Max Active Backlogs:</strong> ${job.maxActiveBacklogs}</div>
                <div><strong>Openings:</strong> ${job.openings}</div>
                <div><strong>Deadline:</strong> ${formatDate(job.applicationDeadline)}</div>
            </div>
            <div style="margin-bottom:1rem;">
                <strong>Eligible Departments:</strong>
                <div style="color:var(--text-muted);font-size:0.88rem;margin-top:0.2rem;">${escapeHtml(job.eligibleDepartments)}</div>
            </div>
            ${job.requiredSkills ? `
                <div style="margin-bottom:1rem;">
                    <strong>Required Skills:</strong>
                    <div style="color:var(--text-muted);font-size:0.88rem;margin-top:0.2rem;">${escapeHtml(job.requiredSkills)}</div>
                </div>
            ` : ""}
            <div style="margin-bottom:1.25rem;">
                <strong>Job Description:</strong>
                <p style="color:var(--text-muted);font-size:0.9rem;margin-top:0.25rem;white-space:pre-line;">${escapeHtml(job.description)}</p>
            </div>
            <div style="display:flex;justify-content:flex-end;gap:0.65rem;">
                <button type="button" class="btn btn-secondary" id="modal-cancel-btn">Close</button>
                ${!job.alreadyApplied && job.eligible ? `<button type="button" class="btn btn-primary" id="modal-proceed-apply">Apply Now</button>` : ""}
            </div>
        `);
        $("#modal-cancel-btn").addEventListener("click", closeModal);
        $("#modal-proceed-apply")?.addEventListener("click", () => openApplyModal(job, onApplied));
    }

    function openApplyModal(job, onSuccess) {
        openModal(`Apply for ${job.title}`, `
            <p style="font-size:0.9rem;color:var(--text-muted);margin-bottom:1rem;">
                Applying to <strong>${escapeHtml(job.companyName)}</strong> (${escapeHtml(job.salaryDisplay)})
            </p>
            <form id="apply-form">
                <div class="form-group">
                    <label for="apply-cover-note">Cover Note / Why should we hire you? (Optional)</label>
                    <textarea id="apply-cover-note" rows="4" maxlength="1500" placeholder="Highlight relevant projects, internships, or skills..."></textarea>
                </div>
                <div style="display:flex;justify-content:flex-end;gap:0.6rem;">
                    <button type="button" class="btn btn-secondary" id="apply-cancel-btn">Cancel</button>
                    <button type="submit" class="btn btn-primary">Submit Application</button>
                </div>
            </form>
        `);
        $("#apply-cancel-btn").addEventListener("click", closeModal);
        $("#apply-form").addEventListener("submit", async (e) => {
            e.preventDefault();
            try {
                await api("/api/applications", {
                    method: "POST",
                    body: JSON.stringify({
                        jobId: job.id,
                        coverNote: $("#apply-cover-note").value
                    })
                });
                closeModal();
                showToast("Application submitted successfully!", "success");
                if (onSuccess) onSuccess();
            } catch (err) {
                showToast(err.message, "error");
            }
        });
    }

    async function renderStudentApplications() {
        try {
            const apps = await api("/api/applications/my");
            state.applications = apps;
            const container = $("#main-content");

            if (apps.length === 0) {
                container.innerHTML = `
                    <div class="card empty-state">
                        <h3>No Applications Submitted Yet</h3>
                        <p>Explore open campus drives and submit an application to track your progress here.</p>
                        <button type="button" class="btn btn-primary" style="margin-top:1rem;" id="go-jobs-btn">Browse Jobs</button>
                    </div>
                `;
                $("#go-jobs-btn").addEventListener("click", () => navigate("student-jobs"));
                return;
            }

            container.innerHTML = `
                <div class="card">
                    <div class="card-header">
                        <h2 class="card-title">My Submitted Applications (${apps.length})</h2>
                    </div>
                    <div class="table-wrap">
                        <table>
                            <thead>
                                <tr>
                                    <th>Role &amp; Company</th>
                                    <th>Package</th>
                                    <th>Status</th>
                                    <th>Interview Date</th>
                                    <th>Coordinator Remarks</th>
                                    <th>Applied On</th>
                                    <th>Action</th>
                                </tr>
                            </thead>
                            <tbody>
                                ${apps.map((a) => `
                                    <tr>
                                        <td>
                                            <strong>${escapeHtml(a.jobTitle)}</strong>
                                            <div style="font-size:0.8rem;color:var(--text-light);">${escapeHtml(a.companyName)} &bull; ${escapeHtml(a.jobLocation)}</div>
                                        </td>
                                        <td>${escapeHtml(a.salaryDisplay)}</td>
                                        <td>${statusBadge(a.status)}</td>
                                        <td>${a.interviewDate ? formatDateTime(a.interviewDate) : "—"}</td>
                                        <td style="max-width:250px;">${a.adminRemarks ? escapeHtml(a.adminRemarks) : "<span style='color:var(--text-light)'>No remarks yet</span>"}</td>
                                        <td>${formatDate(a.appliedAt)}</td>
                                        <td>
                                            ${["APPLIED", "UNDER_REVIEW", "SHORTLISTED", "INTERVIEW_SCHEDULED"].includes(a.status)
                                                ? `<button type="button" class="btn btn-danger-soft btn-xs withdraw-btn" data-id="${a.id}">Withdraw</button>`
                                                : "—"}
                                        </td>
                                    </tr>
                                `).join("")}
                            </tbody>
                        </table>
                    </div>
                </div>
            `;

            $$(".withdraw-btn").forEach((btn) => {
                btn.addEventListener("click", async () => {
                    if (!confirm("Are you sure you want to withdraw this application?")) return;
                    try {
                        await api(`/api/applications/${btn.dataset.id}/withdraw`, { method: "PUT" });
                        showToast("Application withdrawn.", "info");
                        renderStudentApplications();
                    } catch (err) {
                        showToast(err.message, "error");
                    }
                });
            });
        } catch (err) {
            $("#main-content").innerHTML = `<div class="alert alert-error">${escapeHtml(err.message)}</div>`;
        }
    }

    async function renderStudentProfile() {
        try {
            const p = await api("/api/student/profile");
            state.studentProfile = p;
            const container = $("#main-content");

            container.innerHTML = `
                <div class="grid-2">
                    <div class="card">
                        <div class="card-header">
                            <h2 class="card-title">Personal &amp; Contact Information</h2>
                            <span class="badge badge-primary">${p.profileCompletion}% Complete</span>
                        </div>
                        <form id="profile-form">
                            <div class="form-grid-2">
                                <div class="form-group">
                                    <label for="prof-name">Full Name *</label>
                                    <input type="text" id="prof-name" required value="${escapeHtml(p.fullName)}">
                                </div>
                                <div class="form-group">
                                    <label for="prof-roll">Roll Number *</label>
                                    <input type="text" id="prof-roll" required value="${escapeHtml(p.rollNumber)}">
                                </div>
                            </div>
                            <div class="form-grid-2">
                                <div class="form-group">
                                    <label for="prof-dept">Department *</label>
                                    <select id="prof-dept" required>
                                        ${DEPARTMENTS.map((d) => `<option value="${d}" ${p.department === d ? "selected" : ""}>${d}</option>`).join("")}
                                    </select>
                                </div>
                                <div class="form-group">
                                    <label for="prof-grad-year">Graduation Year *</label>
                                    <input type="number" id="prof-grad-year" required min="2020" max="2035" value="${p.graduationYear ?? 2027}">
                                </div>
                            </div>
                            <div class="form-grid-3">
                                <div class="form-group">
                                    <label for="prof-phone">Phone</label>
                                    <input type="tel" id="prof-phone" value="${escapeHtml(p.phone)}">
                                </div>
                                <div class="form-group">
                                    <label for="prof-dob">Date of Birth</label>
                                    <input type="date" id="prof-dob" value="${escapeHtml(p.dateOfBirth)}">
                                </div>
                                <div class="form-group">
                                    <label for="prof-gender">Gender</label>
                                    <select id="prof-gender">
                                        <option value="">Select</option>
                                        <option value="Male" ${p.gender === "Male" ? "selected" : ""}>Male</option>
                                        <option value="Female" ${p.gender === "Female" ? "selected" : ""}>Female</option>
                                        <option value="Other" ${p.gender === "Other" ? "selected" : ""}>Other</option>
                                    </select>
                                </div>
                            </div>
                            <div class="form-group">
                                <label for="prof-address">Address</label>
                                <input type="text" id="prof-address" value="${escapeHtml(p.address)}" placeholder="City, State">
                            </div>
                            <div class="form-group">
                                <label for="prof-skills">Technical Skills (comma-separated)</label>
                                <input type="text" id="prof-skills" value="${escapeHtml(p.skills)}" placeholder="Java, Spring Boot, MySQL, JavaScript">
                            </div>
                            <div class="form-grid-3">
                                <div class="form-group">
                                    <label for="prof-linkedin">LinkedIn URL</label>
                                    <input type="url" id="prof-linkedin" value="${escapeHtml(p.linkedinUrl)}">
                                </div>
                                <div class="form-group">
                                    <label for="prof-github">GitHub URL</label>
                                    <input type="url" id="prof-github" value="${escapeHtml(p.githubUrl)}">
                                </div>
                                <div class="form-group">
                                    <label for="prof-portfolio">Portfolio URL</label>
                                    <input type="url" id="prof-portfolio" value="${escapeHtml(p.portfolioUrl)}">
                                </div>
                            </div>
                            <div class="form-group">
                                <label for="prof-bio">Career Summary / Bio</label>
                                <textarea id="prof-bio" rows="3">${escapeHtml(p.bio)}</textarea>
                            </div>
                            <button type="submit" class="btn btn-primary">Save Profile</button>
                        </form>
                    </div>

                    <div class="card">
                        <div class="card-header">
                            <h2 class="card-title">Resume Upload</h2>
                            ${p.hasResume ? `<span class="badge badge-success">Uploaded</span>` : `<span class="badge badge-warning">Pending</span>`}
                        </div>
                        <p style="font-size:0.88rem;color:var(--text-muted);margin-bottom:1rem;">
                            Upload your latest resume so placement coordinators and recruiters can review your profile. Allowed formats: <strong>PDF, DOC, DOCX</strong> (Max 5 MB).
                        </p>

                        <div id="resume-dropzone" class="resume-box">
                            <p style="font-weight:600;margin-bottom:0.4rem;">Select or Drag &amp; Drop Resume File</p>
                            <p style="font-size:0.8rem;color:var(--text-light);margin-bottom:0.9rem;">PDF, DOC, or DOCX up to 5 MB</p>
                            <input type="file" id="resume-file-input" accept=".pdf,.doc,.docx" class="hidden">
                            <button type="button" class="btn btn-secondary btn-sm" id="choose-resume-btn">Choose File</button>
                        </div>

                        ${p.hasResume ? `
                            <div class="resume-current">
                                <div>
                                    <div style="font-weight:700;font-size:0.92rem;">${escapeHtml(p.resumeOriginalName)}</div>
                                    <div style="font-size:0.78rem;color:var(--text-light);">
                                        ${formatBytes(p.resumeSize)} &bull; Uploaded ${formatDateTime(p.resumeUploadedAt)}
                                    </div>
                                </div>
                                <div class="action-row">
                                    <a href="/api/student/resume" class="btn btn-secondary btn-sm" download>Download</a>
                                    <button type="button" class="btn btn-danger-soft btn-sm" id="delete-resume-btn">Remove</button>
                                </div>
                            </div>
                        ` : ""}
                    </div>
                </div>
            `;

            $("#profile-form").addEventListener("submit", async (e) => {
                e.preventDefault();
                try {
                    const updated = await api("/api/student/profile", {
                        method: "PUT",
                        body: JSON.stringify({
                            fullName: $("#prof-name").value,
                            rollNumber: $("#prof-roll").value,
                            department: $("#prof-dept").value,
                            graduationYear: Number($("#prof-grad-year").value),
                            phone: $("#prof-phone").value || null,
                            dateOfBirth: $("#prof-dob").value || null,
                            gender: $("#prof-gender").value || null,
                            address: $("#prof-address").value || null,
                            skills: $("#prof-skills").value || null,
                            linkedinUrl: $("#prof-linkedin").value || null,
                            githubUrl: $("#prof-github").value || null,
                            portfolioUrl: $("#prof-portfolio").value || null,
                            bio: $("#prof-bio").value || null
                        })
                    });
                    state.user.fullName = updated.fullName;
                    $("#user-fullname").textContent = updated.fullName;
                    showToast("Profile updated successfully!", "success");
                    renderStudentProfile();
                } catch (err) {
                    showToast(err.message, "error");
                }
            });

            const fileInput = $("#resume-file-input");
            const dropzone = $("#resume-dropzone");
            $("#choose-resume-btn").addEventListener("click", () => fileInput.click());
            fileInput.addEventListener("change", () => {
                if (fileInput.files.length > 0) uploadResumeFile(fileInput.files[0]);
            });
            dropzone.addEventListener("dragover", (e) => { e.preventDefault(); dropzone.classList.add("dragover"); });
            dropzone.addEventListener("dragleave", () => dropzone.classList.remove("dragover"));
            dropzone.addEventListener("drop", (e) => {
                e.preventDefault();
                dropzone.classList.remove("dragover");
                if (e.dataTransfer.files.length > 0) uploadResumeFile(e.dataTransfer.files[0]);
            });

            $("#delete-resume-btn")?.addEventListener("click", async () => {
                if (!confirm("Remove your uploaded resume?")) return;
                try {
                    await api("/api/student/resume", { method: "DELETE" });
                    showToast("Resume removed.", "info");
                    renderStudentProfile();
                } catch (err) {
                    showToast(err.message, "error");
                }
            });
        } catch (err) {
            $("#main-content").innerHTML = `<div class="alert alert-error">${escapeHtml(err.message)}</div>`;
        }
    }

    async function uploadResumeFile(file) {
        const formData = new FormData();
        formData.append("file", file);
        try {
            await api("/api/student/resume", { method: "POST", body: formData });
            showToast("Resume uploaded successfully!", "success");
            renderStudentProfile();
        } catch (err) {
            showToast(err.message, "error");
        }
    }

    async function renderStudentAcademics() {
        try {
            const p = await api("/api/student/profile");
            const ac = p.academics || {};
            const container = $("#main-content");

            container.innerHTML = `
                <div class="card">
                    <div class="card-header">
                        <h2 class="card-title">Academic Qualifications &amp; CGPA</h2>
                        <span class="badge badge-info">Used for Job Eligibility Matching</span>
                    </div>
                    <form id="academics-form">
                        <div class="form-grid-3">
                            <div class="form-group">
                                <label for="ac-degree">Degree *</label>
                                <input type="text" id="ac-degree" required value="${escapeHtml(ac.degree || "B.Tech")}">
                            </div>
                            <div class="form-group">
                                <label for="ac-spec">Specialization</label>
                                <input type="text" id="ac-spec" value="${escapeHtml(ac.specialization)}" placeholder="e.g. Computer Science">
                            </div>
                            <div class="form-group">
                                <label for="ac-sem">Current Semester *</label>
                                <input type="number" id="ac-sem" required min="1" max="10" value="${ac.currentSemester ?? 7}">
                            </div>
                        </div>

                        <div class="form-grid-3">
                            <div class="form-group">
                                <label for="ac-cgpa">Current CGPA (0 - 10) *</label>
                                <input type="number" step="0.01" min="0" max="10" id="ac-cgpa" required value="${ac.cgpa ?? 0}">
                            </div>
                            <div class="form-group">
                                <label for="ac-active-backlogs">Active Backlogs *</label>
                                <input type="number" min="0" max="30" id="ac-active-backlogs" required value="${ac.activeBacklogs ?? 0}">
                            </div>
                            <div class="form-group">
                                <label for="ac-total-backlogs">Total Backlogs History</label>
                                <input type="number" min="0" max="50" id="ac-total-backlogs" value="${ac.totalBacklogs ?? 0}">
                            </div>
                        </div>

                        <hr style="border:none;border-top:1px solid var(--border);margin:1rem 0 1.25rem;">

                        <div class="form-grid-3">
                            <div class="form-group">
                                <label for="ac-10-pct">10th Percentage (%)</label>
                                <input type="number" step="0.01" min="0" max="100" id="ac-10-pct" value="${ac.tenthPercentage ?? ""}">
                            </div>
                            <div class="form-group">
                                <label for="ac-10-board">10th Board</label>
                                <input type="text" id="ac-10-board" value="${escapeHtml(ac.tenthBoard)}" placeholder="CBSE / ICSE / State">
                            </div>
                            <div class="form-group">
                                <label for="ac-10-year">10th Passing Year</label>
                                <input type="number" min="2005" max="2035" id="ac-10-year" value="${ac.tenthPassingYear ?? ""}">
                            </div>
                        </div>

                        <div class="form-grid-3">
                            <div class="form-group">
                                <label for="ac-12-pct">12th / Diploma Percentage (%)</label>
                                <input type="number" step="0.01" min="0" max="100" id="ac-12-pct" value="${ac.twelfthPercentage ?? ""}">
                            </div>
                            <div class="form-group">
                                <label for="ac-12-board">12th Board</label>
                                <input type="text" id="ac-12-board" value="${escapeHtml(ac.twelfthBoard)}" placeholder="CBSE / ISC / State">
                            </div>
                            <div class="form-group">
                                <label for="ac-12-year">12th Passing Year</label>
                                <input type="number" min="2005" max="2035" id="ac-12-year" value="${ac.twelfthPassingYear ?? ""}">
                            </div>
                        </div>

                        <button type="submit" class="btn btn-primary">Save Academic Details</button>
                    </form>
                </div>
            `;

            $("#academics-form").addEventListener("submit", async (e) => {
                e.preventDefault();
                const numOrNull = (id) => {
                    const v = $(id).value;
                    return v === "" ? null : Number(v);
                };
                try {
                    await api("/api/student/academics", {
                        method: "PUT",
                        body: JSON.stringify({
                            degree: $("#ac-degree").value,
                            specialization: $("#ac-spec").value || null,
                            currentSemester: Number($("#ac-sem").value),
                            cgpa: Number($("#ac-cgpa").value),
                            activeBacklogs: Number($("#ac-active-backlogs").value),
                            totalBacklogs: numOrNull("#ac-total-backlogs"),
                            tenthPercentage: numOrNull("#ac-10-pct"),
                            tenthBoard: $("#ac-10-board").value || null,
                            tenthPassingYear: numOrNull("#ac-10-year"),
                            twelfthPercentage: numOrNull("#ac-12-pct"),
                            twelfthBoard: $("#ac-12-board").value || null,
                            twelfthPassingYear: numOrNull("#ac-12-year")
                        })
                    });
                    showToast("Academic details saved!", "success");
                } catch (err) {
                    showToast(err.message, "error");
                }
            });
        } catch (err) {
            $("#main-content").innerHTML = `<div class="alert alert-error">${escapeHtml(err.message)}</div>`;
        }
    }

    /* ================= ADMIN VIEWS ================= */
    async function renderAdminDashboard() {
        try {
            const d = await api("/api/admin/dashboard");
            const container = $("#main-content");
            const maxStatus = Math.max(1, ...Object.values(d.applicationStatusBreakdown || {}));

            container.innerHTML = `
                <div class="kpi-grid">
                    <div class="kpi-card">
                        <span class="kpi-label">Registered Students</span>
                        <span class="kpi-value">${d.totalStudents}</span>
                        <span class="kpi-sub">Placed: ${d.placedStudents} (${d.placementRate}%)</span>
                    </div>
                    <div class="kpi-card">
                        <span class="kpi-label">Partner Companies</span>
                        <span class="kpi-value">${d.totalCompanies}</span>
                        <span class="kpi-sub">Open Jobs: ${d.openJobs} / ${d.totalJobs}</span>
                    </div>
                    <div class="kpi-card">
                        <span class="kpi-label">Total Applications</span>
                        <span class="kpi-value">${d.totalApplications}</span>
                        <span class="kpi-sub">Pending Review: ${d.pendingReviewCount}</span>
                    </div>
                    <div class="kpi-card">
                        <span class="kpi-label">Highest Package</span>
                        <span class="kpi-value">${d.highestPackageLpa.toFixed(2)} LPA</span>
                        <span class="kpi-sub">Average: ${d.averagePackageLpa.toFixed(2)} LPA</span>
                    </div>
                </div>

                <div class="grid-2">
                    <div class="card">
                        <div class="card-header">
                            <h2 class="card-title">Application Pipeline Breakdown</h2>
                        </div>
                        <div class="bar-list">
                            ${Object.entries(d.applicationStatusBreakdown || {}).map(([status, count]) => `
                                <div>
                                    <div class="bar-item-head">
                                        <span>${status.replace(/_/g, " ")}</span>
                                        <span>${count}</span>
                                    </div>
                                    <div class="progress-track">
                                        <div class="progress-fill" style="width:${(count / maxStatus) * 100}%"></div>
                                    </div>
                                </div>
                            `).join("")}
                        </div>
                    </div>

                    <div class="card">
                        <div class="card-header">
                            <h2 class="card-title">Department Placement Rate</h2>
                            <button type="button" class="btn btn-secondary btn-sm" id="dash-reports-btn">Full Report</button>
                        </div>
                        <div class="bar-list">
                            ${d.departmentStats.map((dept) => `
                                <div>
                                    <div class="bar-item-head">
                                        <span>${escapeHtml(dept.department)} (${dept.placedStudents}/${dept.totalStudents})</span>
                                        <span>${dept.placementPercentage}%</span>
                                    </div>
                                    <div class="progress-track">
                                        <div class="progress-fill" style="width:${dept.placementPercentage}%"></div>
                                    </div>
                                </div>
                            `).join("")}
                        </div>
                    </div>
                </div>

                <div class="card">
                    <div class="card-header">
                        <h2 class="card-title">Recent Student Applications</h2>
                        <button type="button" class="btn btn-secondary btn-sm" id="dash-all-apps-btn">Manage All</button>
                    </div>
                    <div class="table-wrap">
                        <table>
                            <thead>
                                <tr><th>Student</th><th>Role &amp; Company</th><th>CGPA</th><th>Status</th><th>Applied</th></tr>
                            </thead>
                            <tbody>
                                ${d.recentApplications.map((a) => `
                                    <tr>
                                        <td>
                                            <strong>${escapeHtml(a.studentName)}</strong>
                                            <div style="font-size:0.78rem;color:var(--text-light);">${escapeHtml(a.rollNumber)} &bull; ${escapeHtml(a.department)}</div>
                                        </td>
                                        <td>
                                            <strong>${escapeHtml(a.jobTitle)}</strong>
                                            <div style="font-size:0.78rem;color:var(--text-light);">${escapeHtml(a.companyName)}</div>
                                        </td>
                                        <td>${a.cgpa != null ? a.cgpa.toFixed(2) : "—"}</td>
                                        <td>${statusBadge(a.status)}</td>
                                        <td>${formatDate(a.appliedAt)}</td>
                                    </tr>
                                `).join("")}
                            </tbody>
                        </table>
                    </div>
                </div>
            `;

            $("#dash-reports-btn")?.addEventListener("click", () => navigate("admin-reports"));
            $("#dash-all-apps-btn")?.addEventListener("click", () => navigate("admin-applications"));
        } catch (err) {
            $("#main-content").innerHTML = `<div class="alert alert-error">${escapeHtml(err.message)}</div>`;
        }
    }

    async function renderAdminCompanies() {
        $("#topbar-actions").innerHTML = `<button type="button" class="btn btn-primary btn-sm" id="add-company-btn">+ Add Company</button>`;
        const container = $("#main-content");
        container.innerHTML = `
            <div class="filter-bar">
                <input type="search" id="company-search" class="search-input" placeholder="Search companies by name, industry, or location...">
            </div>
            <div class="card" id="companies-table-wrap"></div>
        `;

        const loadCompanies = async () => {
            const q = encodeURIComponent($("#company-search").value.trim());
            const list = await api(`/api/admin/companies${q ? `?q=${q}` : ""}`);
            state.companies = list;
            const wrap = $("#companies-table-wrap");
            if (list.length === 0) {
                wrap.innerHTML = `<div class="empty-state"><h3>No companies found</h3><p>Click "+ Add Company" to register a recruiting partner.</p></div>`;
                return;
            }
            wrap.innerHTML = `
                <div class="table-wrap">
                    <table>
                        <thead>
                            <tr><th>Company</th><th>Industry</th><th>Location</th><th>HR Contact</th><th>Jobs</th><th>Actions</th></tr>
                        </thead>
                        <tbody>
                            ${list.map((c) => `
                                <tr>
                                    <td>
                                        <strong>${escapeHtml(c.name)}</strong>
                                        ${c.website ? `<div style="font-size:0.78rem;color:var(--text-light);">${escapeHtml(c.website)}</div>` : ""}
                                    </td>
                                    <td>${escapeHtml(c.industry)}</td>
                                    <td>${escapeHtml(c.location)}</td>
                                    <td>
                                        <div>${escapeHtml(c.hrName || "—")}</div>
                                        <div style="font-size:0.78rem;color:var(--text-light);">${escapeHtml(c.hrEmail || "")}</div>
                                    </td>
                                    <td><span class="badge badge-primary">${c.jobCount}</span></td>
                                    <td>
                                        <div class="action-row">
                                            <button type="button" class="btn btn-secondary btn-xs edit-company-btn" data-id="${c.id}">Edit</button>
                                            <button type="button" class="btn btn-danger-soft btn-xs del-company-btn" data-id="${c.id}">Delete</button>
                                        </div>
                                    </td>
                                </tr>
                            `).join("")}
                        </tbody>
                    </table>
                </div>
            `;
            $$(".edit-company-btn").forEach((b) => {
                b.addEventListener("click", () => openCompanyModal(state.companies.find((c) => c.id === Number(b.dataset.id)), loadCompanies));
            });
            $$(".del-company-btn").forEach((b) => {
                b.addEventListener("click", async () => {
                    if (!confirm("Delete this company and all its job listings?")) return;
                    try {
                        await api(`/api/admin/companies/${b.dataset.id}`, { method: "DELETE" });
                        showToast("Company deleted.", "info");
                        loadCompanies();
                    } catch (err) {
                        showToast(err.message, "error");
                    }
                });
            });
        };

        $("#add-company-btn").addEventListener("click", () => openCompanyModal(null, loadCompanies));
        $("#company-search").addEventListener("input", loadCompanies);
        await loadCompanies();
    }

    function openCompanyModal(company, onSaved) {
        const isEdit = Boolean(company);
        openModal(isEdit ? `Edit ${company.name}` : "Add Recruiting Company", `
            <form id="company-form">
                <div class="form-grid-2">
                    <div class="form-group">
                        <label for="comp-name">Company Name *</label>
                        <input type="text" id="comp-name" required value="${escapeHtml(company?.name)}">
                    </div>
                    <div class="form-group">
                        <label for="comp-industry">Industry *</label>
                        <input type="text" id="comp-industry" required value="${escapeHtml(company?.industry)}" placeholder="e.g. Software / FinTech">
                    </div>
                </div>
                <div class="form-grid-2">
                    <div class="form-group">
                        <label for="comp-location">Location *</label>
                        <input type="text" id="comp-location" required value="${escapeHtml(company?.location)}" placeholder="e.g. Bengaluru">
                    </div>
                    <div class="form-group">
                        <label for="comp-website">Website</label>
                        <input type="url" id="comp-website" value="${escapeHtml(company?.website)}" placeholder="https://company.com">
                    </div>
                </div>
                <div class="form-grid-3">
                    <div class="form-group">
                        <label for="comp-hr-name">HR Contact Name</label>
                        <input type="text" id="comp-hr-name" value="${escapeHtml(company?.hrName)}">
                    </div>
                    <div class="form-group">
                        <label for="comp-hr-email">HR Email</label>
                        <input type="email" id="comp-hr-email" value="${escapeHtml(company?.hrEmail)}">
                    </div>
                    <div class="form-group">
                        <label for="comp-hr-phone">HR Phone</label>
                        <input type="tel" id="comp-hr-phone" value="${escapeHtml(company?.hrPhone)}">
                    </div>
                </div>
                <div class="form-group">
                    <label for="comp-desc">Description</label>
                    <textarea id="comp-desc" rows="3">${escapeHtml(company?.description)}</textarea>
                </div>
                <div style="display:flex;justify-content:flex-end;gap:0.6rem;">
                    <button type="button" class="btn btn-secondary" id="comp-cancel-btn">Cancel</button>
                    <button type="submit" class="btn btn-primary">${isEdit ? "Update Company" : "Create Company"}</button>
                </div>
            </form>
        `);
        $("#comp-cancel-btn").addEventListener("click", closeModal);
        $("#company-form").addEventListener("submit", async (e) => {
            e.preventDefault();
            try {
                const payload = {
                    name: $("#comp-name").value,
                    industry: $("#comp-industry").value,
                    location: $("#comp-location").value,
                    website: $("#comp-website").value || null,
                    hrName: $("#comp-hr-name").value || null,
                    hrEmail: $("#comp-hr-email").value || null,
                    hrPhone: $("#comp-hr-phone").value || null,
                    description: $("#comp-desc").value || null
                };
                await api(isEdit ? `/api/admin/companies/${company.id}` : "/api/admin/companies", {
                    method: isEdit ? "PUT" : "POST",
                    body: JSON.stringify(payload)
                });
                closeModal();
                showToast(isEdit ? "Company updated!" : "Company created!", "success");
                onSaved();
            } catch (err) {
                showToast(err.message, "error");
            }
        });
    }

    async function renderAdminJobs() {
        $("#topbar-actions").innerHTML = `<button type="button" class="btn btn-primary btn-sm" id="add-job-btn">+ Post New Job</button>`;
        const container = $("#main-content");
        container.innerHTML = `
            <div class="filter-bar">
                <input type="search" id="admin-job-search" class="search-input" placeholder="Search job postings by title, company, or location...">
            </div>
            <div class="card" id="admin-jobs-table-wrap"></div>
        `;

        const companies = await api("/api/admin/companies");
        state.companies = companies;

        const loadAdminJobs = async () => {
            const q = encodeURIComponent($("#admin-job-search").value.trim());
            const jobs = await api(`/api/admin/jobs${q ? `?q=${q}` : ""}`);
            state.adminJobs = jobs;
            const wrap = $("#admin-jobs-table-wrap");
            if (jobs.length === 0) {
                wrap.innerHTML = `<div class="empty-state"><h3>No job postings found</h3><p>Click "+ Post New Job" to create a placement drive.</p></div>`;
                return;
            }
            wrap.innerHTML = `
                <div class="table-wrap">
                    <table>
                        <thead>
                            <tr><th>Role &amp; Company</th><th>Type</th><th>Package</th><th>Criteria</th><th>Deadline</th><th>Apps</th><th>Status</th><th>Actions</th></tr>
                        </thead>
                        <tbody>
                            ${jobs.map((j) => `
                                <tr>
                                    <td>
                                        <strong>${escapeHtml(j.title)}</strong>
                                        <div style="font-size:0.78rem;color:var(--text-light);">${escapeHtml(j.companyName)} &bull; ${escapeHtml(j.location)}</div>
                                    </td>
                                    <td>${statusBadge(j.roleType)}</td>
                                    <td>${escapeHtml(j.salaryDisplay)}</td>
                                    <td style="font-size:0.8rem;">CGPA &ge; ${j.minCgpa.toFixed(1)} &bull; Backlogs &le; ${j.maxActiveBacklogs}</td>
                                    <td>${formatDate(j.applicationDeadline)}</td>
                                    <td><span class="badge badge-primary">${j.applicationCount}</span></td>
                                    <td>${statusBadge(j.status)}</td>
                                    <td>
                                        <div class="action-row">
                                            <button type="button" class="btn btn-secondary btn-xs edit-job-btn" data-id="${j.id}">Edit</button>
                                            <button type="button" class="btn btn-secondary btn-xs toggle-job-btn" data-id="${j.id}" data-status="${j.status}">
                                                ${j.status === "OPEN" ? "Close" : "Reopen"}
                                            </button>
                                            <button type="button" class="btn btn-danger-soft btn-xs del-job-btn" data-id="${j.id}">Delete</button>
                                        </div>
                                    </td>
                                </tr>
                            `).join("")}
                        </tbody>
                    </table>
                </div>
            `;
            $$(".edit-job-btn").forEach((b) => {
                b.addEventListener("click", () => openJobModal(state.adminJobs.find((j) => j.id === Number(b.dataset.id)), loadAdminJobs));
            });
            $$(".toggle-job-btn").forEach((b) => {
                b.addEventListener("click", async () => {
                    const nextStatus = b.dataset.status === "OPEN" ? "CLOSED" : "OPEN";
                    try {
                        await api(`/api/admin/jobs/${b.dataset.id}/status`, {
                            method: "PATCH",
                            body: JSON.stringify({ status: nextStatus })
                        });
                        showToast(`Job marked as ${nextStatus}.`, "info");
                        loadAdminJobs();
                    } catch (err) {
                        showToast(err.message, "error");
                    }
                });
            });
            $$(".del-job-btn").forEach((b) => {
                b.addEventListener("click", async () => {
                    if (!confirm("Delete this job listing and all its applications?")) return;
                    try {
                        await api(`/api/admin/jobs/${b.dataset.id}`, { method: "DELETE" });
                        showToast("Job deleted.", "info");
                        loadAdminJobs();
                    } catch (err) {
                        showToast(err.message, "error");
                    }
                });
            });
        };

        $("#add-job-btn").addEventListener("click", () => {
            if (state.companies.length === 0) {
                showToast("Please add at least one company first.", "error");
                return;
            }
            openJobModal(null, loadAdminJobs);
        });
        $("#admin-job-search").addEventListener("input", loadAdminJobs);
        await loadAdminJobs();
    }

    function openJobModal(job, onSaved) {
        const isEdit = Boolean(job);
        const defaultDeadline = new Date(Date.now() + 21 * 86400000).toISOString().split("T")[0];
        openModal(isEdit ? `Edit Job: ${job.title}` : "Post New Job Listing", `
            <form id="job-form">
                <div class="form-grid-2">
                    <div class="form-group">
                        <label for="job-company">Company *</label>
                        <select id="job-company" required>
                            ${state.companies.map((c) => `<option value="${c.id}" ${job?.companyId === c.id ? "selected" : ""}>${escapeHtml(c.name)}</option>`).join("")}
                        </select>
                    </div>
                    <div class="form-group">
                        <label for="job-title">Job Title *</label>
                        <input type="text" id="job-title" required value="${escapeHtml(job?.title)}" placeholder="e.g. Software Engineer">
                    </div>
                </div>
                <div class="form-grid-3">
                    <div class="form-group">
                        <label for="job-type">Role Type *</label>
                        <select id="job-type" required>
                            <option value="FULL_TIME" ${job?.roleType === "FULL_TIME" ? "selected" : ""}>Full-Time</option>
                            <option value="INTERNSHIP" ${job?.roleType === "INTERNSHIP" ? "selected" : ""}>Internship</option>
                            <option value="PPO" ${job?.roleType === "PPO" ? "selected" : ""}>PPO</option>
                        </select>
                    </div>
                    <div class="form-group">
                        <label for="job-location">Location *</label>
                        <input type="text" id="job-location" required value="${escapeHtml(job?.location)}">
                    </div>
                    <div class="form-group">
                        <label for="job-openings">Openings *</label>
                        <input type="number" id="job-openings" required min="1" max="1000" value="${job?.openings ?? 5}">
                    </div>
                </div>
                <div class="form-grid-2">
                    <div class="form-group">
                        <label for="job-lpa">Package (LPA) *</label>
                        <input type="number" step="0.1" min="0" id="job-lpa" required value="${job?.packageLpa ?? 8.0}">
                    </div>
                    <div class="form-group">
                        <label for="job-salary-display">Salary Display Label</label>
                        <input type="text" id="job-salary-display" value="${escapeHtml(job?.salaryDisplay)}" placeholder="e.g. 10.50 LPA">
                    </div>
                </div>
                <div class="form-grid-3">
                    <div class="form-group">
                        <label for="job-min-cgpa">Min CGPA *</label>
                        <input type="number" step="0.1" min="0" max="10" id="job-min-cgpa" required value="${job?.minCgpa ?? 7.0}">
                    </div>
                    <div class="form-group">
                        <label for="job-max-backlogs">Max Active Backlogs *</label>
                        <input type="number" min="0" max="30" id="job-max-backlogs" required value="${job?.maxActiveBacklogs ?? 0}">
                    </div>
                    <div class="form-group">
                        <label for="job-deadline">Deadline *</label>
                        <input type="date" id="job-deadline" required value="${job?.applicationDeadline || defaultDeadline}">
                    </div>
                </div>
                <div class="form-group">
                    <label for="job-depts">Eligible Departments * (comma-separated or ALL)</label>
                    <input type="text" id="job-depts" required value="${escapeHtml(job?.eligibleDepartments || "ALL")}" placeholder="ALL or Computer Science,Information Technology">
                </div>
                <div class="form-group">
                    <label for="job-skills">Required Skills</label>
                    <input type="text" id="job-skills" value="${escapeHtml(job?.requiredSkills)}" placeholder="Java, Spring Boot, SQL">
                </div>
                <div class="form-group">
                    <label for="job-desc">Job Description *</label>
                    <textarea id="job-desc" rows="3" required>${escapeHtml(job?.description)}</textarea>
                </div>
                <div style="display:flex;justify-content:flex-end;gap:0.6rem;">
                    <button type="button" class="btn btn-secondary" id="job-cancel-btn">Cancel</button>
                    <button type="submit" class="btn btn-primary">${isEdit ? "Update Job" : "Publish Job"}</button>
                </div>
            </form>
        `);
        $("#job-cancel-btn").addEventListener("click", closeModal);
        $("#job-form").addEventListener("submit", async (e) => {
            e.preventDefault();
            try {
                const payload = {
                    companyId: Number($("#job-company").value),
                    title: $("#job-title").value,
                    roleType: $("#job-type").value,
                    location: $("#job-location").value,
                    openings: Number($("#job-openings").value),
                    packageLpa: Number($("#job-lpa").value),
                    salaryDisplay: $("#job-salary-display").value || null,
                    minCgpa: Number($("#job-min-cgpa").value),
                    maxActiveBacklogs: Number($("#job-max-backlogs").value),
                    applicationDeadline: $("#job-deadline").value,
                    eligibleDepartments: $("#job-depts").value,
                    requiredSkills: $("#job-skills").value || null,
                    description: $("#job-desc").value,
                    status: job?.status || "OPEN"
                };
                await api(isEdit ? `/api/admin/jobs/${job.id}` : "/api/admin/jobs", {
                    method: isEdit ? "PUT" : "POST",
                    body: JSON.stringify(payload)
                });
                closeModal();
                showToast(isEdit ? "Job updated!" : "Job published!", "success");
                onSaved();
            } catch (err) {
                showToast(err.message, "error");
            }
        });
    }

    async function renderAdminApplications() {
        const container = $("#main-content");
        const jobs = await api("/api/admin/jobs");

        container.innerHTML = `
            <div class="filter-bar">
                <input type="search" id="app-search" class="search-input" placeholder="Search by student, roll no, job, or company...">
                <select id="app-job-filter">
                    <option value="">All Jobs</option>
                    ${jobs.map((j) => `<option value="${j.id}">${escapeHtml(j.companyName)} — ${escapeHtml(j.title)}</option>`).join("")}
                </select>
                <select id="app-status-filter">
                    <option value="">All Statuses</option>
                    <option value="APPLIED">Applied</option>
                    <option value="UNDER_REVIEW">Under Review</option>
                    <option value="SHORTLISTED">Shortlisted</option>
                    <option value="INTERVIEW_SCHEDULED">Interview Scheduled</option>
                    <option value="SELECTED">Selected</option>
                    <option value="REJECTED">Rejected</option>
                    <option value="WITHDRAWN">Withdrawn</option>
                </select>
            </div>
            <div class="card" id="admin-apps-table-wrap"></div>
        `;

        const loadApps = async () => {
            const params = new URLSearchParams();
            const q = $("#app-search").value.trim();
            const jobId = $("#app-job-filter").value;
            const status = $("#app-status-filter").value;
            if (q) params.set("q", q);
            if (jobId) params.set("jobId", jobId);
            if (status) params.set("status", status);

            const apps = await api(`/api/admin/applications?${params.toString()}`);
            state.adminApplications = apps;
            const wrap = $("#admin-apps-table-wrap");

            if (apps.length === 0) {
                wrap.innerHTML = `<div class="empty-state"><h3>No matching applications</h3><p>Adjust your search or status filter.</p></div>`;
                return;
            }
            wrap.innerHTML = `
                <div class="table-wrap">
                    <table>
                        <thead>
                            <tr><th>Student</th><th>Job &amp; Company</th><th>CGPA / Backlogs</th><th>Resume</th><th>Status</th><th>Interview</th><th>Action</th></tr>
                        </thead>
                        <tbody>
                            ${apps.map((a) => `
                                <tr>
                                    <td>
                                        <strong>${escapeHtml(a.studentName)}</strong>
                                        <div style="font-size:0.78rem;color:var(--text-light);">${escapeHtml(a.rollNumber)} &bull; ${escapeHtml(a.department)}</div>
                                    </td>
                                    <td>
                                        <strong>${escapeHtml(a.jobTitle)}</strong>
                                        <div style="font-size:0.78rem;color:var(--text-light);">${escapeHtml(a.companyName)}</div>
                                    </td>
                                    <td>${a.cgpa != null ? a.cgpa.toFixed(2) : "—"} / ${a.activeBacklogs ?? 0}</td>
                                    <td>
                                        ${a.hasResume
                                            ? `<a href="/api/admin/students/${a.studentProfileId}/resume" class="btn btn-secondary btn-xs" download>Download</a>`
                                            : `<span style="color:var(--text-light);font-size:0.8rem;">None</span>`}
                                    </td>
                                    <td>${statusBadge(a.status)}</td>
                                    <td>${a.interviewDate ? formatDateTime(a.interviewDate) : "—"}</td>
                                    <td>
                                        <button type="button" class="btn btn-primary btn-xs review-app-btn" data-id="${a.id}">Review</button>
                                    </td>
                                </tr>
                            `).join("")}
                        </tbody>
                    </table>
                </div>
            `;
            $$(".review-app-btn").forEach((b) => {
                b.addEventListener("click", () => {
                    const app = state.adminApplications.find((x) => x.id === Number(b.dataset.id));
                    openReviewApplicationModal(app, loadApps);
                });
            });
        };

        $("#app-search").addEventListener("input", loadApps);
        $("#app-job-filter").addEventListener("change", loadApps);
        $("#app-status-filter").addEventListener("change", loadApps);
        await loadApps();
    }

    function openReviewApplicationModal(app, onUpdated) {
        const interviewVal = app.interviewDate ? app.interviewDate.slice(0, 16) : "";
        openModal(`Review Application — ${app.studentName}`, `
            <div style="background:var(--surface-muted);padding:0.85rem;border-radius:8px;margin-bottom:1rem;font-size:0.86rem;">
                <div><strong>Role:</strong> ${escapeHtml(app.jobTitle)} at ${escapeHtml(app.companyName)}</div>
                <div><strong>Student:</strong> ${escapeHtml(app.rollNumber)} &bull; ${escapeHtml(app.department)} &bull; CGPA ${app.cgpa != null ? app.cgpa.toFixed(2) : "—"}</div>
                ${app.coverNote ? `<div style="margin-top:0.5rem;"><strong>Cover Note:</strong> ${escapeHtml(app.coverNote)}</div>` : ""}
            </div>
            <form id="review-app-form">
                <div class="form-grid-2">
                    <div class="form-group">
                        <label for="rev-status">Application Status *</label>
                        <select id="rev-status" required>
                            ${["APPLIED", "UNDER_REVIEW", "SHORTLISTED", "INTERVIEW_SCHEDULED", "SELECTED", "REJECTED"].map((s) =>
                                `<option value="${s}" ${app.status === s ? "selected" : ""}>${s.replace(/_/g, " ")}</option>`
                            ).join("")}
                        </select>
                    </div>
                    <div class="form-group">
                        <label for="rev-interview">Interview Date &amp; Time</label>
                        <input type="datetime-local" id="rev-interview" value="${escapeHtml(interviewVal)}">
                    </div>
                </div>
                <div class="form-group">
                    <label for="rev-remarks">Coordinator Remarks / Feedback</label>
                    <textarea id="rev-remarks" rows="3" placeholder="Share feedback, interview link, or next steps...">${escapeHtml(app.adminRemarks)}</textarea>
                </div>
                <div style="display:flex;justify-content:flex-end;gap:0.6rem;">
                    <button type="button" class="btn btn-secondary" id="rev-cancel-btn">Cancel</button>
                    <button type="submit" class="btn btn-primary">Save Decision</button>
                </div>
            </form>
        `);
        $("#rev-cancel-btn").addEventListener("click", closeModal);
        $("#review-app-form").addEventListener("submit", async (e) => {
            e.preventDefault();
            try {
                await api(`/api/admin/applications/${app.id}/status`, {
                    method: "PUT",
                    body: JSON.stringify({
                        status: $("#rev-status").value,
                        interviewDate: $("#rev-interview").value || null,
                        adminRemarks: $("#rev-remarks").value || null
                    })
                });
                closeModal();
                showToast("Application status updated!", "success");
                onUpdated();
            } catch (err) {
                showToast(err.message, "error");
            }
        });
    }

    async function renderAdminStudents() {
        const container = $("#main-content");
        container.innerHTML = `
            <div class="filter-bar">
                <input type="search" id="student-search" class="search-input" placeholder="Search students by name, roll number, email, or department...">
            </div>
            <div class="card" id="admin-students-table-wrap"></div>
        `;

        const loadStudents = async () => {
            const q = encodeURIComponent($("#student-search").value.trim());
            const list = await api(`/api/admin/students${q ? `?q=${q}` : ""}`);
            state.adminStudents = list;
            const wrap = $("#admin-students-table-wrap");
            if (list.length === 0) {
                wrap.innerHTML = `<div class="empty-state"><h3>No students found</h3></div>`;
                return;
            }
            wrap.innerHTML = `
                <div class="table-wrap">
                    <table>
                        <thead>
                            <tr><th>Student</th><th>Department &amp; Batch</th><th>CGPA</th><th>Backlogs</th><th>Resume</th><th>Placement Status</th></tr>
                        </thead>
                        <tbody>
                            ${list.map((s) => `
                                <tr>
                                    <td>
                                        <strong>${escapeHtml(s.fullName)}</strong>
                                        <div style="font-size:0.78rem;color:var(--text-light);">${escapeHtml(s.rollNumber)} &bull; ${escapeHtml(s.email)}</div>
                                    </td>
                                    <td>${escapeHtml(s.department)} (${s.graduationYear ?? "—"})</td>
                                    <td>${s.academics?.cgpa != null ? s.academics.cgpa.toFixed(2) : "—"}</td>
                                    <td>${s.academics?.activeBacklogs ?? 0}</td>
                                    <td>
                                        ${s.hasResume
                                            ? `<a href="/api/admin/students/${s.id}/resume" class="btn btn-secondary btn-xs" download>Download</a>`
                                            : `<span style="color:var(--text-light);font-size:0.8rem;">Not Uploaded</span>`}
                                    </td>
                                    <td>
                                        ${s.placed
                                            ? `<span class="badge badge-success">Placed @ ${escapeHtml(s.placedCompany)} (${s.placedPackageLpa?.toFixed(2)} LPA)</span>`
                                            : `<span class="badge badge-neutral">Unplaced</span>`}
                                    </td>
                                </tr>
                            `).join("")}
                        </tbody>
                    </table>
                </div>
            `;
        };

        $("#student-search").addEventListener("input", loadStudents);
        await loadStudents();
    }

    async function renderAdminReports() {
        $("#topbar-actions").innerHTML = `<a href="/api/admin/reports/export.csv" class="btn btn-primary btn-sm" download>Export CSV Report</a>`;
        try {
            const r = await api("/api/admin/reports");
            const container = $("#main-content");

            container.innerHTML = `
                <div class="kpi-grid">
                    <div class="kpi-card">
                        <span class="kpi-label">Placement Rate</span>
                        <span class="kpi-value">${r.placementRate}%</span>
                        <span class="kpi-sub">${r.placedStudents} placed / ${r.totalStudents} students</span>
                    </div>
                    <div class="kpi-card">
                        <span class="kpi-label">Highest Package</span>
                        <span class="kpi-value">${r.highestPackageLpa.toFixed(2)} LPA</span>
                        <span class="kpi-sub">Lowest Placed: ${r.lowestPackageLpa.toFixed(2)} LPA</span>
                    </div>
                    <div class="kpi-card">
                        <span class="kpi-label">Average Package</span>
                        <span class="kpi-value">${r.averagePackageLpa.toFixed(2)} LPA</span>
                        <span class="kpi-sub">Across placed students</span>
                    </div>
                    <div class="kpi-card">
                        <span class="kpi-label">Recruitment Drives</span>
                        <span class="kpi-value">${r.totalJobs}</span>
                        <span class="kpi-sub">${r.openJobs} open &bull; ${r.totalApplications} applications</span>
                    </div>
                </div>

                <div class="card">
                    <div class="card-header">
                        <h2 class="card-title">Department-Wise Placement Statistics</h2>
                    </div>
                    <div class="table-wrap">
                        <table>
                            <thead>
                                <tr><th>Department</th><th>Total Students</th><th>Placed</th><th>Placement %</th><th>Visual</th><th>Avg Package</th></tr>
                            </thead>
                            <tbody>
                                ${r.departmentStats.map((d) => `
                                    <tr>
                                        <td><strong>${escapeHtml(d.department)}</strong></td>
                                        <td>${d.totalStudents}</td>
                                        <td>${d.placedStudents}</td>
                                        <td><strong>${d.placementPercentage}%</strong></td>
                                        <td style="min-width:140px;">
                                            <div class="progress-track">
                                                <div class="progress-fill" style="width:${d.placementPercentage}%"></div>
                                            </div>
                                        </td>
                                        <td>${d.averagePackageLpa > 0 ? `${d.averagePackageLpa.toFixed(2)} LPA` : "—"}</td>
                                    </tr>
                                `).join("")}
                            </tbody>
                        </table>
                    </div>
                </div>

                <div class="card">
                    <div class="card-header">
                        <h2 class="card-title">Company-Wise Hiring Statistics</h2>
                    </div>
                    <div class="table-wrap">
                        <table>
                            <thead>
                                <tr><th>Company</th><th>Industry</th><th>Jobs Posted</th><th>Applications</th><th>Selections</th><th>Max Package</th></tr>
                            </thead>
                            <tbody>
                                ${r.companyStats.map((c) => `
                                    <tr>
                                        <td><strong>${escapeHtml(c.companyName)}</strong></td>
                                        <td>${escapeHtml(c.industry)}</td>
                                        <td>${c.jobCount}</td>
                                        <td>${c.totalApplications}</td>
                                        <td><span class="badge ${c.selectedCount > 0 ? "badge-success" : "badge-neutral"}">${c.selectedCount}</span></td>
                                        <td>${c.maxPackageLpa > 0 ? `${c.maxPackageLpa.toFixed(2)} LPA` : "—"}</td>
                                    </tr>
                                `).join("")}
                            </tbody>
                        </table>
                    </div>
                </div>
            `;
        } catch (err) {
            $("#main-content").innerHTML = `<div class="alert alert-error">${escapeHtml(err.message)}</div>`;
        }
    }

    /* ================= SHELL & BOOTSTRAP ================= */
    function closeMobileSidebar() {
        $("#sidebar").classList.remove("open");
        $("#sidebar-overlay").classList.add("hidden");
    }

    function initShellEvents() {
        $("#modal-close-btn").addEventListener("click", closeModal);
        $("#modal-backdrop").addEventListener("click", (e) => {
            if (e.target === $("#modal-backdrop")) closeModal();
        });
        $("#logout-btn").addEventListener("click", async () => {
            await api("/api/auth/logout", { method: "POST" });
            state.user = null;
            renderAuthShell();
            showToast("Signed out successfully.", "info");
        });
        $("#mobile-menu-btn").addEventListener("click", () => {
            $("#sidebar").classList.add("open");
            $("#sidebar-overlay").classList.remove("hidden");
        });
        $("#sidebar-overlay").addEventListener("click", closeMobileSidebar);
    }

    async function bootstrap() {
        initAuthEvents();
        initShellEvents();
        try {
            const user = await api("/api/auth/me");
            if (user && user.authenticated) {
                onAuthenticated(user);
            } else {
                renderAuthShell();
            }
        } catch {
            renderAuthShell();
        }
    }

    document.addEventListener("DOMContentLoaded", bootstrap);
})();

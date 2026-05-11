// ═══ Configuration ═══
const API = 'http://localhost:8080/api';
let currentPage = 'dashboard';
let jobsPage = 0;

// ═══ Navigation ═══
document.querySelectorAll('.nav-item').forEach(item => {
    item.addEventListener('click', (e) => {
        e.preventDefault();
        navigateTo(item.dataset.page);
    });
});

function navigateTo(page) {
    currentPage = page;
    document.querySelectorAll('.page').forEach(p => p.classList.remove('active'));
    document.querySelectorAll('.nav-item').forEach(n => n.classList.remove('active'));
    document.getElementById('page-' + page).classList.add('active');
    document.querySelector(`[data-page="${page}"]`).classList.add('active');
    if (page === 'dashboard') loadDashboard();
    if (page === 'jobs') loadJobs();
    if (page === 'applied') loadApplied();
    if (page === 'settings') loadSettings();
}

// ═══ Toast Notifications ═══
function showToast(msg, type = 'success') {
    const c = document.getElementById('toastContainer');
    const t = document.createElement('div');
    t.className = `toast ${type}`;
    t.innerHTML = `<span class="material-symbols-rounded">${type === 'success' ? 'check_circle' : 'error'}</span>${msg}`;
    c.appendChild(t);
    setTimeout(() => t.remove(), 3000);
}

// ═══ API Helpers ═══
async function api(path, opts = {}) {
    try {
        const res = await fetch(API + path, {
            headers: { 'Content-Type': 'application/json', ...opts.headers },
            ...opts
        });
        if (!res.ok) throw new Error(`API error: ${res.status}`);
        const ct = res.headers.get('content-type');
        if (ct && ct.includes('application/pdf')) return res.blob();
        return res.json();
    } catch (e) {
        console.error('API Error:', e);
        throw e;
    }
}

// ═══ Dashboard ═══
async function loadDashboard() {
    try {
        const stats = await api('/jobs/stats');
        animateCounter('statTotal', stats.totalJobs || 0);
        animateCounter('statSaved', stats.savedJobs || 0);
        animateCounter('statApplied', stats.appliedJobs || 0);

        const sources = await api('/sources');
        animateCounter('statSources', sources.filter(s => s.enabled).length);

        // Source breakdown
        const breakdown = document.getElementById('sourceBreakdown');
        if (stats.jobsBySource && Object.keys(stats.jobsBySource).length > 0) {
            const max = Math.max(...Object.values(stats.jobsBySource), 1);
            breakdown.innerHTML = Object.entries(stats.jobsBySource).map(([name, count]) =>
                `<div class="source-bar">
                    <span class="source-bar-label">${name}</span>
                    <div class="source-bar-track">
                        <div class="source-bar-fill" style="width:${(count/max)*100}%">
                            <span class="source-bar-value">${count}</span>
                        </div>
                    </div>
                </div>`
            ).join('');
        }

        // Recent jobs
        const jobsData = await api('/jobs?size=5');
        const list = document.getElementById('recentJobsList');
        if (jobsData.jobs && jobsData.jobs.length > 0) {
            list.innerHTML = jobsData.jobs.map(j => `
                <div class="applied-item" onclick="openJobDetail(${j.id})" style="cursor:pointer">
                    <div class="applied-info">
                        <h3>${esc(j.title)}</h3>
                        <p>${esc(j.company)} · ${esc(j.location || 'N/A')}</p>
                    </div>
                    <span class="source-badge">${j.source}</span>
                </div>
            `).join('');
        }
    } catch (e) { console.error('Dashboard load error:', e); }
}

function animateCounter(id, target) {
    const el = document.getElementById(id);
    let current = 0;
    const step = Math.max(1, Math.ceil(target / 30));
    const timer = setInterval(() => {
        current += step;
        if (current >= target) { current = target; clearInterval(timer); }
        el.textContent = current;
    }, 30);
}

// ═══ Job Search ═══
async function triggerSearch() {
    const btn = document.getElementById('searchBtn') || event.target.closest('.btn');
    if (btn) { btn.disabled = true; btn.innerHTML = '<span class="spinner"></span> Searching...'; }
    setStatus('Searching...');
    try {
        const result = await api('/jobs/search', { method: 'POST' });
        showToast(`Found ${result.newJobs || 0} new jobs from ${(result.sourcesUsed || []).length} sources`);
        if (currentPage === 'dashboard') loadDashboard();
        if (currentPage === 'jobs') loadJobs();
    } catch (e) {
        showToast('Search failed: ' + e.message, 'error');
    } finally {
        if (btn) { btn.disabled = false; btn.innerHTML = '<span class="material-symbols-rounded">search</span> Search Jobs'; }
        setStatus('Ready');
    }
}

// ═══ Jobs List ═══
async function loadJobs(page = 0) {
    jobsPage = page;
    const grid = document.getElementById('jobsGrid');
    grid.innerHTML = '<div class="empty-state"><span class="spinner"></span><p>Loading jobs...</p></div>';
    try {
        const keyword = document.getElementById('jobSearchInput')?.value || '';
        const location = document.getElementById('jobLocationInput')?.value || '';
        const remote = document.getElementById('remoteToggle')?.checked || false;
        const source = document.getElementById('sourceFilter')?.value || '';
        let url = `/jobs?page=${page}&size=18`;
        if (keyword) url += `&keyword=${encodeURIComponent(keyword)}`;
        if (location) url += `&location=${encodeURIComponent(location)}`;
        if (remote) url += `&remote=true`;
        if (source) url += `&source=${source}`;

        const data = await api(url);
        if (!data.jobs || data.jobs.length === 0) {
            grid.innerHTML = '<div class="empty-state"><span class="material-symbols-rounded">work_outline</span><p>No jobs found. Try searching or adjusting filters.</p></div>';
            return;
        }
        grid.innerHTML = data.jobs.map(j => renderJobCard(j)).join('');
        renderPagination(data.totalPages, page);
    } catch (e) {
        grid.innerHTML = `<div class="empty-state"><span class="material-symbols-rounded">error</span><p>Error: ${e.message}</p></div>`;
    }
}

function filterJobs() { loadJobs(0); }

function renderJobCard(j) {
    const tags = (j.tags || '').split(',').filter(Boolean).slice(0, 4);
    return `
    <div class="job-card" onclick="openJobDetail(${j.id})">
        <span class="source-badge">${j.source}</span>
        <div class="job-card-header">
            <div>
                <div class="job-card-title">${esc(j.title)}</div>
                <div class="job-card-company">${esc(j.company)}</div>
            </div>
        </div>
        <div class="job-card-meta">
            <span class="job-meta-item"><span class="material-symbols-rounded">location_on</span>${esc(j.location || 'N/A')}</span>
            ${j.salary ? `<span class="job-meta-item"><span class="material-symbols-rounded">payments</span>${esc(j.salary)}</span>` : ''}
            ${j.datePosted ? `<span class="job-meta-item"><span class="material-symbols-rounded">schedule</span>${timeAgo(j.datePosted)}</span>` : ''}
        </div>
        <div class="job-card-tags">
            ${j.isRemote ? '<span class="tag remote">Remote</span>' : ''}
            ${tags.map(t => `<span class="tag">${esc(t.trim())}</span>`).join('')}
        </div>
        <div class="job-card-actions" onclick="event.stopPropagation()">
            <button class="btn btn-sm ${j.status==='SAVED'?'btn-warning':'btn-secondary'}" onclick="toggleSave(${j.id},'${j.status}')">
                <span class="material-symbols-rounded">${j.status==='SAVED'?'bookmark':'bookmark_border'}</span>
                ${j.status==='SAVED'?'Saved':'Save'}
            </button>
            <button class="btn btn-sm btn-success" onclick="markApplied(${j.id})">
                <span class="material-symbols-rounded">check</span> Applied
            </button>
            <button class="btn btn-sm btn-secondary" onclick="window.open('${esc(j.externalUrl)}','_blank')">
                <span class="material-symbols-rounded">open_in_new</span>
            </button>
        </div>
    </div>`;
}

function renderPagination(totalPages, current) {
    const el = document.getElementById('jobsPagination');
    if (totalPages <= 1) { el.innerHTML = ''; return; }
    let html = '';
    for (let i = 0; i < Math.min(totalPages, 10); i++) {
        html += `<button class="${i===current?'active':''}" onclick="loadJobs(${i})">${i+1}</button>`;
    }
    el.innerHTML = html;
}

// ═══ Job Detail Modal ═══
async function openJobDetail(id) {
    try {
        const j = await api(`/jobs/${id}`);
        const modal = document.getElementById('jobDetailModal');
        document.getElementById('jobDetailContent').innerHTML = `
            <span class="source-badge" style="position:static;margin-bottom:1rem;display:inline-block">${j.source}</span>
            <h2>${esc(j.title)}</h2>
            <div class="job-company">${esc(j.company)} · ${esc(j.location || 'N/A')}</div>
            ${j.salary ? `<p style="color:var(--success);font-weight:600;margin:0.5rem 0">${esc(j.salary)}</p>` : ''}
            <div class="job-description">${j.description || '<em>No description available</em>'}</div>
            <div class="modal-actions">
                <button class="btn btn-primary" onclick="window.open('${esc(j.externalUrl)}','_blank')">
                    <span class="material-symbols-rounded">open_in_new</span> Open Job Posting
                </button>
                <button class="btn btn-secondary" onclick="tailorResume(${j.id})">
                    <span class="material-symbols-rounded">description</span> Tailor Resume
                </button>
                <button class="btn btn-secondary" onclick="generateCoverLetter(${j.id})">
                    <span class="material-symbols-rounded">edit_note</span> Cover Letter
                </button>
                <button class="btn btn-success" onclick="markApplied(${j.id});closeModal()">
                    <span class="material-symbols-rounded">check</span> Mark Applied
                </button>
                <button class="btn btn-sm btn-danger" onclick="hideJob(${j.id});closeModal()">
                    <span class="material-symbols-rounded">visibility_off</span> Hide
                </button>
            </div>
            <div id="prepOutput" style="margin-top:1.5rem"></div>
        `;
        modal.classList.add('active');
    } catch (e) { showToast('Error loading job: ' + e.message, 'error'); }
}

function closeModal() { document.getElementById('jobDetailModal').classList.remove('active'); }

// ═══ Job Actions ═══
async function toggleSave(id, currentStatus) {
    const endpoint = currentStatus === 'SAVED' ? `/jobs/${id}/unsave` : `/jobs/${id}/save`;
    await api(endpoint, { method: 'PUT' });
    showToast(currentStatus === 'SAVED' ? 'Removed from saved' : 'Job saved!');
    loadJobs(jobsPage);
}

async function markApplied(id) {
    await api(`/jobs/${id}/applied`, { method: 'PUT' });
    showToast('Marked as applied! This job won\'t appear in future searches.');
    loadJobs(jobsPage);
    if (currentPage === 'dashboard') loadDashboard();
}

async function hideJob(id) {
    await api(`/jobs/${id}/hide`, { method: 'PUT' });
    showToast('Job hidden from results');
    loadJobs(jobsPage);
}

// ═══ Resume Tailoring ═══
async function tailorResume(jobId) {
    const out = document.getElementById('prepOutput');
    out.innerHTML = '<div style="display:flex;align-items:center;gap:0.5rem"><span class="spinner"></span> Generating tailored resume...</div>';
    try {
        const blob = await fetch(`${API}/prep/${jobId}/resume`, { method: 'POST' }).then(r => {
            if (!r.ok) throw new Error('Failed');
            return r.blob();
        });
        const url = URL.createObjectURL(blob);
        out.innerHTML = `<div class="card" style="border-color:var(--success)"><div class="card-body">
            <h3 style="color:var(--success);margin-bottom:0.5rem">✅ Tailored Resume Ready</h3>
            <p style="font-size:0.85rem;color:var(--text-secondary);margin-bottom:1rem">Your resume has been updated with JD-relevant skills.</p>
            <a href="${url}" download="tailored_resume.pdf" class="btn btn-primary">
                <span class="material-symbols-rounded">download</span> Download PDF
            </a></div></div>`;
    } catch (e) {
        out.innerHTML = `<p style="color:var(--danger)">Error: ${e.message}. Make sure you've uploaded your resume in Settings.</p>`;
    }
}

// ═══ Cover Letter ═══
async function generateCoverLetter(jobId) {
    const out = document.getElementById('prepOutput');
    out.innerHTML = '<div style="display:flex;align-items:center;gap:0.5rem"><span class="spinner"></span> Generating cover letter...</div>';
    try {
        const data = await api(`/prep/${jobId}/cover-letter`, { method: 'POST' });
        out.innerHTML = `<div class="card" style="border-color:var(--primary)"><div class="card-body">
            <h3 style="color:var(--primary);margin-bottom:0.5rem">📝 Cover Letter for ${esc(data.company)}</h3>
            <textarea style="width:100%;min-height:300px;background:var(--bg-secondary);border:1px solid var(--border);border-radius:var(--radius-sm);padding:1rem;color:var(--text-primary);font-family:var(--font);font-size:0.85rem;resize:vertical" id="coverLetterText">${esc(data.coverLetter)}</textarea>
            <div style="margin-top:1rem;display:flex;gap:0.5rem">
                <button class="btn btn-primary" onclick="copyCoverLetter()"><span class="material-symbols-rounded">content_copy</span> Copy</button>
            </div></div></div>`;
    } catch (e) {
        out.innerHTML = `<p style="color:var(--danger)">Error: ${e.message}</p>`;
    }
}

function copyCoverLetter() {
    const text = document.getElementById('coverLetterText').value;
    navigator.clipboard.writeText(text).then(() => showToast('Cover letter copied!'));
}

// ═══ Applied Jobs ═══
async function loadApplied() {
    const list = document.getElementById('appliedList');
    try {
        const data = await api('/jobs/applied');
        if (!data.jobs || data.jobs.length === 0) {
            list.innerHTML = '<div class="empty-state"><span class="material-symbols-rounded">check_circle</span><p>No applications yet.</p></div>';
            return;
        }
        list.innerHTML = data.jobs.map(j => `
            <div class="applied-item">
                <div class="applied-info">
                    <h3>${esc(j.title)}</h3>
                    <p>${esc(j.company)} · ${esc(j.location || 'N/A')} · ${j.source}</p>
                </div>
                <div style="display:flex;align-items:center;gap:0.8rem">
                    <span class="applied-badge">Applied</span>
                    <button class="btn btn-sm btn-secondary" onclick="window.open('${esc(j.externalUrl)}','_blank')">
                        <span class="material-symbols-rounded">open_in_new</span>
                    </button>
                </div>
            </div>
        `).join('');
    } catch (e) { list.innerHTML = `<div class="empty-state"><p>Error: ${e.message}</p></div>`; }
}

// ═══ Settings ═══
function switchTab(tab) {
    document.querySelectorAll('.settings-tabs .tab').forEach(t => t.classList.remove('active'));
    document.querySelectorAll('.tab-content').forEach(c => c.classList.remove('active'));
    document.querySelector(`[data-tab="${tab}"]`).classList.add('active');
    document.getElementById('tab-' + tab).classList.add('active');
}

async function loadSettings() {
    try {
        const profile = await api('/profile');
        document.getElementById('profileName').value = profile.name || '';
        document.getElementById('profileEmail').value = profile.email || '';
        document.getElementById('profilePhone').value = profile.phone || '';
        document.getElementById('profileLinkedin').value = profile.linkedinUrl || '';
        if (profile.resumePath) {
            document.getElementById('resumeStatus').innerHTML = `<div class="resume-status success">✅ Resume uploaded: ${profile.resumePath.split(/[/\\]/).pop()}</div>`;
        }
    } catch (e) { console.error('Load profile error:', e); }

    try {
        const prefs = await api('/profile/preferences');
        document.getElementById('prefKeywords').value = prefs.keywords || '';
        document.getElementById('prefLocations').value = prefs.locations || '';
        document.getElementById('prefExperience').value = prefs.experienceLevel || 'any';
        document.getElementById('prefTechStack').value = prefs.techStack || '';
        document.getElementById('prefRemoteOnly').checked = prefs.isRemoteOnly || false;
    } catch (e) { console.error('Load prefs error:', e); }

    try {
        const sources = await api('/sources');
        const container = document.getElementById('sourceToggles');
        container.innerHTML = sources.map(s => `
            <div class="source-toggle-item">
                <div class="source-info">
                    <span class="source-name">${s.sourceName}</span>
                    <span class="source-status">${s.lastScrapedAt ? 'Last: ' + new Date(s.lastScrapedAt).toLocaleString() : 'Never scraped'}</span>
                </div>
                <label class="toggle-label">
                    <input type="checkbox" ${s.enabled ? 'checked' : ''} onchange="toggleSource('${s.sourceName}', this.checked)">
                    <span class="toggle-switch"></span>
                </label>
            </div>
        `).join('');
    } catch (e) { console.error('Load sources error:', e); }
}

async function saveProfile() {
    await api('/profile', { method: 'PUT', body: JSON.stringify({
        name: document.getElementById('profileName').value,
        email: document.getElementById('profileEmail').value,
        phone: document.getElementById('profilePhone').value,
        linkedinUrl: document.getElementById('profileLinkedin').value
    })});
    showToast('Profile saved!');
}

async function uploadResume() {
    const file = document.getElementById('resumeFile').files[0];
    if (!file) return;
    const fd = new FormData();
    fd.append('file', file);
    try {
        const res = await fetch(`${API}/profile/resume`, { method: 'POST', body: fd });
        if (!res.ok) throw new Error('Upload failed');
        const data = await res.json();
        document.getElementById('resumeStatus').innerHTML = `<div class="resume-status success">✅ ${data.message}</div>`;
        showToast('Resume uploaded!');
    } catch (e) { showToast('Upload failed: ' + e.message, 'error'); }
}

async function savePreferences() {
    await api('/profile/preferences', { method: 'PUT', body: JSON.stringify({
        keywords: document.getElementById('prefKeywords').value,
        locations: document.getElementById('prefLocations').value,
        experienceLevel: document.getElementById('prefExperience').value,
        techStack: document.getElementById('prefTechStack').value,
        isRemoteOnly: document.getElementById('prefRemoteOnly').checked
    })});
    showToast('Preferences saved!');
}

async function toggleSource(name, enabled) {
    await api(`/sources/${name}/toggle`, { method: 'PUT', body: JSON.stringify({ enabled }) });
    showToast(`${name} ${enabled ? 'enabled' : 'disabled'}`);
}

async function saveSourceApiKey(name, key) {
    if (!key) return;
    await api(`/sources/${name}/api-key`, { method: 'PUT', body: JSON.stringify({ apiKey: key }) });
    showToast('API key saved!');
}

// ═══ Utilities ═══
function esc(str) { if (!str) return ''; const d = document.createElement('div'); d.textContent = str; return d.innerHTML; }
function setStatus(text) { document.querySelector('.status-text').textContent = text; }
function timeAgo(dateStr) {
    if (!dateStr) return '';
    const d = new Date(dateStr); const now = new Date();
    const days = Math.floor((now - d) / 86400000);
    if (days === 0) return 'Today'; if (days === 1) return 'Yesterday';
    if (days < 7) return days + 'd ago'; if (days < 30) return Math.floor(days/7) + 'w ago';
    return Math.floor(days/30) + 'mo ago';
}

// ═══ Sidebar Toggle ═══
document.getElementById('sidebarToggle').addEventListener('click', () => {
    const sb = document.getElementById('sidebar');
    const mc = document.getElementById('mainContent');
    sb.style.width = sb.style.width === '60px' ? '240px' : '60px';
    mc.style.marginLeft = sb.style.width;
    document.querySelectorAll('.nav-label, .logo-text, .status-text').forEach(el => {
        el.style.display = sb.style.width === '60px' ? 'none' : '';
    });
});

// ═══ Init ═══
loadDashboard();

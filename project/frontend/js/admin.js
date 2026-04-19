async function renderAdminPage() {
    const container = document.getElementById('page-admin');
    container.innerHTML = `
      <div class="page-header"><h1>Admin Dashboard</h1></div>
      <div id="admin-stats" class="stats-grid"><p>Loading stats...</p></div>
      <div class="card">
        <div class="card-header"><h2>All Users</h2></div>
        <div id="admin-users-list"><p>Loading...</p></div>
      </div>`;
    await loadAdminStats();
    await loadAdminUsers();
}

async function loadAdminStats() {
    try {
        const stats = await API.get('/admin/stats');
        document.getElementById('admin-stats').innerHTML = `
          <div class="stat-card"><div class="stat-value">${stats.totalUsers}</div><div class="stat-label">Users</div></div>
          <div class="stat-card"><div class="stat-value">${stats.totalEvents}</div><div class="stat-label">Events</div></div>
          <div class="stat-card"><div class="stat-value">${stats.totalGroups}</div><div class="stat-label">Groups</div></div>
          <div class="stat-card"><div class="stat-value">${stats.totalTasks}</div><div class="stat-label">Tasks</div></div>`;
    } catch (e) {
        document.getElementById('admin-stats').innerHTML = `<div class="alert alert-error">${e.message}</div>`;
    }
}

async function loadAdminUsers() {
    try {
        const users = await API.get('/admin/users');
        const container = document.getElementById('admin-users-list');
        if (!users.length) { container.innerHTML = '<div class="empty-state"><p>No users found.</p></div>'; return; }
        container.innerHTML = users.map(u => `
          <div class="list-item">
            <div class="list-item-info">
              <h4>${u.username}</h4>
              <p>${u.email} · Joined: ${u.createdAt ? u.createdAt.substring(0,10) : 'N/A'}</p>
            </div>
            <span class="badge badge-${u.role === 'admin' ? 'published' : 'draft'}">${u.role}</span>
          </div>`).join('');
    } catch (e) {
        document.getElementById('admin-users-list').innerHTML = `<div class="alert alert-error">${e.message}</div>`;
    }
}

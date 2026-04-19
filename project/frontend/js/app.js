// App router and init

function navigate(page) {
    // Hide all pages
    document.querySelectorAll('.page').forEach(p => p.style.display = 'none');

    const target = document.getElementById('page-' + page);
    if (!target) return;
    target.style.display = 'block';

    switch (page) {
        case 'events': renderEventsPage(); break;
        case 'groups': renderGroupsPage(); break;
        case 'tasks':  renderTasksPage();  break;
        case 'admin':  renderAdminPage();  break;
    }
}

function initApp() {
    const token = localStorage.getItem('token');
    const role  = localStorage.getItem('role');

    if (!token) {
        // Show login
        document.getElementById('navbar').style.display = 'none';
        document.querySelectorAll('.page').forEach(p => p.style.display = 'none');
        document.getElementById('page-login').style.display = 'block';
        renderLoginPage();
        return;
    }

    // Show app
    document.getElementById('navbar').style.display = 'flex';
    document.getElementById('nav-user').textContent = '👤 ' + (localStorage.getItem('username') || '');

    if (role === 'admin') {
        document.getElementById('nav-admin').style.display = 'inline';
    }

    // Default page
    navigate('events');
}

// Boot
window.addEventListener('DOMContentLoaded', initApp);

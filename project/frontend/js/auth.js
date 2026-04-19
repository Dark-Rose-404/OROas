function renderLoginPage() {
    document.getElementById('login-root').innerHTML = `
    <div class="auth-wrapper">
      <div class="auth-card">
        <h2>EventApp</h2>
        <div id="auth-alert"></div>
        <div id="auth-form-container"></div>
      </div>
    </div>`;
    renderLoginForm();
}

function renderLoginForm() {
    document.getElementById('auth-form-container').innerHTML = `
      <div class="form-group">
        <label>Email</label>
        <input type="email" id="login-email" placeholder="you@example.com">
      </div>
      <div class="form-group">
        <label>Password</label>
        <input type="password" id="login-password" placeholder="••••••••">
      </div>
      <button class="btn btn-primary btn-full" onclick="doLogin()">Sign In</button>
      <div class="auth-toggle">
        Don't have an account? <a onclick="renderRegisterForm()">Register</a>
      </div>`;
}

function renderRegisterForm() {
    document.getElementById('auth-form-container').innerHTML = `
      <div class="form-group">
        <label>Username</label>
        <input type="text" id="reg-username" placeholder="johndoe">
      </div>
      <div class="form-group">
        <label>Email</label>
        <input type="email" id="reg-email" placeholder="you@example.com">
      </div>
      <div class="form-group">
        <label>Password</label>
        <input type="password" id="reg-password" placeholder="••••••••">
      </div>
      <div class="form-group">
        <label>Role</label>
        <select id="reg-role">
          <option value="participant">Participant</option>
          <option value="organizer">Organizer</option>
          <option value="overseer">Overseer</option>
        </select>
      </div>
      <button class="btn btn-primary btn-full" onclick="doRegister()">Create Account</button>
      <div class="auth-toggle">
        Already have an account? <a onclick="renderLoginForm()">Sign In</a>
      </div>`;
}

function showAuthAlert(msg, type = 'error') {
    document.getElementById('auth-alert').innerHTML =
        `<div class="alert alert-${type}">${msg}</div>`;
}

async function doLogin() {
    const email    = document.getElementById('login-email').value.trim();
    const password = document.getElementById('login-password').value;
    if (!email || !password) { showAuthAlert('Please fill in all fields'); return; }
    try {
        const data = await API.post('/auth/login', { email, password });
        localStorage.setItem('token', data.token);
        localStorage.setItem('userId', data.userId);
        localStorage.setItem('username', data.username);
        localStorage.setItem('role', data.role);
        initApp();
    } catch (e) {
        showAuthAlert(e.message);
    }
}

async function doRegister() {
    const username = document.getElementById('reg-username').value.trim();
    const email    = document.getElementById('reg-email').value.trim();
    const password = document.getElementById('reg-password').value;
    const role     = document.getElementById('reg-role').value;
    if (!username || !email || !password) { showAuthAlert('Please fill in all fields'); return; }
    try {
        await API.post('/auth/register', { username, email, password, role });
        showAuthAlert('Account created! Please sign in.', 'success');
        renderLoginForm();
    } catch (e) {
        showAuthAlert(e.message);
    }
}

async function logout() {
    try { await API.post('/auth/logout'); } catch {}
    localStorage.clear();
    location.reload();
}

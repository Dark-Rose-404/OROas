async function renderTasksPage() {
    const container = document.getElementById('page-tasks');
    container.innerHTML = `
      <div class="page-header">
        <h1>Tasks</h1>
        <button class="btn btn-primary" onclick="openTaskModal()">+ New Task</button>
      </div>
      <div id="tasks-list"><p>Loading...</p></div>
      <div class="modal-overlay" id="task-modal">
        <div class="modal">
          <h3 id="task-modal-title">Create Task</h3>
          <div class="form-group"><label>Title</label><input type="text" id="tsk-title"></div>
          <div class="form-group"><label>Description</label><textarea id="tsk-desc"></textarea></div>
          <div class="form-group"><label>Due Date</label><input type="date" id="tsk-due"></div>
          <div class="form-group"><label>Status</label>
            <select id="tsk-status">
              <option value="todo">To Do</option>
              <option value="in_progress">In Progress</option>
              <option value="done">Done</option>
            </select>
          </div>
          <input type="hidden" id="tsk-id">
          <div class="modal-footer">
            <button class="btn btn-outline" onclick="closeTaskModal()">Cancel</button>
            <button class="btn btn-primary" onclick="submitTask()">Save</button>
          </div>
        </div>
      </div>`;
    await loadTasks();
}

async function loadTasks() {
    try {
        const tasks = await API.get('/tasks');
        const container = document.getElementById('tasks-list');
        if (!tasks.length) {
            container.innerHTML = '<div class="empty-state"><p>No tasks yet.</p></div>';
            return;
        }
        container.innerHTML = `<div class="card"><div>` +
            tasks.map(t => `
              <div class="list-item">
                <div class="list-item-info">
                  <h4>${t.title}</h4>
                  <p>${t.description || ''} ${t.dueDate ? '· Due: ' + t.dueDate : ''}</p>
                </div>
                <div class="list-item-actions">
                  <span class="badge badge-${t.status || 'todo'}">${(t.status || 'todo').replace('_',' ')}</span>
                  <button class="btn btn-secondary btn-sm" onclick="editTask(${JSON.stringify(t).replace(/"/g,'&quot;')})">Edit</button>
                  <button class="btn btn-danger btn-sm" onclick="deleteTask(${t.id})">Delete</button>
                </div>
              </div>`).join('') + `</div></div>`;
    } catch (e) {
        document.getElementById('tasks-list').innerHTML = `<div class="alert alert-error">${e.message}</div>`;
    }
}

function openTaskModal() {
    document.getElementById('task-modal-title').textContent = 'Create Task';
    document.getElementById('tsk-id').value = '';
    document.getElementById('tsk-title').value = '';
    document.getElementById('tsk-desc').value = '';
    document.getElementById('tsk-due').value = '';
    document.getElementById('tsk-status').value = 'todo';
    document.getElementById('task-modal').classList.add('open');
}

function editTask(task) {
    document.getElementById('task-modal-title').textContent = 'Edit Task';
    document.getElementById('tsk-id').value    = task.id;
    document.getElementById('tsk-title').value = task.title;
    document.getElementById('tsk-desc').value  = task.description || '';
    document.getElementById('tsk-due').value   = task.dueDate || '';
    document.getElementById('tsk-status').value = task.status || 'todo';
    document.getElementById('task-modal').classList.add('open');
}

function closeTaskModal() { document.getElementById('task-modal').classList.remove('open'); }

async function submitTask() {
    const id    = document.getElementById('tsk-id').value;
    const body  = {
        title:      document.getElementById('tsk-title').value,
        description:document.getElementById('tsk-desc').value,
        dueDate:    document.getElementById('tsk-due').value || null,
        status:     document.getElementById('tsk-status').value,
        eventId:    1,
        assignedTo: parseInt(localStorage.getItem('userId')) || 1,
    };
    try {
        if (id) await API.put('/tasks/' + id, body);
        else    await API.post('/tasks', body);
        closeTaskModal();
        await loadTasks();
    } catch (e) { alert(e.message); }
}

async function deleteTask(id) {
    if (!confirm('Delete this task?')) return;
    try {
        await API.delete('/tasks/' + id);
        await loadTasks();
    } catch (e) { alert(e.message); }
}

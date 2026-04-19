async function renderEventsPage() {
    const container = document.getElementById('page-events');
    container.innerHTML = `
      <div class="page-header">
        <h1>Events</h1>
        <button class="btn btn-primary" onclick="openEventModal()">+ New Event</button>
      </div>
      <div id="events-list" class="grid-2"><p>Loading...</p></div>
      ${eventModal()}`;
    await loadEvents();
}

async function loadEvents() {
    try {
        const events = await API.get('/events');
        const container = document.getElementById('events-list');
        if (!events.length) {
            container.innerHTML = '<div class="empty-state"><p>No events yet. Create one!</p></div>';
            return;
        }
        container.innerHTML = events.map(e => `
          <div class="card">
            <div class="card-header">
              <h2>${e.title}</h2>
              <span class="badge badge-${e.state}">${e.state}</span>
            </div>
            <p style="color:#666;font-size:.9rem;margin-bottom:.75rem;">${e.description || 'No description'}</p>
            <p style="font-size:.85rem;color:#888;">📍 ${e.location || 'TBA'} &nbsp;|&nbsp; 👥 Max: ${e.maxParticipants || '∞'}</p>
            <div style="margin-top:1rem;display:flex;gap:.5rem;">
              <button class="btn btn-secondary btn-sm" onclick="openEditEventModal(${JSON.stringify(e).replace(/"/g,'&quot;')})">Edit</button>
              <button class="btn btn-danger btn-sm" onclick="deleteEvent(${e.id})">Delete</button>
            </div>
          </div>`).join('');
    } catch (e) {
        document.getElementById('events-list').innerHTML = `<div class="alert alert-error">${e.message}</div>`;
    }
}

function eventModal(event = null) {
    const isEdit = !!event;
    return `
    <div class="modal-overlay" id="event-modal">
      <div class="modal">
        <h3>${isEdit ? 'Edit Event' : 'Create Event'}</h3>
        <div class="form-group"><label>Title</label>
          <input type="text" id="ev-title" value="${isEdit ? event.title : ''}">
        </div>
        <div class="form-group"><label>Description</label>
          <textarea id="ev-desc">${isEdit ? (event.description || '') : ''}</textarea>
        </div>
        <div class="form-group"><label>Location</label>
          <input type="text" id="ev-location" value="${isEdit ? (event.location || '') : ''}">
        </div>
        <div class="form-group"><label>Max Participants</label>
          <input type="number" id="ev-max" value="${isEdit ? event.maxParticipants : ''}">
        </div>
        <div class="form-group"><label>Status</label>
          <select id="ev-state">
            ${['draft','published','cancelled','completed'].map(s =>
              `<option value="${s}" ${isEdit && event.state===s ? 'selected' : ''}>${s}</option>`
            ).join('')}
          </select>
        </div>
        <div class="modal-footer">
          <button class="btn btn-outline" onclick="closeEventModal()">Cancel</button>
          <button class="btn btn-primary" onclick="${isEdit ? `saveEvent(${event.id})` : 'createEvent()'}">
            ${isEdit ? 'Save' : 'Create'}
          </button>
        </div>
      </div>
    </div>`;
}

function openEventModal() {
    document.getElementById('event-modal').classList.add('open');
}

function openEditEventModal(event) {
    const container = document.getElementById('page-events');
    // Replace modal
    const old = document.getElementById('event-modal');
    if (old) old.remove();
    container.insertAdjacentHTML('beforeend', eventModal(event));
    document.getElementById('event-modal').classList.add('open');
}

function closeEventModal() {
    document.getElementById('event-modal').classList.remove('open');
}

async function createEvent() {
    const body = {
        title:           document.getElementById('ev-title').value,
        description:     document.getElementById('ev-desc').value,
        location:        document.getElementById('ev-location').value,
        maxParticipants: parseInt(document.getElementById('ev-max').value) || 0,
        state:           document.getElementById('ev-state').value,
        organizerId:     parseInt(localStorage.getItem('userId')) || 1,
    };
    try {
        await API.post('/events', body);
        closeEventModal();
        await loadEvents();
    } catch (e) { alert(e.message); }
}

async function saveEvent(id) {
    const body = {
        title:           document.getElementById('ev-title').value,
        description:     document.getElementById('ev-desc').value,
        location:        document.getElementById('ev-location').value,
        maxParticipants: parseInt(document.getElementById('ev-max').value) || 0,
        state:           document.getElementById('ev-state').value,
    };
    try {
        await API.put('/events/' + id, body);
        closeEventModal();
        await loadEvents();
    } catch (e) { alert(e.message); }
}

async function deleteEvent(id) {
    if (!confirm('Delete this event?')) return;
    try {
        await API.delete('/events/' + id);
        await loadEvents();
    } catch (e) { alert(e.message); }
}

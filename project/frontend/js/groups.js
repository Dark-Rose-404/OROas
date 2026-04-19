async function renderGroupsPage() {
    const container = document.getElementById('page-groups');
    container.innerHTML = `
      <div class="page-header">
        <h1>Groups</h1>
        <button class="btn btn-primary" onclick="openGroupModal()">+ New Group</button>
      </div>
      <div id="groups-list" class="grid-2"><p>Loading...</p></div>
      <div class="modal-overlay" id="group-modal">
        <div class="modal">
          <h3>Create Group</h3>
          <div class="form-group"><label>Name</label><input type="text" id="grp-name"></div>
          <div class="form-group"><label>Description</label><textarea id="grp-desc"></textarea></div>
          <div class="modal-footer">
            <button class="btn btn-outline" onclick="closeGroupModal()">Cancel</button>
            <button class="btn btn-primary" onclick="createGroup()">Create</button>
          </div>
        </div>
      </div>`;
    await loadGroups();
}

async function loadGroups() {
    try {
        const groups = await API.get('/groups');
        const container = document.getElementById('groups-list');
        if (!groups.length) {
            container.innerHTML = '<div class="empty-state"><p>No groups yet.</p></div>';
            return;
        }
        container.innerHTML = groups.map(g => `
          <div class="card">
            <div class="card-header">
              <h2>${g.name}</h2>
            </div>
            <p style="color:#666;font-size:.9rem;margin-bottom:.75rem;">${g.description || 'No description'}</p>
            <div style="display:flex;gap:.5rem;">
              <button class="btn btn-secondary btn-sm" onclick="viewMembers(${g.id}, '${g.name}')">Members</button>
              <button class="btn btn-danger btn-sm" onclick="deleteGroup(${g.id})">Delete</button>
            </div>
          </div>`).join('');
    } catch (e) {
        document.getElementById('groups-list').innerHTML = `<div class="alert alert-error">${e.message}</div>`;
    }
}

function openGroupModal()  { document.getElementById('group-modal').classList.add('open'); }
function closeGroupModal() { document.getElementById('group-modal').classList.remove('open'); }

async function createGroup() {
    const body = {
        name:        document.getElementById('grp-name').value,
        description: document.getElementById('grp-desc').value,
        organizerId: parseInt(localStorage.getItem('userId')) || 1,
    };
    try {
        await API.post('/groups', body);
        closeGroupModal();
        await loadGroups();
    } catch (e) { alert(e.message); }
}

async function deleteGroup(id) {
    if (!confirm('Delete this group?')) return;
    try {
        await API.delete('/groups/' + id);
        await loadGroups();
    } catch (e) { alert(e.message); }
}

async function viewMembers(groupId, groupName) {
    try {
        const members = await API.get('/groups/' + groupId + '/members');
        const list = members.length
            ? members.map(m => `<div class="list-item"><div class="list-item-info"><h4>${m.username}</h4><p>${m.email}</p></div></div>`).join('')
            : '<div class="empty-state"><p>No members yet.</p></div>';
        alert(`Members of "${groupName}":\n${members.map(m => m.username).join(', ') || 'None'}`);
    } catch (e) { alert(e.message); }
}

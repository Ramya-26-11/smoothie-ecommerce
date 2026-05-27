// Thin API wrapper — handles auth headers and error parsing
const Api = (() => {
  async function request(path, options = {}) {
    const token = Auth.getToken();
    const headers = { 'Content-Type': 'application/json', ...(options.headers || {}) };
    if (token) headers['Authorization'] = 'Bearer ' + token;

    const res = await fetch(API_BASE + path, { ...options, headers });

    if (res.status === 401) { Auth.logout(); return; }

    const data = res.headers.get('content-type')?.includes('json') ? await res.json() : null;

    if (!res.ok) {
      const msg = data?.error || data?.message || 'Request failed';
      throw new Error(msg);
    }
    return data;
  }

  const get    = (path)         => request(path);
  const post   = (path, body)   => request(path, { method: 'POST',   body: JSON.stringify(body) });
  const put    = (path, body)   => request(path, { method: 'PUT',    body: JSON.stringify(body) });
  const patch  = (path, body)   => request(path, { method: 'PATCH',  body: body ? JSON.stringify(body) : undefined });
  const del    = (path)         => request(path, { method: 'DELETE' });

  async function upload(path, formData) {
    const token = Auth.getToken();
    const headers = {};
    if (token) headers['Authorization'] = 'Bearer ' + token;
    const res = await fetch(API_BASE + path, { method: 'POST', headers, body: formData });
    const data = res.headers.get('content-type')?.includes('json') ? await res.json() : null;
    if (!res.ok) throw new Error(data?.error || 'Upload failed');
    return data;
  }

  return { get, post, put, patch, del, upload };
})();

// Toast utility
function toast(message, type = 'success') {
  let container = document.querySelector('.toast-container');
  if (!container) {
    container = document.createElement('div');
    container.className = 'toast-container';
    document.body.appendChild(container);
  }
  const el = document.createElement('div');
  el.className = `toast toast-${type}`;
  el.textContent = message;
  container.appendChild(el);
  setTimeout(() => el.remove(), 3500);
}

// Auth helpers — token storage and user state
const Auth = (() => {
  const TOKEN_KEY = 'sk_token';
  const USER_KEY  = 'sk_user';

  function save(jwtResponse) {
    localStorage.setItem(TOKEN_KEY, jwtResponse.token);
    localStorage.setItem(USER_KEY, JSON.stringify({
      id:       jwtResponse.id,
      name:     jwtResponse.name,
      email:    jwtResponse.email,
      userType: jwtResponse.userType,
    }));
  }

  function getToken() { return localStorage.getItem(TOKEN_KEY); }

  function getUser() {
    const raw = localStorage.getItem(USER_KEY);
    return raw ? JSON.parse(raw) : null;
  }

  function isLoggedIn() { return !!getToken(); }

  function isAdmin()    { const u = getUser(); return u && u.userType === 'ADMIN'; }
  function isB2B()      { const u = getUser(); return u && u.userType === 'B2B'; }

  function logout() {
    localStorage.removeItem(TOKEN_KEY);
    localStorage.removeItem(USER_KEY);
    window.location.href = '/login.html';
  }

  function requireLogin() {
    if (!isLoggedIn()) { window.location.href = '/login.html'; return false; }
    return true;
  }

  function requireAdmin() {
    if (!isAdmin()) { window.location.href = '/index.html'; return false; }
    return true;
  }

  return { save, getToken, getUser, isLoggedIn, isAdmin, isB2B, logout, requireLogin, requireAdmin };
})();

// Update navbar based on auth state
function updateNavbar() {
  const user = Auth.getUser();
  const authLinks = document.getElementById('auth-links');
  if (!authLinks) return;

  if (user) {
    authLinks.innerHTML = `
      <li><a href="/orders.html">My Orders</a></li>
      ${Auth.isAdmin() ? '<li><a href="/admin/dashboard.html">Admin</a></li>' : ''}
      <li><a href="#" onclick="Auth.logout()">Logout (${user.name.split(' ')[0]})</a></li>
    `;
  } else {
    authLinks.innerHTML = `
      <li><a href="/login.html">Login</a></li>
      <li><a href="/register.html" class="btn btn-white btn-sm">Sign Up</a></li>
    `;
  }
}

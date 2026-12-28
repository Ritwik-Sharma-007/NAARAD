function applyStoredTheme() {
  const stored = localStorage.getItem('naarad-theme');
  const theme = stored || 'dark';
  document.documentElement.setAttribute('data-theme', theme);
}

function toggleTheme() {
  const current = document.documentElement.getAttribute('data-theme') || 'dark';
  const next = current === 'dark' ? 'light' : 'dark';
  document.documentElement.setAttribute('data-theme', next);
  localStorage.setItem('naarad-theme', next);
  document.dispatchEvent(new CustomEvent('themechange', { detail: { theme: next } }));
}

document.addEventListener('DOMContentLoaded', () => {
  const btn = document.getElementById('themeToggleBtn');
  if (btn) btn.addEventListener('click', toggleTheme);
});

function showToast(message) {
  let toast = document.getElementById('naarad-toast');
  if (!toast) {
    toast = document.createElement('div');
    toast.id = 'naarad-toast';
    toast.className = 'toast';
    document.body.appendChild(toast);
  }
  toast.textContent = message;
  toast.classList.add('show');
  clearTimeout(window.__toastTimer);
  window.__toastTimer = setTimeout(() => toast.classList.remove('show'), 3200);
}

(function () {
  const prefersReduced = window.matchMedia('(prefers-reduced-motion: reduce)').matches;

  /* ---- Custom cursor glow ---- */
  const glow = document.getElementById('cursorGlow');
  if (glow && !prefersReduced && window.matchMedia('(pointer: fine)').matches) {
    let mx = 0, my = 0, cx = 0, cy = 0;
    document.addEventListener('mousemove', (e) => { mx = e.clientX; my = e.clientY; });
    function animateCursor() {
      cx += (mx - cx) * 0.12;
      cy += (my - cy) * 0.12;
      glow.style.transform = `translate(${cx - 150}px, ${cy - 150}px)`;
      requestAnimationFrame(animateCursor);
    }
    animateCursor();
  } else if (glow) {
    glow.style.display = 'none';
  }

  /* ---- Stagger reveal on load ---- */
  function revealElements() {
    document.querySelectorAll('[data-reveal]').forEach((el, i) => {
      el.style.setProperty('--reveal-delay', `${i * 0.08}s`);
      requestAnimationFrame(() => el.classList.add('revealed'));
    });
  }

  /* ---- 3D tilt on panels ---- */
  document.querySelectorAll('[data-tilt]').forEach((card) => {
    if (prefersReduced) return;
    card.addEventListener('mousemove', (e) => {
      const rect = card.getBoundingClientRect();
      const x = (e.clientX - rect.left) / rect.width - 0.5;
      const y = (e.clientY - rect.top) / rect.height - 0.5;
      card.style.transform = `perspective(800px) rotateY(${x * 8}deg) rotateX(${-y * 8}deg) translateZ(0)`;
    });
    card.addEventListener('mouseleave', () => {
      card.style.transform = '';
    });
  });

  /* ---- Magnetic buttons ---- */
  document.querySelectorAll('[data-magnetic]').forEach((btn) => {
    if (prefersReduced) return;
    btn.addEventListener('mousemove', (e) => {
      const rect = btn.getBoundingClientRect();
      const x = e.clientX - rect.left - rect.width / 2;
      const y = e.clientY - rect.top - rect.height / 2;
      btn.style.transform = `translate(${x * 0.15}px, ${y * 0.15}px)`;
    });
    btn.addEventListener('mouseleave', () => { btn.style.transform = ''; });
  });

  /* ---- Glitch brand on hover ---- */
  document.querySelectorAll('.brand-glitch').forEach((brand) => {
    brand.addEventListener('mouseenter', () => brand.classList.add('glitch-active'));
    brand.addEventListener('mouseleave', () => brand.classList.remove('glitch-active'));
  });

  /* ---- Animated stat counters ---- */
  document.querySelectorAll('[data-count]').forEach((el) => {
    const target = parseInt(el.dataset.count, 10);
    if (isNaN(target) || prefersReduced) { el.textContent = target; return; }
    let current = 0;
    const step = Math.max(1, Math.floor(target / 30));
    const tick = () => {
      current = Math.min(current + step, target);
      el.textContent = current;
      if (current < target) requestAnimationFrame(tick);
    };
    tick();
  });

  /* ---- Typing effect ---- */
  document.querySelectorAll('[data-type]').forEach((el) => {
    const text = el.dataset.type;
    if (!text || prefersReduced) return;
    el.textContent = '';
    let i = 0;
    const type = () => {
      if (i <= text.length) {
        el.textContent = text.slice(0, i);
        i++;
        setTimeout(type, 35 + Math.random() * 25);
      }
    };
    setTimeout(type, 400);
  });

  /* ---- Table row hover ripple ---- */
  document.querySelectorAll('.record-table tbody tr:not(.empty-row)').forEach((row) => {
    row.addEventListener('mouseenter', () => row.classList.add('row-hover'));
    row.addEventListener('mouseleave', () => row.classList.remove('row-hover'));
  });

  /* ---- Input focus glow trail ---- */
  document.querySelectorAll('input, select, textarea').forEach((input) => {
    input.addEventListener('focus', () => input.closest('.form-field, .input-wrap')?.classList.add('focused'));
    input.addEventListener('blur', () => input.closest('.form-field, .input-wrap')?.classList.remove('focused'));
  });

  /* ---- Voice mode toggle animation ---- */
  document.querySelectorAll('.toggle-group input[type="radio"]').forEach((radio) => {
    radio.addEventListener('change', () => {
      document.querySelectorAll('.toggle-group label').forEach((l) => l.classList.remove('toggle-active'));
      radio.closest('label')?.classList.add('toggle-active');
    });
    if (radio.checked) radio.closest('label')?.classList.add('toggle-active');
  });

  document.addEventListener('DOMContentLoaded', revealElements);
  if (document.readyState !== 'loading') revealElements();
})();

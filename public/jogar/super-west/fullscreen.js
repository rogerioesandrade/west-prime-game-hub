// Shared by the SCORM player and its two launchers.
function setupFlightFullscreen(target, button, mobile, onTurn) {
  const doc = target.ownerDocument;
  const orientation = matchMedia('(orientation: landscape)');
  const element = () => doc.fullscreenElement || doc.webkitFullscreenElement;
  const request = target.requestFullscreen || target.webkitRequestFullscreen;
  let pending = false;
  function sync() {
    button.textContent = element() ? 'Sair da tela cheia' : 'Tela cheia';
    button.setAttribute('aria-pressed', String(Boolean(element())));
  }
  async function enter() {
    if (!request || element() || pending) return;
    pending = true;
    try {
      await request.call(target);
    } catch {
      button.textContent = 'Toque para tela cheia';
    } finally {
      pending = false;
    }
  }
  button.hidden = !request;
  button.onclick = async () => {
    if (!element()) return enter();
    try { await (doc.exitFullscreen || doc.webkitExitFullscreen).call(doc); }
    finally { sync(); }
  };
  function turn(landscape) {
    if (!mobile()) return;
    if (onTurn) onTurn(landscape);
    if (landscape) enter();
  }
  // Viewport changes cover older devices. Screen events also carry the physical gesture.
  orientation.addEventListener('change', e => turn(e.matches));
  window.screen.orientation?.addEventListener('change', () => turn(window.screen.orientation.type.startsWith('landscape')));
  doc.addEventListener('fullscreenchange', sync);
  doc.addEventListener('webkitfullscreenchange', sync);
  sync();
  return enter;
}

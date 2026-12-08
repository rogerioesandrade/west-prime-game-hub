import {createScorm12Runtime} from '../../scorm-runtime.mjs';
const key='west-prime:super-west:v2.7';
let saved={};
try { saved=JSON.parse(localStorage.getItem(key)||'{}'); } catch {}
window.API=createScorm12Runtime(saved, values=>localStorage.setItem(key,JSON.stringify(values))).api;
setupFlightFullscreen(document.getElementById('stage'),document.getElementById('flight-fullscreen'),()=>document.body.classList.contains('mobile'));
const loading = document.getElementById('loading');
const retry = document.getElementById('retry');
const touch = matchMedia('(pointer: coarse)');
function syncOrientationHint() {
  document.body.classList.toggle('mobile', touch.matches);
}
syncOrientationHint();
touch.addEventListener('change', syncOrientationHint);

async function start() {
  retry.hidden = true;
  loading.querySelector('h1').textContent = 'Carregando Super West…';
  let directory;
  try {
    const response = await fetch('../../scorm/super-west/current.json', {cache: 'no-store'});
    if (!response.ok) throw new Error();
    ({directory} = await response.json());
    if (!/^v\d+\.\d+\.\d+$/.test(directory)) throw new Error();
  } catch {
    loading.querySelector('h1').textContent = 'Não foi possível carregar o jogo.';
    retry.hidden = false;
    return;
  }
  const frame = document.createElement('iframe');
  frame.title = 'Super West · Patrulha dos EPIs';
  frame.src = '../../scorm/super-west/' + directory + '/index.html?device=mobile&hostFullscreen=1';
  frame.allowFullscreen = true;
  document.getElementById('stage').prepend(frame);
  loading.hidden = true;
  window.addEventListener('message', event => {
    if (event.source !== frame.contentWindow || event.origin !== location.origin) return;
    if (event.data?.superWest === 'hub') location.assign('../../');
    if (event.data?.superWest === 'exit-fullscreen' && (document.fullscreenElement || document.webkitFullscreenElement))
      (document.exitFullscreen || document.webkitExitFullscreen).call(document);
  });
  frame.focus();
}
retry.onclick = start;
start();
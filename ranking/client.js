// Loaded after the SCORM arcade UI when a public leaderboard endpoint is configured.
function enableSharedRanking(endpoint, publishableKey = '') {
  if (publishableKey && new URL(endpoint).pathname.endsWith('/super_west_ranking')) {
    endpoint = new URL('super_west_board_34', endpoint).href;
  }
  sharedBoard=true;
  const rpcHeaders={apikey:publishableKey,'Content-Type':'application/json'};
  startVerifiedRun=async()=>{
    const response=await fetch(new URL('super_west_start_34',endpoint),{method:'POST',headers:rpcHeaders,body:'{}',cache:'no-store'});
    if(!response.ok)throw Error('Não foi possível abrir a partida no ranking.');
    return response.json();
  };
  const form = document.getElementById('entry-form');
  const field = document.getElementById('arcade-name');
  const status = document.getElementById('rank-status');
  const empty = document.getElementById('empty-leaders');
  if (publishableKey && typeof loadFullBoard !== 'undefined') {
    loadFullBoard = async () => {
      const url = new URL('super_west_full_34', endpoint);
      const response = await fetch(url, {method:'POST',headers:{apikey:publishableKey,'Content-Type':'application/json'},body:'{}',cache:'no-store'});
      if (!response.ok) throw new Error('Ranking indisponível');
      return bestScores(await response.json());
    };
  }
  let revision = 0;
  let saving = false;
  let getting = false;
  let received = false;
  entries = [];
  document.getElementById('rank-title').textContent = 'Ranking geral';
  showRows(document.getElementById('leaders'), 10);
  empty.hidden = false;
  empty.textContent = 'Carregando recordes…';

  async function update(options = {},url=endpoint) {
    const version = ++revision;
    if (publishableKey) {
      options = {method:'POST', body:'{}', ...options, headers:{'Content-Type':'application/json',apikey:publishableKey}};
    }
    const response = await fetch(url, {cache:'no-store', credentials:'omit', signal:AbortSignal.timeout(10000), ...options});
    if (!response.ok) throw new Error('Ranking indisponível');
    const rows = await response.json();
    if (!Array.isArray(rows)) throw new Error('Resposta inválida');
    if (version !== revision) return;
    entries = bestScores(rows);
    received = true;boardReady=true;attachTarget();
    showRows(document.getElementById('leaders'), 10);
    showRows();
    empty.textContent = 'Nenhum placar registrado';
    empty.hidden = entries.length > 0;
  }
  async function refresh() {
    if (document.hidden || saving || getting) return;
    getting = true;
    try { await update(); }
    catch { if (!received) empty.textContent = 'Ranking temporariamente indisponível'; }
    finally { getting = false; }
  }
  refresh();
  document.addEventListener('visibilitychange', refresh);
  window.addEventListener('online', refresh);
  const timer = setInterval(() => {
    if (!document.querySelector('.panel').hidden || pauseMenu.open || rankMenu.open) refresh();
  }, 3000);
  window.addEventListener('pagehide', () => clearInterval(timer), {once:true});

  form.onsubmit = async event => {
    event.preventDefault();
    const name = nameKey(field.value);
    if (mode!=='ranked' || saving || submitted) return;
    if (!/^[A-Z]{1,10}$/.test(name)) { field.setCustomValidity('Digite seu nome.'); field.reportValidity(); return; }
    if(!runToken){
      status.textContent='Esta partida não tem registro de início online. Inicie uma nova ranqueada com internet para disputar o ranking.';
      return;
    }
    saving = true;
    const button = document.getElementById('register-score');
    const skip = document.getElementById('skip-score');skip.disabled=true;
    button.disabled = true;
    status.textContent = 'Registrando placar…';
    try {
      await update({method:'POST', headers:{'Content-Type':'application/json'},
                    body:JSON.stringify({player_name:name,ticket:runToken,events:progress.history||''})},new URL('super_west_finish_34',endpoint));
    } catch {
      status.textContent = 'Não foi possível enviar. Confira a conexão e tente novamente.';
      saving = false;
      skip.disabled=false;button.disabled=false;
      return;
    }
    submitted = true;
    saving = false;
    const place = entries.findIndex(row => row.name === name) + 1;
    finishSlot();
    if (api && !closed) {
      api.LMSSetValue('cmi.core.lesson_status','completed');
      api.LMSSetValue('cmi.core.exit','');
      api.LMSCommit('');
      api.LMSFinish('');
    }
    closed = true;
    form.hidden = true;
    status.textContent = place ? place+'º lugar · '+name : 'Placar fora dos dez primeiros.';
    const back = document.getElementById('rank-return');
    back.hidden = false;
    back.focus();
  };
}

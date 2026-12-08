import {createScorm12Runtime} from '../../scorm-runtime.mjs';
const key='west-prime:super-west:v2.7';
let saved={};
try { saved=JSON.parse(localStorage.getItem(key)||'{}'); } catch {}
window.API=createScorm12Runtime(saved, values=>localStorage.setItem(key,JSON.stringify(values))).api;
setupFlightFullscreen(document.getElementById('stage'),document.getElementById('flight-fullscreen'),()=>document.body.classList.contains('mobile'));
for(const button of document.querySelectorAll('[data-device]')){
  button.onclick=async ()=>{
    const choices=document.querySelectorAll('[data-device]');
    choices.forEach(choice=>choice.disabled=true);
    let directory;
    try {
      const response=await fetch('../../scorm/super-west/current.json',{cache:'no-store'});
      if(!response.ok) throw new Error();
      ({directory}=await response.json());
      if(!/^v\d+\.\d+\.\d+$/.test(directory)) throw new Error();
    } catch {
      document.querySelector('#loading h1').textContent='Falha ao consultar o jogo. Selecione o dispositivo para tentar novamente.';
      choices.forEach(choice=>choice.disabled=false);
      return;
    }
    const mobile=button.dataset.device==='mobile';
    document.body.classList.toggle('mobile',mobile);
    document.getElementById('loading').hidden=true;
    const frame=document.createElement('iframe');
    frame.title='Super West · Patrulha dos EPIs';
    frame.src='../../scorm/super-west/'+directory+'/index.html?device='+button.dataset.device+'&hostFullscreen=1';
    frame.allowFullscreen=true;
    document.getElementById('stage').prepend(frame);
    window.addEventListener('message',event=>{
      if(event.source!==frame.contentWindow || event.origin!==location.origin)return;
      if(event.data?.superWest==='hub')location.assign('../../');
      if(event.data?.superWest==='exit-fullscreen' && (document.fullscreenElement || document.webkitFullscreenElement))
        (document.exitFullscreen||document.webkitExitFullscreen).call(document);
    });
    frame.focus();
  };
}

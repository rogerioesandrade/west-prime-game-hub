import {createScorm12Runtime} from '../../scorm-runtime.mjs';
const key='west-prime:super-west:v2.7';
let saved={};
try { saved=JSON.parse(localStorage.getItem(key)||'{}'); } catch {}
window.API=createScorm12Runtime(saved, values=>localStorage.setItem(key,JSON.stringify(values))).api;
for(const button of document.querySelectorAll('[data-device]')){
  button.onclick=()=>{
    const mobile=button.dataset.device==='mobile';
    document.body.classList.toggle('mobile',mobile);
    document.getElementById('loading').hidden=true;
    const frame=document.createElement('iframe');
    frame.title='Super West · Patrulha dos EPIs';
    frame.src='../../scorm/super-west/v2.10.0/index.html?device='+button.dataset.device;
    frame.allowFullscreen=true;
    document.getElementById('stage').prepend(frame);
    frame.focus();
  };
}

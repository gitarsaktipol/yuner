/* dipasang sebelum aplikasi: menghitung bunyi, puncak keras, jeda bingkai, tugas panjang */
module.exports=function(){
  window.__P={osc:0,buf:0,live:0,maxLive:0,peak:0,clip:0,blk:0,err:[],lt:[],fr:[],in:[],lat:[]};
  addEventListener('error',e=>__P.err.push(e.message)); addEventListener('unhandledrejection',e=>__P.err.push('janji: '+(e.reason&&e.reason.message||e.reason)));
  try{ new PerformanceObserver(l=>l.getEntries().forEach(e=>__P.lt.push([Math.round(e.startTime),Math.round(e.duration)]))).observe({entryTypes:['longtask']}); }catch(e){}
  const A=AudioContext.prototype, B=BaseAudioContext.prototype, x=B.createOscillator, y=B.createBufferSource;
  const tr=n=>{ __P.live++; __P.maxLive=Math.max(__P.maxLive,__P.live); n.addEventListener('ended',()=>__P.live--); };
  B.createOscillator=function(){ __P.osc++; const n=x.call(this); tr(n); return n; }; B.createBufferSource=function(){ __P.buf++; const n=y.call(this); tr(n); return n; };
  const con=AudioNode.prototype.connect;
  AudioNode.prototype.connect=function(d){ const r=con.apply(this,arguments); if(d instanceof AudioDestinationNode && !(this.context instanceof OfflineAudioContext) && !this.context.__t){ const c=this.context, me=this; c.__t=1;
    const code="registerProcessor('m',class extends AudioWorkletProcessor{constructor(){super();this.p=0;this.c=0;this.n=0;this.s=0;this.w=0;this.port.onmessage=e=>{this.w=1;this.t=currentTime}}process(i){const x=i[0][0];if(x){let q=0;for(let k=0;k<x.length;k++){const a=Math.abs(x[k]);if(a>this.p)this.p=a;if(a>1)this.c++;q+=x[k]*x[k]}this.s+=q;}if(++this.n>=37){this.port.postMessage([this.p,this.c,Math.sqrt(this.s/(this.n*128)),currentTime]);this.p=this.c=this.n=this.s=0}return true}})";
    c.audioWorklet.addModule(URL.createObjectURL(new Blob([code],{type:'text/javascript'}))).then(()=>{ const n=new AudioWorkletNode(c,'m',{numberOfOutputs:0,channelCount:1,channelCountMode:'explicit'}); con.call(me,n); n.port.onmessage=e=>{ const v=e.data; __P.blk++; __P.peak=Math.max(__P.peak,v[0]); __P.clip+=v[1]; (__P.rms||(__P.rms=[])).push(+v[2].toFixed(4)); }; }).catch(e=>__P.err.push('ukur '+e.message)); } return r; };
  let l=0; (function f(t){ if(l) __P.fr.push(t-l); l=t; requestAnimationFrame(f); })(0);
  window.__reset=()=>{ Object.assign(__P,{osc:0,buf:0,maxLive:__P.live,peak:0,clip:0,blk:0,lt:[],fr:[],in:[],rms:[]}); };
  window.__stat=()=>{ const s=__P.fr.slice().sort((a,b)=>a-b), q=k=>+(s[Math.min(s.length-1,Math.floor(s.length*k))]||0).toFixed(0), n=__P.in.slice().sort((a,b)=>a-b);
    return {bingkai:s.length,tengah:q(.5),p95:q(.95),p99:q(.99),maks:q(1),'>50':s.filter(x=>x>50).length,'>100':s.filter(x=>x>100).length,tugasPanjang:__P.lt.length,ltMaks:Math.max(0,...__P.lt.map(x=>x[1])),tekanMs:n.length?+n[n.length>>1].toFixed(1):null,tekanMaks:n.length?+n[n.length-1].toFixed(1):null,osc:__P.osc,sampel:__P.buf,suaraBersamaan:__P.maxLive,sisaHidup:__P.live,puncak:+__P.peak.toFixed(2),pecah:__P.clip,err:__P.err.slice(0,5),lite:document.body.classList.contains('lite')}; };
};

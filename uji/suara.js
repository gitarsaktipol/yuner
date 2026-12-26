// Beli ketiga suara di Toko suara (skor tiruan) lalu main Arcade dengan tiap suara lewat sentuhan jari sungguhan (piano di layar)
const {sleep,ck,tab}=require('./scenes'), probe=require('./probe');
module.exports=async(p,shot,dir)=>{ const R={}; const E=(f,a)=>p.evaluate(f,a);
 await p.send('Page.addScriptToEvaluateOnNewDocument',{source:'('+probe.toString()+')()'});
 await E(()=>{ const l=JSON.parse(localStorage['yg.arcPlayers']); l[0].hb=350000; l[0].intro=[...Array(26).keys()]; l[0].own=[]; l[0].spent=0; l[0].voice=''; localStorage['yg.arcPlayers']=JSON.stringify(l); localStorage['yg.tempoOn']='1'; localStorage['yg.bpm']='70'; }).catch(e=>console.log('siapkan',e.message));
 await p.send('Page.reload'); await sleep(6000); await tab(p,'arcade'); await sleep(5000);
 await ck(p,'#agShop'); await sleep(900); await shot(dir+'/toko-1.jpg');
 const tap=async sel=>{ const q=await E(s=>{ const r=document.querySelector(s).getBoundingClientRect(); return [r.left+r.width/2,r.top+r.height/2]; },sel); await p.send('Input.dispatchTouchEvent',{type:'touchStart',touchPoints:[{x:q[0],y:q[1]}]}); await sleep(60); await p.send('Input.dispatchTouchEvent',{type:'touchEnd',touchPoints:[]}); await sleep(450); };
 for(const v of ['string','trumpet','synth']){ await tap('[data-buy="'+v+'"]'); await tap('[data-buy="'+v+'"]'); await sleep(3500); const s=await E(()=>{ const x=JSON.parse(localStorage['yg.arcPlayers'])[0]; return {own:x.own,spent:x.spent,pakai:x.voice,saldo:document.querySelector('#shopBal').textContent,pesan:document.querySelector('#shopMsg').textContent}; }); console.log('BELI',v,JSON.stringify(s)); }
 await shot(dir+'/toko-2.jpg');
 for(const v of ['','string','trumpet','synth']){ const n=v||'bawaan';
  await E(()=>__reset()); await tap('[data-play="'+(v||'piano')+'"]'); await sleep(4500); const d=await E(()=>__stat()); console.log('DENGAR',n,JSON.stringify(d));
  if(await E(v=>!document.querySelector('[data-use="'+v+'"]').disabled,v)) await tap('[data-use="'+v+'"]');
  await ck(p,'#shopBack'); await sleep(700); for(const s of ['#arcNext1','#arcNext2','#arcNext3','#arcPlay']){ await ck(p,s); await sleep(700); } await sleep(1500); await E(()=>{ const a=document.querySelector('#pvpGo'); if(a.getClientRects().length) a.click(); }); await E(()=>{__reset(); window.__pos=[];});
  // robot jari: sentuh tuts yang diminta tepat waktu lewat Input.dispatchTouchEvent
  const t0=Date.now(); let last=-1,benar=0; while(Date.now()-t0<20000){ const q=await E(()=>{ const T=__T,pr=T.pr,tp=T.tp; if(!pr.playing||!pr.score||pr.done||pr.paused||!tp.run||!tp.beat) return null; const i=pr.idx[pr.pos]; const now=performance.now(); if(tp.beat[i]==null||now<tp.readyEnd||now<tp.t0+tp.beat[i]*tp.beatMs-40) return null; const N=T.n(T.ids(i)[0]); const m=N.m-T.sh(), k=document.querySelector('#pkeys i[data-m="'+m+'"]'); if(!k) return null; const r=k.getBoundingClientRect(); return {pos:pr.pos,x:r.left+r.width/2,y:r.top+r.height*.7,d:Math.min(N.d*0.75,3)*tp.beatMs}; }); if(q&&q.pos!==last){ last=q.pos; benar++; await p.send('Input.dispatchTouchEvent',{type:'touchStart',touchPoints:[{x:q.x,y:q.y}]}); await sleep(Math.max(80,q.d-60)); await p.send('Input.dispatchTouchEvent',{type:'touchEnd',touchPoints:[]}); } else await sleep(15); }
  await shot(dir+'/main-'+n+'.jpg'); const s=await E(()=>({...__stat(),hijau:document.querySelectorAll('#pscore .st-ok').length,stage:document.querySelector('#pstageLbl').textContent.trim().slice(0,12),nilai:__T.pr.lastPct})); console.log('MAIN',n,'sentuhan',benar,JSON.stringify(s)); R[n]={d,s};
  await ck(p,'#pclose'); await sleep(700); await ck(p,'#pqYes'); await sleep(1500); await ck(p,'#agShop'); await sleep(900); }
 return R; };

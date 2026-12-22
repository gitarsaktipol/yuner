// HP diputar bolak-balik di tiap menu: tombol utama harus tetap di atas menu bawah
const s=require('./scenes').S, {sleep}=require('./scenes'); s.length=0;
const cek=`(()=>{const v=innerHeight,t=document.querySelector('.tabs').getBoundingClientRect(),o=[];for(const q of ['#start','#metGo','#mlatNext','#mlatBack','#pgo','#mscFormNav']){const e=document.querySelector(q);if(!e)continue;const r=e.getBoundingClientRect();if(!r.height||!t.height)continue;if(r.bottom>t.top+2&&r.top<t.bottom)o.push(q+' '+Math.round(r.bottom)+'>'+Math.round(t.top))}return innerWidth+'x'+v+' '+(o.join(',')||'ok')})()`;
s.push({n:'putar',w:100,f:async p=>{ const vp=p.viewportSize(), cdp=await p.context().newCDPSession(p);
 const rot=async L=>{ await cdp.send('Emulation.setSafeAreaInsetsOverride',{insets:L?{top:24,bottom:0,left:40,right:48}:{top:40,bottom:48,left:0,right:0}}); await p.setViewportSize(L?{width:vp.height,height:vp.width}:vp); await sleep(500); };
 for(const t of ['tuner','latih','score']){ await p.evaluate(t=>document.querySelector('.tabs [data-tab="'+t+'"]').click(),t); if(t==='latih') for(let i=0;i<4;i++){ await p.evaluate(()=>document.querySelector('#mlatNext').click()); await sleep(250);} await sleep(300);
  for(const L of [1,0,1,0]){ await rot(L); console.log(t, await p.evaluate(cek)); } } }});
require('./lokal.js');

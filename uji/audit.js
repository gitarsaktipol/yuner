// dijalankan di halaman: kembalikan daftar masalah
module.exports = function(){
  const out=[]; const vis=e=>{ const c=getComputedStyle(e), r=e.getBoundingClientRect(); if(!e.isConnected||c.visibility==='hidden'||c.display==='none'||r.width<2||r.height<2) return false; for(let p=e;p;p=p.parentElement){ const s=getComputedStyle(p); if(+s.opacity<.05||s.display==='none') return false; } return true; };
  const pb=document.createElement('div'); pb.style.cssText='position:fixed;visibility:hidden;top:env(safe-area-inset-top);left:env(safe-area-inset-left);right:env(safe-area-inset-right);bottom:env(safe-area-inset-bottom)'; document.body.appendChild(pb);
  const S=pb.getBoundingClientRect(); pb.remove(); const safe={l:S.left,t:S.top,r:S.right,b:S.bottom};
  const nm=e=>{ if(!e||!e.tagName) return '?'; let s=e.id?'#'+e.id:e.tagName.toLowerCase()+(e.className&&e.className.baseVal===undefined&&e.className?'.'+String(e.className).trim().split(/\s+/).slice(0,2).join('.'):''); if(!e.id){ const p=e.closest('[id]'); if(p) s='#'+p.id+' '+s; const t=(e.getAttribute('aria-label')||e.textContent||'').trim().slice(0,18); if(t) s+=' "'+t+'"'; } return s; };
  // lapisan teratas yang menutup layar
  const tops=['#permOv','.pwOv:not([hidden])','#aintro','#pquit','#pconnSheet','#phill','#pplay','#tab-arcade','#loginGate'];
  let root=document.body; for(const q of tops){ const e=[...document.querySelectorAll(q)].find(x=>!x.hidden&&vis(x)); if(e){ root=e; break; } }
  const sel='button,select,input:not([type=file]),textarea,a[href],summary,[role=button],label.chk,label.sound,.agsi-btn';
  const els=[...root.querySelectorAll(sel)].filter(vis);
  const save=[]; document.querySelectorAll('*').forEach(e=>{ if(e.scrollTop||e.scrollLeft) save.push([e,e.scrollTop,e.scrollLeft]); }); const wy=scrollY;
  const kb=e=>e.closest('#kb,#pkeys,#sfret,.fretb');
  for(const e of els){ if(kb(e)) continue;
    if(e.matches('input[type=checkbox]')) continue;
    e.scrollIntoView({block:'center',inline:'center',behavior:'instant'});
    const r=e.getBoundingClientRect(), pts=[[.5,.5],[.5,.12],[.5,.88],[.1,.5],[.9,.5]]; let cov=0,by=null,off=0;
    for(const [a,b] of pts){ const x=r.left+r.width*a,y=r.top+r.height*b; if(x<0||y<0||x>=innerWidth||y>=innerHeight){ off++; continue; } const h=document.elementFromPoint(x,y); if(h&&(e.contains(h)||h.contains(e)&&h.closest('label,button')===h||h.tagName==='LABEL'&&h.contains(e))) continue; const lab=h&&h.closest('label'); if(lab&&lab.contains(e)) continue; cov++; by=by||h; }
    if(off) out.push({k:'LUAR LAYAR',e:nm(e),n:off+'/5',r:[r.left,r.top,r.right,r.bottom].map(Math.round)});
    if(cov&&!(e.disabled&&getComputedStyle(e).pointerEvents==='none')) out.push({k:'TERTUTUP',e:nm(e),n:cov+'/5',by:nm(by),r:[r.left,r.top,r.right,r.bottom].map(Math.round)});
    const o=2;  const sb=[]; if(r.top<safe.t-o) sb.push('status'); if(r.bottom>safe.b+o) sb.push('bawah'); if(r.left<safe.l-o) sb.push('kiri'); if(r.right>safe.r+o) sb.push('kanan'); if(sb.length&&!off) out.push({k:'BILAH SISTEM',e:nm(e),n:sb.join(),r:[r.left,r.top,r.right,r.bottom].map(Math.round)});
    // teks keluar dari tombol
    if(!e.matches('select,input,textarea')){ const w=document.createTreeWalker(e,4); let t,bad=0; while(t=w.nextNode()){ if(!t.data.trim()) continue; const g=document.createRange(); g.selectNodeContents(t); const q=g.getBoundingClientRect(); if(q.width<1) continue; const el=t.parentElement; if(q.left<r.left-1.5||q.right>r.right+1.5||q.top<r.top-4||q.bottom>r.bottom+4) bad=1; if(el.scrollWidth>el.clientWidth+1&&getComputedStyle(el).overflow!=='visible'&&el.clientWidth) bad=bad||2; } if(bad) out.push({k:bad===1?'TEKS KELUAR':'TEKS TERPOTONG',e:nm(e)}); }
    if(r.height<24&&!e.matches('a,.linkbtn')&&!kb(e)) out.push({k:'KECIL',e:nm(e),n:Math.round(r.width)+'x'+Math.round(r.height)});
  }
  document.querySelectorAll('*').forEach(e=>{ if(e.scrollTop) e.scrollTop=0; }); save.forEach(([e,t,l])=>{ e.scrollTop=t; e.scrollLeft=l; }); scrollTo(0,wy);
  // tombol saling tumpang tindih pada posisi diam
  const R=els.filter(e=>!kb(e)&&!e.matches('input[type=checkbox],label')).map(e=>[e,e.getBoundingClientRect()]);
  const clip=(e,r)=>{ let b={l:r.left,t:r.top,r:r.right,b:r.bottom}; for(let p=e.parentElement;p;p=p.parentElement){ const s=getComputedStyle(p); if(/auto|scroll|hidden/.test(s.overflowY+s.overflowX)&&p!==document.body&&p!==document.documentElement){ const q=p.getBoundingClientRect(); b.l=Math.max(b.l,q.left); b.t=Math.max(b.t,q.top); b.r=Math.min(b.r,q.right); b.b=Math.min(b.b,q.bottom); } } return b; };
  const B=R.map(([e,r])=>[e,clip(e,r)]).filter(([,b])=>b.r-b.l>2&&b.b-b.t>2);
  for(let i=0;i<B.length;i++) for(let j=i+1;j<B.length;j++){ const [a,p]=B[i],[b,q]=B[j]; if(a.contains(b)||b.contains(a)) continue; const w=Math.min(p.r,q.r)-Math.max(p.l,q.l),h=Math.min(p.b,q.b)-Math.max(p.t,q.t); const fx=x=>{ for(let p=x;p&&p!==document.body;p=p.parentElement){ const c=getComputedStyle(p).position; if(c==='fixed'||c==='sticky') return true; } return false; }; const sc=document.documentElement.scrollHeight>innerHeight+40||root.matches('.pwOv')||[...root.querySelectorAll('.wxSet,.connSheet')].length; if(w>3&&h>3&&!(fx(a)!==fx(b)&&sc)&&!root.matches('.pwOv')) out.push({k:'TUMPANG TINDIH (diam)',e:nm(a),by:nm(b),n:Math.round(w)+'x'+Math.round(h)}); }
  if(document.documentElement.scrollWidth>innerWidth+1) out.push({k:'LEBAR MELEBIHI LAYAR',e:'halaman',n:document.documentElement.scrollWidth+'>'+innerWidth});
  // layar yang seharusnya tidak menggulir tapi isinya terpotong
  for(const q of ['#pplay','#tab-arcade','#aintro','.agPage:not([hidden])','.agOpts','.agHero','.pstage','#pboard','#pquit']) document.querySelectorAll(q).forEach(e=>{ if(vis(e)&&e.scrollHeight>e.clientHeight+3&&!/auto|scroll/.test(getComputedStyle(e).overflowY)) out.push({k:'ISI LEBIH TINGGI',e:nm(e),n:e.scrollHeight+'>'+e.clientHeight}); });
  return {w:innerWidth,h:innerHeight,safe:[safe.t,innerWidth-safe.r,innerHeight-safe.b,safe.l].map(Math.round),out};
};

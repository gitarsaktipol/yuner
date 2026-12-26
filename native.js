/* FerTune — jembatan aplikasi Android (Capacitor).
   File ini HANYA dimuat bila halaman dibuka dari aplikasi FerTune Play Store versi Capacitor
   (user agent berisi "FerTuneApp", lihat app/capacitor.config.json). Di browser biasa file ini tidak dimuat.

   WebView Android tidak punya beberapa fitur Chrome yang dipakai FerTune. Di sini dibuat penggantinya dengan
   bentuk yang SAMA, jadi kode index.html hampir tidak perlu tahu sedang berjalan di aplikasi:
   - navigator.requestMIDIAccess  → plug-in FerMidi (MIDI bawaan Android, keyboard lewat kabel USB/OTG)
   - getDigitalGoodsService + PaymentRequest (langganan Google Play) → plug-in FerBilling
   - navigator.vibrate, navigator.wakeLock, screen.orientation.lock/unlock → plug-in FerDevice
   - navigator.permissions.query('midi'/'microphone') → status dari Android
   - unduhan file (a.download dengan blob:) → disimpan ke folder Download/FerTune
   - window.FTNative.googleSignIn → Masuk dengan Google native (dipakai bindAcct di index.html)
   Plug-in dipanggil saat dibutuhkan (bukan saat file dimuat), jadi aman walau jembatan Capacitor siap belakangan. */
(function(){
  'use strict';
  if(window.FTNative) return;
  var PLAY='https://play.google.com/billing', cache={};
  function plug(n){
    var C=window.Capacitor;
    if(!C) throw new Error('Capacitor belum siap');
    if(!cache[n]) cache[n]=(C.registerPlugin?C.registerPlugin(n):(C.Plugins&&C.Plugins[n]));
    if(!cache[n]) throw new Error('Plug-in '+n+' tidak ada');
    return cache[n];
  }
  function call(n,m,arg){ try{ return plug(n)[m](arg||{}); }catch(e){ return Promise.reject(e); } }

  /* Penanda: dibuka dari aplikasi Play Store (dipakai appSource/inPlayApp di index.html). */
  try{ localStorage.setItem('yg.src','playstore'); }catch(e){}
  document.documentElement.classList.add('in-capapp');

  window.FTNative={
    app:true,
    googleSignIn:function(clientId,nonce){ return call('FerGoogle','signIn',{clientId:clientId,nonce:nonce}); },
    openSettings:function(){ return call('FerDevice','openSettings'); },
    info:function(){ return call('FerDevice','info'); },
    updateInfo:function(){ return call('FerDevice','updateInfo'); },   /* {available,code} dari Google Play (aplikasi sesudah 2.0.11) */
    openStore:function(){ return call('FerDevice','openStore'); },
    hideKeyboard:function(){ call('FerDevice','hideKeyboard').catch(function(){}); }   /* aplikasi lama: tidak ada, cukup blur() */
  };

  /* ---------- MIDI ---------- */
  var midiAcc=null, midiP=null;
  function mkInput(d){
    return {id:String(d.id), name:d.name||'Perangkat MIDI', manufacturer:d.manufacturer||'', type:'input',
            state:'connected', connection:'open', version:'', onmidimessage:null, onstatechange:null,
            addEventListener:function(t,f){ if(t==='midimessage') this.onmidimessage=f; },
            removeEventListener:function(t){ if(t==='midimessage') this.onmidimessage=null; },
            open:function(){ return Promise.resolve(this); }, close:function(){ return Promise.resolve(this); }};
  }
  function midiDevices(list){
    var A=midiAcc, seen={}, changed=[];
    (list||[]).forEach(function(d){
      var id=String(d.id); seen[id]=1;
      if(!A.inputs.has(id)){ var inp=mkInput(d); A.inputs.set(id,inp); changed.push(inp); }
    });
    A.inputs.forEach(function(inp,id){ if(!seen[id]){ inp.state='disconnected'; inp.connection='closed'; A.inputs.delete(id); changed.push(inp); } });
    changed.forEach(function(p){
      var ev={port:p,type:'statechange'};
      try{ if(typeof A.onstatechange==='function') A.onstatechange(ev); }catch(e){ console.error(e); }
      A._l.forEach(function(f){ try{ f(ev); }catch(e){} });
    });
  }
  /* Keyboard yang sudah dicolok dibuka Android sesaat SESUDAH start() menjawab, jadi daftarnya ditanya lagi beberapa kali */
  function midiScan(){ return call('FerMidi','start').then(function(r){ if(midiAcc && r && r.devices) midiDevices(r.devices); },function(){}); }
  document.addEventListener('visibilitychange',function(){ if(!document.hidden && midiP) midiP.then(midiScan,function(){}); });
  navigator.requestMIDIAccess=function(){
    if(midiP) return midiP.then(function(a){ return midiScan().then(function(){ return a; }); });   /* "Cari ulang": tanya Android lagi */
    var M; try{ M=plug('FerMidi'); }catch(e){ return Promise.reject(e); }
    midiAcc={inputs:new Map(), outputs:new Map(), sysexEnabled:false, onstatechange:null, _l:[],
      addEventListener:function(t,f){ if(t==='statechange') this._l.push(f); },
      removeEventListener:function(t,f){ this._l=this._l.filter(function(x){ return x!==f; }); }};
    midiP=Promise.resolve(M.addListener('midi',function(ev){
      var inp=midiAcc.inputs.get(String(ev.id)); if(!inp) return;
      var e={data:Uint8Array.from(ev.d||[]), timeStamp:performance.now(), target:inp, currentTarget:inp, type:'midimessage'};
      if(typeof inp.onmidimessage==='function') inp.onmidimessage(e);
    })).then(function(){
      return M.addListener('devices',function(r){ midiDevices(r.devices); });
    }).then(function(){ return M.start(); }).then(function(r){
      (r.devices||[]).forEach(function(d){ var id=String(d.id); if(!midiAcc.inputs.has(id)) midiAcc.inputs.set(id,mkInput(d)); });
      [300,1000,2200].forEach(function(t){ setTimeout(midiScan,t); });
      return midiAcc;
    }).catch(function(e){
      midiP=null;
      var err=new Error('MIDI tidak didukung HP ini'); err.name='NotSupportedError'; throw err;
    });
    return midiP;
  };

  /* ---------- Izin ---------- */
  if(navigator.permissions && navigator.permissions.query){
    var q0=navigator.permissions.query.bind(navigator.permissions);
    navigator.permissions.query=function(d){
      var n=d&&d.name;
      if(n==='midi') return Promise.resolve({name:'midi',state:'granted',onchange:null});
      if(n==='microphone') return call('FerDevice','micState').then(function(r){ return {name:n,state:r.state,onchange:null}; },function(){ return q0(d); });
      return q0(d);
    };
  }
  if(navigator.mediaDevices && navigator.mediaDevices.getUserMedia){
    var gum=navigator.mediaDevices.getUserMedia.bind(navigator.mediaDevices);
    navigator.mediaDevices.getUserMedia=function(c){
      var p=gum(c);
      function asked(){ call('FerDevice','micAsked').catch(function(){}); }
      p.then(asked,asked);
      return p;
    };
  }

  /* ---------- Getar, layar menyala, layar miring ---------- */
  navigator.vibrate=function(p){
    var a = typeof p==='number' ? [p] : (p&&p.length!=null ? Array.prototype.slice.call(p) : []);
    call('FerDevice','vibrate',{pattern:a.map(function(x){ return Math.max(0,+x||0); })}).catch(function(){});
    return true;
  };
  try{
    Object.defineProperty(navigator,'wakeLock',{configurable:true,value:{request:function(){
      return call('FerDevice','keepAwake',{on:true}).then(function(){
        return {type:'screen',released:false,onrelease:null,addEventListener:function(){},removeEventListener:function(){},
          release:function(){ this.released=true; return call('FerDevice','keepAwake',{on:false}).catch(function(){}); }};
      });
    }}});
  }catch(e){}
  if(screen.orientation){
    try{
      screen.orientation.lock=function(o){
        var m=/landscape/.test(o)?'landscape':/portrait/.test(o)?'portrait':'any';
        return call('FerDevice','orientation',{mode:m});
      };
      screen.orientation.unlock=function(){ call('FerDevice','orientation',{mode:'any'}).catch(function(){}); };
    }catch(e){}
  }

  /* ---------- Langganan Google Play ---------- */
  window.getDigitalGoodsService=function(url){
    if(url!==PLAY) return Promise.reject(new Error('unsupported'));
    return Promise.resolve({
      getDetails:function(ids){ return call('FerBilling','getDetails',{ids:ids||[]}).then(function(r){ return r.items||[]; }); },
      listPurchases:function(){ return call('FerBilling','listPurchases').then(function(r){ return r.purchases||[]; }); },
      listPurchaseHistory:function(){ return call('FerBilling','listPurchases').then(function(r){ return r.purchases||[]; }); },
      consume:function(){ return Promise.resolve(); }
    });
  };
  var PR0=window.PaymentRequest;
  function FerPR(methods,details,opts){
    var m=methods&&methods[0];
    if(!m || m.supportedMethods!==PLAY){
      if(PR0) return new PR0(methods,details,opts);
      throw new TypeError('PaymentRequest tidak didukung');
    }
    this._sku=m.data&&m.data.sku;
  }
  FerPR.prototype.canMakePayment=function(){ return Promise.resolve(true); };
  FerPR.prototype.abort=function(){ return Promise.resolve(); };
  FerPR.prototype.show=function(){
    return call('FerBilling','buy',{sku:this._sku}).then(function(r){
      return {methodName:PLAY, details:(r&&r.purchaseToken)?{purchaseToken:r.purchaseToken}:{pending:!!(r&&r.pending)},
              complete:function(){ return Promise.resolve(); }};
    },function(e){
      var err=new Error(e&&e.message||'Pembelian gagal'); err.name=(e&&e.code==='AbortError')?'AbortError':'OperationError'; throw err;
    });
  };
  window.PaymentRequest=FerPR;

  /* ---------- Unduhan file (Ekspor PDF / gambar / MIDI) ---------- */
  function toast(t){
    var d=document.createElement('div');
    d.textContent=t;
    d.style.cssText='position:fixed;left:50%;bottom:calc(24px + env(safe-area-inset-bottom,0px));transform:translateX(-50%);z-index:100000;'+
      'background:#2b2140;color:#fff;padding:10px 16px;border-radius:14px;font:600 14px/1.35 system-ui,sans-serif;max-width:86vw;text-align:center;box-shadow:0 6px 20px rgba(0,0,0,.25)';
    document.body.appendChild(d); setTimeout(function(){ d.remove(); },4200);
  }
  function saveHref(href,name){
    fetch(href).then(function(r){ return r.blob(); }).then(function(b){
      return new Promise(function(res,rej){ var fr=new FileReader(); fr.onload=function(){ res([String(fr.result),b.type]); }; fr.onerror=rej; fr.readAsDataURL(b); });
    }).then(function(x){
      var data=x[0].slice(x[0].indexOf(',')+1);
      return call('FerDevice','saveFile',{name:name||'fertune',mime:x[1]||'application/octet-stream',data:data});
    }).then(function(r){
      if(r && r.where && r.where!=='share') toast('✅ "'+name+'" tersimpan di folder '+r.where);
    },function(e){ toast('⚠️ File belum bisa disimpan: '+(e&&e.message||e)); });
  }
  var click0=HTMLAnchorElement.prototype.click;
  HTMLAnchorElement.prototype.click=function(){
    var h=this.getAttribute('href')||'';
    if(this.hasAttribute('download') && /^(blob:|data:)/.test(h)){ saveHref(this.href,this.getAttribute('download')||this.download); return; }
    return click0.apply(this,arguments);
  };
  document.addEventListener('click',function(e){
    var a=e.target&&e.target.closest&&e.target.closest('a[download]'); if(!a) return;
    var h=a.getAttribute('href')||'';
    if(/^(blob:|data:)/.test(h)){ e.preventDefault(); saveHref(a.href,a.getAttribute('download')); }
  },true);
})();

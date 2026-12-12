"use strict";
const root = document.getElementById("monitor");
const estado = document.getElementById("estado");
const fmt = new Intl.NumberFormat("es-PE", {maximumFractionDigits:2});
const put = (id, value) => { document.getElementById(id).textContent = value; };
const number = (v, unit="") => Number.isFinite(v) && v >= 0 ? fmt.format(v)+unit : "No disponible";
const ids = ["saludH2","latenciaH2Ms","solicitudes","errores5xx","promedioMs","maximoMs","cpuProceso","heap","hilos","ultima"];
const muestras = [];
function graficar(m) {
    const a = Number.isFinite(m.promedioMs) && m.promedioMs >= 0 ? m.promedioMs : null;
    const b = m.saludH2 === "DISPONIBLE" && m.ultimaComprobacionEpochMs > 0 && Number.isFinite(m.latenciaH2Ms) && m.latenciaH2Ms >= 0 ? m.latenciaH2Ms : null;
    muestras.push({a,b}); if(muestras.length > 40) muestras.shift();
    const canvas = document.getElementById("tendencia"), c = canvas.getContext("2d");
    if(!c) return;
    const w=canvas.width,h=canvas.height,left=70,right=20,top=18,bottom=30;
    const max=Math.max(1,...muestras.flatMap(p=>[p.a,p.b]).filter(v=>v!==null));
    const x=i=>left+i*(w-left-right)/Math.max(1,muestras.length-1);
    const y=v=>h-bottom-v*(h-top-bottom)/max;
    c.clearRect(0,0,w,h); c.font="13px Arial"; c.fillStyle="#475467";
    for(let i=0;i<=4;i++){const v=max*i/4; c.strokeStyle="#e2e8f0"; c.beginPath();c.moveTo(left,y(v));c.lineTo(w-right,y(v));c.stroke();c.fillText(fmt.format(v),4,y(v)+4);}
    for(const [key,color] of [["a","#245ee8"],["b","#087e60"]]){
        c.strokeStyle=color;c.fillStyle=color;c.lineWidth=2;c.beginPath();let active=false;
        muestras.forEach((p,i)=>{if(p[key]===null){active=false;return;} if(active)c.lineTo(x(i),y(p[key]));else c.moveTo(x(i),y(p[key]));active=true;});c.stroke();
        muestras.forEach((p,i)=>{if(p[key]!==null){c.beginPath();c.arc(x(i),y(p[key]),3,0,Math.PI*2);c.fill();}});
    }
    put("muestras",muestras.length+" muestras en esta sesi\u00f3n (ms)." );
}
async function actualizar() {
    const abort = new AbortController();
    const timeout = setTimeout(() => abort.abort(), 10000);
    try {
        const r = await fetch(root.dataset.endpoint, {credentials:"same-origin",cache:"no-store",signal:abort.signal});
        if (r.redirected || r.status === 401) { location.assign(root.dataset.login); return; }
        if (r.status === 403) { estado.className="alert error"; estado.textContent="Acceso denegado"; for (const id of ids) put(id,"\u2014"); return; }
        if (!r.ok || !(r.headers.get("content-type") || "").includes("application/json")) throw new Error("Respuesta no disponible");
        const m = await r.json();
        put("saludH2", m.saludH2);
        graficar(m);
        for (const id of ["latenciaH2Ms","promedioMs","maximoMs"]) put(id, id === "latenciaH2Ms" && !m.ultimaComprobacionEpochMs ? "Pendiente" : number(m[id]," ms"));
        for (const id of ["solicitudes","errores5xx","hilos"]) put(id,number(m[id]));
        put("cpuProceso",number(m.cpuProceso*100," %"));
        put("heap",number(m.heapBytes/1048576," MiB") + (m.heapMaxBytes>0 ? " / "+number(m.heapMaxBytes/1048576," MiB") : ""));
        put("ultima",m.ultimaComprobacionEpochMs>0 ? new Date(m.ultimaComprobacionEpochMs).toLocaleString("es-PE") : "Pendiente");
        estado.className = "alert "+(m.saludH2 === "DISPONIBLE" ? "success" : "error");
        estado.textContent = "\xdaltima consulta: "+new Date().toLocaleTimeString("es-PE")+" \xb7 H2: "+m.saludH2;
    } catch(e) {
        for (const id of ids) put(id,"\u2014");
        estado.className="alert error"; estado.textContent="No se pudieron obtener m\xe9tricas actuales. Se reintentar\xe1 autom\xe1ticamente.";
    } finally { clearTimeout(timeout); setTimeout(actualizar,15000); }
}
actualizar();

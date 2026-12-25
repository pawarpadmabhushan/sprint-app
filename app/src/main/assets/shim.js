/* Phone-to-phone link over local Wi-Fi/hotspot, in place of the online services */
(()=>{
const me=Math.random().toString(36).slice(2,10),subs={},peers={},seen=new Set(),docSubs={},querySubs=[];
let pres={},onPeers=()=>{},n=0;
let results={};try{results=JSON.parse(localStorage.getItem('results')||'{}')}catch(e){}
const docs={};
const send=m=>Android.send(JSON.stringify({...m,from:me}));
const list=()=>[{peer:me,sameTab:true,presence:pres},...Object.entries(peers).map(([p,v])=>({peer:p,sameTab:false,presence:v.pres}))];
const store=p=>p.startsWith('results/')?results:docs;
const snap=p=>({id:p.split('/')[1],exists:!!store(p)[p],data:()=>({...store(p)[p]})});
const query=f=>{const d=Object.keys(results).sort((a,b)=>results[b].at-results[a].at).slice(0,100).map(snap);f({docs:d,empty:!d.length})};
function apply(p,v){const s=store(p);v?s[p]=v:delete s[p];
 if(s===results){try{localStorage.setItem('results',JSON.stringify(results))}catch(e){}querySubs.forEach(query)}
 else (docSubs[p]||[]).forEach(f=>f(snap(p)))}
function write(p,v){apply(p,v);const m={k:'d',p,v,id:me+(++n)};[0,120,350,800].forEach(t=>setTimeout(()=>send(m),t))}
window.__rx=text=>{let m;try{m=JSON.parse(text)}catch(e){return}
 if(m.from===me)return;
 if(m.k==='p'){peers[m.from]={pres:m.v,at:Date.now()};onPeers({peers:list()})}
 else if(m.k==='e')subs[m.t]&&subs[m.t]({data:m.d,peer:m.from,sameTab:false});
 else if(m.k==='d'&&!seen.has(m.id)){seen.add(m.id);apply(m.p,m.v)}};
setInterval(()=>{send({k:'p',v:pres});for(const p in peers)if(Date.now()-peers[p].at>4000){delete peers[p];onPeers({peers:list()})}},1000);
const room={presence:async v=>{pres=v;send({k:'p',v})},onPeers:f=>{onPeers=f},on:(t,f)=>{subs[t]=f},emit:async(t,d)=>send({k:'e',t,d}),peers:list};
const db={doc:p=>({set:async v=>write(p,v),delete:async()=>write(p,null),
  onSnapshot:f=>{(docSubs[p]=docSubs[p]||[]).push(f);if(docs[p])f(snap(p));return()=>{docSubs[p]=docSubs[p].filter(x=>x!==f)}}}),
 collection:()=>({orderBy(){return this},limit(){return this},onSnapshot:f=>{querySubs.push(f);query(f)}})};
const downloads={save:async({filename,data})=>new Promise((ok,no)=>{const r=new FileReader();r.onload=()=>Android.savePng(r.result.split(',')[1])?ok():no();r.readAsDataURL(data)})};
window.claude={use:async k=>({db,room,downloads}[k]||null)};
})();

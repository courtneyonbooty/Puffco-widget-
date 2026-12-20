'use strict';
const dark=['#151515','#222222','#303030','#f3f3f0','#c3c3c0','#f3f3f0'];
const light=['#f4f3ef','#ffffff','#e8e7e3','#202020','#505050','#202020'];
const themes={System:null,Dark:dark,Light:light,...catalog.themes};
const defaults=()=>({version:1,theme:'Dark',f:false,details:false,motion:true,smoke:true,hold:false,haptic:true,lock:false,curves:structuredClone(catalog.curves),favs:['0','1','2'],books:{},icon:'split'});
const chamber=(name='3DXL',finish='onyx',limit=40)=>({id:id(),name,finish,limit,uses:0,total:0,cleans:[],fits:[]});
function freshBook(){const c=chamber();c.fits.push(Date.now());return {finish:'onyx',parts:[c],runs:[],batt:[],profiles:[],originals:[]}}
const KEY='pplus.phone.v1';
function validateArchive(x){
 check(x?.version===1&&typeof x.theme==='string'&&Object.hasOwn(themes,x.theme)&&typeof x.books==='object'&&x.books,'Choose a Puffco+ iPhone backup.');
 check(Array.isArray(x.curves)&&x.curves.length>0&&x.curves.length<=250&&new Set(x.curves.map(c=>c.id)).size===x.curves.length&&Array.isArray(x.favs)&&x.favs.length<=3);
 x.curves.forEach(validateCurve);
 check(['split','pure','spectrum','thermal','smoked_glass','christmas'].includes(x.icon)&&!Array.isArray(x.books));
 for(const field of ['f','details','motion','smoke','hold','lock'])check(typeof x[field]==='boolean');
 check(x.favs.every(k=>typeof k==='string'&&(/^[0-3]$/.test(k)||x.curves.some(c=>c.id===k)))&&new Set(x.favs).size===x.favs.length);
 const dateValue=v=>Number.isSafeInteger(v)&&v>0&&v<8640000000000000;
 const level=v=>Number.isInteger(v)&&v>=0&&v<=100;
 check(Object.keys(x.books).length<=100);
 for(const [key,b] of Object.entries(x.books)){
  check(key.startsWith('device-')&&Array.isArray(b.parts)&&b.parts.length&&b.parts.length<=1000&&new Set(b.parts.map(c=>c.id)).size===b.parts.length&&Array.isArray(b.runs)&&b.runs.length<=2000&&Array.isArray(b.batt)&&b.batt.length<=26000);
  check(['white','onyx','plasma','glacier'].includes(b.finish)&&b.batt.every(p=>Array.isArray(p)&&dateValue(p[0])&&level(p[1])&&(p[2]===null||typeof p[2]==='boolean')));
  for(const c of b.parts)check(typeof c.name==='string'&&c.name.length<=32&&/^[0-9a-f]{32}$/.test(c.id)&&['onyx','plasma','glacier'].includes(c.finish)&&Number.isInteger(c.limit)&&c.limit>=0&&c.limit<=999&&Number.isSafeInteger(c.uses)&&c.uses>=0&&Number.isSafeInteger(c.total)&&c.total>=c.uses&&Array.isArray(c.cleans)&&c.cleans.every(dateValue)&&Array.isArray(c.fits)&&c.fits.every(dateValue));
  for(const list of [b.originals,b.profiles]){check(Array.isArray(list)&&(list.length===0||list.length===4));list.forEach((p,i)=>check(p.slot===i&&typeof p.name==='string'&&Number.isFinite(p.temp)&&p.temp>=100&&p.temp<=350&&Number.isInteger(p.time)&&p.time>=1&&p.time<=3600))}
  for(const r of b.runs){
   check(/^[0-9a-f]{32}$/.test(r.id)&&Array.isArray(r.points)&&r.points.length<=1200&&Array.isArray(r.boosts)&&r.boosts.length<=120&&r.boosts.every(t=>Number.isFinite(t)&&t>=0&&t<=3600)&&dateValue(r.started));
   check(typeof r.name==='string'&&r.name.length<=128&&(!r.end||dateValue(r.end))&&Number.isFinite(r.peak)&&r.peak>=0&&r.peak<=450);
   check((r.battery==null||level(r.battery))&&(r.batteryEnd==null||level(r.batteryEnd))&&(r.ready==null||Number.isFinite(r.ready)&&r.ready>=0));
   let t=-1;for(const [s,v,u] of r.points){check(Number.isFinite(s)&&s>t&&s>=0&&s<=3600&&Number.isFinite(v)&&v>=0&&v<=450&&(u===null||Number.isFinite(u)&&u>=0&&u<=450));t=s}
  }
 }
 return x
}
let storageError=false;
function load(){try{const s=localStorage.getItem(KEY);if(s)return validateArchive(JSON.parse(s))}catch{storageError=true}return defaults()}
let data=load(), lastKey=Object.hasOwn(data.books,data.last)?data.last:'', book=data.books[lastKey]||freshBook();
const part=()=>book.parts[0], due=()=>part().limit>0&&part().uses>=part().limit;
let run=null, task='',runningCurve=null,waiting=0,armed=null,stopWanted=false,connecting=false,disconnecting=false,lastBattery=0,misses=0,lastInteraction=0,lastTime=0, timer, wake,canRecord=false;
let device='', snapshot={}, stealth=null, errorMessage='', stopUnknown=false;
const live=()=>[7,8,9].includes(snapshot.phase), idle=()=>[5,6].includes(snapshot.phase), fresh=()=>Date.now()-snapshot.seen<8000;
const hot=()=>live()||!!waiting||!!runningCurve;
const canEdit=()=>!connecting&&(!task||task==='poll')&&!hot()&&!stopWanted&&!stopUnknown&&(!link.ready||idle()&&fresh());
const tick=()=>performance.now();
const paths=(slot)=>'/u/app/hc/'+slot+'/';
function save(){
 if(storageError)throw Error('Local history unavailable. Export or restore before using Control.');
 try{localStorage.setItem(KEY,JSON.stringify(data))}
 catch{storageError=true;throw Error('Storage full. Export your data and free up space.')}
}
function finish(reason){
 if(!run)return;
 run.end=Date.now();run.reason=reason;run.batteryEnd=snapshot.battery;delete run.origin;
 run=null;save()
}
function lost(message){
 const uncertain=hot()||stopWanted;
 clearTimeout(timer);device='';connecting=false;stopWanted=false;waiting=0;runningCurve=null;armed=null;canRecord=false;
 try{finish('Connection lost')}catch{}
 snapshot={};stealth=null;stopUnknown=uncertain;releaseAwake();
 errorMessage=uncertain?'Connection lost. Check the device and use its button to stop if necessary.':disconnecting?'':message;
 disconnecting=false;syncNative();render()
}
const link=new DeviceLink(lost);
function guard(epoch){check(link.ready&&link.epoch===epoch&&!stopWanted,'Device or command changed.')}
async function read(path,ms=1800){return link.read(path,ms)}
async function safeWrite(g,path,b){guard(g);return link.write(path,b)}
async function verify(g,path,b){await safeWrite(g,path,b);check(same(await read(path),b),'The device did not confirm the change.')}
async function requireIdle(g,slot){
 guard(g);let current=int(await read(P.slot),3), state=int(await read(P.state));
 guard(g);check((slot===undefined||slot===current)&&[5,6].includes(state),'Wait for an idle device and check the selected profile.')
}
async function profile(i){
 const path=paths(i);
 let name=dec.decode(await read(path+'name')).replace(/[\x00-\x1f\x7f]/g,'').trim(), temp=number(await read(path+'temp'),100,350), raw=await read(path+'time');
 check(name,'Profile name missing.');return {slot:i,name,temp,time:duration(raw)}
}
async function readProfiles(g){
 let all=[];for(let i=0;i<4;i++){guard(g);all.push(await profile(i))}
 guard(g);book.profiles=all;save()
}
async function command(name,work){
 if(task==='poll'){
  const epoch=link.epoch,slot=snapshot.slot,serial=run?.id,from=tab,deadline=tick()+1200;
  while(task==='poll'&&tick()<deadline)await sleep(30);
  if(task||connecting||!link.ready||epoch!==link.epoch||snapshot.slot!==slot||serial!==run?.id||from!==tab||document.hidden||modal.open||stopWanted){
   notify('Device status changed. Check the controls and try again.');return
  }
 }
 if(task||connecting){notify('Wait for the current action.');return}
 const g=link.epoch;task=name;errorMessage='';lastInteraction=Date.now();clearTimeout(timer);render();
 try{await work(g)}catch(e){errorMessage=e.message||String(e)}
 finally{task='';render();if(stopWanted)void stop();else schedule(150)}
}
async function connect(){
 if(connecting||task||link.ready)return;
 connecting=true;errorMessage='';render();
 try{
  check(!storageError,'Local storage is unavailable.');
  check(crypto.subtle,'Use a secure browser with Web Crypto.');
  const info=await link.open();
  stopUnknown=false;lastKey=info.key;device=info.name;data.last=lastKey;
  book=data.books[lastKey]??=freshBook();
  for(const r of book.runs)if(!r.end){r.end=Date.now();r.reason='App interrupted'}
  save();lastBattery=0;lastInteraction=Date.now();misses=0;
  connecting=false;
  await command('Reading device',async g=>{
   await observe(g);
   if(idle()){await readProfiles(g);try{stealth=!!int(await read(P.stealth),1)}catch{stealth=null}}
  })
 }catch(e){if(link.peer)link.close('Connection incomplete.');errorMessage=e.message||String(e)}
 finally{connecting=false;render()}
}
async function keepAwake(){
 if(!wake&&!bridge&&navigator.wakeLock&&document.visibilityState==='visible')try{wake=await navigator.wakeLock.request('screen');wake.onrelease=()=>wake=null}catch{}
}
function releaseAwake(){if(wake)wake.release().catch(()=>{});wake=null}
function schedule(ms){
 clearTimeout(timer);
 if(link.ready&&(!document.hidden||bridge))timer=setTimeout(poll,ms??(hot()?620:4500))
}
async function poll(){
 if(!link.ready)return;
 if(task||connecting){schedule(200);return}
 if(!hot()&&idle()&&Date.now()-lastInteraction>600000){disconnecting=true;link.close();return}
 task='poll';const g=link.epoch;
 try{await observe(g);if(misses)errorMessage='';misses=0}
 catch(e){
  if(g===link.epoch&&!stopWanted){
   ++misses;if(runningCurve){errorMessage='Curve interrupted. Checking Stop.';stopWanted=true}
   else if(misses>=3)errorMessage='Waiting for live readings. Check the device.';
   if(misses>=6&&!hot())link.close('No live readings. Reconnect to check the device.')
  }
 }finally{
  task='';if(stopWanted)void stop();else{updateLive();schedule(misses?850:undefined)}
 }
}
async function observe(g){
 guard(g);const stamp=Date.now(), was=live();
 let phase=int(await read(P.state)),temp=number(await read(P.temp),0,450),slot=int(await read(P.slot),3);
 let s={phase,temp,slot,battery:snapshot.battery,charging:snapshot.charging,seen:stamp};
 if(phase===8){
  try{s.elapsed=number(await read(P.elapsed,950));s.total=number(await read(P.total,950));s.target=number(await read(P.heater,950),100,350)}
  catch(e){if(runningCurve)throw e}
 }else if(phase===7)try{s.target=number(await read(P.heater,850),100,350)}catch{}
 guard(g);check(Date.now()-stamp<7000,'Reading timed out.');
 snapshot=s;
 if(Date.now()-lastBattery>90000||was&&!live()||live()&&!was){
  try{
   const level=battery(await read(P.battery,1000));guard(g);s.battery=level;lastBattery=Date.now();
   try{s.charging=int(await read(P.charging,900))<=2}catch{}
   guard(g);book.batt.unshift([lastBattery,level,s.charging??null]);book.batt=book.batt.filter(x=>x[0]>Date.now()-8*864e5).slice(0,26000);save()
  }catch(e){guard(g)}
 }
 guard(g);
 if(live()){
  lastInteraction=Date.now();waiting=0;
  if(canRecord&&!run){
   run={id:id(),started:Date.now(),origin:tick(),name:runningCurve?.curve.name||book.profiles[slot]?.name||'Peak Pro',part:part().id,battery:s.battery,points:[],boosts:[],peak:temp,warm:phase===7};
   book.runs.unshift(run);book.runs.length=Math.min(book.runs.length,2000);if(book.runs[200])book.runs[200].points=[];
   save()
  }
  if(run){
   const t=(tick()-run.origin)/1000;
   run.peak=Math.max(run.peak,temp);
   if(run.points.length<1200&&t<=3600&&(!run.points.length||t-run.points.at(-1)[0]>=.45))run.points.push([run.points.length?t:0,temp,s.target??null]);
   if(phase===8&&run.ready===undefined){
    run.ready=t;part().uses++;part().total++;save()
   }
   if(run.points.length%8===0)save()
  }
  if(runningCurve)await curveStep(g,s);
  keepAwake()
 }else if(idle()||phase===3||phase===4){
  stopUnknown=false;
  if(was){finish('Ended');runningCurve=null;releaseAwake()}
  if(waiting&&tick()-waiting>5000){waiting=0;runningCurve=null;errorMessage='Start unconfirmed. Check the device before retrying.'}
  if(phase===5||phase===6)canRecord=true
 }
 syncNative()
}
async function curveStep(g,s){
 let k=runningCurve,now=tick();
 check(!document.hidden&&s.slot===k.slot&&now-k.previous<8000,'Curve timing interrupted.');k.previous=now;
 if(s.phase===9){runningCurve=null;return}
 if(s.phase===7){
  check(!k.timed&&now-k.start<60000,'Warm-up interrupted.');
  if(now-k.start>15000&&s.temp<k.initial+2&&s.temp<k.curve.points[0][1]-15)throw Error('Heating was not confirmed.');
  return
 }
 check(s.phase===8&&Number.isFinite(s.elapsed)&&Number.isFinite(s.total)&&Number.isFinite(s.target)&&s.elapsed+.1>=k.position&&s.elapsed<=s.total+1);
 k.timed=true;k.position=s.elapsed;
 if(s.elapsed>=k.curve.points.at(-1)[0]){stopWanted=true;return}
 if(k.target!=null&&now-k.sent>1200)check(Math.abs(s.target-k.target)<=1.5,'Curve target unconfirmed.');
 const y=at(k.curve,s.elapsed);
 if(now-k.sent>=1500&&(k.target==null||Math.abs(y-k.target)>=.5)){
  check(int(await read(P.slot),3)===k.slot&&int(await read(P.state))===8&&!document.hidden);
  await safeWrite(g,P.target,float(y));k.target=y;k.sent=tick()
 }
}
function prepared(c,p){return p&&Math.abs(c.points[0][1]-p.temp)<=.2&&p.time>=c.points.at(-1)[0]&&p.time<=120}
async function start(g,c){
 check(!storageError&&!hot()&&!document.hidden&&!stopUnknown&&!due()&&link.ready,'Review the device and chamber first.');
 const i=snapshot.slot,p=book.profiles[i];
 check(p,'Refresh the device profiles first.');await requireIdle(g,i);
 let current=await profile(i);
 check(current.time===p.time&&Math.abs(current.temp-p.temp)<.1&&current.name===p.name,'Profile changed. Refresh profiles first.');
 if(c){
  validateCurve(c);check(prepared(c,p),'Back up and prepare the selected profile first.');
  await requireIdle(g,i);await safeWrite(g,P.slot,bytes(i));await requireIdle(g,i);
  check(Math.abs(number(await read(P.target))-c.points[0][1])<=.2&&duration(await read(P.length))===p.time,'Live profile does not match.');
  check(number(await read(P.heat),0,20)<=.1&&number(await read(P.extra),0,60)<=.1,'Clear previous overrides on the device.')
 }
 const stamp=Date.now(),initial=number(await read(P.temp),0,450);
 await requireIdle(g,i);check(!due()&&!document.hidden&&Date.now()-stamp<4500&&!storageError,'Wait for a fresh reading.');
 snapshot.temp=initial;snapshot.seen=stamp;
 waiting=tick();stopUnknown=false;
 if(c)runningCurve={curve:structuredClone(c),slot:i,start:waiting,initial:snapshot.temp,position:0,previous:waiting,sent:-2000};
 render();try{await safeWrite(g,P.mode,bytes(7))}catch(e){if(g===link.epoch)errorMessage='Checking Start on the same connection.'}
}
async function stop(){
 if(!link.ready||(!hot()&&!stopWanted&&!stopUnknown&&task!=='Start'))return;
 if(task==='Stop')return;
 stopWanted=true;runningCurve=null;render();
 if(task)return;
 task='Stop';clearTimeout(timer);let sent=false;
 try{
  if(live()||waiting||stopUnknown){sent=true;await link.write(P.mode,bytes(8))}
  stopWanted=false;waiting=0;
  if(sent){
   const phase=int(await read(P.state));
   check([3,4,5,6].includes(phase),'Stop has not been confirmed.');
   snapshot.phase=phase;finish('Stopped');releaseAwake();stopUnknown=false;errorMessage='';syncNative()
  }
 }catch{stopUnknown=true;errorMessage='Stop unconfirmed. Check the device and use its button if needed.'}
 finally{stopWanted=false;task='';render();schedule(100)}
}
async function selectSlot(g,i){await requireIdle(g);await verify(g,P.slot,bytes(i));snapshot.slot=i}
async function saveProfile(g,p){
 const i=p.slot,base=paths(i);
 check(p.temp>=204.5&&p.temp<=310&&p.time>=15&&p.time<=120&&Number.isInteger(p.time)&&allowed(base+'name',enc.encode(p.name)),'Check name, temperature and duration.');
 await requireIdle(g);const before=[];
 for(let j=0;j<4;j++){guard(g);before.push(await profile(j))}
 if(!book.originals.length){book.originals=before;save()}
 const old=before[i],raw=await read(base+'time');
 let changes=[['name',enc.encode(p.name),enc.encode(old.name)],['temp',float(p.temp),float(old.temp)],['time',durationLike(raw,p.time),raw]].filter(([_,b,a])=>!same(a,b));
 let attempted=[];
 try{
  for(const [field,b,a] of changes){
   let path=base+field;await requireIdle(g);check(same(await read(path),a),'Profile changed on device. Refresh first.');
   attempted.unshift([path,b,a]);await verify(g,path,b)
  }
  book.profiles=before.slice();book.profiles[i]=await profile(i);save()
 }catch(e){
  for(const [path,b,a] of attempted){
   try{await requireIdle(g);if(same(await read(path),b))await verify(g,path,a)}catch{break}
  }
  throw Error('Save unconfirmed. Refresh profiles and review the device. '+e.message)
 }
}
async function boost(g){
 check(snapshot.phase===8&&fresh()&&!runningCurve&&run,'Wait for a confirmed regular session.');
 const r=run,i=snapshot.slot;let cursor=snapshot.elapsed, began=tick();
 async function checkRun(){
  guard(g);check(run===r&&int(await read(P.slot))===i&&int(await read(P.state))===8,'Session changed.');
  const t=number(await read(P.elapsed));check(t+.1>=cursor&&tick()-began<7000,'Boost interrupted.');cursor=t
 }
 await checkRun();
 const h=number(await read(P.heat),0,20),t=number(await read(P.extra),0,60),y=number(await read(P.heater),204.5,310),z=number(await read(P.total)),add=50/9;
 check(h+add<=20&&y+add<=310&&t+15<=60&&cursor<z,'Boost limit reached.');
 let undo=[];
 try{
  for(const [path,value,prev] of [[P.extra,t+15,t],[P.heat,h+add,h]]){
   await checkRun();check(cursor<z);undo.unshift([path,value,prev]);await verify(g,path,float(value))
  }
  for(let n=0;n<3;n++){
   await checkRun();
   if(Math.abs(number(await read(P.heater))-y-add)<=1.5&&Math.abs(number(await read(P.total))-z-15)<=.5){
    r.boosts.push((tick()-r.origin)/1000);save();return
   }
   await sleep(120)
  }
  throw Error('Boost not confirmed.')
 }catch(e){
  for(const [path,value,prev] of undo)try{await checkRun();if(Math.abs(number(await read(path))-value)<.1)await verify(g,path,float(prev))}catch{break}
  throw e
 }
}
async function lamp(g,colour,mode,minutes){
 await requireIdle(g);check(int(await read(P.stealth),1)===0,'Turn Stealth off first.');
 const old=await read(P.colour),oldTime=await read(P.lampTime);
 check(validLamp(old)&&number(oldTime,0,7200)>=0,'This device needs a different lighting format. No changes made.');
 const rgb=parseInt(colour.slice(1),16),v=bytes(rgb>>16,rgb>>8,rgb,0,mode,0,0,0);
 try{
  await requireIdle(g);await verify(g,P.colour,v);await requireIdle(g);await safeWrite(g,P.lamp,bytes(1));
  await verify(g,P.lampTime,float(minutes*60));check(number(await read(P.lampLeft),0,minutes*60+10)>0,'Lantern did not confirm.')
 }catch(e){
  try{await requireIdle(g);await safeWrite(g,P.lamp,bytes(0));await verify(g,P.colour,old);await verify(g,P.lampTime,oldTime)}catch{}
  throw e
 }
}
let lastPublished=0;
function syncNative(force=false){
 if(!bridge)return;
 const now=Date.now();if(!force&&live()&&now-lastPublished<1250&&!stopUnknown)return;lastPublished=now;
 sendNative('state',{peer:device,live:live(),session:run?.id||'',temp:snapshot.temp??-1,battery:snapshot.battery??-1,left:remaining()??-1,show:data.lock,units:data.f,curve:!!runningCurve,colour:palette()[5],due:due()}).catch(()=>{})
}
function backgrounded(){cancelHold();if(runningCurve||task==='Start')void stop();releaseAwake()}
document.addEventListener('visibilitychange',()=>{if(document.hidden)backgrounded();else{schedule(20);if(hot())keepAwake()}});
window.addEventListener('pagehide',backgrounded);
window.peakEvent=(event,value)=>{
 if(event==='reply')link.receive(new Uint8Array(value));
 else if(event==='lost')link.close('Bluetooth connection lost.');
 else if(event==='background')backgrounded();
 else if(event==='active'){schedule(20);if(hot())syncNative(true)}
 else if(event==='route'&&Number.isInteger(value)&&value>=0&&value<5)changeTab(value);
 else if(event==='control'){tab=0;render()}
 else if(event==='stop'&&run&&value===run.id&&live())void stop()
};

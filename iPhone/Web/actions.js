'use strict';
function changeTab(i){pause();view='';tab=i;other=replay=null;closeSheet();render();main.scrollTop=0}
function persist(text){save();closeSheet();render();if(text)notify(text)}
function favouritesChange(s){
 let i=data.favs.indexOf(s);
 if(i!==-1)data.favs.splice(i,1);
 else if(data.favs.length>=3){
  sheet('Replace a favourite',data.favs.map((k,i)=>item('swap:'+i+':'+s,esc(data.curves.find(c=>c.id===k)?.name||book.profiles[Number(k)]?.name||'Profile '+(i+1)),'Replace')).join(''));return
 }else data.favs.push(s);
 persist('Favourites updated.')
}
function startEditor(c){
 draft=structuredClone(c);editor=draft.id.startsWith('builtin-')?'copy':'save';
 if(editor==='copy'){draft.id=id();draft.name+=' copy'}
 sheet('Edit curve',field('cname','Curve name',draft.name,'text','maxlength="40"')+
 '<div id="editPlot"></div><label>Interpolation<select id="hold">'+opt(['Linear','Hold'],+draft.hold)+'</select></label><div id="points"></div>'+
 btn('pointAdd','Add point','block')+btn('saveCurve',editor==='copy'?'Save a copy':'Save curve','block primary')+(editor==='save'&&data.curves.some(x=>x.id===c.id)?btn('removeCurve','Delete curve','block'):''));
 refreshPoints()
}
function refreshPoints(){
 $('#editPlot').innerHTML=plot([draft.points],Math.max(15,draft.points.at(-1)[0]),true,null,[],200,315);
 $('#points').innerHTML='<div class="spread"><small>Seconds</small><small>Temperature · °C</small><small>Remove</small></div>'+draft.points.map(([t,v],i)=>'<div class="points"><input type="number" inputmode="decimal" aria-label="Seconds '+(i+1)+'" data-t="'+i+'" value="'+t+'" step=".1" '+(i?'':'readonly')+'><input type="number" inputmode="decimal" aria-label="Celsius '+(i+1)+'" data-y="'+i+'" step=".1" value="'+v+'">'+btn('pointDel:'+i,'−','square',!i||draft.points.length<=2,'Remove point')+'</div>').join('');
 $('[data-do=pointAdd]').disabled=draft.points.length>=10
}
function showPart(c){
 sheet(c.name,'<div class="row"><img alt="" class="art" src="'+art(c.finish)+'"><p>'+cap(c.finish)+' · '+c.total+' lifetime sessions</p></div>'+
 line('Since cleaning',c.uses+(c.limit?' of '+c.limit:''))+line('Last fitted',date(c.fits[0]))+line('Last cleaned',date(c.cleans[0]))+
 (c!==part()?btn('switch:'+c.id,'Switch chamber','block primary',!canEdit()):'')+btn('editPart:'+c.id,'Edit chamber','block',!canEdit())+
 (c.cleans.length+c.fits.length?'<h2>History</h2>'+[...c.cleans.map(d=>[d,'Cleaned']),...c.fits.map(d=>[d,'Fitted'])].sort((a,b)=>b[0]-a[0]).map(([d,t])=>line(t,date(d))).join(''):''),'Close')
}
let scope=null;
function partEditor(c){
 check(canEdit(),'Wait for the device to be idle.');scope=[lastKey,part().id];
 sheet(c?'Edit chamber':'Add chamber',field('partName','Name',c?.name||'','text','maxlength="24" placeholder="e.g. Travel"')+
 '<label>Finish<select id="partFinish">'+opt(finishes.map(cap),finishes.indexOf(c?.finish||'onyx'))+'</select></label>'+
 field('partLimit','Cleaning interval',c?.limit??40,'number','min="0" max="999" inputmode="numeric" '+(c?.limit&&c.uses>=c.limit?'disabled':''))+'<small>1–999 uses, or 0 to turn reminders off.</small>'+btn('savePart:'+(c?.id||''),'Save','block primary'));
 $('#partName').focus()
}
function checkPart(){check(canEdit()&&scope[0]===lastKey&&scope[1]===part().id,'Device or fitted chamber changed. Review again.')}
function profilesSheet(p){
 scope=[lastKey,p.slot];
 sheet('Edit profile',field('pname','Name',p.name,'text','maxlength="31"')+field('ptemp','Target · °C',fmt(p.temp),'number','step=".1" min="204.5" max="310"')+field('ptime','Duration · seconds',p.time,'number','min="15" max="120"')+
 '<p>The original profile fields will be saved before editing the device.</p>'+btn('profileSave:'+p.slot,'Save to device','block primary')+(book.originals[p.slot]?btn('original:'+p.slot,'Review original','block'):''))
}
function themeSheet(){
 sheet('App theme','<div class="swatches">'+Object.keys(themes).map((name,i)=>{
  const c=themes[name]||palette();return btn('theme:'+i,'<b style="background:'+c[5]+'"></b>'+name,data.theme===name?'picked':'').replace('<button','<button style="background:'+c[0]+';color:'+c[3]+'"')
 }).join('')+'</div>','Done')
}
async function backups(){
 const schedule=bridge?await sendNative('scheduleInfo'):'';
 sheet('Backups & restore','<p>Encrypted iPhone copies include themes, curves, favourites, session replays, device profile copies and chamber history. Keep the original password. Android files use a different data layout.</p>'+
 btn('export','Save encrypted backup','block primary',hot()||storageError)+btn('import','Restore from file','block',link.ready||connecting)+
 (link.ready?'<small>Disconnect before restoring.</small>':'')+(localStorage.getItem(KEY+'.recovery')?btn('undoRestore','Undo last restore','block',link.ready):'')+
 (bridge?'<h2>Automatic backups</h2><p>'+esc(schedule)+'</p>'+btn('setupAuto','Set schedule','block',hot())+(schedule.startsWith('Off')?'':btn('autoNow','Back up now','block',hot())+btn('autoOff','Disable schedule','block')):'<p>Browser storage can be cleared. Save a file to keep a separate copy.</p>'),'Done')
}
function passwordSheet(auto){
 sheet(auto?'Automatic backups':'Encrypted backup',(auto?'<p>When the app is open and idle, keep up to five verified copies in Files → On My iPhone → Puffco+. Password saved in Keychain on this phone.</p><select id="rate" aria-label="Frequency">'+opt(['Daily','Weekly'],0)+'</select>':'')+
 field('password','Recovery password','','password','autocomplete="new-password" maxlength="256"')+field('again','Confirm password','','password','autocomplete="new-password" maxlength="256"')+'<p>Use at least 8 characters.</p>'+btn(auto?'enableAuto':'encrypt',auto?'Enable':'Encrypt','block primary'))
}
let savedBytes=null;
async function act(key){
 const [op,arg,extra]=key.split(':'), i=Number(arg), target=book.parts.find(c=>c.id===arg), c=currentCurve();
 switch(op){
 case 'tab':changeTab(i);return;
 case 'close':closeSheet();return;
 case 'connect':closeSheet();await connect();return;
 case 'cancelConnect':disconnecting=true;link.close();return;
 case 'disconnect':check(canEdit(),'Wait for idle.');closeSheet();disconnecting=true;link.close();return;
 case 'start':case 'startCurve':await command('Start',g=>start(g,op==='start'?null:c));return;
 case 'stop':await stop();return;
 case 'boost':await command('Boosting',boost);return;
 case 'slot':await command('Selecting',g=>selectSlot(g,i));return;
 case 'refresh':await command('Reading profiles',async g=>{await requireIdle(g);await readProfiles(g)});return;
 case 'edit':profilesSheet(book.profiles[i]);return;
 case 'profileSave':{
  check(scope[0]===lastKey&&scope[1]===i&&link.ready,'Device changed.');let p={slot:i,name:$('#pname').value.trim(),temp:+$('#ptemp').value,time:+$('#ptime').value};closeSheet();await command('Saving',g=>saveProfile(g,p));return
 }
 case 'original':{let p=book.originals[i];confirmSheet('Restore this slot?',p.name+' · '+degree(p.temp)+' · '+p.time+'s. Only this slot will change.','writeOriginal:'+i,'Restore slot');return}
 case 'writeOriginal':check(link.ready&&scope[0]===lastKey&&scope[1]===i,'Device changed.');closeSheet();await command('Restoring',g=>saveProfile(g,book.originals[i]));return;
 case 'fav':favouritesChange(arg);return;
 case 'swap':data.favs[i]=extra;persist();return;
 case 'favCurve':curveId=arg;changeTab(1);return;
 case 'newCurve':startEditor({id:id(),name:'New curve',points:[[0,246],[60,230]],hold:false});return;
 case 'editCurve':startEditor(c);return;
 case 'pointAdd':{
  validateCurve(draft);let j=1;
  for(let n=2;n<draft.points.length;n++)if(draft.points[n][0]-draft.points[n-1][0]>draft.points[j][0]-draft.points[j-1][0])j=n;
  let t=fmt((draft.points[j][0]+draft.points[j-1][0])/2);draft.points.splice(j,0,[t,fmt(at(draft,t))]);refreshPoints();return
 }
 case 'pointDel':if(i>0&&draft.points.length>2)draft.points.splice(i,1);refreshPoints();return;
 case 'saveCurve':{
  draft.name=$('#cname').value.trim();draft.hold=+$('#hold').value===1;validateCurve(draft);
  check(!hot(),'Wait for idle.');check(data.curves.length<250||data.curves.some(x=>x.id===draft.id),'Curve library full.');
  data.curves=[draft,...data.curves.filter(x=>x.id!==draft.id)];curveId=draft.id;persist('Curve saved.');return
 }
 case 'removeCurve':confirmSheet('Delete curve?',draft.name,'deleteCurve','Delete');return;
 case 'deleteCurve':check(!hot()&&data.curves.length>1);data.curves=data.curves.filter(x=>x.id!==draft.id);data.favs=data.favs.filter(s=>s!==draft.id);curveId=data.curves[0].id;persist();return;
 case 'shareCurve':await exportFile('PuffcoPlus-curve.json',enc.encode(JSON.stringify({schema:'puffco-plus-phone-curve',curve:c})));return;
 case 'importCurve':sheet('Import curve','<input aria-label="Curve file" id="file" type="file" accept=".json,application/json">'+btn('readCurve','Review curve','primary block'));return;
 case 'readCurve':{
  const f=$('#file').files[0];check(f&&f.size<=65536,'Choose a small JSON curve file.');const r=JSON.parse(await f.text());check(r.schema==='puffco-plus-phone-curve','Unsupported curve file.');validateCurve(r.curve);r.curve.id=id();startEditor(r.curve);return
 }
 case 'prepare':scope=[lastKey,snapshot.slot];confirmSheet('Prepare selected profile?',book.profiles[snapshot.slot].name+' will use '+degree(c.points[0][1])+' for '+Math.ceil(c.points.at(-1)[0])+'s. A copy is kept before the change. Heating stays off.','prepared','Back up & prepare');return;
 case 'prepared':{
  check(scope[0]===lastKey&&scope[1]===snapshot.slot&&link.ready&&!due());let p={...book.profiles[snapshot.slot],temp:c.points[0][1],time:Math.ceil(c.points.at(-1)[0])};
  closeSheet();await command('Preparing',g=>saveProfile(g,p));return
 }
 case 'sub':{
  const direction=Math.sign(i-sub);sub=i;render();main.scrollTop=0;
  if(direction&&data.motion&&!matchMedia('(prefers-reduced-motion: reduce)').matches){
   for(const el of [...main.children].slice(1))el.animate([{transform:'translateX('+(direction*20)+'px)',opacity:0},{transform:'none',opacity:1}],{duration:180,easing:'ease-out'})
  }
  return
 }
 case 'range':range=i;render();return;
 case 'older':historySize+=20;render();return;
 case 'exportHistory':await exportFile('PuffcoPlus-history.json',enc.encode(JSON.stringify(book.runs)));return;
 case 'part':showPart(target);return;
 case 'clean':scope=[lastKey,part().id];confirmSheet('Mark as cleaned?',part().name+' · '+part().uses+' uses. Confirm only after cleaning. The counter resets without starting a session.','cleaned','Mark as cleaned');return;
 case 'cleaned':checkPart();part().cleans.unshift(Date.now());part().uses=0;persist('Cleaning recorded.');return;
 case 'editPart':case 'addPart':partEditor(target);return;
 case 'savePart':{
  checkPart();let name=$('#partName').value.trim(),finish=finishes[+$('#partFinish').value],limit=+$('#partLimit').value;
  check(name&&!book.parts.some(x=>x!==target&&x.name.toLowerCase()===name.toLowerCase()),'Choose a unique name.');
  check(Number.isInteger(limit)&&limit>=0&&limit<=999&&(!target?.limit||target.uses<target.limit||limit===target.limit),'Check the cleaning limit.');
  if(target)Object.assign(target,{name,finish,limit});else book.parts.push(chamber(name,finish,limit));
  persist();return
 }
 case 'switch':scope=[lastKey,part().id];confirmSheet('Switch to '+target.name+'?','Confirm the chamber is physically fitted. Its '+target.uses+' uses carry over.','fitted:'+arg,'Fitted, switch');return;
 case 'fitted':checkPart();book.parts=book.parts.filter(x=>x!==target);target.fits.unshift(Date.now());book.parts.unshift(target);persist();return;
 case 'replay':replay=book.runs.find(r=>r.id===arg);position=0;view='replay';main.scrollTop=0;render();return;
 case 'play':if(playing)pause();else{
  if(position>=lengthOfReplay())position=0;playing=tick()-position*1000;
  playTimer=setInterval(()=>{position=Math.min(lengthOfReplay(),(tick()-playing)/1000);if(position>=lengthOfReplay())pause();updateGraph()},data.motion?100:500)
 }return;
 case 'compare':pause();if(other){other=null;position=Math.min(position,lengthOfReplay());render()}else sheet('Compare sessions',book.runs.filter(r=>r!==replay&&r.end&&r.points.length>1).map(r=>item('other:'+r.id,esc(r.name),date(r.started))).join(''));return;
 case 'other':other=book.runs.find(r=>r.id===arg);closeSheet();render();return;
 case 'boosts':pause();sheet('Recorded boosts',replay.boosts.map((t,i)=>item('jump:'+i,'Boost '+(i+1),clock(t))).join(''));return;
 case 'jump':position=Math.min(replay.boosts[i],lengthOfReplay());closeSheet();updateGraph();return;
 case 'return':changeTab(3);return;
 case 'themes':themeSheet();return;
 case 'theme':data.theme=Object.keys(themes)[i];persist();syncNative();return;
 case 'icons':sheet('App icon','<div class="swatches">'+looks.map((a,i)=>btn('icon:'+i,'<img src="images/app_icon_'+a+'.png" alt="">'+cap(a).replaceAll('_',' '),a===data.icon?'picked':'')).join('')+'</div>');return;
 case 'icon':await sendNative('icon',{index:i});data.icon=looks[i];persist();return;
 case 'toggle':data[arg]=!data[arg];persist();syncNative(true);return;
 case 'widgets':sheet('Quick access','<p>Hold your Home Screen and add Puffco+. Tap its shortcut to open Control. Add Puffco+ in Control Centre on iOS 18 or later. Live Activities require permission. Only a confirmed session shows Stop.</p>','Done');return;
 case 'device':sheet('Device information',(lastKey?'<img class="deviceArt" src="images/peak_pro_'+book.finish+'.png" alt="">':'')+line('Peak Pro',esc(device||'Disconnected'))+line('Battery',link.ready&&snapshot.battery!=null?snapshot.battery+'%':'—')+
 (lastKey?'<label>Device finish<select id="finish">'+opt([...finishes,'white'].map(cap),[...finishes,'white'].indexOf(book.finish))+'</select></label>':'')+
 (link.ready?btn('lighting','Stealth and Lantern','block',!canEdit())+btn('disconnect','Disconnect','block',!canEdit()):btn('help','How to connect','block')),'Done');return;
 case 'lighting':sheet('Device lighting',btn('stealth',stealth==null?'Read Stealth state':stealth?'Turn Stealth off':'Turn Stealth on','block')+
 field('colour','Colour','#eca65b','color')+'<label>Effect<select id="effect">'+opt(['Solid','Breathing','Rotation'],0)+'</select></label>'+field('minutes','Minutes',10,'number','min="1" max="60"')+
 btn('lamp','Start Lantern','primary block',stealth!==false)+btn('lampOff','Stop Lantern','block')+'<small>Requires a supported native colour format. Unrecognised lighting programs stay untouched.</small>');return;
 case 'stealth':closeSheet();await command('Stealth',async g=>{
  await requireIdle(g);const on=!!int(await read(P.stealth),1);
  if(stealth==null||on!==stealth){stealth=on;return}
  if(!on){await safeWrite(g,P.lamp,bytes(0));await requireIdle(g)}
  await verify(g,P.stealth,bytes(on?0:1));stealth=!on;notify(stealth?'Stealth on':'Stealth off')
 });return;
 case 'lamp':{
  const color=$('#colour').value,mode=[1,5,7][+$('#effect').value],n=+$('#minutes').value;
  check(Number.isInteger(n)&&n>=1&&n<=60,'Choose 1–60 minutes.');closeSheet();await command('Lantern',g=>lamp(g,color,mode,n));return
 }
 case 'lampOff':closeSheet();await command('Lantern',async g=>{await requireIdle(g);await safeWrite(g,P.lamp,bytes(0));check(number(await read(P.lampLeft),0,7200)<=1,'Check the lantern on the device.')});return;
 case 'backups':await backups();return;
 case 'export':case 'setupAuto':passwordSheet(op==='setupAuto');return;
 case 'enableAuto':case 'encrypt':{
  const pass=$('#password').value;check(pass.length>=8&&pass.length<=256&&pass===$('#again').value,'Use 8–256 matching characters.');
  if(op==='enableAuto'){await sendNative('schedule',{days:+$('#rate').value?7:1,pass});closeSheet();await automatic(true);return}
  savedBytes=await seal(pass);await unseal(savedBytes,pass);sheet('File verified',btn('download','Save encrypted file','block primary'));return
 }
 case 'download':await exportFile(archiveName(),savedBytes);savedBytes=null;closeSheet();return;
 case 'autoOff':await sendNative('schedule',{days:0,pass:''});await backups();return;
 case 'autoNow':closeSheet();await automatic(true);return;
 case 'import':sheet('Restore from file','<input id="file" type="file" aria-label="Backup file">'+field('password','Recovery password','','password')+btn('decrypt','Review backup','primary block'));return;
 case 'decrypt':{
  let f=$('#file').files[0];check(f&&f.size<limitBytes,'Select an iPhone backup smaller than 16 MB.');
  restoreDoc=await unseal(new Uint8Array(await f.arrayBuffer()),$('#password').value);
  confirmSheet('Replace local history?',restoreDoc.curves.length+' curves, '+Object.keys(restoreDoc.books).length+' devices. A recovery copy of your current data stays on this phone. No settings will be written to hardware.','restore','Restore data');return
 }
 case 'restore':replaceHistory(restoreDoc);return;
 case 'undoRestore':confirmSheet('Undo last restore?','Replace local changes with the previous copy.','undoNow','Undo restore');return;
 case 'undoNow':replaceHistory(JSON.parse(localStorage.getItem(KEY+'.recovery')));return;
 case 'help':sheet('Connection help','<p>Use the iPhone app or open this page in Bluefy. Allow Bluetooth, close other connections and select your own Peak Pro in pairing mode.</p><p>Keep the screen awake during curves. A connection loss does not turn the device off. Check it directly and use the device button if Stop is unconfirmed.</p><p>Profiles, readings and history are stored locally. Export a backup before clearing browser data. This build does not send your session history to a server.</p>','Done');return;
 default:throw Error('Unknown action.')
 }
}
let holdTimer=null,drag=null;
function cancelHold(){clearTimeout(holdTimer);holdTimer=null}
document.addEventListener('click',e=>{
 const b=e.target.closest('[data-do]');if(!b||b.disabled)return;
 const key=b.dataset.do;
 if(data.hold&&['start','startCurve'].includes(key)){
  if(e.detail===0)confirmSheet('Start session?','Confirm the selected profile.','accessible:'+key,'Start');
  else if(!hot()&&!busy())notify('Hold for 0.8 seconds.');return
 }
 const op=key.startsWith('accessible:')?key.slice(11):key;if(op!==key)closeSheet();
 act(op).catch(alertError)
});
document.addEventListener('pointerdown',e=>{
 let b=e.target.closest('[data-do]');
 if(b&&data.hold&&!b.disabled&&['start','startCurve'].includes(b.dataset.do)){
  b.setPointerCapture(e.pointerId);holdTimer=setTimeout(()=>{if(b.isConnected&&!b.disabled)act(b.dataset.do).catch(alertError)},800)
 }
 let p=e.target.closest('[data-point]');if(!p||!p.closest('#editPlot'))return;
 e.preventDefault();let v=p.ownerSVGElement;v.setPointerCapture(e.pointerId);drag={i:+p.dataset.point,v,p}
});
document.addEventListener('pointermove',e=>{
 if(holdTimer&&!document.elementFromPoint(e.clientX,e.clientY)?.closest('[data-do^=start]'))cancelHold();
 if(!drag)return;
 let {i,v,p}=drag,rect=v.getBoundingClientRect(),x=(e.clientX-rect.left)*326/rect.width,y=(e.clientY-rect.top)*184/rect.height;
 let duration=Math.max(15,draft.points.at(-1)[0]),value=fmt(Math.max(204.5,Math.min(310,200+(156-y)*115/142)));
 let t=i===0?0:i===draft.points.length-1?duration:fmt(Math.max(draft.points[i-1][0]+.1,Math.min(draft.points[i+1][0]-.1,(x-36)*duration/282)));
 draft.points[i]=[t,value];p.setAttribute('cx',36+282*t/duration);p.setAttribute('cy',156-(value-200)*142/115);
 $('[data-y="'+i+'"]').value=value;$('[data-t="'+i+'"]').value=t;
 v.querySelector('[stroke-width="2.5"]').setAttribute('d',draft.points.map(([s,n],i)=>(i?'L':'M')+(36+282*s/duration)+' '+(156-142*(n-200)/115)).join(' '))
});
for(const name of ['pointerup','pointercancel'])document.addEventListener(name,()=>{cancelHold();if(drag){drag=null;refreshPoints()}});
document.addEventListener('input',e=>{
 let b=e.target;
 if(b.id==='seek'){let seek=+b.value;pause();position=seek;updateGraph()}
 if(b.dataset.t!=null||b.dataset.y!=null){
  const i=+(b.dataset.t??b.dataset.y);draft.points[i][b.dataset.y!=null?1:0]=+b.value;
  try{validateCurve(draft);$('#editPlot').innerHTML=plot([draft.points],draft.points.at(-1)[0],true,null,[],200,315)}catch{}
 }
});
document.addEventListener('change',e=>{
 const b=e.target;
 if(b.id==='chooseCurve'){curveId=data.curves[+b.value].id;render()}
 if(b.id==='finish'){book.finish=[...finishes,'white'][+b.value];save();render();$('.deviceArt').src='images/peak_pro_'+book.finish+'.png'}
});
modal.addEventListener('cancel',()=>{restoreDoc=null;savedBytes=null});
matchMedia('(prefers-color-scheme: light)').addEventListener('change',style);
window.addEventListener('pageshow',()=>{render();automatic()});
window.addEventListener('blur',cancelHold);
setInterval(()=>{if(!document.hidden&&link.ready)updateLive()},1200);
if(bridge)setInterval(automatic,120000);
render();

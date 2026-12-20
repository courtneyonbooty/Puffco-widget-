'use strict';
const $=q=>document.querySelector(q), main=$('main'), modal=$('dialog');
const esc=v=>String(v??'').replace(/[&<>"']/g,m=>({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[m]));
const icons={Control:'M12 3v8 M6 5a9 9 0 1 0 12 0',Curves:'M3 19V5m0 14h18M5 15c4 0 4-10 8-10s3 7 8 7',Profiles:'M4 4h6v6H4zM14 4h6v6h-6zM4 14h6v6H4zM14 14h6v6h-6z',Analytics:'M4 20v-7h3v7zM11 20V4h3v16zM18 20V9h3v11z',Settings:'M4 6h4m4 0h8M4 12h10m4 0h2M4 18h3m4 0h9M8 4h4v4H8zM14 10h4v4h-4zM7 16h4v4H7z',clock:'M12 7v5l3 2M12 3a9 9 0 1 0 .01 0',battery:'M2 7h17v10H2zM22 10v4M5 10v4m3-4v4m3-4v4',menu:'M5 12h.5m6.5 0h.5m6.5 0h.5',play:'M7 4v16l12-8z',pause:'M8 5v14m8-14v14',back:'M15 5l-7 7 7 7',edit:'M4 20l4-1L21 6l-3-3L5 16zM14 7l3 3',plus:'M5 12h14M12 5v14',shield:'M12 2l9 4v6q0 6-9 10-9-4-9-10V6zM8 12l3 3 6-6'};
const svg=k=>'<svg aria-hidden="true" viewBox="0 0 24 24"><path d="'+icons[k]+'"/></svg>';
const tabs=['Control','Curves','Profiles','Analytics','Settings'];
let tab=0,sub=0,range=7,view='',draft=null,replay=null,other=null,position=0,playing=0,playTimer=null,editor=null,restoreDoc=null;
let curveId=data.curves[0].id, activeChoice='', renderKey='', bannerTimer;
const finishes=['onyx','plasma','glacier'],looks=['split','pure','spectrum','thermal','smoked_glass','christmas'];
const cap=s=>String(s).charAt(0).toUpperCase()+String(s).slice(1);
const art=k=>'images/chamber_'+(finishes.includes(k)?k:'onyx')+'.png';
const fmt=(v,d=1)=>Number.isFinite(v)?Number(v.toFixed(d)):'—';
const degree=v=>Number.isFinite(v)?fmt(data.f?v*1.8+32:v)+'°'+(data.f?'F':'C'):'—';
const clock=n=>Number.isFinite(n)?Math.floor(Math.max(0,Math.round(n))/60)+':'+String(Math.max(0,Math.round(n))%60).padStart(2,'0'):'—';
const date=ms=>ms?new Date(ms).toLocaleString('en-GB',{day:'numeric',month:'short',hour:'2-digit',minute:'2-digit'}):'—';
const remaining=()=>snapshot.phase===8&&fresh()&&snapshot.total>0&&snapshot.elapsed>=0?Math.max(0,snapshot.total-snapshot.elapsed):null;
const busy=()=>task&&task!=='poll';
function palette(){return themes[data.theme]||(matchMedia('(prefers-color-scheme: light)').matches?light:dark)}
function lum(hex){return [1,3,5].map(i=>parseInt(hex.slice(i,i+2),16)/255).reduce((a,x,i)=>a+(x<=.04045?x/12.92:((x+.055)/1.055)**2.4)*[.2126,.7152,.0722][i],0)}
function style(){
 const colors=palette(),root=document.documentElement;
 ['bg','panel','well','ink','muted','accent'].forEach((k,i)=>root.style.setProperty('--'+k,colors[i]));
 let action=hot()||!link.ready?colors[5]:'#'+[1,3,5].map(i=>Math.round(parseInt(colors[5].slice(i,i+2),16)*.73).toString(16).padStart(2,'0')).join('');
 root.style.setProperty('--action',action);root.style.setProperty('--on',lum(action)>.179?'#101010':'#ffffff');
 root.style.colorScheme=lum(colors[0])>.45?'light':'dark';root.classList.toggle('reduced',!data.motion);
 $('meta[name=theme-color]').content=colors[0]
}
function btn(key,label,cls='',disabled=false,a11y=''){
 return '<button type="button" class="'+cls+'" data-do="'+esc(key)+'" '+(disabled?'disabled':'')+(a11y?' aria-label="'+esc(a11y)+'"':'')+'>'+label+'</button>'
}
const line=(text,value='')=>'<div class="line"><span>'+text+'</span><span class="value">'+value+'</span></div>';
const item=(key,label,value='',disabled=false)=>btn(key,'<span class="grow">'+label+'</span><span class="value">'+value+'</span>','line',disabled);
const tip=(title,body)=>'<div class="tip"><strong>'+title+'</strong><p>'+body+'</p></div>';
const field=(k,label,v,type='text',extra='')=>'<label>'+label+'<input id="'+k+'" type="'+type+'" value="'+esc(v)+'" '+extra+'></label>';
const opt=(arr,selected)=>arr.map((v,i)=>'<option value="'+i+'" '+(selected===i?'selected':'')+'>'+esc(v)+'</option>').join('');
function notify(msg){clearTimeout(bannerTimer);$('#toast').textContent=msg;$('#toast').hidden=false;bannerTimer=setTimeout(()=>$('#toast').hidden=true,3600)}
function closeSheet(){if(modal.open)modal.close();$('#pane').innerHTML='';restoreDoc=null}
function sheet(title,body,end='Cancel'){
 $('#pane').innerHTML='<h1>'+esc(title)+'</h1>'+body+(end?btn('close',end,'block'):'')+'<p id="warning" role="alert"></p>';
 if(!modal.open)modal.showModal();modal.scrollTop=0
}
function confirmSheet(title,text,key,label){sheet(title,'<p>'+esc(text)+'</p>'+btn(key,label,'block primary'))}
function alertError(e){let message=e.message||String(e);if(modal.open&&$('#warning'))$('#warning').textContent=message;else notify(message)}
function currentCurve(){return data.curves.find(c=>c.id===curveId)||data.curves[0]}
function action(curve){
 let name=curve?'Start curve':'Start',key=curve?'startCurve':'start',disabled=busy()||!fresh()||!idle()||!book.profiles[snapshot.slot]||storageError;
 if(!link.ready){name=connecting?'Connecting…':'Connect';key='connect';disabled=connecting}
 else if(hot()||stopUnknown||stopWanted||task==='Start'){name=stopWanted||task==='Stop'?'Stopping…':stopUnknown?'Retry stop':'Stop';key='stop';disabled=stopWanted||task==='Stop'}
 else if(due()){name='Mark as cleaned';key='clean';disabled=!canEdit()}
 else if(curve&&!prepared(currentCurve(),book.profiles[snapshot.slot])){name='Back up & prepare';key='prepare';disabled=!canEdit()||!book.profiles.length}
 if(data.hold&&['start','startCurve'].includes(key))name='Hold to '+name.toLowerCase();
 return btn(key,name,'block big primary',disabled)
}
function batteryLabel(){return link.ready&&snapshot.battery!=null?'<span class="bat">'+svg('battery')+snapshot.battery+'%</span>':''}
function header(){
 let icon=looks.includes(data.icon)?data.icon:'split',brand=link.ready?'images/icon_'+(['white',...finishes].includes(book.finish)?book.finish:'neutral')+'.png':'images/app_icon_'+icon+'.png';
 return '<div class="brand"><img alt="" src="'+brand+'"><strong>'+esc(device||'Puffco+')+'</strong></div><span id="battery">'+batteryLabel()+'</span>'+(!link.ready&&!connecting&&tab<3?btn('help','Pairing help'):btn(link.ready?'device':connecting?'cancelConnect':'connect',link.ready?svg('menu'):connecting?'Cancel':'Connect',link.ready?'square':'',false,link.ready?'Device controls':''))
}
function favourites(){
 return '<div class="group tiles">'+data.favs.map(s=>{
  let c=data.curves.find(c=>c.id===s),p=c||book.profiles[Number(s)];if(!p)return '';
  return btn(c?'favCurve:'+s:'slot:'+s,'<span>'+esc(p.name)+'</span><small>'+(c?'Curve · '+clock(c.points.at(-1)[0]):degree(p.temp)+' · '+p.time+'s')+'</small>',!c&&link.ready&&snapshot.slot===p.slot?'picked':'',!c&&(!canEdit()||!link.ready))
 }).join('')+'</div>'
}
function control(){
 const p=book.profiles[snapshot.slot],partDue=link.ready&&due()&&!hot();
 return '<div class="control"><div><div class="dial"><div class="halo"></div>'+(link.ready?'<strong id="readout">—</strong>':'<img class="standby" src="images/peak_pro_'+(lastKey?book.finish:'onyx')+'.png" alt="Peak Pro">')+'</div><div class="count" id="counter"></div></div>'+
 (data.details&&p?'<div class="meters"><div><small>Target</small><strong>'+degree(p.temp)+'</strong></div><div><small>Duration</small><strong>'+p.time+'s</strong></div></div>':'')+
 (partDue?tip('Cleaning due',esc(part().name)+' has reached its '+part().limit+' session limit. Clean it before the next start.'):!link.ready?'<div class="centre"><h1>'+(connecting?'Choose your Peak Pro':'Connect your Peak Pro')+'</h1><p>'+(bridge?'Turn on Bluetooth and put the device in pairing mode.':navigator.bluetooth?'Keep Bluefy open during a session. Close other Puffco connections first.':'On iPhone, open this link in Bluefy and allow Bluetooth. Safari can’t connect to your device here.')+'</p></div>':favourites())+
 '<div>'+action(false)+(snapshot.phase===8&&live()&&!runningCurve&&run?btn('boost','Boost · '+(data.f?'+10°F':'+5.6°C')+'  ·  +15s','block',busy()||stopWanted||!fresh()||stopUnknown):'')+'</div></div>'
}
function plot(series,seconds,edit=false,cursor=null,boosts=[],minimum=0,maximum=325){
 let x=t=>36+282*t/Math.max(seconds,.1),y=v=>156-142*(v-minimum)/(maximum-minimum);
 let html='<svg class="plot '+(edit?'edit':'')+'" viewBox="0 0 326 184" role="img" aria-label="Temperature over time">';
 for(let i=0;i<5;i++){
  let v=minimum+(maximum-minimum)*i/4;
  html+='<path stroke="var(--line)" d="M36 '+y(v)+' H318"/><text x="30" y="'+(y(v)+4)+'" text-anchor="end">'+Math.round(data.f?v*1.8+32:v)+'°</text>'
 }
 for(let i=0;i<4;i++){let t=seconds*i/3;html+='<text x="'+x(t)+'" y="178" text-anchor="'+(!i?'start':i===3?'end':'middle')+'">'+clock(t)+'</text>'}
 series.forEach((points,j)=>{
  let d='',last=-9;
  for(let [t,v] of points){
   if(!Number.isFinite(v)){last=-9;continue}
   d+=(!d||!edit&&t-last>3?'M':'L')+x(t).toFixed(1)+' '+y(v).toFixed(1)+' ';last=t
  }
  html+='<path stroke="'+(j?'var(--muted)':'var(--accent)')+'" stroke-width="2.5" '+(j?'stroke-dasharray="5 5"':'')+' d="'+d+'"/>'
 });
 if(edit)series[0].forEach(([t,v],i)=>html+='<circle data-point="'+i+'" fill="var(--accent)" stroke="var(--bg)" cx="'+x(t)+'" cy="'+y(v)+'" r="7"/>');
 if(cursor!=null)html+='<path stroke="var(--ink)" stroke-width="1" d="M'+x(cursor)+' 12V156"/>';
 for(let t of boosts)if(t<=seconds)html+='<path d="M'+x(t)+' 10v10m-5 -5h10"/>';
 return html+'</svg>'
}
function curves(){
 let c=currentCurve(),p=book.profiles[snapshot.slot];
 return '<div class="spread"><h1>Curves</h1>'+btn('newCurve',svg('plus'),'square',hot(),'New curve')+'</div><select aria-label="Curve" id="chooseCurve" '+(hot()?'disabled':'')+'>'+opt(data.curves.map(c=>c.name),data.curves.indexOf(c))+'</select>'+
 '<div id="curvePlot">'+curveGraph(c)+'</div><div class="spread"><strong>'+degree(c.points[0][1])+' · '+clock(c.points.at(-1)[0])+'</strong><div>'+btn('fav:'+c.id,data.favs.includes(c.id)?'★':'☆','square',false,'Toggle favourite')+' '+btn('editCurve',svg('edit'),'square',hot(),'Edit curve')+'</div></div>'+
 (p?line('Selected profile',esc(p.name)):'')+'<p>Curves need the screen on and the app open. If interrupted, check the device and stop it with its button.</p>'+
 (due()&&link.ready&&!hot()?tip('Cleaning due','Clean the fitted chamber before starting.'):'')+action(true)+btn('shareCurve','Export curve','block')+btn('importCurve','Import curve','block',hot())
}
function curveGraph(c){
 let pts=c.hold?c.points.flatMap(([x,v],i)=>i?[[x,c.points[i-1][1]],[x,v]]:[[x,v]]):c.points;
 return plot([pts],c.points.at(-1)[0],true,runningCurve?.position??null,[],200,315)
}
function profiles(){
 let h='<div class="spread"><h1>Profiles</h1>'+btn('refresh','Refresh','',!link.ready||!canEdit())+'</div>';
 if(!book.profiles.length)return h+tip('Four device profiles',link.ready?'Refresh to read your saved profiles.':'Connect to read your saved names, temperatures and durations.')+(link.ready&&!hot()?'':action(false));
 return h+(!link.ready?'<p>Last saved profiles</p>':'')+'<div class="grid">'+book.profiles.map(p=>btn('slot:'+p.slot,esc(p.name)+'<small>'+degree(p.temp)+'</small><small>'+p.time+' seconds</small>',link.ready&&snapshot.slot===p.slot?'picked':'',!canEdit()||!link.ready)).join('')+'</div>'+
 book.profiles.map(p=>'<div class="line"><span class="grow">'+esc(p.name)+'</span>'+btn('fav:'+p.slot,data.favs.includes(String(p.slot))?'★':'☆','square',false,'Toggle favourite '+p.name)+btn('edit:'+p.slot,svg('edit'),'square',!link.ready||!canEdit(),'Edit '+p.name)+'</div>').join('')+action(false)
}
function analytics(){
 let head='<div class="group">'+['Sessions','Battery','Chamber'].map((s,i)=>btn('sub:'+i,s,i===sub?'picked':'')).join('')+'</div>';
 if(!lastKey)return head+tip('No readings yet','Connect your Peak Pro to start a local history for this device.');
 if(sub===2)return head+chambers();
 const now=new Date(),day=new Date(now).setHours(0,0,0,0), counted=book.runs.filter(r=>r.ready!=null);
 if(sub===1){
  const charges=book.batt.filter(b=>b[0]>Date.now()-7*864e5),paired=counted.filter(r=>r.end&&r.battery!=null&&r.batteryEnd!=null&&r.battery>=r.batteryEnd&&r.reason!=='Connection lost').slice(0,30);
  const avg=paired.length?fmt(paired.reduce((s,r)=>s+r.battery-r.batteryEnd,0)/paired.length)+'%':'—';
  return head+'<h2>Battery insights</h2><div class="bigcount">'+(charges.length?charges[0][1]+'%':'—')+'</div><p>'+(charges.length?'Last reading · '+date(charges[0][0]):'No battery readings yet.')+'</p>'+line('Average session drop',avg)+line('Complete readings',paired.length)+'<h2>Last seven days</h2>'+charges.slice(0,42).map(b=>line(date(b[0]),(b[2]?'Charging · ':'')+b[1]+'%')).join('')
 }
 let stats=[['Today',counted.filter(r=>r.started>=day).length],['7 days',counted.filter(r=>r.started>=day-6*864e5).length],['Total',counted.length]];
 let counts=Array.from({length:range},(_,i)=>{let d=new Date(day);d.setDate(d.getDate()-range+1+i);let low=+d;d.setDate(d.getDate()+1);return counted.filter(r=>r.started>=low&&r.started<+d).length});
 return head+'<div class="meters">'+stats.map(([t,n])=>'<div><small>'+t+'</small><strong>'+n+'</strong></div>').join('')+'</div><div class="group">'+[7,30,90].map(n=>btn('range:'+n,n+' days',range===n?'picked':'')).join('')+'</div><div class="bars">'+counts.map(n=>'<i style="height:'+Math.max(1,n/Math.max(1,...counts)*100)+'%" title="'+n+' sessions"></i>').join('')+'</div><h2>Recent history</h2>'+
 (book.runs.length?book.runs.slice(0,historySize).map(r=>item('replay:'+r.id,esc(r.name)+'<small>'+date(r.started)+' · '+esc(r.reason||'In progress')+'</small>',r.end&&r.points.length>1?'Replay':'Summary')).join(''):'<p>Confirmed sessions will appear here.</p>')+(book.runs.length>historySize?btn('older','Show older sessions','block'):'')+(book.runs.length?btn('exportHistory','Export history','block'):'')
}
function chambers(){
 let c=part();
 return '<div class="spread"><h1>My chambers</h1>'+btn('addPart',svg('plus'),'square',!canEdit(),'Add chamber')+'</div>'+
 '<div class="row"><img class="art" src="'+art(c.finish)+'" alt=""><div class="grow"><strong>'+esc(c.name)+'</strong><small>Fitted · '+cap(c.finish)+'</small></div>'+btn('editPart:'+c.id,svg('edit'),'square',!canEdit(),'Edit chamber')+'</div>'+
 '<h2>Sessions since cleaning</h2><span class="bigcount">'+c.uses+'</span>'+(c.limit?' of '+c.limit+'<progress max="'+c.limit+'" value="'+Math.min(c.limit,c.uses)+'"></progress>':'')+
 '<p>'+(!c.limit?'Reminders off':due()?'Cleaning due':c.limit-c.uses+' sessions left')+' · '+c.total+' lifetime</p>'+btn('clean','Mark as cleaned','primary block',!canEdit()||!c.uses)+item('part:'+c.id,'Last cleaned',date(c.cleans[0]))+
 '<h2>Other chambers</h2>'+book.parts.slice(1).map(x=>btn('part:'+x.id,'<img alt="" class="icon" src="'+art(x.finish)+'"><span class="grow">'+esc(x.name)+'<small>'+x.uses+(x.limit?' of '+x.limit:' sessions')+(x.limit&&x.uses>=x.limit?' · Cleaning due':'')+'</small></span><span class="value">'+x.total+' total</span>','line')).join('')+'<p>Use + to add a spare. Confirm each switch after fitting it.</p>'
}
let historySize=20;
function readingAt(r,t){
 if(!r)return null;
 let i=r.points.findIndex(p=>p[0]>=t);if(i<0)return null;let p=r.points[i];if(p[0]===t)return p;
 let a=r.points[i-1];return !a||p[0]-a[0]>3?null:t-a[0]<p[0]-t?a:p
}
function replayBody(){
 const r=replay;
 let h='<div class="row">'+btn('return',svg('back'),'square',false,'History')+'<h1>Session replay</h1></div><h2>'+esc(r.name)+'</h2><small>'+date(r.started)+'</small>';
 if(!r.end||r.points.length<2)return h+line('Peak temperature',degree(r.peak))+line('Status',esc(r.reason||'In progress'));
 const options=book.runs.filter(x=>x!==r&&x.end&&x.points.length>1);
 const detail=(title,f)=>line(title,esc(f(r))+(other?' · '+esc(f(other)):''));
 return h+'<div id="graph"></div><input aria-label="Replay position" type="range" id="seek" min="0" max="'+lengthOfReplay()+'" step=".1" value="'+position+'"><div class="spread">'+btn('play',svg('play'),'square',false,'Play or pause')+'<span id="time"></span>'+btn('compare',other?'End comparison':'Compare','',!options.length)+'</div>'+
 (other?'<p>A · '+esc(r.name)+'<br>B · '+esc(other.name)+' · '+date(other.started)+'</p>':'<h2>Session details</h2>')+detail('Heat-up time',v=>v.warm&&v.ready!=null?fmt(v.ready)+'s':'—')+detail('Peak',v=>degree(v.peak))+detail('Battery',v=>v.battery!=null&&v.batteryEnd!=null?v.battery+'% → '+v.batteryEnd+'%':'—')+
 (r.boosts.length?item('boosts','Boosts',r.boosts.length+' · '+clock(r.boosts[0])):line('Boosts','None'))+'<p>Gaps show missing readings. Replay can’t start a session.</p>'
}
function lengthOfReplay(){return Math.max(replay.points.at(-1)?.[0]||0,other?.points.at(-1)?.[0]||0)}
function updateGraph(){
 if(!$('#graph'))return;
 let a=readingAt(replay,position),b=other?readingAt(other,position):a;
 $('#graph').innerHTML='<div class="spread"><small>━ '+(other?'A':'Recorded')+' '+degree(a?.[1])+'</small><small>┄ '+(other?'B':'Target')+' '+degree(b?.[other?1:2])+'</small></div>'+plot([replay.points,other?other.points:replay.points.map(p=>[p[0],p[2]])],lengthOfReplay(),false,position,replay.boosts);
 $('#time').textContent=clock(position)+' / '+clock(lengthOfReplay());$('#seek').value=position;
 $('[data-do=play]').innerHTML=svg(playing?'pause':'play')
}
function pause(){playing=0;clearInterval(playTimer);updateGraph()}
function settings(){
 const row=(name,label)=>item('toggle:'+name,label,data[name]?'On':'Off');
 return '<h1>Settings</h1><h2>Appearance</h2>'+item('themes','App theme',esc(data.theme))+(bridge?item('icons','App icon',cap(data.icon)):'')+row('f','Fahrenheit')+row('details','Target and duration')+row('smoke','Session glow')+row('motion','Animation')+
 '<h2>Device</h2>'+item('device','Device information',link.ready?'Connected':'Offline')+item('lighting','Stealth and Lantern','',!link.ready||!canEdit())+row('hold','Hold to start')+
 (bridge?row('lock','Live Activity on Lock Screen')+item('widgets','Widgets and Control Center'):'')+item('backups','Backups & restore')+
 '<h2>About</h2>'+item('help','Connection help & privacy')+'<p>Puffco+ · 0.23.0 · '+(bridge?'iPhone':'Browser')+'<br>Independent companion for Peak Pro.</p>'
}
function signature(){return [link.ready,snapshot.phase,snapshot.slot,!!runningCurve,!!waiting,!!stopWanted,stopUnknown,due(),!!busy(),errorMessage,!!run,!!fresh()].join('|')}
function render(){
 style();renderKey=signature();let scroll=main.scrollTop;
 $('header').innerHTML=header();$('aside').hidden=!(errorMessage||storageError);$('aside').textContent=storageError?'Local storage unavailable. Restore a valid backup before use.':errorMessage;
 $('nav').innerHTML=tabs.map((k,i)=>btn('tab:'+i,svg(k)+k,i===tab?'on':'')).join('');
 main.innerHTML=view==='replay'?replayBody():[control,curves,profiles,analytics,settings][tab]();
 main.scrollTop=scroll;updateLive();updateGraph()
}
function updateLive(){
 if(signature()!==renderKey){render();return}
 if($('#battery'))$('#battery').innerHTML=batteryLabel();
 if($('#curvePlot'))$('#curvePlot').innerHTML=curveGraph(currentCurve());
 if(!$('#readout'))return;
 const left=remaining();
 $('#readout').textContent=link.ready&&fresh()?degree(snapshot.temp):'—';
 $('.dial').className='dial'+(live()&&fresh()?' live':'')+(data.smoke?'':' off');
 $('.dial').style.setProperty('--percent',(left!=null?Math.min(100,Math.max(0,100-left*100/snapshot.total)):live()?100:0)+'%');
 $('#counter').innerHTML=left!=null?svg('clock')+clock(left):esc(waiting?'Checking start…':busy()?task:link.ready&&!fresh()?'Checking device…':!live()&&link.ready?book.profiles[snapshot.slot]?.name||'Connected':'')
}

'use strict';
// Run the exact bundled scripts against a memory-only GATT adapter.
// This fixture is never copied to either application or to the hosted companion.
const fs=require('node:fs'),path=require('node:path'),vm=require('node:vm');
const assert=require('node:assert/strict');
const values=new Map(),handlers={};
const element=()=>({style:{setProperty(){}},classList:{toggle(){}},addEventListener(){},showModal(){this.open=true},close(){this.open=false},open:false,value:'',innerHTML:'',dataset:{},focus(){}});
const els=new Map();
const context=vm.createContext({console,assert,crypto:require('node:crypto').webcrypto,TextEncoder,TextDecoder,structuredClone,performance,clearTimeout,
 setTimeout:(f,n)=>{let r=setTimeout(f,n);if(n>100)r.unref();return r},setInterval:()=>0,clearInterval(){},matchMedia:()=>({addEventListener(){},matches:false}),
 localStorage:{getItem:k=>values.get(k),setItem:(k,v)=>values.set(k,v)},navigator:{},window:{addEventListener(){}},
 document:{documentElement:element(),visibilityState:'visible',hidden:false,addEventListener:(key,f)=>handlers[key]=f,
 querySelector:k=>{if(k==='#graph'&&!els.get('main')?.innerHTML.includes('id="graph"'))return null;if(!els.has(k))els.set(k,element());return els.get(k)}},handlers});
for(const file of ['catalog','link','control','archive','app','actions'])
 vm.runInContext(fs.readFileSync(path.resolve(__dirname,'../Web',file+'.js'),'utf8'),context,{filename:file});
async function tests(){
 let replies,drop,starts=0,stops=0,failState=false,ignoreStop=false;
 const entries=new Map(),put=(p,b)=>entries.set(p,b),get=p=>entries.get(p);
 for(const [p,n] of [[P.slot,0],[P.state,5],[P.battery,72],[P.charging,4],[P.stealth,0]])put(p,bytes(n));
 for(const [p,n] of [[P.temp,29],[P.total,60],[P.heater,247],[P.elapsed,1],[P.extra,0],[P.heat,0],[P.lampTime,60],[P.lampLeft,0]])put(p,float(n));
 put(P.colour,bytes(30,20,10,0,1,0,0,0));
 for(let i=0;i<4;i++){
  put(paths(i)+'name',enc.encode('Slot '+i));put(paths(i)+'temp',float(247));put(paths(i)+'time',float(60))
 }
 const commandPort={properties:{writeWithoutResponse:true},async writeValueWithoutResponse(b){
  let result=[],code=0;
  if(b[2]===0)result=new Uint8Array(16);
  else if(b[2]===1)assert.equal(b.length,19);
  else if(b[2]===16){
   const k=dec.decode(b.slice(7));if(failState&&k===P.state){failState=false;code=1}
   result=get(k);assert.ok(result,k);
  }else{
   assert.equal(b[2],17);const j=b.indexOf(0,6),k=dec.decode(b.slice(6,j)),v=b.slice(j+1);
   assert.ok(allowed(k,v));put(k,v);
   if(k===P.mode){if(v[0]===7){starts++;put(P.state,bytes(7))}else{stops++;if(!ignoreStop)put(P.state,bytes(5))}}
   if(k===P.extra)put(P.total,float(60+number(v)));
   if(k===P.heat)put(P.heater,float(247+number(v)));
   if(k===P.lamp)put(P.lampLeft,float(v[0]?55:0));
   if(k===P.target)put(P.heater,v);
   if(k===P.slot){put(P.target,get(paths(v[0])+'temp'));put(P.length,get(paths(v[0])+'time'))}
  }
  replies({target:{value:dv(bytes(b[0],b[1],code,...result))}})
 }};
 const replyPort={addEventListener:(key,f)=>replies=f,startNotifications:async()=>{}};
 navigator.bluetooth={requestDevice:async()=>({name:'Fixture',id:'fixture',addEventListener:(k,f)=>drop=f,
 gatt:{connected:true,disconnect(){},connect:async()=>({getPrimaryService:async()=>({getCharacteristic:async k=>k===catalog.uuids.CMD?commandPort:replyPort})})}})};
 const click=async k=>{await act(k);clearTimeout(timer)};
 const readNow=async()=>{await poll();clearTimeout(timer)};
 assert.ok(!link.ready&&!control().includes('data-do="start"'));
 await click('connect');assert.equal(errorMessage,'');assert.equal(book.profiles.length,4);
 assert.equal(device,'Fixture');assert.equal(snapshot.temp,29);assert.equal(snapshot.battery,72);
 assert.ok(!control().includes('data-do="boost"'));
 for(const t of Object.keys(themes)){data.theme=t;for(let i=0;i<5;i++)changeTab(i)}
 changeTab(0);console.log('PASS',Object.keys(themes).length,'palettes across five tabs');
 await click('slot:2');assert.equal(snapshot.slot,2);
 await saveProfile(link.epoch,{name:'Travel',slot:2,temp:247,time:60});
 assert.equal(book.profiles[2].name,'Travel');assert.equal(book.originals[2].name,'Slot 2');
 await lamp(link.epoch,'#567891',5,1);await click('lampOff');await click('stealth');assert.equal(stealth,true);await click('stealth');assert.equal(stealth,false);
 await assert.rejects(link.write('/unsupported',bytes(1)));await assert.rejects(link.write(P.mode,bytes(9)));
 part().limit=1;
 await Promise.all([click('start'),click('start')]);assert.equal(starts,1);assert.ok(waiting);
 failState=true;await readNow();assert.equal(link.ready,true);assert.equal(device,'Fixture');assert.equal(starts,1);
 await readNow();assert.ok(live()&&!waiting&&!control().includes('data-do="boost"'));
 put(P.state,bytes(8));put(P.temp,float(245.5));await readNow();assert.ok(control().includes('data-do="boost"'));
 await readNow();assert.equal(part().uses,1);assert.ok(due());assert.equal(remaining(),59);
 await click('boost');assert.equal(run.boosts.length,1);assert.equal(number(get(P.extra)),15);
 ignoreStop=true;await click('stop');assert.ok(stopUnknown);ignoreStop=false;await click('stop');assert.ok(!hot()&&!stopUnknown);
 assert.ok(control().includes('Mark as cleaned')&&curves().includes('Mark as cleaned'));
 await click('start');await click('startCurve');assert.equal(starts,1);
 await click('clean');await click('cleaned');assert.equal(part().uses,0);assert.equal(part().total,1);assert.equal(starts,1);
 const first=part().id;await click('addPart');$('#partName').value='Spare';$('#partFinish').value=1;$('#partLimit').value='30';await click('savePart:');
 const spare=book.parts[1].id;await click('switch:'+spare);await click('fitted:'+spare);assert.equal(part().finish,'plasma');
 await click('switch:'+first);await click('fitted:'+first);assert.equal(part().total,1);
 put(P.extra,float(0));put(P.heat,float(0));put(P.total,float(60));
 data.curves.unshift({id:id(),name:'Fixture curve',points:[[0,247],[60,240]],hold:false});curveId=data.curves[0].id;
 task='poll';setTimeout(()=>task='',20);await click('startCurve');assert.equal(starts,2,errorMessage);
 await readNow();put(P.state,bytes(8));await readNow();assert.ok(runningCurve&&run&&!control().includes('data-do="boost"'));
 assert.ok(Math.abs(number(get(P.target))-at(currentCurve(),1))<.1);
 document.hidden=true;await readNow();await sleep(10);clearTimeout(timer);document.hidden=false;assert.ok(!runningCurve&&!hot());assert.equal(stops,3);
 drop();assert.ok(!link.ready&&!device);assert.equal(starts,2);
 for(const r of book.runs)r.points=[[0,40,null],[1,145,244],[8,244,245]];
 await click('replay:'+book.runs[0].id);await click('compare');await click('other:'+book.runs[1].id);
 $('#seek').id='seek';$('#seek').value='5';handlers.input({target:$('#seek')});assert.equal(position,5);assert.ok(!readingAt(replay,5));assert.equal(starts,2);
 await click('return');assert.ok(!other);
 console.log('PASS GATT fixture, profile and light controls, delayed reads, no duplicate Start, Boost, Stop retry, cleaning, switches, curve interruption, replay and comparison');
 let original=structuredClone(data),pass=id(),b=await seal(pass),x=await unseal(b,pass);
 assert.equal(x.books[lastKey].runs.length,2);assert.equal(x.books[lastKey].parts[0].total,2);assert.ok(!x.lock&&!x.last);
 await assert.rejects(unseal(b,'incorrect'));b[b.length-1]^=1;await assert.rejects(unseal(b,pass));
 original.books[lastKey].batt[0][1]='invalid';assert.throws(()=>validateArchive(original));
 console.log('PASS encrypted round trip, wrong password, corrupted file and malformed readings')
}
vm.runInContext('('+tests.toString()+')()',context).catch(e=>{console.error(e);process.exitCode=1});

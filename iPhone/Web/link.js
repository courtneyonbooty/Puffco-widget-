'use strict';
// The installed app uses Core Bluetooth. The phone-only edition uses a foreground Web Bluetooth connection.
const bridge = window.webkit?.messageHandlers?.peak;
const sendNative = (method,value={}) => bridge.postMessage({method,...value});
const enc=new TextEncoder(), dec=new TextDecoder(), bytes=(...n)=>new Uint8Array(n);
const sleep=n=>new Promise(done=>setTimeout(done,n));
const check=(ok,reason='Unsupported device reading.')=>{if(!ok)throw Error(reason)};
const word=n=>[n&255,n>>>8&255], dv=b=>new DataView(b.buffer,b.byteOffset,b.length);
function float(n){check(Number.isFinite(n));let b=bytes(0,0,0,0);dv(b).setFloat32(0,n,true);return b}
function number(b,low=0,high=3600){check(b.length===4);let f=dv(b).getFloat32(0,true);check(Number.isFinite(f)&&f>=low&&f<=high&&(f===0||Math.abs(f)>=.0001));return f}
function int(b,max=255){check(b.length===1&&b[0]<=max);return b[0]}
function duration(b){check(b.length===4);let v=dv(b).getUint32(0,true);return v>=1&&v<=3600?v:Math.round(number(b,1))}
function durationLike(b,n){duration(b);if(dv(b).getUint32(0,true)>3600)return float(n);let r=float(0);dv(r).setUint32(0,n,true);return r}
function battery(b){if(b.length===1)return int(b,100);check(b.length===4);let u=dv(b).getUint32(0,true);return u<=100?u:Math.round(number(b,0,100))}
const P={mode:'/p/app/mc',slot:'/p/app/hcs',state:'/p/app/stat/id',temp:'/p/app/htr/temp',elapsed:'/p/app/stat/elap',total:'/p/app/stat/tott',battery:'/p/bat/soc',charging:'/p/bat/chg/stat',target:'/p/app/thc/temp',length:'/p/app/thc/time',heater:'/p/app/htr/tcmd',extra:'/p/app/timo',heat:'/p/app/tmpo',stealth:'/u/app/ui/stlm',colour:'/p/app/ltrn/colr',lamp:'/p/app/ltrn/cmd',lampTime:'/p/app/ltrn/time',lampLeft:'/p/app/ltrn/remt'};
function validLamp(b){return b.length===8&&b[3]===0&&[0,1,5,6,7,21].includes(b[4])&&!b[5]&&!b[6]&&!b[7]}
function allowed(path,b){
 if(path===P.mode)return [7,8].includes(int(b));
 if(path===P.slot)return int(b)<=3;
 if(path===P.lamp||path===P.stealth)return int(b)<=1;
 if(path===P.colour)return validLamp(b);
 if(path===P.lampTime)return number(b,0,7200)>=0;
 if(path===P.extra||path===P.heat)return number(b,0,path===P.heat?20:60)>=0;
 if(path===P.target)return number(b,204.5,310)>0;
 if(!/^\/u\/app\/hc\/[0-3]\/(name|time|temp)$/.test(path))return false;
 if(path.endsWith('/name'))return b.length>0&&b.length<=31&&!/[\x00-\x1f\x7f]/.test(dec.decode(b))&&!!dec.decode(b).trim();
 if(path.endsWith('/time'))return duration(b)>=1;
 return number(b,100,350)>0;
}
function validateCurve(c){
 check(c&&typeof c.id==='string'&&/^(builtin-[a-z-]+|[0-9a-f]{32})$/.test(c.id)&&typeof c.name==='string'&&c.name.trim()&&c.name.length<=40&&typeof c.hold==='boolean','Name the curve.');
 check(Array.isArray(c.points)&&c.points.length>=2&&c.points.length<=10&&c.points[0][0]===0&&c.points.at(-1)[0]>=15,'Use 2–10 points over 15–120 seconds.');
 let last=-1; for(const [t,y] of c.points){check(Number.isFinite(t)&&t>=last+.0009999&&t<=120&&Number.isFinite(y)&&y>=204.5&&y<=310,'Check point order and temperature.');last=t}
}
function at(c,t){
 let prev=c.points[0];for(const p of c.points.slice(1)){if(t<p[0])return c.hold?prev[1]:prev[1]+(p[1]-prev[1])*Math.max(0,t-prev[0])/(p[0]-prev[0]);prev=p}return prev[1]
}
const same=(a,b)=>a.length===b.length&&a.every((x,i)=>x===b[i]);
const id=()=>Array.from(crypto.getRandomValues(new Uint8Array(16)),b=>b.toString(16).padStart(2,'0')).join('');
class DeviceLink {
 constructor(onLoss){this.seq=0;this.epoch=0;this.onLoss=onLoss;this.pending=null}
 close(message='Disconnected'){
  ++this.epoch;this.pending?.fail(Error(message));this.pending=null;
  const peer=this.peer;this.peer=null;this.command=null;this.ready=false;
  if(bridge)sendNative('disconnect').catch(()=>{});
  else if(peer?.gatt?.connected)peer.gatt.disconnect();
  this.onLoss(message)
 }
 async open(){
  const g=++this.epoch, uuids=catalog.uuids;
  try{
   if(bridge){
    let info=await sendNative('connect');check(g===this.epoch,'Connection cancelled.');this.peer={id:info.id,name:info.name}
   }else{
    check(navigator.bluetooth?.requestDevice,'Open this address in Bluefy on iPhone. This browser has no Web Bluetooth.');
    const device=await navigator.bluetooth.requestDevice({acceptAllDevices:true,optionalServices:[uuids.SERVICE]});
    check(g===this.epoch,'Connection cancelled.');this.peer=device;
    device.addEventListener('gattserverdisconnected',()=>{if(g===this.epoch)this.close('Bluetooth connection lost.')},{once:true});
    const server=await device.gatt.connect();
    if(g!==this.epoch){server.disconnect();throw Error('Connection cancelled.')}
    const service=await server.getPrimaryService(uuids.SERVICE);
    const reply=await service.getCharacteristic(uuids.REPLY);
    const command=await service.getCharacteristic(uuids.CMD);
    check(command.properties.writeWithoutResponse,'Unsupported command characteristic.');
    reply.addEventListener('characteristicvaluechanged',e=>{
     const v=e.target.value;if(g===this.epoch)this.receive(new Uint8Array(v.buffer,v.byteOffset,v.byteLength))
    });
    await reply.startNotifications();check(g===this.epoch);this.command=command;
   }
   check(g===this.epoch&&this.peer?.id,'No stable device ID. Try another browser.');
   let seed=await this.exchange(0,[]);check(seed.length===16,'Unsupported Peak Pro connection.');
   const answer=new Uint8Array(await crypto.subtle.digest('SHA-256',bytes(...catalog.lorax,...seed)));
   check(g===this.epoch);await this.exchange(1,answer.slice(0,16));check(g===this.epoch);
   this.ready=true;return {key:'device-'+this.peer.id,name:this.peer.name||'Peak Pro'}
  }catch(e){if(g===this.epoch)this.close(e.message);throw e}
 }
 receive(data){
  let req=this.pending;
  if(!req||data.length<3||data.length>512||dv(data).getUint16(0,true)!==req.seq)return;
  if(data[2]!==0)req.fail(Error('Device declined the request ('+data[2]+').'));
  else req.accept(data.slice(3))
 }
 async exchange(op,payload,timeout=3000){
  check(!this.pending&&this.peer,'Device is busy or disconnected.');
  let seq=this.seq=this.seq%65535+1, b=bytes(...word(seq),op,...payload);
  return new Promise((resolve,reject)=>{
   let finish=(fn,v)=>{if(this.pending?.seq!==seq)return;clearTimeout(timer);this.pending=null;fn(v)};
   this.pending={seq,accept:v=>finish(resolve,v),fail:e=>finish(reject,e)};
   const timer=setTimeout(()=>finish(reject,Error('No reply from the device.')),timeout);
   try{
    let write=bridge?sendNative('packet',{bytes:[...b]}):this.command.writeValueWithoutResponse?this.command.writeValueWithoutResponse(b):this.command.writeValue(b);
    Promise.resolve(write).catch(e=>finish(reject,e));
   }catch(e){finish(reject,e)}
  })
 }
 read(path,ms){check(this.ready,'Connect first.');return this.exchange(16,[0,0,64,0,...enc.encode(path)],ms)}
 async write(path,b){
  check(this.ready&&allowed(path,b),'Unsupported device change.');
  let reply=await this.exchange(17,[0,0,0,...enc.encode(path),0,...b]);check(!reply.length,'Unexpected device acknowledgement.')
 }
}

'use strict';
const limitBytes=16*1024*1024;
async function protect(pass,header){
 const base=await crypto.subtle.importKey('raw',enc.encode(pass),'PBKDF2',false,['deriveKey']);
 return crypto.subtle.deriveKey({name:'PBKDF2',hash:'SHA-256',iterations:600000,salt:header.slice(6,22)},base,{name:'AES-GCM',length:256},false,['encrypt','decrypt'])
}
function algorithm(header){return {name:'AES-GCM',iv:header.slice(22),additionalData:header,tagLength:128}}
async function seal(pass){
 check(pass.length>=8&&pass.length<=256,'Use 8–256 characters.');
 const header=crypto.getRandomValues(new Uint8Array(34));header.set([80,80,76,85,83,1]);
 const copy=structuredClone(data);copy.lock=false;delete copy.last;
 const content=enc.encode(JSON.stringify(validateArchive(copy)));check(content.length<limitBytes-50,'Backup exceeds 16 MB.');
 const key=await protect(pass,header);
 const sealed=new Uint8Array(await crypto.subtle.encrypt(algorithm(header),key,content));
 const result=new Uint8Array(sealed.length+34);result.set(header);result.set(sealed,34);return result
}
async function unseal(b,pass){
 check(b.length>50&&b.length<=limitBytes&&same(b.slice(0,6),bytes(80,80,76,85,83,1)),'Choose a Puffco+ iPhone backup.');
 const header=b.slice(0,34),key=await protect(pass,header);
 let doc;
 try{doc=JSON.parse(dec.decode(await crypto.subtle.decrypt(algorithm(header),key,b.slice(34))))}
 catch{throw Error('Incorrect password or damaged file.')}
 check(doc.format===undefined&&doc.version===1&&doc.books,'This backup was made on a different platform. Use an iPhone backup.');
 doc.lock=false;delete doc.last;
 return validateArchive(doc)
}
function base64(bytes){
 let out='';for(let i=0;i<bytes.length;i+=16384)out+=String.fromCharCode(...bytes.slice(i,i+16384));return btoa(out)
}
function archiveName(){return 'PuffcoPlus-iPhone-'+new Date().toISOString().slice(0,19).replace(/:/g,'-')+'.pplus'}
async function exportFile(name,b){
 if(bridge)return sendNative('export',{name,base64:base64(b)});
 const blob=new File([b],name,{type:'application/octet-stream'});
 if(navigator.canShare?.({files:[blob]})&&navigator.userActivation?.isActive)return navigator.share({files:[blob]});
 const url=URL.createObjectURL(blob),a=document.createElement('a');
 a.href=url;a.download=name;document.body.append(a);a.click();a.remove();setTimeout(()=>URL.revokeObjectURL(url),60000)
}
let autoPending=false;
async function automatic(force=false){
 if(!bridge||autoPending||hot()||connecting||task||storageError)return;
 autoPending=true;
 try{
  const pass=await sendNative('password',{force});
  if(!pass)return;
  const b=await seal(pass);await unseal(b,pass);if(hot()||task)return;
  await sendNative('automatic',{base64:base64(b)});if(force)notify('Encrypted copy saved in Files.')
 }catch(e){errorMessage='Backup unavailable. Check the password and storage in Settings.';render()}
 finally{autoPending=false}
}
function replaceHistory(x){
 check(!link.ready&&!task&&!connecting&&!hot(),'Disconnect before restoring.');
 const old=localStorage.getItem(KEY);if(old)localStorage.setItem(KEY+'.recovery',old);
 localStorage.setItem(KEY,JSON.stringify(validateArchive(x)));location.reload()
}

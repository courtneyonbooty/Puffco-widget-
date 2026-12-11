package com.zeus.peakwidget;
import android.bluetooth.*;
import android.content.Context;
import java.util.*;
import java.util.concurrent.*;

/** Called from one worker. All GATT operations are serialized and time bounded. */
final class BleClient {
 private volatile BluetoothGatt gatt;
 private static final int CONNECT=1,MTU=2,SERVICES=3,SUBSCRIBE=4;
 private static final class SetupWait {
  final int kind;final CompletableFuture<Integer> future=new CompletableFuture<>();
  SetupWait(int kind){this.kind=kind;}
 }
 private volatile SetupWait operation;
 private final LoraxReplies replies=new LoraxReplies();
 private volatile CompletableFuture<byte[]> identityRead;
 private BluetoothGattCharacteristic command;
 private int seq=0,mtu=23;
 private volatile boolean closing;
 private volatile boolean transportConnected;
 private volatile int lastGattStatus=-1;
 private final Context context;
 private final Runnable disconnected;
 BleClient(Context c,Runnable d){context=c;disconnected=d;}
 private final BluetoothGattCallback callback=new BluetoothGattCallback(){
  private boolean current(BluetoothGatt g){return !closing&&g==gatt;}
  private void complete(BluetoothGatt g,int kind,int status){if(!current(g))return;SetupWait wait=operation;if(wait!=null&&wait.kind==kind)wait.future.complete(status);}
  @Override public void onConnectionStateChange(BluetoothGatt g,int status,int state){
   // connectGatt may dispatch before its return value is assigned.
   if(gatt==null&&!closing)gatt=g;
   if(!current(g))return;
   lastGattStatus=status;
   if(status==BluetoothGatt.GATT_SUCCESS&&state==BluetoothProfile.STATE_CONNECTED){transportConnected=true;complete(g,CONNECT,0);}
   else if(state==BluetoothProfile.STATE_DISCONNECTED||status!=0){transportConnected=false;fail(new IllegalStateException("Bluetooth disconnected ("+status+")"));disconnected.run();}
  }
  @Override public void onMtuChanged(BluetoothGatt g,int value,int status){if(current(g)&&status==0)mtu=value;complete(g,MTU,status);}
  @Override public void onServicesDiscovered(BluetoothGatt g,int status){complete(g,SERVICES,status);}
  @Override public void onDescriptorWrite(BluetoothGatt g,BluetoothGattDescriptor d,int status){complete(g,SUBSCRIBE,status);}
  @Override public void onCharacteristicRead(BluetoothGatt g,BluetoothGattCharacteristic c,byte[] value,int status){identity(g,c,value,status);}
  @SuppressWarnings("deprecation") @Override public void onCharacteristicRead(BluetoothGatt g,BluetoothGattCharacteristic c,int status){if(android.os.Build.VERSION.SDK_INT<33)identity(g,c,c.getValue(),status);}
  private void identity(BluetoothGatt g,BluetoothGattCharacteristic c,byte[] value,int status){if(!current(g)||!c.getUuid().equals(UUID.fromString("00002a00-0000-1000-8000-00805f9b34fb")))return;CompletableFuture<byte[]> f=identityRead;if(f!=null){if(status==0&&value!=null)f.complete(value.clone());else f.completeExceptionally(new IllegalStateException("Device name unavailable"));}}
  // WRITE_NO_RESPONSE callbacks describe Android's transport queue, not the device's
  // correlated Lorax acknowledgement. A late callback must not finish another wait.
  @Override public void onCharacteristicChanged(BluetoothGatt g,BluetoothGattCharacteristic c,byte[] value){receive(g,c,value);}
  @SuppressWarnings("deprecation") @Override public void onCharacteristicChanged(BluetoothGatt g,BluetoothGattCharacteristic c){if(android.os.Build.VERSION.SDK_INT<33)receive(g,c,c.getValue());}
  private void receive(BluetoothGatt g,BluetoothGattCharacteristic c,byte[] value){
   if(!current(g)||!transportConnected||!c.getUuid().equals(UUID.fromString(Protocol.REPLY)))return;
   replies.receive(value);
  }
 };
 boolean connected(){return transportConnected&&!closing&&gatt!=null;}
 int lastGattStatus(){return lastGattStatus;}
 String liveAddress(){BluetoothGatt current=gatt;return current==null||!connected()?"":current.getDevice().getAddress();}
 String liveDeviceName(){
  try{BluetoothGattService service=gatt.getService(UUID.fromString("00001800-0000-1000-8000-00805f9b34fb"));if(service==null)return "";BluetoothGattCharacteristic name=service.getCharacteristic(UUID.fromString("00002a00-0000-1000-8000-00805f9b34fb"));if(name==null)return "";CompletableFuture<byte[]> read=new CompletableFuture<>();identityRead=read;if(!gatt.readCharacteristic(name))return "";return ConnectionIndicator.cleanName(Protocol.name(read.get(4,TimeUnit.SECONDS)));}catch(Exception e){return "";}finally{identityRead=null;}
 }
 void connect(String address)throws Exception {
  BluetoothManager manager=context.getSystemService(BluetoothManager.class);BluetoothAdapter adapter=manager.getAdapter();
  if(adapter==null||!adapter.isEnabled())throw new IllegalStateException("Turn Bluetooth on first");
  closing=false;transportConnected=false;operation=new SetupWait(CONNECT);gatt=adapter.getRemoteDevice(address).connectGatt(context,false,callback,BluetoothDevice.TRANSPORT_LE);awaitOperation(18000);
  operation=new SetupWait(MTU);if(!gatt.requestMtu(247))throw new IllegalStateException("Cannot request Bluetooth packet size");awaitOperation(7000);
  if(mtu<80)throw new IllegalStateException("Bluetooth MTU too small; reconnect");
  operation=new SetupWait(SERVICES);if(!gatt.discoverServices())throw new IllegalStateException("Service discovery could not start");awaitOperation(10000);
  BluetoothGattService service=gatt.getService(UUID.fromString(Protocol.SERVICE));
  if(service==null)throw new IllegalStateException("This device does not expose the supported Lorax service");
  command=service.getCharacteristic(UUID.fromString(Protocol.CMD));BluetoothGattCharacteristic reply=service.getCharacteristic(UUID.fromString(Protocol.REPLY));
  if(command==null||reply==null)throw new IllegalStateException("Required Bluetooth characteristics are missing");
  if((command.getProperties()&BluetoothGattCharacteristic.PROPERTY_WRITE_NO_RESPONSE)==0)throw new IllegalStateException("Unsupported Bluetooth command characteristic");
  if(!gatt.setCharacteristicNotification(reply,true))throw new IllegalStateException("Cannot enable replies");
  BluetoothGattDescriptor cccd=reply.getDescriptor(UUID.fromString("00002902-0000-1000-8000-00805f9b34fb"));
  if(cccd==null)throw new IllegalStateException("Reply subscription descriptor missing");
  byte[] sub=(reply.getProperties()&BluetoothGattCharacteristic.PROPERTY_NOTIFY)!=0?BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE:BluetoothGattDescriptor.ENABLE_INDICATION_VALUE;
  operation=new SetupWait(SUBSCRIBE);
  if(android.os.Build.VERSION.SDK_INT>=33){if(gatt.writeDescriptor(cccd,sub)!=BluetoothStatusCodes.SUCCESS)throw new IllegalStateException("Cannot subscribe to replies");}
  else {cccd.setValue(sub);if(!gatt.writeDescriptor(cccd))throw new IllegalStateException("Cannot subscribe to replies");}
  awaitOperation(7000);
  byte[] challenge=send(0,new byte[0]);send(1,Protocol.auth(challenge));
 }
 private void awaitOperation(long ms)throws Exception {SetupWait wait=operation;try{int status=wait.future.get(ms,TimeUnit.MILLISECONDS);if(status!=0)throw new IllegalStateException("Bluetooth operation failed ("+status+")");}finally{if(operation==wait)operation=null;}}
 private byte[] send(int op,byte[] payload)throws Exception {return send(op,payload,4000);}
 private byte[] send(int op,byte[] payload,long timeoutMs)throws Exception {
  if(!connected()||command==null)throw new IllegalStateException("Not connected");
  if(timeoutMs<1||timeoutMs>4000)throw new IllegalArgumentException("Reply timeout");
  seq=seq==65535?1:seq+1;byte[] bytes=Protocol.packet(seq,op,payload);
  if(bytes.length>mtu-3)throw new IllegalStateException("Bluetooth packet exceeds negotiated MTU");
  LoraxReplies.Pending request=replies.begin(seq);
  try{
   if(!connected())throw new IllegalStateException("Bluetooth transport disconnected");
   if(android.os.Build.VERSION.SDK_INT>=33){if(gatt.writeCharacteristic(command,bytes,BluetoothGattCharacteristic.WRITE_TYPE_NO_RESPONSE)!=BluetoothStatusCodes.SUCCESS)throw new IllegalStateException("Bluetooth write could not start");}
   else {command.setWriteType(BluetoothGattCharacteristic.WRITE_TYPE_NO_RESPONSE);command.setValue(bytes);if(!gatt.writeCharacteristic(command))throw new IllegalStateException("Bluetooth write could not start");}
   return request.future.get(timeoutMs,TimeUnit.MILLISECONDS);
  } finally {replies.clear(request);}
 }
 byte[] read(String path)throws Exception{return send(0x10,Protocol.read(path));}
 byte[] read(String path,long timeoutMs)throws Exception{return send(0x10,Protocol.read(path),timeoutMs);}
 byte[] readAt(String path,int offset,int count)throws Exception{return send(0x10,Protocol.readAt(path,offset,count));}
 void write(String path,byte[] value)throws Exception{byte[] ack=send(0x11,Protocol.write(path,value));if(ack.length!=0)throw new IllegalStateException("Unexpected write acknowledgement");}
 private java.util.function.BooleanSupplier lightAllowed=()->true;void lightingAllowed(java.util.function.BooleanSupplier value){lightAllowed=value;}
 void runtimeLight(byte[] value)throws Exception{if(!RuntimeLightProgram.generated(value))throw new IllegalArgumentException("Unsupported runtime light program");runtimeLightChunk(0,value);}
 void restoreRuntimeLight(byte[] original,java.util.function.BooleanSupplier allowed)throws Exception{if(!RuntimeLightProgram.structured(original))throw new IllegalArgumentException("No captured lighting program");for(int at=0;at<original.length;at+=64){if(!allowed.getAsBoolean())throw new IllegalStateException("Lighting restore interrupted");runtimeLightChunk(at,java.util.Arrays.copyOfRange(original,at,Math.min(at+64,original.length)));}}
 void lanternProgram(byte[] value,java.util.function.BooleanSupplier allowed)throws Exception{LampCbor.decode(value);for(int at=0;at<value.length;at+=64){if(!allowed.getAsBoolean())throw new IllegalStateException("Lantern update interrupted");lampChunk(DeviceLights.COLOR,at,java.util.Arrays.copyOfRange(value,at,Math.min(at+64,value.length)));}}
 void lanternBrightness(CandleProgram.Patch patch)throws Exception{if(patch==null||patch.offset<0||patch.offset>=4096)throw new IllegalArgumentException("Lantern brightness patch");lampChunk(DeviceLights.COLOR,patch.offset,new byte[]{patch.value});}
 void lanternPatch(DeviceEffectProgram.Patch patch,java.util.function.BooleanSupplier allowed)throws Exception{if(patch==null||patch.offset<0||patch.bytes.length<1||patch.offset+patch.bytes.length>4096)throw new IllegalArgumentException("Lantern patch bounds");for(int at=0;at<patch.bytes.length;at+=64){if(!allowed.getAsBoolean())throw new IllegalStateException("Lantern animation interrupted");lampChunk(DeviceLights.COLOR,patch.offset+at,java.util.Arrays.copyOfRange(patch.bytes,at,Math.min(at+64,patch.bytes.length)));}}
 void lanternSolid(int color)throws Exception{lampChunk(DeviceLights.COLOR,0,RuntimeLightProgram.solid(color));}
 private void runtimeLightChunk(int offset,byte[] value)throws Exception{lampChunk(RuntimeLightProgram.PATH,offset,value);}
 private void lampChunk(String lampPath,int offset,byte[] value)throws Exception{if(!lightAllowed.getAsBoolean())throw new IllegalStateException("Device lighting suppressed by Stealth");if(!RuntimeLightProgram.PATH.equals(lampPath)&&!DeviceLights.COLOR.equals(lampPath))throw new IllegalArgumentException("Lamp path");if(offset<0||offset+value.length>4096||value.length>64)throw new IllegalArgumentException("Lighting bounds");byte[] path=lampPath.getBytes(java.nio.charset.StandardCharsets.UTF_8);byte[] body=java.nio.ByteBuffer.allocate(path.length+value.length+4).order(java.nio.ByteOrder.LITTLE_ENDIAN).putShort((short)offset).put((byte)0).put(path).put((byte)0).put(value).array();if(send(0x11,body).length!=0)throw new IllegalStateException("Light write unconfirmed");}
 void fail(Exception e){SetupWait wait=operation;if(wait!=null)wait.future.completeExceptionally(e);replies.fail(e);CompletableFuture<byte[]> name=identityRead;if(name!=null)name.completeExceptionally(e);}
 void close(){closing=true;transportConnected=false;fail(new IllegalStateException("Connection closed"));BluetoothGatt old=gatt;gatt=null;if(old!=null){try{old.disconnect();}catch(Exception ignored){}old.close();}}
}

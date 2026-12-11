package com.zeus.peakwidget.tests;
import android.app.*;
import android.bluetooth.*;
import android.content.Context;
import android.os.Bundle;
import java.lang.reflect.*;
import java.util.UUID;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

/** Injects callbacks into the production client. No adapter, radio, or device is used. */
public final class BleCallbacksInstrument extends Instrumentation {
 int checks;
 void ok(boolean value,String label){checks++;if(!value)throw new AssertionError(label);}
 Object get(Object target,String field)throws Exception{Field f=target.getClass().getDeclaredField(field);f.setAccessible(true);return f.get(target);}
 void set(Object target,String field,Object value)throws Exception{Field f=target.getClass().getDeclaredField(field);f.setAccessible(true);f.set(target,value);}
 Object call(Object target,String name,Class<?>[] signature,Object... args)throws Exception{Method method=target.getClass().getDeclaredMethod(name,signature);method.setAccessible(true);return method.invoke(target,args);}
 CompletableFuture<?> future(Object value)throws Exception{return (CompletableFuture<?>)get(value,"future");}
 byte[] packet(int sequence,int status){return new byte[]{(byte)sequence,(byte)(sequence>>8),(byte)status,42};}
 @SuppressWarnings("deprecation") void notification(BluetoothGattCallback callbacks,BluetoothGattCharacteristic characteristic,byte[] packet){if(android.os.Build.VERSION.SDK_INT>=33)callbacks.onCharacteristicChanged(null,characteristic,packet);else{characteristic.setValue(packet);callbacks.onCharacteristicChanged(null,characteristic);}}
 @Override public void onCreate(Bundle args){super.onCreate(args);start();}
 @Override public void onStart(){Bundle out=new Bundle();try{
  Class<?> type=Class.forName("com.zeus.peakwidget.BleClient");Constructor<?> ctor=type.getDeclaredConstructor(Context.class,Runnable.class);ctor.setAccessible(true);AtomicInteger drops=new AtomicInteger();Object client=ctor.newInstance(getTargetContext(),(Runnable)drops::incrementAndGet);
  BluetoothGattCallback callbacks=(BluetoothGattCallback)get(client,"callback");
  Class<?> waitType=Class.forName("com.zeus.peakwidget.BleClient$SetupWait");Constructor<?> waitCtor=waitType.getDeclaredConstructor(int.class);waitCtor.setAccessible(true);Object mtu=waitCtor.newInstance(2);set(client,"operation",mtu);
  BluetoothGattCharacteristic command=new BluetoothGattCharacteristic(UUID.fromString("60133d5c-5727-4f2c-9697-d842c5292a3c"),BluetoothGattCharacteristic.PROPERTY_WRITE_NO_RESPONSE,0);
  // Null is the unconnected test client's GATT sentinel; no hidden platform objects are fabricated.
  callbacks.onCharacteristicWrite(null,command,0);callbacks.onCharacteristicWrite(null,command,133);
  ok(!future(mtu).isDone(),"Early/late Android write callbacks cannot complete a setup wait");
  callbacks.onServicesDiscovered(null,0);ok(!future(mtu).isDone(),"A callback for another setup stage cannot complete MTU");
  callbacks.onMtuChanged(null,247,0);ok(((Integer)future(mtu).get())==0,"Matching setup callback completes MTU");
  Object replies=get(client,"replies");BluetoothGattCharacteristic reply=new BluetoothGattCharacteristic(UUID.fromString("8dc5ec05-8f7d-45ad-99db-3fbde65dbd9c"),BluetoothGattCharacteristic.PROPERTY_NOTIFY,0);
  set(client,"transportConnected",true);Object request=call(replies,"begin",new Class[]{int.class},1);
  notification(callbacks,reply,packet(2,0));ok(!future(request).isDone(),"Wrong-sequence notification cannot complete a request");
  notification(callbacks,reply,packet(1,0));ok(((byte[])future(request).get())[0]==42,"Device reply succeeds before any Android write callback");
  callbacks.onCharacteristicWrite(null,command,133);ok(!future(request).isCompletedExceptionally(),"A delayed write callback cannot revoke a confirmed device reply");
  call(replies,"clear",new Class[]{request.getClass()},request);Object pending=call(replies,"begin",new Class[]{int.class},2);
  callbacks.onCharacteristicWrite(null,command,0);ok(!future(pending).isDone(),"Android write success alone cannot acknowledge the device");
  CompletableFuture<byte[]> name=new CompletableFuture<>();set(client,"identityRead",name);
  callbacks.onConnectionStateChange(null,133,BluetoothProfile.STATE_DISCONNECTED);
  ok(future(pending).isCompletedExceptionally()&&name.isCompletedExceptionally(),"Actual disconnect callback fails protocol and name waits");
  ok(!(Boolean)get(client,"transportConnected")&&drops.get()==1,"Actual drop clears transport and notifies recovery");
  ok(((Integer)call(client,"lastGattStatus",new Class[]{}))==133,"Actual GATT status is retained for diagnostics");
  call(replies,"clear",new Class[]{pending.getClass()},pending);Object afterDrop=call(replies,"begin",new Class[]{int.class},3);
  notification(callbacks,reply,packet(3,0));ok(!future(afterDrop).isDone(),"Notifications received after a drop cannot confirm requests");
  call(client,"close",new Class[]{});ok(future(afterDrop).isCompletedExceptionally(),"Closing fails a pending wait");
  callbacks.onConnectionStateChange(null,0,BluetoothProfile.STATE_CONNECTED);notification(callbacks,reply,packet(3,0));
  ok(!(Boolean)get(client,"transportConnected")&&drops.get()==1,"Callbacks after close cannot resurrect a connection");
  out.putString("stream","PASS: "+checks+" production Android callback correlation, delayed-write and real-drop handler checks; synthetic callbacks, no BLE\n");finish(Activity.RESULT_OK,out);
 }catch(Throwable error){out.putString("stream","FAIL: "+android.util.Log.getStackTraceString(error));finish(Activity.RESULT_CANCELED,out);}}
}

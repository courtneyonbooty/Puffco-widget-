package com.zeus.peakwidget;
import java.util.*;
import java.nio.*;
public class ProtocolTest {
 static int count;
 static void check(boolean v,String label){count++;if(!v)throw new AssertionError(label);}
 static void rejects(Runnable r,String label){boolean rejected=false;try{r.run();}catch(IllegalArgumentException e){rejected=true;}check(rejected,label);}
 static byte[] f(float v){return ByteBuffer.allocate(4).order(ByteOrder.LITTLE_ENDIAN).putFloat(v).array();}
 static byte[] i(int v){return ByteBuffer.allocate(4).order(ByteOrder.LITTLE_ENDIAN).putInt(v).array();}
 static String hex(byte[] b){StringBuilder s=new StringBuilder();for(byte v:b)s.append(String.format("%02x",v&255));return s.toString();}
 public static void main(String[] args)throws Exception {
  check(hex(Protocol.packet(0x1234,0x10,new byte[]{1,2})).equals("3412100102"),"little-endian framing");
  byte[] seed=new byte[16];for(int j=0;j<16;j++)seed[j]=(byte)j;
  check(hex(Protocol.auth(seed)).equals(args[0]),"auth against independent Python SHA-256 fixture");
  check(hex(Protocol.read("/p/app/stat/id")).equals("000040002f702f6170702f737461742f6964"),"short read fixture");
  check(hex(Protocol.write(Protocol.MODE,new byte[]{7})).equals("0000002f702f6170702f6d630007"),"start fixture");
  check(hex(Protocol.write(Protocol.MODE,new byte[]{8})).endsWith("0008"),"abort fixture");
  for(int slot=0;slot<4;slot++)check(Protocol.write(Protocol.PROFILE,new byte[]{(byte)slot}).length>0,"profile slot "+slot);
  check(Protocol.write("/u/app/hc/0/temp",f(250)).length>0,"explicit profile temperature write");
  rejects(()->Protocol.write("/u/app/hc/0/colr",new byte[8]),"unverified lighting write blocked");
  rejects(()->Protocol.write("/u/app/hc/0/temp",f(450)),"out-of-range profile temperature blocked");
  rejects(()->Protocol.write(Protocol.MODE,new byte[]{9}),"unimplemented boost blocked");
  rejects(()->Protocol.write(Protocol.MODE,new byte[]{10}),"factory/test command blocked");
  rejects(()->Protocol.write(Protocol.PROFILE,new byte[]{4}),"out-of-range slot blocked");
  rejects(()->Protocol.write(Protocol.MODE,new byte[]{7,8}),"invalid payload blocked");
  check(Arrays.equals(Protocol.reply(new byte[]{2,0,0,7},2),new byte[]{7}),"reply decoding");
  rejects(()->Protocol.reply(new byte[]{3,0,0},2),"unmatched replies blocked");
  rejects(()->Protocol.reply(new byte[]{2,0,1},2),"error ack blocked");
  rejects(()->Protocol.reply(new byte[]{2},2),"truncated reply blocked");
  rejects(()->Protocol.packet(0,0,new byte[0]),"zero sequence blocked");
  check(Protocol.temperature(f(220.5f))==220.5f,"Peak Pro float temperature");
  rejects(()->Protocol.temperature(f(Float.NaN)),"NaN blocked");
  rejects(()->Protocol.temperature(f(Float.POSITIVE_INFINITY)),"infinity blocked");
  rejects(()->Protocol.temperature(f(-273)),"invalid sensor blocked");
  rejects(()->Protocol.temperature(i(2200)),"unknown integer temperature encoding blocked");
  check(Protocol.duration(f(45))==45,"float profile duration");
  check(Protocol.duration(i(45))==45,"integer profile duration");
  rejects(()->Protocol.duration(f(-1)),"invalid duration blocked");
  check(Protocol.seconds(f(18.5f))==18.5f,"elapsed time");
  rejects(()->Protocol.seconds(i(45000)),"unknown timer encoding blocked");
  check(Protocol.battery(new byte[]{82})==82,"byte battery");
  check(Protocol.battery(i(82))==82,"integer battery");
  check(Protocol.battery(f(82))==82,"float battery");
  rejects(()->Protocol.battery(new byte[]{(byte)255}),"invalid battery blocked");
  check(Protocol.name(new byte[]{65,0,10,66}).equals("AB"),"profile name sanitization");
  check(Protocol.active(7)&&Protocol.active(8)&&Protocol.active(9),"active states");
  check(!Protocol.idle(13)&&!Protocol.active(13),"pairing never considered idle or active");
  check(!Protocol.idle(10)&&!Protocol.active(10),"version display not labelled ready");
  check(Protocol.clock(65).equals("01:05"),"timer formatting");
  System.out.println("PASS: "+count+" protocol checks");
 }
}

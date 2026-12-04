package com.zeus.peakwidget;
import java.io.ByteArrayOutputStream;import java.nio.charset.StandardCharsets;import java.util.Arrays;
/** Minimal documented solid CBOR lamp. Only transient /p/ session colour, never profile flash. */
final class RuntimeLightProgram {
 static final String PATH="/p/app/thc/colr";
 static byte[] solid(int rgb){ByteArrayOutputStream b=new ByteArrayOutputStream();b.write(0xa1);text(b,"lamp");b.write(0xa2);text(b,"name");text(b,"solid");text(b,"param");b.write(0xa1);text(b,"color");b.write(0x43);b.write(rgb>>16&255);b.write(rgb>>8&255);b.write(rgb&255);return b.toByteArray();}
 static boolean generated(byte[] b){return b!=null&&b.length==solid(0).length&&Arrays.equals(Arrays.copyOf(b,b.length-3),Arrays.copyOf(solid(0),b.length-3));}
 static void text(ByteArrayOutputStream b,String s){byte[] bytes=s.getBytes(StandardCharsets.UTF_8);if(bytes.length>=24)throw new IllegalArgumentException();b.write(0x60+bytes.length);b.write(bytes,0,bytes.length);}
 static boolean structured(byte[] b){return b!=null&&b.length>=8&&b.length<=4096&&(b[0]&0xe0)==0xa0;}
 private RuntimeLightProgram(){}
}

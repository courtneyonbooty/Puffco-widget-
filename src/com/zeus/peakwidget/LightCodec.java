package com.zeus.peakwidget;
/** Read-only RgbtColor metadata; animation-table bytes are deliberately not decoded as colours. */
final class LightCodec {
 static int rgb(byte[] b){return b!=null&&b.length==8&&b[3]==0?0xff000000|((b[0]&255)<<16)|((b[1]&255)<<8)|(b[2]&255):0;}
 static String description(byte[] b){if(b==null||b.length!=8)return "Lighting data unavailable";if((b[3]&255)==1)return "Device animation table (palette unavailable)";if(b[3]!=0)return "Unsupported lighting format";switch(b[4]&255){case 1:return "Solid";case 5:return "Breathing";case 6:return "Rising";case 7:return "Circling";case 21:return "Slow circling";default:return "Device colour; animation unknown";}}
 private LightCodec(){}
}

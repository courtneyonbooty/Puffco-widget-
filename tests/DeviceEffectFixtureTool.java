package com.zeus.peakwidget;
public final class DeviceEffectFixtureTool {
 public static void main(String[] args){StringBuilder s=new StringBuilder("[\n");int count=0;for(int mode:DeviceEffects.IDS)for(long ms:new long[]{0,137,249,250,499,500,1450,2600,5900})for(int speed:new int[]{0,1,2}){if(count++>0)s.append(",\n");s.append(String.format(java.util.Locale.ROOT,"{\"mode\":%d,\"base\":%d,\"ms\":%d,\"audio\":0.6,\"position\":0.25,\"speed\":%d,\"cap\":180,\"rgb\":%d}",mode,0x69abdc,ms,speed,DevicePreviewFrame.sample(mode,0x69abdc,ms,.6,.25,speed,180,false)));}System.out.print(s.append("\n]\n"));}
}

package com.zeus.peakwidget;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Locale;

/** Identity/appearance contract. Bluetooth names and LED colours are deliberately not inputs. */
final class DeviceAppearancePolicy {
    static final String NEUTRAL="neutral";
    static final String[] IDS={"neutral","onyx","white","plasma","glacier"};
    static final String[] LABELS={"Neutral Peak Pro","Onyx","White","Plasma","Glacier"};
    static boolean valid(String id){for(String known:IDS)if(known.equals(id))return true;return false;}
    static String label(String id){for(int i=0;i<IDS.length;i++)if(IDS[i].equals(id))return LABELS[i];return LABELS[0];}
    static String detectedEdition(long modelCode){
        // /p/sys/hw/mdcd is not a unique finish/SKU. Code 13 occurs under
        // Onyx AND Desert in the inspected primary protocol catalog. New
        // finishes have no verified mapping. Never turn these into guesses.
        return NEUTRAL;
    }
    static String family(long modelCode){return modelCode==12||modelCode==13||modelCode==15||modelCode==17||modelCode==19||modelCode==23?"peak_pro":"unknown";}
    static long modelCode(byte[] raw){if(raw==null||raw.length!=4)return -1;return (raw[0]&255L)|((raw[1]&255L)<<8)|((raw[2]&255L)<<16)|((raw[3]&255L)<<24);}
    static String key(boolean connected,String liveAddress){
        if(!connected||liveAddress==null||!liveAddress.matches("(?i)([0-9a-f]{2}:){5}[0-9a-f]{2}"))return "";
        try{byte[] digest=MessageDigest.getInstance("SHA-256").digest(("android-address:"+liveAddress.toUpperCase(Locale.ROOT)).getBytes(StandardCharsets.UTF_8));StringBuilder s=new StringBuilder("device_appearance_");for(byte b:digest)s.append(String.format(Locale.ROOT,"%02x",b&255));return s.toString();}catch(Exception e){throw new IllegalStateException(e);}
    }
    static String resolve(boolean connected,String liveAddress,long modelCode,String manual){
        if(!connected)return NEUTRAL;
        String detected=detectedEdition(modelCode);if(!NEUTRAL.equals(detected))return detected;
        return !key(true,liveAddress).isEmpty()&&valid(manual)?manual:NEUTRAL;
    }
    private DeviceAppearancePolicy(){}
}

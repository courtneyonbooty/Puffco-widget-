package com.zeus.peakwidget;
import java.util.Arrays;
/** Best-effort rollback only while still idle; a requested End takes precedence. */
final class ProfileTransaction {
 interface Io {byte[] read(String path)throws Exception;void write(String path,byte[] bytes)throws Exception;boolean mayWrite()throws Exception;}
 static void apply(Io io,String[] paths,byte[][] original,byte[][] changed)throws Exception {int attempted=0;try{for(int i=0;i<paths.length;i++){if(!io.mayWrite())throw new IllegalStateException("Device state changed; save interrupted");attempted=i+1;io.write(paths[i],changed[i]);if(!Arrays.equals(io.read(paths[i]),changed[i]))throw new IllegalStateException("Device did not confirm saved value");}}
 catch(Exception failure){boolean restored=true;for(int i=attempted-1;i>=0;i--){try{if(!io.mayWrite()){restored=false;break;}io.write(paths[i],original[i]);if(!Arrays.equals(io.read(paths[i]),original[i]))restored=false;}catch(Exception ignored){restored=false;}}throw new IllegalStateException(restored?"Save failed; previous values restored":"Save interrupted; some profile values may have changed. Check this slot in Puffco Connect",failure);}}
 private ProfileTransaction(){}
}

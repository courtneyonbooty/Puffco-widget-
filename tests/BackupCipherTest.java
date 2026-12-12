package com.zeus.peakwidget;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.util.Arrays;

public final class BackupCipherTest {
    private static void reject(byte[] file,char[] pass)throws Exception{
        try{BackupCipher.open(file,pass);throw new AssertionError("Malformed data accepted");}
        catch(GeneralSecurityException|IllegalArgumentException expected){}
    }
    public static void main(String[] args)throws Exception{
        byte[] source="Puffco+ Δ · sample only".getBytes(StandardCharsets.UTF_8);
        char[] password="sample test passphrase".toCharArray();
        byte[] sealed=BackupCipher.seal(source,password);
        if(Arrays.equals(sealed,BackupCipher.seal(source,password))||!Arrays.equals(source,BackupCipher.open(sealed,password)))throw new AssertionError();
        reject(sealed,"invalid password".toCharArray());
        reject(Arrays.copyOf(sealed,3),password);
        for(int position:new int[]{5,7,24,35,sealed.length-1}){
            byte[] corrupt=sealed.clone();corrupt[position]^=1;reject(corrupt,password);
        }
        System.out.println("PASS: encrypted backup round trip, randomisation, wrong password, truncation and tamper rejection");
    }
}

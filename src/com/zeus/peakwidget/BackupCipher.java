package com.zeus.peakwidget;

import java.security.*;
import java.util.Arrays;
import javax.crypto.*;
import javax.crypto.spec.*;

/** Fixed-cost v1 envelope. Header, random salt and one-use nonce are authenticated. */
final class BackupCipher {
    static final int LIMIT=16*1024*1024;
    private static final byte[] MAGIC={'P','P','L','U','S',1};
    private static final int SALT=16,IV=12,HEADER=MAGIC.length+SALT+IV;
    private static Cipher cipher(int mode,byte[] data,char[] password)throws GeneralSecurityException{
        PBEKeySpec spec=new PBEKeySpec(password,Arrays.copyOfRange(data,MAGIC.length,HEADER-IV),600000,256);
        try{
            byte[] key=SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
            try{
                Cipher cipher=Cipher.getInstance("AES/GCM/NoPadding");
                cipher.init(mode,new SecretKeySpec(key,"AES"),new GCMParameterSpec(128,data,HEADER-IV,IV));
                cipher.updateAAD(data,0,HEADER);
                return cipher;
            }finally{Arrays.fill(key,(byte)0);}
        }finally{spec.clearPassword();}
    }
    static byte[] seal(byte[] plain,char[] password)throws GeneralSecurityException{
        if(plain.length>LIMIT-HEADER-16)throw new IllegalArgumentException("Backup exceeds 16 MB");
        if(password.length<8||password.length>256)throw new IllegalArgumentException("Use 8 to 256 characters");
        byte[] data=new byte[HEADER+plain.length+16],header=new byte[HEADER];
        new SecureRandom().nextBytes(header);
        System.arraycopy(MAGIC,0,header,0,MAGIC.length);System.arraycopy(header,0,data,0,HEADER);
        cipher(Cipher.ENCRYPT_MODE,data,password).doFinal(plain,0,plain.length,data,HEADER);
        return data;
    }
    static byte[] open(byte[] data,char[] password)throws GeneralSecurityException{
        if(data.length<=HEADER+16||data.length>LIMIT||!Arrays.equals(MAGIC,Arrays.copyOf(data,MAGIC.length)))
            throw new IllegalArgumentException("Choose a supported Puffco+ .pplus backup");
        return cipher(Cipher.DECRYPT_MODE,data,password).doFinal(data,HEADER,data.length-HEADER);
    }
    private BackupCipher(){}
}

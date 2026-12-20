package com.zeus.peakwidget.tests;

import android.app.Activity;
import android.content.*;
import android.database.*;
import android.net.Uri;
import android.os.*;
import android.provider.*;
import android.provider.DocumentsContract.Document;
import java.io.*;

/** A disposable document tree owned by the instrumentation APK, never installed with Puffco+. */
public final class TreeFixture extends DocumentsProvider {
    static final String AUTHORITY="com.zeus.peakwidget.tests.documents";
    static final Uri TREE=DocumentsContract.buildTreeDocumentUri(AUTHORITY,"root");
    public static final class Grant extends Activity {
        @Override public void onCreate(Bundle b){
            super.onCreate(b);
            if("ranchu".equals(Build.HARDWARE)||"goldfish".equals(Build.HARDWARE)){
                setResult(RESULT_OK,new Intent().setData(TREE).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION|
                    Intent.FLAG_GRANT_WRITE_URI_PERMISSION|Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION|Intent.FLAG_GRANT_PREFIX_URI_PERMISSION));
            }
            finish();
        }
    }
    @Override public boolean onCreate(){return true;}
    @Override public Cursor queryRoots(String[] p){return new MatrixCursor(new String[]{"root_id"});}
    @Override public Cursor queryChildDocuments(String id,String[] p,String sort){return new MatrixCursor(new String[]{"document_id"});}
    private File checked(String id)throws FileNotFoundException{
        if(!id.matches("[a-zA-Z0-9_.-]{1,165}")||id.startsWith("."))throw new FileNotFoundException();
        return new File(getContext().getFilesDir(),id);
    }
    @Override public boolean isChildDocument(String parent,String id){return "root".equals(parent)&&!id.equals("root");}
    @Override public Cursor queryDocument(String id,String[] p)throws FileNotFoundException{
        MatrixCursor rows=new MatrixCursor(p==null?new String[]{"document_id","_display_name","mime_type","flags"}:p);
        boolean root=id.equals("root");
        if(!root&&!checked(id).exists())throw new FileNotFoundException();
        MatrixCursor.RowBuilder r=rows.newRow();
        for(String col:rows.getColumnNames()){
            if(col.equals("flags"))r.add(root?Document.FLAG_DIR_SUPPORTS_CREATE:Document.FLAG_SUPPORTS_WRITE|Document.FLAG_SUPPORTS_DELETE);
            else if(col.equals("_display_name"))r.add(root?"Puffco+ tests":id);
            else if(col.equals("document_id"))r.add(id);
            else if(col.equals("mime_type"))r.add(root?Document.MIME_TYPE_DIR:"application/octet-stream");
            else r.add(null);
        }
        return rows;
    }
    @Override public String createDocument(String parent,String type,String name)throws FileNotFoundException{
        try{
            if(!"root".equals(parent)||!checked(name).createNewFile())throw new IOException();
            return name;
        }catch(IOException e){throw new FileNotFoundException();}
    }
    @Override public void deleteDocument(String id)throws FileNotFoundException{
        if(!checked(id).delete())throw new FileNotFoundException();
    }
    @Override public ParcelFileDescriptor openDocument(String id,String mode,CancellationSignal signal)throws FileNotFoundException{
        return ParcelFileDescriptor.open(checked(id),ParcelFileDescriptor.parseMode(mode));
    }
}

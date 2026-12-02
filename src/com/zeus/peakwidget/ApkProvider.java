package com.zeus.peakwidget;
import android.content.*;
import android.database.*;
import android.net.Uri;
import android.os.*;
import android.provider.OpenableColumns;
import java.io.*;

/** Grants the system installer read access to one verified private APK only. */
public final class ApkProvider extends ContentProvider {
 static final String AUTHORITY="com.zeus.peakwidget.updates";
 static final Uri URI=Uri.parse("content://"+AUTHORITY+"/update.apk");
 static File file(Context c){return new File(c.getFilesDir(),"updates/update.apk");}
 private void requireUri(Uri uri){if(!URI.equals(uri))throw new IllegalArgumentException("Unknown update file");}
 @Override public boolean onCreate(){return true;}
 @Override public String getType(Uri uri){requireUri(uri);return "application/vnd.android.package-archive";}
 @Override public ParcelFileDescriptor openFile(Uri uri,String mode)throws FileNotFoundException {requireUri(uri);if(!"r".equals(mode))throw new FileNotFoundException("Read access only");return ParcelFileDescriptor.open(file(getContext()),ParcelFileDescriptor.MODE_READ_ONLY);}
 @Override public Cursor query(Uri uri,String[] projection,String selection,String[] selectionArgs,String sort){requireUri(uri);String[] columns=projection==null?new String[]{OpenableColumns.DISPLAY_NAME,OpenableColumns.SIZE}:projection;MatrixCursor cursor=new MatrixCursor(columns);Object[] row=new Object[columns.length];for(int i=0;i<columns.length;i++)row[i]=OpenableColumns.DISPLAY_NAME.equals(columns[i])?"PeakWidget-update.apk":OpenableColumns.SIZE.equals(columns[i])?file(getContext()).length():null;cursor.addRow(row);return cursor;}
 @Override public Uri insert(Uri u,ContentValues v){throw new UnsupportedOperationException();}
 @Override public int update(Uri u,ContentValues v,String w,String[] a){throw new UnsupportedOperationException();}
 @Override public int delete(Uri u,String w,String[] a){throw new UnsupportedOperationException();}
}

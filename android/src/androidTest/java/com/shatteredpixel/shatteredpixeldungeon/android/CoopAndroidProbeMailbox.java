package com.shatteredpixel.shatteredpixeldungeon.android;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.content.Context;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.net.Uri;
import android.os.Binder;
import android.os.Bundle;
import android.os.ParcelFileDescriptor;
import android.os.Process;

import java.io.File;
import java.io.FileNotFoundException;
import java.util.List;

/**
 * Separate androidTest APK only. The release app is nondebuggable, so the
 * disposable emulator's ADB shell transfers test data through stdin/stdout.
 * The app's Instrumentation process may access this mailbox only under the
 * exact target UID and the same signing identity. No production entry point.
 */
public final class CoopAndroidProbeMailbox extends ContentProvider {
    static final String TARGET="com.Transform.Transformpixeldungeon.coop";
    static final String TEST=TARGET+".test";
    static final String AUTHORITY=TEST+".tpd-probe";
    static final String BASE="content://"+AUTHORITY+"/";
    private static final int SHELL_UID=2000;
    private File directory;

    @Override public boolean onCreate(){
        Context context=getContext();
        if(context==null||!TEST.equals(context.getPackageName()))throw new SecurityException("Unexpected test package");
        directory=new File(context.getFilesDir(),"tpd-probe-mailbox");
        if(!directory.mkdir()&&!directory.isDirectory())throw new IllegalStateException("Private mailbox unavailable");
        return true;
    }
    private boolean shell(){return Binder.getCallingUid()==SHELL_UID;}
    private boolean target(){
        int caller=Binder.getCallingUid();
        if(caller==SHELL_UID||caller==Process.myUid())return false;
        PackageManager pm=getContext().getPackageManager();
        try{
            return pm.getPackageUid(TARGET,0)==caller
                    && pm.checkSignatures(caller,Process.myUid())==PackageManager.SIGNATURE_MATCH;
        }catch(PackageManager.NameNotFoundException e){return false;}
    }
    private static boolean input(String name){
        return "invite".equals(name)||"go".equals(name)||"release".equals(name)||"finish".equals(name);
    }
    private static boolean output(String name){
        return "ready".equals(name)||"committed".equals(name)||"released".equals(name);
    }
    private static boolean temporary(String name){
        return "ready.tmp".equals(name)||"committed.tmp".equals(name)||"released.tmp".equals(name);
    }
    private static String entry(Uri uri){
        List<String> segments=uri.getPathSegments();
        if(!"content".equals(uri.getScheme())||!AUTHORITY.equals(uri.getAuthority())
                ||uri.getQuery()!=null||uri.getFragment()!=null||segments.size()!=1)
            throw new SecurityException("Invalid mailbox address");
        String name=segments.get(0);
        if(!input(name)&&!output(name)&&!temporary(name))throw new SecurityException("Unknown mailbox entry");
        return name;
    }
    private File file(String name){return new File(directory,name);}
    @Override public synchronized ParcelFileDescriptor openFile(Uri uri,String mode) throws FileNotFoundException{
        String name=entry(uri);
        boolean host=shell(),instrument=target();
        boolean reading="r".equals(mode);
        boolean writing="w".equals(mode)||"wt".equals(mode);
        if(reading&&((host&&output(name))||(instrument&&input(name))))
            return ParcelFileDescriptor.open(file(name),ParcelFileDescriptor.MODE_READ_ONLY);
        if(writing&&((host&&input(name))||(instrument&&temporary(name)))){
            File f=file(name);
            if(f.exists())throw new SecurityException("Mailbox entry already exists");
            return ParcelFileDescriptor.open(f,ParcelFileDescriptor.MODE_CREATE
                    |ParcelFileDescriptor.MODE_WRITE_ONLY|ParcelFileDescriptor.MODE_TRUNCATE);
        }
        throw new SecurityException("Mailbox access denied");
    }
    @Override public synchronized Bundle call(String method,String arg,Bundle extras){
        if(!target()||extras!=null&&!extras.isEmpty())throw new SecurityException("Mailbox operation denied");
        Bundle result=new Bundle();
        if("present".equals(method)&&("go".equals(arg)||"release".equals(arg)||"finish".equals(arg))){
            result.putBoolean("present",file(arg).isFile());
        }else if("publish".equals(method)&&output(arg)){
            File temp=file(arg+".tmp"),finished=file(arg);
            if(finished.exists()||!temp.isFile()||!temp.renameTo(finished))
                throw new IllegalStateException("Atomic mailbox publication failed");
            result.putBoolean("ok",true);
        }else throw new SecurityException("Unknown mailbox operation");
        return result;
    }
    @Override public synchronized int delete(Uri uri,String selection,String[] args){
        if(!target()||!"invite".equals(entry(uri))||selection!=null||args!=null)
            throw new SecurityException("Mailbox delete denied");
        return file("invite").delete()?1:0;
    }
    @Override public String getType(Uri uri){entry(uri);return "application/octet-stream";}
    @Override public Cursor query(Uri uri,String[] a,String b,String[] c,String d){throw new SecurityException("Mailbox query denied");}
    @Override public Uri insert(Uri uri,ContentValues values){throw new SecurityException("Mailbox insert denied");}
    @Override public int update(Uri uri,ContentValues values,String where,String[] args){throw new SecurityException("Mailbox update denied");}
}

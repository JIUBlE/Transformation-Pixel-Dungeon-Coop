package com.shatteredpixel.shatteredpixeldungeon.services.coop;

import com.watabou.utils.Bundle;
import java.io.*;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.channels.FileLock;
import java.nio.channels.OverlappingFileLockException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Arrays;

/** One isolated local room directory. A checksum is corruption detection, not
 * an authentication signature: only authority-owned files may be loaded. */
public final class CoopRoomStore implements AutoCloseable {
    private static final byte[] MAGIC="TPDCOOP1".getBytes(StandardCharsets.US_ASCII);
    private static final int MAX=64*1024*1024;
    private final Path room,file;
    private final FileChannel lockChannel;
    private final FileLock lock;
    private volatile long successfulWrites;
    long successfulWrites(){return successfulWrites;}
    public CoopRoomStore(Path directory)throws IOException{
        room=Files.createDirectories(directory).toRealPath();
        file=room.resolve("coop-room-v1.dat");
        Path lockFile=room.resolve("coop-room.lock");
        if(Files.isSymbolicLink(file)||Files.isSymbolicLink(lockFile))throw new IOException("Unexpected checkpoint symlink");
        lockChannel=FileChannel.open(lockFile,StandardOpenOption.CREATE,StandardOpenOption.WRITE,LinkOption.NOFOLLOW_LINKS);
        FileLock acquired=null;
        try{
            acquired=lockChannel.tryLock();
            if(acquired==null)throw new IOException("Room is already in use");
        }catch(OverlappingFileLockException conflict){
            lockChannel.close();throw new IOException("Room is already in use",conflict);
        }catch(IOException|RuntimeException e){lockChannel.close();throw e;}
        lock=acquired;
    }
    public boolean exists(){return Files.exists(file,LinkOption.NOFOLLOW_LINKS);}
    private static byte[] digest(byte[] data){
        try{return MessageDigest.getInstance("SHA-256").digest(data);}
        catch(NoSuchAlgorithmException e){throw new AssertionError(e);}
    }
    public Bundle read()throws IOException{
        if(Files.isSymbolicLink(file)||!Files.isRegularFile(file,LinkOption.NOFOLLOW_LINKS))throw new IOException("Missing regular checkpoint");
        long size=Files.size(file);
        if(size<MAGIC.length+4+32||size>MAX+MAGIC.length+4+32)throw new IOException("Invalid checkpoint size");
        try(DataInputStream in=new DataInputStream(Files.newInputStream(file,LinkOption.NOFOLLOW_LINKS))){
            byte[] magic=new byte[MAGIC.length];in.readFully(magic);int n=in.readInt();
            if(!Arrays.equals(magic,MAGIC)||n<=0||n>MAX||size!=MAGIC.length+4L+n+32)throw new IOException("Invalid checkpoint header");
            byte[] expected=new byte[32];in.readFully(expected);byte[] payload=new byte[n];in.readFully(payload);
            if(!MessageDigest.isEqual(expected,digest(payload))||in.read()!=-1)throw new IOException("Checkpoint checksum failed");
            return Bundle.fromCheckpointUtf8(payload);
        }
    }
    public void write(Bundle checkpoint)throws IOException{
        if(!lock.isValid())throw new IOException("Room lock lost");
        byte[] payload=checkpoint.toString().getBytes(StandardCharsets.UTF_8);
        if(payload.length==0||payload.length>MAX)throw new IOException("Checkpoint too large");
        Path temp=Files.createTempFile(room,"coop-room-", ".tmp");
        try{
            try(FileChannel c=FileChannel.open(temp,StandardOpenOption.WRITE,StandardOpenOption.TRUNCATE_EXISTING)){
                ByteBuffer header=ByteBuffer.allocate(MAGIC.length+4+32);
                header.put(MAGIC).putInt(payload.length).put(digest(payload)).flip();
                while(header.hasRemaining())c.write(header);
                ByteBuffer data=ByteBuffer.wrap(payload);while(data.hasRemaining())c.write(data);
                c.force(true);
            }
            // Refuse filesystems without atomic replacement. Never destroy the old checkpoint first.
            Files.move(temp,file,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);
            successfulWrites++;
        }finally{Files.deleteIfExists(temp);}
    }
    public void save(CoopGeneratedRun run)throws IOException{
        try{write(run.checkpoint());}
        catch(RuntimeException e){throw new IOException("Cannot capture native cooperative checkpoint",e);}
    }
    @Override public void close()throws IOException{
        try{lock.release();}finally{lockChannel.close();}
    }
}

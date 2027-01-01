package tw.land;

import java.io.IOException;
import java.nio.channels.FileChannel;
import java.nio.channels.FileLock;
import java.nio.file.*;
import java.util.List;
import static java.nio.file.LinkOption.NOFOLLOW_LINKS;
import static tw.land.WindowsCheckpointGate.*;

/** Actual NTFS red/green protocol regressions; package-private injection only in test. */
public final class WindowsCheckpointProtocolGate {
    static void lostSidecar(Path root, boolean red) throws Exception {
        Path d=fresh(root,"lost-sidecar");
        CheckpointStore s=init(d);
        byte[] original=bytes(d);
        Files.delete(lock(d)); // test-owned directory, all handles closed
        failIo("missing sidecar read",s::read);
        failIo("missing sidecar commit",()->s.commit(M,PACKETS));
        require(!Files.exists(lock(d),NOFOLLOW_LINKS),"read/commit do not recreate lost sidecar");
        failIo("initialize existing checkpoint with missing sidecar",()->s.initialize(INITIAL));
        unchanged(d,original,"refused initialize");
        if(red) {
            require(Files.isRegularFile(lock(d),NOFOLLOW_LINKS),"v2 unexpectedly rebuilt sidecar");
            require(s.read().equals(INITIAL),"v2 silently restored authority");
            require(s.commit(M,PACKETS).equals(EXPECTED),"v2 permits commit after identity loss");
            expectEpochOne(d);
            System.out.println("RED_REPRODUCED initialized-existing recreated sidecar; subsequent read/commit succeeded");
        } else {
            require(!Files.exists(lock(d),NOFOLLOW_LINKS),"rejected initialize cannot rebuild an existing checkpoint lock");
            failIo("post-initialize missing lock read",s::read);
            failIo("post-initialize missing lock commit",()->s.commit(M,PACKETS));
            require(!Files.exists(lock(d),NOFOLLOW_LINKS),"lost sidecar remains absent");
            unchanged(d,original,"all rejected actions");
            noPending(d);
            System.out.println("GREEN_LOST_SIDECAR unchanged SHA="+sha(original));
        }
    }
    static void defaultRead(Path root,boolean red)throws Exception {
        Path d=fresh(root,"default-reader");
        CheckpointStore correct=init(d),wrong=new CheckpointStore(d);
        byte[] old=bytes(d);
        if(red) require(wrong.read().equals(INITIAL),"v2 pure default reads unsupported Windows");
        else failIo("unsupported default Windows read outside transaction",wrong::read);
        var a=new WindowsCheckpointStores.WindowsAccess();
        try(var lease=a.open(a.directory(d),lock(d),false);FileLock held=lease.channel().tryLock()){
            require(held!=null,"real exclusive sidecar lock owned");
            lease.verify();
            if(red) {
                require(wrong.read().equals(INITIAL),"v2 default read bypasses real held lock");
                System.out.println("RED_REPRODUCED default unsupported Windows reads despite real exclusive lock");
            } else failIo("unsupported default Windows read with real lock held",wrong::read);
        }
        require(correct.read().equals(INITIAL),"explicit supported provider reads after lock release");
        unchanged(d,old,"read protocol");
        noPending(d);
        if(!red) System.out.println("GREEN_UNSUPPORTED_DEFAULT no bypass");
    }
    static void nonCheckpointTarget(Path root)throws Exception {
        Path d=fresh(root,"existing-target-not-checkpoint");
        Files.createDirectory(target(d));
        failIo("existing nonregular target cannot create sidecar",()->open(d).initialize(INITIAL));
        require(!Files.exists(lock(d),NOFOLLOW_LINKS),"existing nonregular target no sidecar");
        require(Files.isDirectory(target(d),NOFOLLOW_LINKS),"existing object intact");
    }
    /** Test-only wrapper around the actual provider. Its close first releases
     * the genuine channel/native pins, then throws a controlled exception. */
    static CheckpointStore failingClose(Path d)throws Exception {
        var real=new WindowsCheckpointStores.WindowsAccess();
        var wrapper=new CheckpointStore.PlatformAccess(){
            @Override public Path directory(Path p)throws IOException{return real.directory(p);}
            @Override public boolean serializedPublicReads(){return real.serializedPublicReads();}
            @Override public CheckpointStore.SidecarLease open(Path p,Path l,boolean allow)throws IOException{
                var lease=real.open(p,l,allow);
                return new CheckpointStore.SidecarLease(){
                    @Override public FileChannel channel(){return lease.channel();}
                    @Override public void verify()throws IOException{lease.verify();}
                    @Override public void close()throws IOException{
                        lease.close(); // genuine closure *before* injected failure
                        throw new IOException("controlled exception after real resources closed");
                    }
                };
            }
        };
        return new CheckpointStore(d,wrapper);
    }
    static void postPublishFailure(Path root)throws Exception {
        Path d=fresh(root,"post-publish-close");
        init(d);
        CheckpointStore faulty=failingClose(d);
        try{faulty.commit(M,PACKETS);throw new AssertionError("expected controlled release exception");}
        catch(IOException e){
            require(e.getMessage().equals("controlled exception after real resources closed"),"specific post-close failure observed");
            System.out.println("EXPECTED_POST_PUBLISH_CLOSE_EXCEPTION "+e.getMessage());
        }
        require(open(d).read().equals(EXPECTED.next()),"authoritative epoch after post-publication exception");
        expectEpochOne(d);noPending(d);
        String original=sha(bytes(d));
        String child=finish(start(root,"child-read",d.toString()),"POST_CLOSE_RESTART_CHILD");
        require(child.contains("READ_EPOCH=1")&&child.contains(original),"real separate process sees committed epoch/bytes");
        noPublish(open(d).commit(M,PACKETS),"same manifest replay does not republish");
        expectEpochOne(d);
        require(sha(bytes(d)).equals(original),"same manifest replay unchanged");
        Path freshInit=fresh(root,"init-post-publish-close");
        try{failingClose(freshInit).initialize(INITIAL);throw new AssertionError("expected controlled post-init close exception");}
        catch(IOException e){require(e.getMessage().equals("controlled exception after real resources closed"),"specific post-init close exception");}
        require(open(freshInit).read().equals(INITIAL),"authority persisted after init post-close failure");
        unchanged(freshInit,canonical(INITIAL),"initial bytes");
        failIo("post-publish init replay",()->open(freshInit).initialize(INITIAL));
        noPending(freshInit);
        System.out.println("GREEN_CLOSE_FAILURE durable commit SHA="+original+"; reconcile before retry");
    }
    public static void main(String[] args)throws Exception {
        Path root=Path.of(args[1]).toRealPath();
        if(args[0].equals("no-jna")){
            failIo("optional provider absent JNA must fail closed",()->WindowsCheckpointStores.open(root));
            require(!Files.exists(lock(root),NOFOLLOW_LINKS)&&!Files.exists(target(root),NOFOLLOW_LINKS),"JNA absent no mutation");
            System.out.println("NO_JNA_SAFE_REJECT assertions="+checks);
            return;
        }
        boolean red=args[0].equals("red");
        lostSidecar(root,red);defaultRead(root,red);
        if(!red) {
            require(com.sun.jna.Platform.isWindows()&&com.sun.jna.Platform.isIntel()&&com.sun.jna.Native.POINTER_SIZE==8,"actual supported x64 ABI");
            nonCheckpointTarget(root);postPublishFailure(root);
            System.out.println("WINDOWS_PROTOCOL_V3_GREEN assertions="+checks);
        }else System.out.println("WINDOWS_PROTOCOL_V2_RED_REPRODUCED assertions="+checks);
    }
}

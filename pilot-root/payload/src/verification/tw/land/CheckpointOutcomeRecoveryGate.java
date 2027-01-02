package tw.land;

import java.io.IOException;
import java.nio.channels.FileChannel;
import java.nio.file.*;
import java.nio.file.attribute.PosixFilePermission;
import java.util.*;
import static java.nio.file.LinkOption.NOFOLLOW_LINKS;
import static java.nio.file.StandardOpenOption.*;
import static tw.land.LandResidual.*;
import static tw.land.EpochSettlement.*;

/** Controlled, explicit fault boundary with actual Unix checkpoint I/O.
 * The fault is synthetic; the held file channel, atomic rename, actual
 * reopen and exact authority/epoch are real. No native close-failure claim. */
public final class CheckpointOutcomeRecoveryGate {
    private static final Snapshot INITIAL=Slice03Gate.two(81,80,2);
    private static final Manifest MANIFEST=Slice03Gate.manifest(INITIAL,Slice03Gate.twoGraph(INITIAL),.25,false);
    private static final List<RegionPacket> PACKETS=Slice03Gate.packets(MANIFEST);
    private static final Settlement NEXT=EpochSettlement.prepare(INITIAL,MANIFEST,PACKETS);
    private static final String CLOSE="CONTROLLED_CLOSE_AFTER_REAL_CHANNEL_CLOSE";
    private static final String BEFORE="CONTROLLED_VERIFY_BEFORE_ATOMIC_PUBLICATION";
    private static int checks;
    private interface IO {void run()throws Exception;}
    private enum Fault { BEFORE_PUBLICATION, AFTER_RELEASE }
    private static void ck(boolean b,String msg){if(!b)throw new AssertionError(msg);checks++;}
    private static void cause(IO work,String expected)throws Exception{
        try{work.run();}
        catch(IOException actual){
            boolean found=false;
            for(Throwable t=actual;t!=null;t=t.getCause())if(expected.equals(t.getMessage()))found=true;
            ck(found,"actual controlled fault reached caller, not unrelated IOException");
            return;
        }
        throw new AssertionError("controlled fault did not reach caller");
    }
    private static byte[] bytes(Path p)throws IOException{return Files.readAllBytes(p.resolve("land.chk"));}
    private static void authority(Path d,Snapshot expected)throws Exception{
        ck(new CheckpointStore(d).read().equals(expected),"actual authoritative reopen");
        ck(Arrays.equals(bytes(d),CheckpointCodec.encode(expected)),"actual canonical bytes equal independent pure computation");
        try(var l=Files.list(d)){ck(l.noneMatch(p->p.getFileName().toString().endsWith(".pending")),"temporary file cleanup observed");}
    }
    private static void noPublish(Settlement s,String why){
        ck(s.status()!=Status.VALIDATED_CLOSED&&s.next()==null&&s.regions().isEmpty()&&s.transfers().isEmpty(),why);
    }
    /** Test fixture implements the trusted platform seam in the same package.
     * It is not a general-purpose provider and is never selected by production
     * or exported. It owns one actual FileChannel on an isolated Unix inode;
     * performs only controlled synchronous signal injection. */
    private static final class FaultAccess implements CheckpointStore.PlatformAccess {
        private final Fault fault;
        FaultAccess(Fault fault){this.fault=fault;}
        @Override public Path directory(Path p)throws IOException{return p.toRealPath();}
        @Override public boolean serializedPublicReads(){return false;}
        private static Object validate(Path p)throws IOException{
            var a=Files.readAttributes(p,"unix:nlink,isRegularFile,ino,dev",NOFOLLOW_LINKS);
            if(!Boolean.TRUE.equals(a.get("isRegularFile"))||!(a.get("nlink") instanceof Number n)||n.longValue()!=1)
                throw new IOException("test fixture requires actual regular single-link Unix lock");
            return List.of(a.get("ino"),a.get("dev"));
        }
        @Override public CheckpointStore.SidecarLease open(Path directory,Path lock,boolean mayCreate)throws IOException{
            boolean exists=Files.exists(lock,NOFOLLOW_LINKS);
            if(!exists&&(!mayCreate||Files.exists(directory.resolve("land.chk"),NOFOLLOW_LINKS)))
                throw new IOException("controlled local test cannot recreate missing lock for existing state");
            Object old=exists?validate(lock):null;
            FileChannel channel=exists?FileChannel.open(lock,WRITE,NOFOLLOW_LINKS):FileChannel.open(lock,CREATE_NEW,WRITE,NOFOLLOW_LINKS);
            try{
                Object inode=validate(lock);
                if(old!=null&&!old.equals(inode))throw new IOException("test fixture inode changed");
                return new CheckpointStore.SidecarLease(){
                    private int verified;
                    @Override public FileChannel channel(){return channel;}
                    @Override public void verify()throws IOException{
                        if(!channel.isOpen()||!inode.equals(validate(lock)))throw new IOException("test fixture lock no longer valid");
                        if(++verified==2&&fault==Fault.BEFORE_PUBLICATION)throw new IOException(BEFORE);
                    }
                    @Override public void close()throws IOException{
                        // Release real Java channel first; the core TWR must
                        // also close FileLock. Inject only the selected fault.
                        channel.close();
                        if(channel.isOpen())throw new IOException("test fixture close did not release channel");
                        if(fault==Fault.AFTER_RELEASE)throw new IOException(CLOSE);
                    }
                };
            }catch(IOException|RuntimeException|Error e){
                try{channel.close();}catch(IOException close){e.addSuppressed(close);}
                throw e;
            }
        }
    }
    /** Real provider existence observation, controlled only by changing
     * search permission on a NEW test-owned directory after the OS lock.
     * Never changes a user, system or shared directory. Permission restoration
     * is part of the test, and unknown is never asserted if unsupported. */
    private static final class ActualUnknownAccess implements CheckpointStore.PlatformAccess {
        boolean observedUnknown;
        @Override public Path directory(Path p)throws IOException{return p.toRealPath();}
        @Override public boolean serializedPublicReads(){return false;}
        @Override public CheckpointStore.SidecarLease open(Path d,Path lock,boolean mayCreate)throws IOException{
            ck(!mayCreate,"known existing fixture cannot authorize lock creation");
            var attrs=Files.readAttributes(lock,"unix:nlink,isRegularFile",NOFOLLOW_LINKS);
            ck(Boolean.TRUE.equals(attrs.get("isRegularFile"))&&((Number)attrs.get("nlink")).longValue()==1,"real regular single-link existing lock");
            var original=Files.getPosixFilePermissions(d,NOFOLLOW_LINKS);
            var narrow=new HashSet<>(original);
            narrow.remove(PosixFilePermission.OWNER_EXECUTE);
            narrow.remove(PosixFilePermission.GROUP_EXECUTE);
            narrow.remove(PosixFilePermission.OTHERS_EXECUTE);
            var channel=FileChannel.open(lock,WRITE,NOFOLLOW_LINKS);
            return new CheckpointStore.SidecarLease(){
                @Override public FileChannel channel(){return channel;}
                @Override public void verify()throws IOException{
                    ck(channel.isOpen(),"real sidecar channel open");
                    try{
                        Files.setPosixFilePermissions(d,narrow);
                    }catch(IOException|UnsupportedOperationException unable){
                        System.out.println("LINUX_UNKNOWN_PERMISSION_RESTRICTION_NOT_RUN "+unable.getClass().getSimpleName());
                    }
                    Path target=d.resolve("land.chk");
                    boolean yes=Files.exists(target,NOFOLLOW_LINKS),no=Files.notExists(target,NOFOLLOW_LINKS);
                    ck(!no,"actual existing target must never be proven absent");
                    observedUnknown=!yes&&!no;
                    System.out.println("LINUX_ACTUAL_EXISTENCE_QUERY exists="+yes+" notExists="+no);
                }
                @Override public void close()throws IOException{
                    try(var resource=channel){
                        // d itself is reachable through its parent; restore
                        // exactly even if change failed or assertion threw.
                        if(!Files.getPosixFilePermissions(d,NOFOLLOW_LINKS).equals(original))Files.setPosixFilePermissions(d,original);
                        ck(Files.getPosixFilePermissions(d,NOFOLLOW_LINKS).equals(original),"isolated directory permissions exactly restored");
                    }
                }
            };
        }
    }
    private static void lockedExistence(Path d)throws Exception{
        new CheckpointStore(d).initialize(INITIAL);
        byte[] before=bytes(d);Set<PosixFilePermission> original=Files.getPosixFilePermissions(d,NOFOLLOW_LINKS);
        var access=new ActualUnknownAccess();
        try{
            new CheckpointStore(d,access).initialize(INITIAL);
            throw new AssertionError("actual existing/unknown target must not publish");
        }catch(IOException expected){
            ck(expected.getMessage().equals("checkpoint already initialized or target existence unknown"),"locked confirmed-absence rule, not an incidental failed write");
        }finally{
            if(!Files.getPosixFilePermissions(d,NOFOLLOW_LINKS).equals(original))Files.setPosixFilePermissions(d,original);
        }
        ck(Arrays.equals(before,bytes(d)),"existing authority unchanged after real existence observation");
        authority(d,INITIAL);
        System.out.println(access.observedUnknown?"LINUX_UNKNOWN_EXISTENCE_REAL_OBSERVED_AND_REJECTED":"LINUX_UNKNOWN_EXISTENCE_NOT_RUN");
    }
    public static void main(String[] args)throws Exception{
        if(args.length!=1)throw new IllegalArgumentException("fresh isolated local Unix directory");
        Path root=Path.of(args[0]).toRealPath();
        ck(root.getFileSystem().supportedFileAttributeViews().contains("unix"),"actual supported Linux fixture");
        ck(NEXT.status()==Status.VALIDATED_CLOSED,"independent fixture");
        Path pre=Files.createDirectory(root.resolve("pre-publication"));
        new CheckpointStore(pre).initialize(INITIAL);authority(pre,INITIAL);
        byte[] before=bytes(pre);
        var failBefore=new CheckpointStore(pre,new FaultAccess(Fault.BEFORE_PUBLICATION));
        cause(()->failBefore.commit(MANIFEST,PACKETS),BEFORE);
        ck(Arrays.equals(before,bytes(pre)),"pre-publication failure leaves old bytes");
        authority(pre,INITIAL);
        ck(new CheckpointStore(pre).commit(MANIFEST,PACKETS).equals(NEXT),"ordinary retry may make one actual publication after proved pre-move failure");
        authority(pre,NEXT.next());
        System.out.println("CONTROLLED_PRE_MOVE_FAILURE\tREAL_OLD_AUTHORITY\tRECONCILE_AND_EXACT_NEXT");

        Path post=Files.createDirectory(root.resolve("post-publication"));
        new CheckpointStore(post).initialize(INITIAL);authority(post,INITIAL);
        var failAfter=new CheckpointStore(post,new FaultAccess(Fault.AFTER_RELEASE));
        cause(()->failAfter.commit(MANIFEST,PACKETS),CLOSE);
        // Exception does NOT mean no publication. Re-open actual authority
        // through the normal verified default store, never guess.
        authority(post,NEXT.next());
        var recovery=new CheckpointStore(post);var observed=recovery.read();
        ck(observed.iteration()==1,"already-published authority discovered despite IOException");
        noPublish(recovery.commit(MANIFEST,PACKETS),"exact old manifest cannot debit authority twice");
        authority(post,NEXT.next());
        var nextM=Slice03Gate.manifest(observed,Slice03Gate.twoGraph(INITIAL),.25,false);
        var nextP=Slice03Gate.packets(nextM);var next=EpochSettlement.prepare(observed,nextM,nextP);
        ck(next.status()==Status.VALIDATED_CLOSED&&recovery.commit(nextM,nextP).equals(next),"fresh manifest from actual observed epoch can progress");
        authority(post,next.next());
        System.out.println("CONTROLLED_POST_MOVE_CLOSE_FAILURE\tREAL_NEW_AUTHORITY\tOLD_MANIFEST_REJECTED\tRECOMPUTED_FRESH_EPOCH");

        Path init=Files.createDirectory(root.resolve("post-initialization"));
        var failInit=new CheckpointStore(init,new FaultAccess(Fault.AFTER_RELEASE));
        cause(()->failInit.initialize(INITIAL),CLOSE);
        authority(init,INITIAL);
        try{
            new CheckpointStore(init).initialize(INITIAL);
            throw new AssertionError("reinitialize should reject existing published authority");
        }catch(IOException existing){checks++;}
        authority(init,INITIAL);
        System.out.println("CONTROLLED_POST_INIT_CLOSE_FAILURE\tREAL_INITIAL_AUTHORITY\tDUPLICATE_INIT_REJECTED");
        lockedExistence(Files.createDirectory(root.resolve("locked-existence")));
        System.out.printf("PASS_CHECKPOINT_RECOVERY_CONTRACT\tchecks=%d\tSYNTHETIC_FAULTS_REAL_IO\tNO_NATIVE_FAILURE_CLAIM\n",checks);
    }
}

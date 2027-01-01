package tw.land;

import java.io.*;
import java.nio.channels.*;
import java.nio.file.*;
import java.security.*;
import java.util.*;
import java.util.concurrent.*;
import static java.nio.file.LinkOption.NOFOLLOW_LINKS;
import static java.nio.file.StandardOpenOption.*;
import static tw.land.LandResidual.*;
import static tw.land.EpochSettlement.*;

/** Actual verified Unix-provider default store. Optional Windows/JNA classes
 * must not be in this default compilation or classpath. Never a Windows pass. */
public final class CheckpointUnixCompatibilityGate {
    private static final Snapshot INITIAL=Slice03Gate.two(81,80,2);
    private static final Manifest MANIFEST=Slice03Gate.manifest(INITIAL,Slice03Gate.twoGraph(INITIAL),.25,false);
    private static final List<RegionPacket> PACKETS=Slice03Gate.packets(MANIFEST);
    private static final Settlement NEXT=EpochSettlement.prepare(INITIAL,MANIFEST,PACKETS);
    private static int checks,rejected;
    private interface IO { void run() throws Exception; }
    private static void ck(boolean b,String msg){if(!b)throw new AssertionError(msg);checks++;}
    private static void reject(IO r,String msg)throws Exception{
        try{r.run();}catch(IOException expected){checks++;rejected++;return;}
        throw new AssertionError("accepted "+msg);
    }
    private static void absent(String name)throws Exception{
        try{Class.forName(name,false,CheckpointUnixCompatibilityGate.class.getClassLoader());}
        catch(ClassNotFoundException expected){checks++;return;}
        throw new AssertionError("default classpath unexpectedly includes "+name);
    }
    private static Path fresh(Path root,String n)throws IOException{return Files.createDirectory(root.resolve(n));}
    private static Path target(Path d){return d.resolve("land.chk");}
    private static Path lock(Path d){return d.resolve("land.lock");}
    private static byte[] data(Path d)throws IOException{return Files.readAllBytes(target(d));}
    private static String sha(byte[] b)throws Exception{return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(b));}
    private static CheckpointStore init(Path d)throws IOException{
        var s=new CheckpointStore(d);s.initialize(INITIAL);return s;
    }
    private static void exact(Path p,Snapshot wanted)throws Exception{
        ck(new CheckpointStore(p).read().equals(wanted),"read exact authority");
        ck(Arrays.equals(data(p),CheckpointCodec.encode(wanted)),"canonical disk bytes");
    }
    private static void noPending(Path d)throws IOException {
        try(var s=Files.list(d)){ck(s.noneMatch(p->p.getFileName().toString().endsWith(".pending")),"no pending leak");}
    }
    private static void noPublish(Settlement r,String why){
        ck(r.status()!=Status.VALIDATED_CLOSED&&r.next()==null&&r.regions().isEmpty()&&r.transfers().isEmpty(),why);
    }
    private static void posixSnapshot(Path root)throws Exception{
        Path d=fresh(root,"posix-reader");var s=init(d);exact(d,INITIAL);
        String before=sha(data(d));
        ck(before.equals("db25c18d9308ae43974074b63a13f39126ebf8a7d61919594069fad54b5c182b"),"same fixture epoch0 as actual Windows");
        try(InputStream reader=Files.newInputStream(target(d),READ,NOFOLLOW_LINKS)){
            ck(s.commit(MANIFEST,PACKETS).equals(NEXT),"POSIX old open reader does not block atomic replace");
            ck(Arrays.equals(reader.readAllBytes(),CheckpointCodec.encode(INITIAL)),"reader observes complete old inode");
        }
        exact(d,NEXT.next());
        String after=sha(data(d));
        ck(after.equals("9bfe2bc368850b6cc0d8fa34504c1c45d70e6e3c8e6b839132ca5349209a7925"),"same fixture epoch1 as actual Windows");
        noPublish(s.commit(MANIFEST,PACKETS),"old replay rejected");
        exact(d,NEXT.next());noPending(d);
        System.out.printf("UNIX_ATOMIC_OLD_READER\t%s\t%s\n",before,after);
    }
    private static void sidecarIdentity(Path root)throws Exception{
        var d=fresh(root,"sidecar-hardlink");
        Files.createFile(lock(d));var alias=d.resolve("alias.lock");Files.createLink(alias,lock(d));
        ck(Files.isSameFile(alias,lock(d)),"actual sidecar hardlink");
        var s=new CheckpointStore(d);
        reject(()->s.initialize(INITIAL),"aliased sidecar init");
        ck(!Files.exists(target(d),NOFOLLOW_LINKS),"aliased initialization publishes nothing");
        Files.delete(alias);s.initialize(INITIAL);exact(d,INITIAL);
        Files.createLink(alias,lock(d));reject(()->s.commit(MANIFEST,PACKETS),"aliased sidecar commit");exact(d,INITIAL);
        Files.delete(alias);ck(s.commit(MANIFEST,PACKETS).equals(NEXT),"recover after valid single sidecar restored");exact(d,NEXT.next());noPending(d);

        var sy=fresh(root,"symlink-sidecar");var actual=Files.createFile(sy.resolve("other"));
        Files.createSymbolicLink(lock(sy),actual.getFileName());
        reject(()->new CheckpointStore(sy).initialize(INITIAL),"nonregular symbolic sidecar");
        ck(!Files.exists(target(sy),NOFOLLOW_LINKS),"symbolic lock publishes nothing");

        var syTarget=fresh(root,"symlink-target");Files.createFile(lock(syTarget));
        var victim=syTarget.resolve("actual.chk");
        Files.write(victim,CheckpointCodec.encode(INITIAL),CREATE_NEW);
        Files.createSymbolicLink(target(syTarget),victim.getFileName());
        var guarded=new CheckpointStore(syTarget);
        reject(guarded::read,"symbolic checkpoint read");
        reject(()->guarded.commit(MANIFEST,PACKETS),"symbolic checkpoint commit");
        ck(Files.isSymbolicLink(target(syTarget))&&Arrays.equals(Files.readAllBytes(victim),CheckpointCodec.encode(INITIAL)),"symbolic target retained unchanged");
        noPending(syTarget);
        System.out.println("UNIX_SIDECAR_IDENTITY\tACTUAL_HARDLINK_AND_SYMBOLIC_REJECTIONS\tNO_PUBLICATION");
    }
    private static void await(Path f,Process p)throws Exception{
        long ending=System.nanoTime()+TimeUnit.SECONDS.toNanos(15);
        while(!Files.exists(f,NOFOLLOW_LINKS)){
            if(!p.isAlive())throw new IOException("child exited before ready: "+new String(p.getInputStream().readAllBytes()));
            if(System.nanoTime()>ending)throw new IOException("child ready timeout");
            Thread.sleep(5);
        }
    }
    private static void waitGo(Path f)throws Exception{
        long ending=System.nanoTime()+TimeUnit.SECONDS.toNanos(20);
        while(!Files.exists(f,NOFOLLOW_LINKS)){
            if(System.nanoTime()>ending)throw new IOException("child go timeout");
            Thread.sleep(5);
        }
    }
    private static Process child(String mode,Path d,Path ready,Path go)throws IOException{
        Path exe=Path.of(System.getProperty("java.home"),"bin","java");
        var cmd=new ArrayList<>(List.of(exe.toString(),"-XX:-UsePerfData","-XX:ActiveProcessorCount=1","-Xmx96m",
                "-Dfile.encoding=UTF-8","-Dstdout.encoding=UTF-8","-Dstderr.encoding=UTF-8",
                "-cp",System.getProperty("java.class.path"),CheckpointUnixCompatibilityGate.class.getName(),mode,d.toString()));
        if(ready!=null){cmd.add(ready.toString());cmd.add(go.toString());}
        return new ProcessBuilder(cmd).redirectErrorStream(true).start();
    }
    private static String finish(Process p)throws Exception{
        if(!p.waitFor(20,TimeUnit.SECONDS)){p.destroyForcibly();p.waitFor(2,TimeUnit.SECONDS);throw new IOException("child completion timeout");}
        String s=new String(p.getInputStream().readAllBytes(),java.nio.charset.StandardCharsets.UTF_8).strip();
        if(p.exitValue()!=0)throw new IOException("child nonzero "+p.exitValue()+" "+s);
        return s;
    }
    private static void childRun(String[] args)throws Exception{
        var d=Path.of(args[1]);
        switch(args[0]){
            case "child-holder" -> {
                try(var c=FileChannel.open(lock(d),WRITE,NOFOLLOW_LINKS);var held=c.lock()){
                    Files.createFile(Path.of(args[2]));waitGo(Path.of(args[3]));
                }
                System.out.println("RELEASED");
            }
            case "child-submit" -> {
                Files.createFile(Path.of(args[2]));waitGo(Path.of(args[3]));
                var st=new CheckpointStore(d).commit(MANIFEST,PACKETS).status();
                System.out.println("STATUS="+st);
            }
            case "child-read" -> System.out.println("EPOCH="+new CheckpointStore(d).read().iteration()+" SHA="+sha(data(d)));
            default -> throw new IllegalArgumentException("invalid child mode");
        }
    }
    private static void mixed(Path root)throws Exception{
        var d=fresh(root,"mixed-default");var store=init(d);
        var holderReady=d.resolve("holder.ready");var go=d.resolve("release.go");
        var externalReady=d.resolve("submit.ready");
        Process holder=child("child-holder",d,holderReady,go),external=null;
        try{
            await(holderReady,holder);
            // The separate JVM owns the OS lock. Of these two local callers,
            // one must wait on that actual lock and the other must reject
            // through the JVM gate before opening another channel.
            try(var pool=Executors.newFixedThreadPool(2)){
                var start=new CountDownLatch(1);var ready=new CountDownLatch(2);
                var f1=pool.submit(()->{ready.countDown();start.await();return new CheckpointStore(d).commit(MANIFEST,PACKETS);});
                var f2=pool.submit(()->{ready.countDown();start.await();return new CheckpointStore(d).commit(MANIFEST,PACKETS);});
                ck(ready.await(5,TimeUnit.SECONDS),"two local callers entered");start.countDown();
                long end=System.nanoTime()+TimeUnit.SECONDS.toNanos(7);
                while(!f1.isDone()&&!f2.isDone()&&System.nanoTime()<end)Thread.sleep(5);
                ck(f1.isDone()!=f2.isDone(),"one same-JVM competing caller rejected before unlock");
                var busy=(f1.isDone()?f1:f2).get(2,TimeUnit.SECONDS);
                noPublish(busy,"same JVM blocked duplicate sidecar");exact(d,INITIAL);
                external=child("child-submit",d,externalReady,go);await(externalReady,external);
                Files.createFile(go);
                ck(finish(holder).equals("RELEASED"),"actual external lock released");
                var v1=f1.get(10,TimeUnit.SECONDS);var v2=f2.get(10,TimeUnit.SECONDS);
                var e=finish(external);
                ck(e.startsWith("STATUS="),"external actual commit status");
                int successful=(v1.status()==Status.VALIDATED_CLOSED?1:0)+(v2.status()==Status.VALIDATED_CLOSED?1:0)+(e.equals("STATUS=VALIDATED_CLOSED")?1:0);
                ck(successful==1,"one actual published epoch in mixed thread/JVM competition");
                exact(d,NEXT.next());noPublish(store.commit(MANIFEST,PACKETS),"stale repeat after mixed");noPending(d);
            }
            String out=finish(child("child-read",d,null,null));
            ck(out.equals("EPOCH=1 SHA="+sha(CheckpointCodec.encode(NEXT.next()))),"fresh JVM reads exact final epoch");
            System.out.println("UNIX_MIXED_WRITERS\t2_THREADS_1_WRITING_JVM_1_HELD_OS_LOCK\tEXACTLY_1_PUBLICATION\tRESTART_EXACT");
        }finally{
            // Release the external coordination even on assertion failure.
            if(!Files.exists(go,NOFOLLOW_LINKS))try{Files.createFile(go);}catch(IOException ignored){}
            if(holder.isAlive())holder.destroyForcibly();
            if(external!=null&&external.isAlive())external.destroyForcibly();
        }
    }
    public static void main(String[] args)throws Exception{
        if(args.length>0&&args[0].startsWith("child-")){childRun(args);return;}
        if(args.length!=1)throw new IllegalArgumentException("isolated new Unix test directory");
        Path root=Path.of(args[0]).toRealPath();
        ck(root.getFileSystem().supportedFileAttributeViews().contains("unix"),"actual verified Unix provider");
        absent("tw.land.WindowsCheckpointStores");absent("com.sun.jna.Native");
        ck(NEXT.status()==Status.VALIDATED_CLOSED,"same independent exact canonical fixture");
        posixSnapshot(root);sidecarIdentity(root);mixed(root);
        // Restore the full historical extended checkpoint/land test, beyond
        // the existing 46 entry's short land and two-thread gates.
        Slice03Gate.gate(fresh(root,"historical-full"));
        System.out.printf("PASS_CHECKPOINT_UNIX_COMPATIBILITY\tchecks=%d\trejections=%d\tCORE_ONLY\tWINDOWS_NOT_RUN\n",checks,rejected);
    }
}

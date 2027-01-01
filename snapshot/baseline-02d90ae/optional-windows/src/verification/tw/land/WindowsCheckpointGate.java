package tw.land;

import java.io.*;
import java.nio.channels.*;
import java.nio.file.*;
import java.security.*;
import java.util.*;
import java.util.concurrent.*;
import static tw.land.LandResidual.*;
import static tw.land.EpochSettlement.*;
import static java.nio.file.LinkOption.NOFOLLOW_LINKS;
import static java.nio.file.StandardOpenOption.*;
import static java.nio.file.StandardCopyOption.*;

/** Real NTFS checkpoint transactions and explicit failures, in fresh test directories only. */
public final class WindowsCheckpointGate {
    static int checks;
    static final Snapshot INITIAL=Slice03Gate.two(81,80,2);
    static final Manifest M=Slice03Gate.manifest(INITIAL,Slice03Gate.twoGraph(INITIAL),.25,false);
    static final List<RegionPacket> PACKETS=Slice03Gate.packets(M);
    static final Settlement EXPECTED=EpochSettlement.prepare(INITIAL,M,PACKETS);
    interface IO {void run()throws Exception;}
    static void require(boolean ok,String label){checks++;if(!ok)throw new AssertionError(label);}
    static void failIo(String label,IO op)throws Exception{
        try{op.run();throw new AssertionError("expected IOException: "+label);}
        catch(IOException expected){checks++;System.out.println("REJECTED "+label+" "+expected.getClass().getSimpleName()+" "+expected.getMessage());}
    }
    static Path fresh(Path r,String n)throws IOException{return Files.createDirectory(r.resolve(n));}
    static Path target(Path d){return d.resolve("land.chk");}
    static Path lock(Path d){return d.resolve("land.lock");}
    static byte[] bytes(Path d)throws IOException{return Files.readAllBytes(target(d));}
    static byte[] canonical(Snapshot s)throws IOException{return CheckpointCodec.encode(s);}
    static String sha(byte[] b)throws Exception{return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(b));}
    static void unchanged(Path d,byte[] b,String label)throws Exception{
        require(Arrays.equals(bytes(d),b),label+" bytes unchanged");
    }
    static void noPending(Path d)throws IOException{
        try(var names=Files.list(d)){require(names.noneMatch(x->x.getFileName().toString().endsWith(".pending")),"no leaking pending file");}
    }
    static void noPublish(Settlement r,String l){require(r.status()!=Status.VALIDATED_CLOSED&&r.next()==null&&r.regions().isEmpty()&&r.transfers().isEmpty(),l);}
    static CheckpointStore open(Path d)throws IOException{return WindowsCheckpointStores.open(d);}
    static CheckpointStore init(Path d)throws IOException{CheckpointStore s=open(d);s.initialize(INITIAL);return s;}
    static void expectEpochOne(Path d)throws Exception{
        require(open(d).read().equals(EXPECTED.next()),"one exact durable epoch");
        unchanged(d,canonical(EXPECTED.next()),"canonical epoch one");
    }
    static Future<Settlement> submit(ExecutorService pool,CountDownLatch ready,CountDownLatch go,Path d){
        return pool.submit(()->{ready.countDown();if(!go.await(6,TimeUnit.SECONDS))throw new IOException("thread start timeout");return open(d).commit(M,PACKETS);});
    }
    static Process start(Path root,String... a)throws IOException{
        Path java=Path.of(System.getProperty("java.home"),"bin","java.exe");
        var cmd=new ArrayList<String>(List.of(java.toString(),"-XX:-UsePerfData","-XX:ActiveProcessorCount=1","-Xmx96m",
                "-Djna.nosys=true","-Dw32.ascii=false","-Djna.tmpdir="+root.resolve("jna-temp"),"-Djava.io.tmpdir="+root,
                "-cp",System.getProperty("java.class.path"),WindowsCheckpointGate.class.getName()));
        cmd.addAll(List.of(a));return new ProcessBuilder(cmd).redirectErrorStream(true).start();
    }
    static String finish(Process p,String label)throws Exception{
        if(!p.waitFor(15,TimeUnit.SECONDS)){p.destroyForcibly();p.waitFor(2,TimeUnit.SECONDS);throw new IOException(label+" timed out");}
        String out;try(InputStream in=p.getInputStream()){out=new String(in.readAllBytes(),java.nio.charset.StandardCharsets.UTF_8).strip();}
        require(p.exitValue()==0,label+" process exit="+p.exitValue()+" "+out);
        System.out.println(label+" "+out);return out;
    }
    static void awaitFile(Path file,Process p)throws Exception{
        long end=System.nanoTime()+TimeUnit.SECONDS.toNanos(10);
        while(!Files.exists(file,NOFOLLOW_LINKS)){
            if(!p.isAlive()){finish(p,"child failed before ready");throw new IOException("child did not signal ready");}
            if(System.nanoTime()>end){p.destroyForcibly();throw new IOException("child ready timeout");}
            Thread.sleep(10);
        }
    }
    static void awaitGo(Path p)throws Exception{
        long end=System.nanoTime()+TimeUnit.SECONDS.toNanos(12);
        while(!Files.exists(p,NOFOLLOW_LINKS)){
            if(System.nanoTime()>end)throw new IOException("child go timeout");
            Thread.sleep(5);
        }
    }
    static void child(String[] args)throws Exception{
        String mode=args[0];Path d=Path.of(args[1]);
        if(mode.equals("child-read")){
            System.out.println("READ_EPOCH="+open(d).read().iteration()+" SHA="+sha(bytes(d)));return;
        }
        Path ready=Path.of(args[2]),go=Path.of(args[3]);
        if(mode.equals("child-submit")){
            CheckpointStore s=open(d);
            Files.createFile(ready);awaitGo(go);
            Settlement out=s.commit(M,PACKETS);
            System.out.println("COMMIT_STATUS="+out.status()+" REASON="+out.failure());return;
        }
        if(mode.equals("child-init")){
            CheckpointStore s=open(d);
            Files.createFile(ready);awaitGo(go);
            try{s.initialize(INITIAL);System.out.println("INIT_STATUS=SUCCESS");}
            catch(IOException busy){System.out.println("INIT_STATUS=REJECTED "+busy.getMessage());}
            return;
        }        if(mode.equals("child-hold-reader")){
            // Controlled cooperating reader: same Windows provider and stable
            // OS FileLock, no publication or alternate validation callback.
            var a=new WindowsCheckpointStores.WindowsAccess();
            Path canonicalPath=a.directory(d);
            try(var lease=a.open(canonicalPath,lock(d),false);FileLock held=lease.channel().tryLock()){
                if(held==null)throw new IOException("reader failed to acquire lock");
                lease.verify();
                try(InputStream in=Files.newInputStream(target(d),READ,NOFOLLOW_LINKS)){
                    Files.createFile(ready);awaitGo(go);
                    System.out.println("HELD_READER_SHA="+sha(in.readAllBytes()));
                }
            }return;
        }
        throw new IllegalArgumentException("child mode");
    }
    static void normal(Path root)throws Exception{
        Path d=fresh(root,"normal");
        CheckpointStore s=init(d); byte[] old=canonical(INITIAL);
        require(s.read().equals(INITIAL),"initial roundtrip");
        unchanged(d,old,"initial canonical");
        noPublish(s.commit(M,List.of(PACKETS.getFirst())),"missing packet");
        unchanged(d,old,"invalid partial commit");
        noPending(d);
        require(s.commit(M,PACKETS).equals(EXPECTED),"real durable settlement equals pure kernel");
        expectEpochOne(d);
        noPublish(open(d).commit(M,PACKETS),"stale replay");
        expectEpochOne(d);
        failIo("duplicate initialize",()->s.initialize(INITIAL));
        noPending(d);
        String child=finish(start(root,"child-read",d.toString()),"RESTART_ACTUAL_CHILD");
        require(child.contains("READ_EPOCH=1")&&child.contains(sha(canonical(EXPECTED.next()))),"restart child exact");
    }
    static void hardlinks(Path root)throws Exception{
        Path d=fresh(root,"hardlink-initialize");
        Files.createFile(lock(d));
        Path alias=d.resolve("sidecar-alias");
        Files.createLink(alias,lock(d));
        require(Files.isSameFile(alias,lock(d)),"actual hardlink preinitial");
        failIo("hardlink before initialize",()->open(d).initialize(INITIAL));
        require(!Files.exists(target(d),NOFOLLOW_LINKS),"aliased initialize cannot publish");
        Files.delete(alias);
        CheckpointStore s=init(d);
        byte[] old=bytes(d);
        Files.createLink(alias,lock(d));
        failIo("aliased sidecar public read",()->s.read());
        failIo("aliased sidecar commit",()->s.commit(M,PACKETS));
        unchanged(d,old,"aliased commit");
        Files.delete(alias);
        require(s.commit(M,PACKETS).equals(EXPECTED),"lock release after hardlink rejection");
        expectEpochOne(d);
        Path mismatch=fresh(root,"missing-sidecar");
        Files.write(target(mismatch),old,CREATE_NEW,WRITE);
        failIo("missing existing lock read",()->open(mismatch).read());
        failIo("missing existing lock commit",()->open(mismatch).commit(M,PACKETS));
        require(!Files.exists(lock(mismatch),NOFOLLOW_LINKS),"no replacement lock after missing");
        unchanged(mismatch,old,"missing lock bytes");
    }
    static void identityAndMutation(Path root)throws Exception{
        Path d=fresh(root,"guard-mutation");
        CheckpointStore s=init(d);byte[] old=bytes(d);
        Path first=d.resolve("identity-a"),second=d.resolve("identity-b"),alias=d.resolve("late-hardlink"),moved=d.resolve("unwanted-rename");
        Files.writeString(first,"same",CREATE_NEW,WRITE);Files.writeString(second,"same",CREATE_NEW,WRITE);
        var idFirst=WindowsCheckpointStores.WindowsAccess.stat(first);
        var idSecond=WindowsCheckpointStores.WindowsAccess.stat(second);
        WindowsCheckpointStores.WindowsAccess.regularSingle(idFirst);
        WindowsCheckpointStores.WindowsAccess.regularSingle(idSecond);
        failIo("wrong actual file id",()->WindowsCheckpointStores.WindowsAccess.same(idFirst.identity(),idSecond.identity(),"real regular files"));
        WindowsCheckpointStores.WindowsAccess.same(idFirst.identity(),WindowsCheckpointStores.WindowsAccess.stat(first).identity(),"same path");checks++;
        var a=new WindowsCheckpointStores.WindowsAccess();
        Path directory=a.directory(d);
        try(var lease=a.open(directory,lock(d),false);FileLock held=lease.channel().tryLock()){
            require(held!=null,"actual pinned lease lock");
            lease.verify();
            failIo("sidecar rename while pinned",()->Files.move(lock(d),moved,ATOMIC_MOVE));
            require(Files.exists(lock(d),NOFOLLOW_LINKS)&&!Files.exists(moved,NOFOLLOW_LINKS),"sidecar path retained");
            Files.createLink(alias,lock(d));
            require(Files.isSameFile(alias,lock(d)),"actual new hardlink while pinned");
            failIo("link count changed under actual lease",lease::verify);
            unchanged(d,old,"alias appeared under guard");
        }
        failIo("link-change subsequent commit",()->s.commit(M,PACKETS));
        unchanged(d,old,"subsequent alias");
        Files.delete(alias);
        require(s.commit(M,PACKETS).equals(EXPECTED),"guard failure resources released");
        expectEpochOne(d);
    }
    static void paths(Path root)throws Exception{
        Path real=root.resolve("reparse-real"),alias=root.resolve("reparse-alias");
        require(Files.exists(alias,NOFOLLOW_LINKS)&&Files.isSameFile(alias,real),"actual precreated junction");
        failIo("junction directory",()->open(alias));
        failIo("junction ancestor",()->open(alias.resolve("nested")));
        require(!Files.exists(lock(real))&&!Files.exists(lock(real.resolve("nested"))),"reparse no sidecar");
        Path d=fresh(root,"symlink");
        Path refer=d.resolve("ordinary-sidecar");
        Files.createFile(refer);
        try{Files.createSymbolicLink(lock(d),refer.getFileName());}
        catch(FileSystemException noPrivilege){System.out.println("SYMLINK_NOT_RUN "+noPrivilege.getClass().getSimpleName()+": "+noPrivilege.getMessage());return;}
        catch(UnsupportedOperationException unavailable){System.out.println("SYMLINK_NOT_RUN unsupported");return;}
        failIo("real symbolic sidecar",()->open(d).initialize(INITIAL));
        require(!Files.exists(target(d),NOFOLLOW_LINKS),"symbolic sidecar no publish");
    }
    static void externalReader(Path root)throws Exception{
        Path d=fresh(root,"external-reader");
        CheckpointStore s=init(d);byte[] old=bytes(d);
        try(InputStream uncooperative=Files.newInputStream(target(d))){
            failIo("actual Windows external open reader blocks atomic replacement",()->s.commit(M,PACKETS));
            unchanged(d,old,"atomic sharing denial");
            require(Arrays.equals(old,uncooperative.readAllBytes()),"old open reader bytes intact");
            noPending(d);
        }
        require(s.read().equals(INITIAL),"read succeeds after failed rename lock release");
        String child=finish(start(root,"child-read",d.toString()),"READER_FAILURE_RESTART");
        require(child.contains("READ_EPOCH=0")&&child.contains(sha(old)),"failed replace unchanged across JVM");
        require(s.commit(M,PACKETS).equals(EXPECTED),"atomic replace retry after external reader close");
        expectEpochOne(d);noPending(d);
    }
    static void heldReader(Path root)throws Exception{
        Path d=fresh(root,"cooperating-reader");
        CheckpointStore s=init(d);byte[] old=bytes(d);
        Path ready=d.resolve("reader-ready"),go=d.resolve("reader-go");
        Process p=start(root,"child-hold-reader",d.toString(),ready.toString(),go.toString());
        try{
            awaitFile(ready,p);
            failIo("public read respects competing process transaction",()->s.read());
            CountDownLatch all=new CountDownLatch(2),start=new CountDownLatch(1);
            ExecutorService pool=Executors.newFixedThreadPool(2);
            try{
                var f1=submit(pool,all,start,d);var f2=submit(pool,all,start,d);
                require(all.await(5,TimeUnit.SECONDS),"held-reader local threads ready");start.countDown();
                noPublish(f1.get(6,TimeUnit.SECONDS),"writer A sees held reader busy");
                noPublish(f2.get(6,TimeUnit.SECONDS),"writer B sees held reader busy");
            }finally{start.countDown();pool.shutdownNow();pool.awaitTermination(3,TimeUnit.SECONDS);}
            unchanged(d,old,"cooperating reader prevents publication");
            Files.createFile(go);
            String result=finish(p,"COOPERATING_READER_CHILD");
            require(result.contains("HELD_READER_SHA="+sha(old)),"cooperating reader exact old checkpoint");
        }finally{if(p.isAlive()){p.destroyForcibly();p.waitFor(3,TimeUnit.SECONDS);}}
        require(s.read().equals(INITIAL),"public read works after competing reader release");
        require(s.commit(M,PACKETS).equals(EXPECTED),"public read lock closes prior to writer");
        expectEpochOne(d);
    }
    static void mixed(Path root,int i)throws Exception{
        Path d=fresh(root,"mixed-"+i);CheckpointStore s=init(d);
        Path ready=d.resolve("submit-ready"),go=d.resolve("submit-go");
        Process p=start(root,"child-submit",d.toString(),ready.toString(),go.toString());
        ExecutorService pool=Executors.newFixedThreadPool(2);
        CountDownLatch all=new CountDownLatch(2),start=new CountDownLatch(1);
        try {
            awaitFile(ready,p);
            var f1=submit(pool,all,start,d);var f2=submit(pool,all,start,d);
            require(all.await(5,TimeUnit.SECONDS),"mixed local threads ready");
            Files.createFile(go);start.countDown();
            Settlement a=f1.get(8,TimeUnit.SECONDS),b=f2.get(8,TimeUnit.SECONDS);
            String child=finish(p,"MIXED_CHILD_"+i);
            require(child.contains("COMMIT_STATUS="),"actual child settlement result");
            long successes=java.util.stream.Stream.of(a,b).filter(x->x.status()==Status.VALIDATED_CLOSED).count()
                    +(child.contains("COMMIT_STATUS=VALIDATED_CLOSED")?1:0);
            require(successes==1,"same expected epoch one successful writer across 2 threads + independent JVM");
            expectEpochOne(d);noPending(d);
            System.out.println("MIXED_"+i+" local="+a.status()+"/"+b.status()+" one durable epoch");
        }finally{start.countDown();pool.shutdownNow();pool.awaitTermination(3,TimeUnit.SECONDS);if(p.isAlive()){p.destroyForcibly();p.waitFor(3,TimeUnit.SECONDS);}}
    }
    static void dualChildren(Path root,boolean initializing)throws Exception{
        Path d=fresh(root,initializing?"dual-jvm-initialize":"dual-jvm-commit");
        if(!initializing)init(d);
        Path go=d.resolve("dual-go"),r1=d.resolve("dual-ready-1"),r2=d.resolve("dual-ready-2");
        String mode=initializing?"child-init":"child-submit";
        Process one=start(root,mode,d.toString(),r1.toString(),go.toString());
        Process two=start(root,mode,d.toString(),r2.toString(),go.toString());
        try{
            awaitFile(r1,one);awaitFile(r2,two);Files.createFile(go);
            String x=finish(one,"DUAL_CHILD_1_"+mode),y=finish(two,"DUAL_CHILD_2_"+mode);
            String success=initializing?"INIT_STATUS=SUCCESS":"COMMIT_STATUS=VALIDATED_CLOSED";
            int count=(x.contains(success)?1:0)+(y.contains(success)?1:0);
            require(count==1,"two independent JVMs exactly one successful "+mode);
            if(initializing){require(open(d).read().equals(INITIAL),"dual initialization one epoch zero");unchanged(d,canonical(INITIAL),"dual initialize exact");}
            else expectEpochOne(d);
            noPending(d);
        }finally{
            if(one.isAlive()){one.destroyForcibly();one.waitFor(3,TimeUnit.SECONDS);}
            if(two.isAlive()){two.destroyForcibly();two.waitFor(3,TimeUnit.SECONDS);}
        }
    }
    static void concurrentPublicReads(Path root)throws Exception{
        Path d=fresh(root,"same-jvm-public-reads");CheckpointStore s=init(d);
        CountDownLatch ready=new CountDownLatch(2),go=new CountDownLatch(1);
        ExecutorService pool=Executors.newFixedThreadPool(2);
        java.util.concurrent.atomic.AtomicInteger readers=new java.util.concurrent.atomic.AtomicInteger(),busy=new java.util.concurrent.atomic.AtomicInteger();
        java.util.concurrent.atomic.AtomicInteger writerBusy=new java.util.concurrent.atomic.AtomicInteger();
        try{
            Future<?> reader=pool.submit(()->{
                ready.countDown();if(!go.await(5,TimeUnit.SECONDS))throw new IOException("reader timed out");
                for(int i=0;i<16;i++){
                    try{Snapshot value=s.read();if(!value.equals(INITIAL)&&!value.equals(EXPECTED.next()))throw new AssertionError("partial public read");readers.incrementAndGet();}
                    catch(IOException busyRead){if(!"checkpoint busy".equals(busyRead.getMessage()))throw busyRead;busy.incrementAndGet();}
                }
                return null;
            });
            Future<Settlement> writer=pool.submit(()->{
                ready.countDown();if(!go.await(5,TimeUnit.SECONDS))throw new IOException("writer timed out");
                for(int i=0;i<12;i++){
                    Settlement result=s.commit(M,PACKETS);
                    if(result.status()==Status.VALIDATED_CLOSED)return result;
                    if(!"checkpoint busy".equals(result.failure()))throw new AssertionError("unexpected writer failure "+result.failure());
                    writerBusy.incrementAndGet();Thread.sleep(1);
                }
                return null;
            });
            require(ready.await(5,TimeUnit.SECONDS),"concurrent reader writer ready");go.countDown();
            reader.get(12,TimeUnit.SECONDS);Settlement written=writer.get(12,TimeUnit.SECONDS);
            if(written==null)written=s.commit(M,PACKETS);
            require(written.equals(EXPECTED),"one writer can progress after public readers");
            require(readers.get()+busy.get()==16,"all public reader attempts complete or busy");
            expectEpochOne(d);noPending(d);
            System.out.println("SAME_JVM_PUBLIC_READS completed="+readers.get()+" busy="+busy.get()+" writerBusy="+writerBusy.get());
        }finally{go.countDown();pool.shutdownNow();pool.awaitTermination(3,TimeUnit.SECONDS);}
    }    static void unsupportedCore(Path root)throws Exception{
        Path d=fresh(root,"pure-core-unsupported");
        failIo("default pure core still refuses unverified Windows writes",()->new CheckpointStore(d).initialize(INITIAL));
        require(!Files.exists(target(d),NOFOLLOW_LINKS),"unsupported provider no checkpoint");
    }
    public static void main(String[] args)throws Exception{
        if(args[0].startsWith("child-")){child(args);return;}
        Path root=Path.of(args[0]).toRealPath();
        unsupportedCore(root);normal(root);hardlinks(root);identityAndMutation(root);paths(root);
        externalReader(root);heldReader(root);
        for(int i=0;i<3;i++)mixed(root,i);
        dualChildren(root,true);dualChildren(root,false);concurrentPublicReads(root);
        System.out.println("JNA_LOADED_PACKAGE="+com.sun.jna.Native.class.getPackage().getImplementationVersion()+" PLATFORM_PACKAGE="+com.sun.jna.platform.win32.Kernel32.class.getPackage().getImplementationVersion());
        System.out.println("WINDOWS_CHECKPOINT_CANDIDATE_PASS assertions="+checks+" target-NTFS-only; Linux rerun and actual NeoForge runtime not done");
    }
}
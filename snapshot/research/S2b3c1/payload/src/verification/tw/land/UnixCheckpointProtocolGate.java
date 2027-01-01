package tw.land;

import java.io.IOException;
import java.nio.file.*;
import java.util.Arrays;
import java.util.List;
import static java.nio.file.LinkOption.NOFOLLOW_LINKS;
import static tw.land.LandResidual.*;
import static tw.land.EpochSettlement.*;

/** Standalone Linux/verified Unix positive/negative suite, no native JNA dependencies.
 * Only caller-created fresh test directories and files; not a production save. */
public final class UnixCheckpointProtocolGate {
    static int checks;
    static void require(boolean ok,String what){checks++;if(!ok)throw new AssertionError(what);}
    interface IO {void run()throws Exception;}
    static void failIo(IO action,String what)throws Exception{
        try{action.run();throw new AssertionError("expected IOException "+what);}
        catch(IOException e){checks++;System.out.println("REJECTED "+what+" "+e);}
    }
    public static void main(String[] args)throws Exception {
        Path root=Path.of(args[0]).toRealPath();
        require(Files.readAttributes(root,"unix:nlink,isDirectory",NOFOLLOW_LINKS).get("nlink") instanceof Number,"real Unix nlink capability");
        Snapshot start=Slice03Gate.two(81,80,2);
        Manifest manifest=Slice03Gate.manifest(start,Slice03Gate.twoGraph(start),.25,false);
        List<RegionPacket> packets=Slice03Gate.packets(manifest);
        Settlement expected=EpochSettlement.prepare(start,manifest,packets);
        Path a=Files.createDirectory(root.resolve("legitimate"));
        CheckpointStore good=new CheckpointStore(a);
        good.initialize(start);
        require(good.read().equals(start),"normal initialization");
        require(good.commit(manifest,packets).equals(expected),"normal commit");
        require(good.read().equals(expected.next()),"normal epoch");
        require(good.commit(manifest,packets).status()==Status.FAILED_NO_PUBLISH,"stale replay");
        Path b=Files.createDirectory(root.resolve("lost-sidecar")), lock=b.resolve("land.lock"), target=b.resolve("land.chk");
        CheckpointStore lost=new CheckpointStore(b);lost.initialize(start);
        byte[] original=Files.readAllBytes(target);
        Files.delete(lock); // test-owned fixture, no store handles open
        require(lost.read().equals(start),"Unix unlocked recovery inspection remains legitimate");
        failIo(()->lost.commit(manifest,packets),"commit existing without lock");
        require(!Files.exists(lock,NOFOLLOW_LINKS),"commit did not rebuild missing lock");
        failIo(()->lost.initialize(start),"initialize existing without lock");
        require(!Files.exists(lock,NOFOLLOW_LINKS),"initialize did not rebuild missing lock");
        failIo(()->lost.commit(manifest,packets),"later commit still rejected");
        require(Arrays.equals(Files.readAllBytes(target),original),"original bytes intact");
        require(lost.read().equals(start),"Unix unlocked read remains available without write authority");
        Path c=Files.createDirectory(root.resolve("nonregular-target"));
        Files.createDirectory(c.resolve("land.chk"));
        failIo(()->new CheckpointStore(c).initialize(start),"nonregular target no creation authority");
        require(!Files.exists(c.resolve("land.lock"),NOFOLLOW_LINKS),"nonregular target unchanged");
        Path d=Files.createDirectory(root.resolve("not-initialized"));
        failIo(()->new CheckpointStore(d).commit(manifest,packets),"commit before initialization no authority");
        require(!Files.exists(d.resolve("land.lock"),NOFOLLOW_LINKS),"commit never creates sidecar");
        System.out.println("UNIX_CHECKPOINT_PROTOCOL_GATE_PASS assertions="+checks);
    }
}

package tw.land;

import java.io.*;
import java.nio.*;
import java.nio.channels.*;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.Semaphore;
import static java.nio.file.StandardOpenOption.*;
import static tw.land.LandResidual.*;
import static tw.land.EpochSettlement.*;

/** A scoped local checkpoint and stable sidecar lock. Caller supplies a
 * dedicated trusted directory. Cooperating callers share one transaction
 * protocol. Not a security boundary against hostile same-account writers. */
public final class CheckpointStore {
    /** Preserve the single non-reentrant JVM permit and close all sidecar
     * resources before releasing it. No per-path lock map or extra lock file. */
    private static final Semaphore LOCAL_WRITER = new Semaphore(1);

    // Package-private trusted platform seam; no public policy injection,
    // ServiceLoader, global mutable registry, callback or native dependency.
    interface PlatformAccess {
        Path directory(Path dedicatedDirectory) throws IOException;
        boolean serializedPublicReads();
        // Create authority only during a genuine, not-yet-initialized
        // checkpoint initialization, never on an existing checkpoint/commit.
        SidecarLease open(Path directory, Path lock, boolean mayCreateSidecar) throws IOException;
    }

    interface SidecarLease extends AutoCloseable {
        FileChannel channel();
        void verify() throws IOException;
        @Override void close() throws IOException;
    }

    /** Frozen Unix policy, including the pre/post open single-link check. */
    private static final PlatformAccess UNIX = new PlatformAccess() {
        @Override public Path directory(Path dedicatedDirectory) throws IOException {
            return dedicatedDirectory.toRealPath();
        }
        @Override public boolean serializedPublicReads() { return false; }
        @Override public SidecarLease open(Path directory, Path lock, boolean mayCreateSidecar) throws IOException {
            FileChannel selected;
            try {
                validateUnixSidecar(lock);
                selected=FileChannel.open(lock,WRITE,LinkOption.NOFOLLOW_LINKS);
            }catch(NoSuchFileException absent){
                if(!mayCreateSidecar)throw absent;
                // Only genuine initialization can create an authority. If
                // a peer wins CREATE_NEW, verify and open its existing lock.
                try{selected=FileChannel.open(lock,CREATE_NEW,WRITE,LinkOption.NOFOLLOW_LINKS);}
                catch(FileAlreadyExistsException raced){
                    validateUnixSidecar(lock);
                    selected=FileChannel.open(lock,WRITE,LinkOption.NOFOLLOW_LINKS);
                }
            }
            final FileChannel channel=selected;
            boolean valid=false;
            try {
                validateUnixSidecar(lock);
                SidecarLease lease=new SidecarLease() {
                    @Override public FileChannel channel(){return channel;}
                    @Override public void verify(){ /* original Unix pre/post checks already completed */ }
                    @Override public void close() throws IOException { channel.close(); }
                };
                valid=true;
                return lease;
            } finally { if(!valid)channel.close(); }
        }
    };

    private final Path directory,target,lock;
    private final PlatformAccess platform;

    public CheckpointStore(Path dedicatedDirectory) throws IOException {
        this(dedicatedDirectory,UNIX);
    }

    CheckpointStore(Path dedicatedDirectory, PlatformAccess trustedPlatform) throws IOException {
        platform=Objects.requireNonNull(trustedPlatform);
        directory=platform.directory(dedicatedDirectory);
        if(!Files.isDirectory(directory))throw new IOException("checkpoint directory required");
        target=directory.resolve("land.chk");lock=directory.resolve("land.lock");
    }

    private FileLock acquire(SidecarLease sidecar) throws IOException {
        // Preserve original Unix lock() semantics. The Windows transaction
        // path is non-waiting on competing OS locks; caller schedules I/O
        // away from tick thread and handles explicit busy failure.
        return platform.serializedPublicReads()
                ? sidecar.channel().tryLock() : sidecar.channel().lock();
    }

    /** An IOException from a publication attempt can occur after atomic
     * replacement (for example on lock/resource close). Read the authoritative
     * snapshot before deciding whether any retry is necessary; never treat
     * the exception alone as evidence that initialization did not publish. */
    public void initialize(Snapshot initial) throws IOException {
        if(initial.cells().isEmpty())throw new IOException("empty initial checkpoint");
        if(!LOCAL_WRITER.tryAcquire())throw new IOException("checkpoint busy");
        // notExists is intentionally stricter than !exists: inaccessible
        // or otherwise unknown target state is not permission to create.
        try(SidecarLease sidecar=platform.open(directory,lock,Files.notExists(target,LinkOption.NOFOLLOW_LINKS));
            FileLock held=acquire(sidecar)) {
            if(held==null)throw new IOException("checkpoint busy");
            sidecar.verify();
            // Under the acquired OS lock, require confirmed absence again.
            if(!Files.notExists(target,LinkOption.NOFOLLOW_LINKS))
                throw new IOException("checkpoint already initialized or target existence unknown");
            replace(initial,sidecar);
        }catch(OverlappingFileLockException e){throw new IOException("checkpoint busy",e);}
        finally{LOCAL_WRITER.release();}
    }

    /** Unix keeps its original unlocked atomic-snapshot semantics.
     * Windows requires cooperative readers to share the stable sidecar lock
     * because an open target handle can block an NTFS atomic replacement. */
    public Snapshot read() throws IOException {
        if(!platform.serializedPublicReads()){
            // The Unix path must really support Unix attributes even when
            // reading without an OS lock. The default on Windows cannot
            // bypass the explicit supported platform's reader protocol.
            Map<String,Object> attrs=unixAttributes(directory,"unix:nlink,isDirectory");
            if(!Boolean.TRUE.equals(attrs.get("isDirectory"))||!(attrs.get("nlink") instanceof Number))
                throw new IOException("unverified Unix checkpoint directory");
            return readSnapshot();
        }
        if(!LOCAL_WRITER.tryAcquire())throw new IOException("checkpoint busy");
        try(SidecarLease sidecar=platform.open(directory,lock,false);
            FileLock held=acquire(sidecar)) {
            if(held==null)throw new IOException("checkpoint busy");
            sidecar.verify();
            return readSnapshot();
        }catch(OverlappingFileLockException e){throw new IOException("checkpoint busy",e);}
        finally{LOCAL_WRITER.release();}
    }

    // Private: commit already owns the transaction; never acquire a second
    // permit, channel, or native lock via the public read() API.
    private Snapshot readSnapshot() throws IOException {
        if(!Files.isRegularFile(target,LinkOption.NOFOLLOW_LINKS))
            throw new IOException("missing or nonregular checkpoint");
        byte[] bytes;
        try(InputStream in=Files.newInputStream(target,READ,LinkOption.NOFOLLOW_LINKS)){
            bytes=in.readNBytes(CheckpointCodec.MAX_BYTES+1);
        }
        return CheckpointCodec.decode(bytes);
    }

    /** Explicit no-publish settlement results are authoritative. A thrown
     * IOException, unlike such a result, may follow successful atomic
     * replacement if later cleanup/close fails. Re-read the authoritative
     * epoch and reconcile with the manifest before retrying. The same old
     * manifest is stale after successful publication and must not publish twice. */
    public Settlement commit(Manifest manifest,List<RegionPacket> packets) throws IOException {
        if(!LOCAL_WRITER.tryAcquire())
            return Settlement.noPublish(Status.FAILED_NO_PUBLISH,"checkpoint busy");
        try(SidecarLease sidecar=platform.open(directory,lock,false);
            FileLock held=acquire(sidecar)) {
            if(held==null)return Settlement.noPublish(Status.FAILED_NO_PUBLISH,"checkpoint busy");
            sidecar.verify();
            Snapshot current=readSnapshot();
            Settlement prepared=EpochSettlement.prepare(current,manifest,packets);
            if(prepared.status()==Status.VALIDATED_CLOSED)replace(prepared.next(),sidecar);
            return prepared;
        }catch(OverlappingFileLockException e){
            return Settlement.noPublish(Status.FAILED_NO_PUBLISH,"checkpoint busy");
        }finally{LOCAL_WRITER.release();}
    }

    private static Map<String,Object> unixAttributes(Path path,String attributes) throws IOException {
        try{return Files.readAttributes(path,attributes,LinkOption.NOFOLLOW_LINKS);}
        catch(UnsupportedOperationException|IllegalArgumentException unsupported){
            throw new IOException("unverified Unix checkpoint attribute provider",unsupported);
        }
    }

    private static void validateUnixSidecar(Path lock) throws IOException {
        Map<String,Object> attrs=unixAttributes(lock,"unix:nlink,isRegularFile");
        if(!Boolean.TRUE.equals(attrs.get("isRegularFile"))||!(attrs.get("nlink") instanceof Number links)||links.longValue()!=1)
            throw new IOException("sidecar must be a regular unaliased file");
    }

    private void replace(Snapshot snapshot,SidecarLease sidecar) throws IOException {
        byte[] bytes=CheckpointCodec.encode(snapshot);
        if(!CheckpointCodec.decode(bytes).equals(EpochSettlement.canonical(snapshot)))
            throw new IOException("checkpoint self-check failed");
        Path temp=Files.createTempFile(directory,"land-",".pending");
        Throwable failure=null;
        try {
            try(FileChannel out=FileChannel.open(temp,WRITE,TRUNCATE_EXISTING)){
                ByteBuffer b=ByteBuffer.wrap(bytes);while(b.hasRemaining())out.write(b);out.force(true);
            }
            // Windows revalidates the pinned path and single-link identity
            // immediately before publication. Unix retains original checks.
            sidecar.verify();
            // No non-atomic fallback. An external reader or OS sharing
            // denial is an IOException; do not falsely claim publication.
            Files.move(temp,target,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);
        }catch(IOException|RuntimeException|Error e){
            failure=e;throw e;
        }finally{
            try{Files.deleteIfExists(temp);}
            catch(IOException cleanup){if(failure!=null)failure.addSuppressed(cleanup);else throw cleanup;}
        }
    }
}
package tw.land;

import com.sun.jna.Native;
import com.sun.jna.Structure;
import com.sun.jna.platform.win32.Kernel32;
import com.sun.jna.platform.win32.WinBase;
import com.sun.jna.platform.win32.WinDef.DWORD;
import com.sun.jna.platform.win32.WinNT.HANDLE;
import java.io.IOException;
import java.nio.channels.FileChannel;
import java.nio.file.*;
import java.util.HexFormat;
import java.util.Objects;
import static java.nio.file.StandardOpenOption.*;
import static java.nio.file.LinkOption.NOFOLLOW_LINKS;

/** Optional Windows platform source set. Do not package/load into a pure
 * geographic core. The game adapter may choose this explicit, fixed provider
 * only in the tested local-NTFS and trusted dedicated-directory profile.
 * No claim of security against concurrent hostile same-account hardlinks.
 */
public final class WindowsCheckpointStores {
    private WindowsCheckpointStores() {}

    public static CheckpointStore open(Path dedicatedDirectory) throws IOException {
        try {
            if(!com.sun.jna.Platform.isWindows() || !com.sun.jna.Platform.isIntel() || Native.POINTER_SIZE!=8
                    || !expectedPackage(Native.class)
                    || !expectedPackage(Kernel32.class))
                throw new IOException("unverified Windows checkpoint native provider");
            return new CheckpointStore(dedicatedDirectory,new WindowsAccess());
        }catch(LinkageError failure){
            throw new IOException("Windows checkpoint native provider unavailable",failure);
        }
    }

    // Read loaded jar package metadata, not inlined compile-time VERSION
    // constants. JNA itself additionally checks its native dispatch version.
    private static boolean expectedPackage(Class<?> type) {
        Package p=type.getPackage();
        return p!=null&&"5.14.0 (b0)".equals(p.getImplementationVersion());
    }
    // This API is package-private for the trusted platform tests; there is
    // no public provider plug-in or user-configurable validity callback.
    static final class WindowsAccess implements CheckpointStore.PlatformAccess {
        static final int ATTR_READ=0x80,DATA_READ=1,SH_R=1,SH_W=2,SH_D=4;
        static final int OPEN_EXISTING=3,OPEN_POINT=0x00200000,BACKUP=0x02000000;
        static final int REPARSE=0x400,DIR=0x10,FILE_DISK=1,DRIVE_FIXED=3;
        private static final Kernel32 K=Kernel32.INSTANCE;

        /** Windows SDK FILE_STANDARD_INFO uses one-byte BOOLEANs. JNA 5.14
         * built-in maps these as four-byte booleans (proved on directory).
         * Exact SDK ABI on supported x64 profile, not a guessed offset read. */
        @Structure.FieldOrder({"AllocationSize","EndOfFile","NumberOfLinks","DeletePending","Directory"})
        public static final class SdkStandard extends Structure {
            public long AllocationSize,EndOfFile;
            public int NumberOfLinks;
            public byte DeletePending,Directory;
            int offset(String f){return fieldOffset(f);}
        }

        record Identity(long volume,String fileId) {}
        record Meta(Identity identity,int links,boolean pending,boolean directory,int attrs,int tag,int fileType) {}

        WindowsAccess() throws IOException {
            var s=new SdkStandard();
            if(s.size()!=24||s.offset("NumberOfLinks")!=16||s.offset("DeletePending")!=20||s.offset("Directory")!=21
                    ||new WinBase.FILE_ATTRIBUTE_TAG_INFO().size()!=8||new WinBase.FILE_ID_INFO().size()!=24)
                throw new IOException("unverified Win32 file information ABI");
        }

        private static IOException nativeError(String action,int code) {
            return new IOException(action+" Win32 "+code);
        }

        private static final class MissingSidecar extends IOException {
            MissingSidecar(){super("Windows sidecar missing (Win32 2)");}
        }

        private static final class Pin implements AutoCloseable {
            private HANDLE handle;
            Pin(HANDLE handle){this.handle=handle;}
            Meta meta() throws IOException {
                if(handle==null)throw new IOException("closed Windows metadata pin");
                var s=info(handle,WinBase.FileStandardInfo,new SdkStandard());
                var a=info(handle,WinBase.FileAttributeTagInfo,new WinBase.FILE_ATTRIBUTE_TAG_INFO());
                var id=info(handle,WinBase.FileIdInfo,new WinBase.FILE_ID_INFO());
                byte[] b=new byte[16];
                if(id.FileId==null||id.FileId.Identifier==null||id.FileId.Identifier.length!=16)
                    throw new IOException("Windows file id unavailable");
                boolean nonzero=false;
                for(int i=0;i<b.length;i++){b[i]=id.FileId.Identifier[i].byteValue();nonzero|=b[i]!=0;}
                if(!nonzero||id.VolumeSerialNumber==0)
                    throw new IOException("Windows file id/volume unavailable");
                return new Meta(new Identity(id.VolumeSerialNumber,HexFormat.of().formatHex(b)),
                        s.NumberOfLinks,s.DeletePending!=0,s.Directory!=0,a.FileAttributes,a.ReparseTag,K.GetFileType(handle));
            }
            @Override public void close() throws IOException {
                HANDLE h=handle;
                handle=null;
                if(h!=null && !K.CloseHandle(h))throw nativeError("CloseHandle",K.GetLastError());
            }
        }

        private static <T extends Structure>T info(HANDLE h,int kind,T result) throws IOException {
            result.write();
            if(!K.GetFileInformationByHandleEx(h,kind,result.getPointer(),new DWORD(result.size())))
                throw nativeError("GetFileInformationByHandleEx "+kind,K.GetLastError());
            result.read();
            return result;
        }

        private static Pin nativeOpen(Path p,int access,int sharing,boolean absentAllowed) throws IOException {
            HANDLE h=K.CreateFile(p.toString(),access,sharing,null,OPEN_EXISTING,OPEN_POINT|BACKUP,null);
            if(h==null||WinBase.INVALID_HANDLE_VALUE.equals(h)){
                int code=K.GetLastError();
                if(absentAllowed&&code==2)throw new MissingSidecar();
                throw nativeError("CreateFileW",code);
            }
            return new Pin(h);
        }

        static Meta stat(Path p) throws IOException {
            try(Pin h=nativeOpen(p,ATTR_READ,SH_R|SH_W|SH_D,false)){return h.meta();}
        }

        private static Pin pinned(Path p,boolean absentAllowed) throws IOException {
            // Read DATA (or directory LIST) as well as attributes; an
            // attribute-only handle does not actually deny rename. Withhold
            // DELETE sharing. This does not deny creating new hardlinks.
            return nativeOpen(p,ATTR_READ|DATA_READ,SH_R|SH_W,absentAllowed);
        }

        static void same(Identity expected,Identity current,String object) throws IOException {
            if(!Objects.equals(expected,current))throw new IOException("Windows "+object+" identity changed");
        }

        static void directoryMeta(Meta m) throws IOException {
            if(m.pending||!m.directory||(m.attrs&DIR)==0||(m.attrs&REPARSE)!=0||m.tag!=0||m.fileType!=FILE_DISK)
                throw new IOException("Windows checkpoint directory must be a non-reparse disk directory");
        }

        static void regularSingle(Meta m) throws IOException {
            if(m.pending||m.directory||(m.attrs&DIR)!=0||(m.attrs&REPARSE)!=0||m.tag!=0
                    ||m.fileType!=FILE_DISK||m.links!=1)
                throw new IOException("Windows sidecar must be a regular unaliased file");
        }

        @Override public Path directory(Path supplied) throws IOException {
            Path absolute=supplied.toAbsolutePath();
            if(!absolute.equals(absolute.normalize()) || absolute.getFileSystem()!=FileSystems.getDefault()
                    || absolute.getRoot()==null||!absolute.getRoot().toString().matches("[A-Za-z]:\\\\"))
                throw new IOException("Windows trusted local absolute directory required");
            if(K.GetDriveType(absolute.getRoot().toString())!=DRIVE_FIXED)
                throw new IOException("Windows checkpoint requires local fixed disk");
            ancestry(absolute);
            if(!"NTFS".equalsIgnoreCase(Files.getFileStore(absolute).type()))
                throw new IOException("Windows checkpoint requires NTFS");
            Path real=absolute.toRealPath();
            if(!absolute.equals(real))throw new IOException("Windows checkpoint directory is not its canonical trusted path");
            return real;
        }

        private static Meta ancestry(Path d) throws IOException {
            Path cursor=d.getRoot();
            Meta first=stat(cursor);directoryMeta(first);Meta end=first;
            for(Path part:d){
                cursor=cursor.resolve(part);end=stat(cursor);directoryMeta(end);
                if(end.identity.volume!=first.identity.volume)
                    throw new IOException("Windows checkpoint ancestor volume changed");
            }
            return end;
        }

        @Override public boolean serializedPublicReads(){return true;}

        @Override public CheckpointStore.SidecarLease open(Path directory,Path lock,boolean mayCreateSidecar) throws IOException {
            if(!directory.equals(directory(directory)))throw new IOException("Windows checkpoint directory changed");
            Pin root=null,sidecar=null;FileChannel channel=null;
            try {
                root=pinned(directory,false);
                Meta rootMeta=root.meta();directoryMeta(rootMeta);
                same(rootMeta.identity,ancestry(directory).identity,"root path");
                try {
                    sidecar=pinned(lock,true);
                }catch(MissingSidecar missing){
                    if(!mayCreateSidecar)throw missing;
                    // Creation and JVM/OS lock ownership are still the same
                    // one Java channel. A concurrent JVM may win CREATE_NEW.
                    try { channel=FileChannel.open(lock,CREATE_NEW,WRITE,NOFOLLOW_LINKS); }
                    catch(FileAlreadyExistsException raced){ /* pin actual existing path below */ }
                    sidecar=pinned(lock,false);
                }
                Meta m=sidecar.meta();regularSingle(m);
                if(m.identity.volume!=rootMeta.identity.volume)
                    throw new IOException("Windows checkpoint sidecar volume changed");
                if(channel==null)channel=FileChannel.open(lock,WRITE,NOFOLLOW_LINKS);
                Lease lease=new Lease(directory,lock,root,sidecar,channel,rootMeta.identity,m.identity);
                lease.verify();
                return lease;
            }catch(IOException|RuntimeException|Error failure){
                closeAfterFailure(failure,channel,sidecar,root);
                throw failure;
            }
        }

        private static void closeAfterFailure(Throwable primary,AutoCloseable... resources) {
            for(var c:resources)if(c!=null)try{c.close();}catch(Exception|Error e){
                if(e!=primary)primary.addSuppressed(e);
            }
        }

        private static final class Lease implements CheckpointStore.SidecarLease {
            private final Path directory,lock;
            private final Pin root,sidecar;
            private final FileChannel channel;
            private final Identity rootId,sidecarId;
            Lease(Path directory,Path lock,Pin root,Pin sidecar,FileChannel channel,Identity rootId,Identity sidecarId){
                this.directory=directory;this.lock=lock;this.root=root;this.sidecar=sidecar;this.channel=channel;this.rootId=rootId;this.sidecarId=sidecarId;
            }
            @Override public FileChannel channel(){return channel;}
            @Override public void verify() throws IOException {
                Meta d=root.meta();directoryMeta(d);same(rootId,d.identity,"pinned root");
                same(rootId,ancestry(directory).identity,"root path");
                Meta m=sidecar.meta();regularSingle(m);same(sidecarId,m.identity,"pinned sidecar");
                Meta byPath=stat(lock);regularSingle(byPath);same(sidecarId,byPath.identity,"sidecar path");
            }
            @Override public void close() throws IOException {
                // Core closes held FileLock first, then this one Java channel,
                // then Windows metadata pins; JVM permit released last.
                // TWR closes all in reverse order and preserves primary plus
                // suppressed failures, including unchecked close failures.
                try(Pin rootPin=root;Pin sidecarPin=sidecar;FileChannel javaChannel=channel){
                    // close-only resource scope
                }
            }
        }

    }
}
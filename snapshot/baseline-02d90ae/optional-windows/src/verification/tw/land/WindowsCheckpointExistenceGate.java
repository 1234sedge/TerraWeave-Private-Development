package tw.land;

import com.sun.jna.platform.win32.Kernel32;
import com.sun.jna.platform.win32.WinBase;
import com.sun.jna.platform.win32.WinNT;
import java.io.IOException;
import java.nio.file.*;
import java.nio.file.attribute.*;
import java.util.*;
import static java.nio.file.LinkOption.NOFOLLOW_LINKS;
import static java.nio.file.attribute.AclEntryPermission.READ_ATTRIBUTES;
import static java.nio.file.attribute.AclEntryType.DENY;
import static tw.land.WindowsCheckpointGate.*;

/** Real NTFS existence observations, no fake filesystem or mocked permission state.
 * Optional ACL check only applies to a newly created test checkpoint file,
 * leaving parent/system ACLs unchanged and restoring the exact original ACL. */
public final class WindowsCheckpointExistenceGate {
    static final String REJECTION="checkpoint already initialized or target existence unknown";
    static void initReject(CheckpointStore s,String label)throws Exception{
        try{s.initialize(INITIAL);throw new AssertionError("unexpected initialization "+label);}
        catch(IOException e){require(REJECTION.equals(e.getMessage()),"second locked predicate: "+label+" actual "+e);System.out.println("LOCKED_EXISTENCE_REJECT "+label+" "+e.getMessage());}
    }
    static boolean observe(CheckpointStore s,Path t,String label)throws Exception{
        boolean yes=Files.exists(t,NOFOLLOW_LINKS),no=Files.notExists(t,NOFOLLOW_LINKS);
        System.out.println("REAL_EXISTENCE_QUERY "+label+" exists="+yes+" notExists="+no);
        require(!no,"actual existing test object never proven absent");
        initReject(s,label);
        return !yes&&!no;
    }
    static boolean exclusiveHandle(Path root)throws Exception{
        Path d=fresh(root,"exclusive-handle"),t=target(d);
        CheckpointStore s=init(d);byte[] before=bytes(d);
        var k=Kernel32.INSTANCE;
        var h=k.CreateFile(t.toString(),WinNT.GENERIC_READ,0,null,WinNT.OPEN_EXISTING,0,null);
        if(h==null||WinBase.INVALID_HANDLE_VALUE.equals(h)){
            System.out.println("EXCLUSIVE_HANDLE_NOT_RUN Win32 "+k.GetLastError());
            return false;
        }
        boolean unknown;
        try{unknown=observe(s,t,"exclusive Win32 target handle");}
        finally{if(!k.CloseHandle(h))throw new IOException("CloseHandle failed "+k.GetLastError());}
        unchanged(d,before,"exclusive target test");noPending(d);
        return unknown;
    }
    static boolean denyReadAttributes(Path root)throws Exception{
        Path d=fresh(root,"isolated-target-acl"),t=target(d);
        CheckpointStore s=init(d);byte[] before=bytes(d);
        AclFileAttributeView acl=Files.getFileAttributeView(t,AclFileAttributeView.class,NOFOLLOW_LINKS);
        if(acl==null){System.out.println("TARGET_ACL_NOT_RUN no ACL view");return false;}
        List<AclEntry> original=acl.getAcl();
        var deny=AclEntry.newBuilder().setType(DENY).setPrincipal(acl.getOwner()).setPermissions(READ_ATTRIBUTES).build();
        var changed=new ArrayList<AclEntry>();changed.add(deny);changed.addAll(original);
        boolean unknown=false,modified=false;
        try{
            try{acl.setAcl(changed);modified=true;}
            catch(IOException|UnsupportedOperationException e){System.out.println("TARGET_ACL_NOT_RUN "+e);}
            if(modified)unknown=observe(s,t,"temporary target-only deny READ_ATTRIBUTES");
        }finally{
            // Do not hide any restore error. Check exact pre-existing list.
            // Even if initial setAcl threw, verify no partial modification.
            if(!acl.getAcl().equals(original))acl.setAcl(original);
            require(acl.getAcl().equals(original),"original target ACL exact restored");
        }
        unchanged(d,before,"isolated ACL experiment restored");noPending(d);
        return unknown;
    }
    public static void main(String[] args)throws Exception{
        Path root=Path.of(args[0]).toRealPath(),d=fresh(root,"known-absence");
        Path target=target(d);require(Files.notExists(target,NOFOLLOW_LINKS),"real target known absent");
        CheckpointStore s=open(d);s.initialize(INITIAL);
        require(Files.exists(target,NOFOLLOW_LINKS)&&!Files.notExists(target,NOFOLLOW_LINKS),"now known present");
        byte[] old=bytes(d);initReject(s,"known existing checkpoint");unchanged(d,old,"known existing init");noPending(d);
        boolean unknown=exclusiveHandle(root);
        if(!unknown)unknown=denyReadAttributes(root);
        System.out.println(unknown?"UNKNOWN_EXISTENCE_REAL_OBSERVED_AND_REJECTED":"UNKNOWN_EXISTENCE_NOT_RUN: actual access restriction did not make both queries false");
        System.out.println("WINDOWS_EXISTENCE_V3B_PASS assertions="+checks);
    }
}

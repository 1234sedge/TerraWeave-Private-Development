package tw.land;
import tw.core.WorldKey;

import java.io.*;
import java.math.*;
import java.security.*;
import java.util.*;
import static tw.land.LandResidual.*;

/** Canonical bounded exact-authority checkpoint format, not Java object
 * serialization. Digest detects corruption, not malicious re-signing. */
public final class CheckpointCodec {
    private CheckpointCodec() {}
    private static final int MAGIC=0x54574C33,VERSION=1, DIGEST_BYTES=32;
    public static final int MAX_BYTES=64*1024*1024;
    private static final int MAX_DECIMAL=1600,MAX_NAME=256,MAX_SCALE=1074,MAX_BITS=4700;
    private static final BigDecimal MAX_MAGNITUDE=new BigDecimal(BigInteger.ONE.shiftLeft(1080));
    public static byte[] encode(Snapshot input) throws IOException {
        Snapshot s;
        try{s=EpochSettlement.canonical(input);}catch(IllegalArgumentException|ArithmeticException e){throw new IOException("invalid checkpoint inventory",e);}
        ByteArrayOutputStream bytes=new ByteArrayOutputStream();
        try(DataOutputStream out=new DataOutputStream(bytes)){
            out.writeInt(MAGIC);out.writeInt(VERSION);
            name(out,s.world().identity());out.writeLong(s.world().seed());name(out,s.world().dimension());name(out,s.world().rules());
            name(out,s.sourceStage());name(out,s.sourceVersion());out.writeLong(s.iteration());out.writeBoolean(s.declaredClosed());
            out.writeInt(s.cells().size());
            for(Cell c:s.cells()){
                CellKey k=c.key();out.writeLong(k.x0());out.writeLong(k.z0());out.writeLong(k.x1());out.writeLong(k.z1());
                out.writeLong(c.ownerX());out.writeLong(c.ownerZ());
                name(out,c.domain().name());name(out,c.stock().name());
                out.writeLong(Double.doubleToLongBits(c.worldZ()));out.writeLong(Double.doubleToLongBits(c.thickness()));
                if(c.exactMobileVolume()!=null){decimal(out,c.exactBedrockVolume());decimal(out,c.exactMobileVolume());}
                if(bytes.size()>MAX_BYTES-DIGEST_BYTES)throw new IOException("checkpoint byte budget");
            }
            byte[] payload=bytes.toByteArray();out.write(digest(payload));
        }
        if(bytes.size()>MAX_BYTES)throw new IOException("checkpoint byte budget");
        return bytes.toByteArray();
    }
    public static Snapshot decode(byte[] input) throws IOException {
        Objects.requireNonNull(input);
        if(input.length<DIGEST_BYTES+8||input.length>MAX_BYTES)throw new IOException("checkpoint byte budget");
        int end=input.length-DIGEST_BYTES;
        MessageDigest hash=sha();hash.update(input,0,end);
        if(!MessageDigest.isEqual(hash.digest(),Arrays.copyOfRange(input,end,input.length)))throw new IOException("checkpoint digest mismatch");
        try(DataInputStream in=new DataInputStream(new ByteArrayInputStream(input,0,end))){
            if(in.readInt()!=MAGIC||in.readInt()!=VERSION)throw new IOException("checkpoint format/version");
            WorldKey world=new WorldKey(name(in),in.readLong(),name(in),name(in));
            String stage=name(in),version=name(in);long iteration=in.readLong();
            int closed=in.readUnsignedByte();if(closed>1)throw new IOException("invalid closure encoding");
            int count=in.readInt();if(count<0||count>MAX_CELLS)throw new IOException("checkpoint cell budget");
            ArrayList<Cell> cells=new ArrayList<>(count);CellKey prior=null;
            for(int i=0;i<count;i++){
                CellKey key=new CellKey(in.readLong(),in.readLong(),in.readLong(),in.readLong());
                if(prior!=null&&prior.compareTo(key)>=0)throw new IOException("checkpoint key ordering/duplicate");prior=key;
                long x=in.readLong(),z=in.readLong();
                Domain domain=Domain.valueOf(name(in));Stock stock=Stock.valueOf(name(in));
                double y=Double.longBitsToDouble(in.readLong()),h=Double.longBitsToDouble(in.readLong());
                BigDecimal b=null,v=null;
                if(stock!=Stock.UNKNOWN_STOCK&&stock!=Stock.PROVISIONAL_UNSETTLED){b=decimal(in);v=decimal(in);}
                cells.add(Cell.restored(world,key,x,z,domain,stock,y,h,b,v));
            }
            if(in.read()!=-1)throw new IOException("checkpoint trailing payload");
            Snapshot restored=new Snapshot(world,stage,version,iteration,closed==1,cells);
            // Strict canonical format (including modified UTF and NaN encoding).
            if(!Arrays.equals(input,encode(restored)))throw new IOException("noncanonical checkpoint encoding");
            return restored;
        }catch(IllegalArgumentException|ArithmeticException e){throw new IOException("invalid checkpoint authority",e);}
    }
    private static void name(DataOutputStream out,String s)throws IOException{
        validName(s);out.writeUTF(s);
    }
    private static String name(DataInputStream in)throws IOException{
        String s=in.readUTF();validName(s);return s;
    }
    private static void validName(String s)throws IOException{
        if(s==null||s.isBlank()||s.length()>MAX_NAME)throw new IOException("checkpoint metadata budget");
        for(int i=0;i<s.length();i++){
            char c=s.charAt(i);
            if(Character.isHighSurrogate(c)){if(++i>=s.length()||!Character.isLowSurrogate(s.charAt(i)))throw new IOException("invalid metadata surrogate");}
            else if(Character.isLowSurrogate(c)||Character.isISOControl(c))throw new IOException("invalid metadata character");
        }
    }
    private static void decimal(DataOutputStream out,BigDecimal d)throws IOException{
        validDecimal(d);out.writeUTF(d.toString());
    }
    private static BigDecimal decimal(DataInputStream in)throws IOException{
        String s=in.readUTF();
        if(s.length()>MAX_DECIMAL)throw new IOException("exact coefficient byte budget");
        BigDecimal d=new BigDecimal(s);validDecimal(d);
        if(!d.toString().equals(s))throw new IOException("noncanonical exact coefficient");
        return d;
    }
    private static void validDecimal(BigDecimal d)throws IOException{
        if(d==null||d.scale()>MAX_SCALE||d.scale()<-326||d.unscaledValue().bitLength()>MAX_BITS
                ||d.toString().length()>MAX_DECIMAL||d.abs().compareTo(MAX_MAGNITUDE)>0
                ||!d.equals(d.signum()==0?BigDecimal.ZERO:d.stripTrailingZeros()))
            throw new IOException("exact authority precision/magnitude budget");
        // Every original binary64 and integer-area product, and every
        // accepted binary64 volume addition is dyadic. Reject decimal impostors.
        if(d.scale()>0&&d.unscaledValue().remainder(BigInteger.valueOf(5).pow(d.scale())).signum()!=0)
            throw new IOException("non-dyadic exact authority");
    }
    private static MessageDigest sha(){try{return MessageDigest.getInstance("SHA-256");}catch(NoSuchAlgorithmException e){throw new AssertionError(e);}}
    private static byte[] digest(byte[] p){return sha().digest(p);}
}

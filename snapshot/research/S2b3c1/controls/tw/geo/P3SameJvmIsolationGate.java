package tw.geo;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.concurrent.*;
/** Real full geography and report isolation, no System.setOut, no fake fixtures. */
public final class P3SameJvmIsolationGate {
    static final String TAG="a38bf96c3d6fcbe770afd2a5beb9e5a9c07fb99a65cbd85f15c117e12b5c59e7";
    static final String WIND="fdd37173bd319c23596b94b872cebae6b98165faa800c22c8fae4ae4b6d46e08";
    static byte[] run(boolean tag,String order,String fixture)throws Exception{
        var b=new ByteArrayOutputStream();
        try(var out=new PrintStream(b,true,StandardCharsets.UTF_8)){
            if(tag) GoldVaporTagProbe.runOnce(new String[]{order},out);
            else GoldMarineWindFunnelProbe.runOnce(new String[]{fixture,order},out);
        }
        return b.toByteArray();
    }
    static void check(String name,byte[] b,String expected)throws Exception{
        String got=HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(b));
        if(!expected.equals(got))throw new AssertionError(name+" output "+got+" expected "+expected);
        System.out.println("PASS "+name+" bytes="+b.length+" SHA256="+got);
    }
    static void parallel(String name,String fixture,boolean secondTag)throws Exception{
        var start=new CountDownLatch(1);
        try(var pool=Executors.newFixedThreadPool(2)){
            Future<byte[]> a=pool.submit(()->{ start.await();return run(true,"forward",fixture);});
            Future<byte[]> b=pool.submit(()->{ start.await();return run(secondTag,"reverse",fixture);});
            start.countDown();check(name+"-forward",a.get(),TAG);check(name+"-reverse",b.get(),secondTag?TAG:WIND);
        }
    }
    public static void main(String[] args)throws Exception{
        if(args.length!=1)throw new IllegalArgumentException("old overlap fixture");
        String f=args[0];
        check("serial-tag-forward",run(true,"forward",f),TAG);
        check("serial-tag-reverse",run(true,"reverse",f),TAG);
        check("serial-wind-after-tags",run(false,"forward",f),WIND);
        check("serial-wind-repeat",run(false,"reverse",f),WIND);
        parallel("concurrent-tag-1",f,true);
        parallel("concurrent-tag-2",f,true);
        parallel("mixed-tag-wind",f,false);
        System.out.println("P3_RUN_LOCAL_OUTPUT_AND_COUNTERS_PASS serial=4 concurrent=6 full_real_invocations=10");
    }
}

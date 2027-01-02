package tw.style.experiment;

import java.lang.management.ManagementFactory;
import java.util.*;
import tw.surface.InitialSurfaceH0;
import static tw.surface.SurfaceContract.*;
import static tw.style.experiment.StyleConfigExperiment.*;

/** One bounded golden-seed research A/B descriptive sample, not a server benchmark. */
public final class StyleConfigPerformanceProbe {
    private static final long GOLD=6542668978087074185L;
    public static void main(String[] args){
        if(args.length!=0)throw new IllegalArgumentException("no args");
        var legacy=legacyProfile(GOLD);
        var resolved=resolveTest("STYLE/1\nmode=MIXED_INSPIRED\nprimary=test:diagnostic_h0@1\n");
        var styled=resolved.bindProfile(legacy);
        var maps=List.of(legacyMapping(legacy),resolved.mapping(legacy));
        var profiles=List.of(legacy,styled);
        List<Column> points=new ArrayList<>();
        for(int z=-8200;z<=-8184;z++)for(int x=20472;x<=20488;x++)points.add(new Column(x,z));
        var bean=ManagementFactory.getThreadMXBean();
        var alloc=bean instanceof com.sun.management.ThreadMXBean b&&b.isThreadAllocatedMemorySupported()&&
                b.isThreadAllocatedMemoryEnabled()?b:null;
        long tid=Thread.currentThread().threadId();
        for(int i=0;i<2;i++){
            var profile=profiles.get(i);var m=maps.get(i);
            long allocationStart=alloc==null?-1:alloc.getThreadAllocatedBytes(tid);
            long cpuStart=bean.isCurrentThreadCpuTimeSupported()&&bean.isThreadCpuTimeEnabled()?bean.getCurrentThreadCpuTime():-1;
            long wallStart=System.nanoTime(),sum=0;
            for(var p:samplePriors(profile,points)){
                var h=InitialSurfaceH0.generate(m,m.revision(),p.column(),p);
                if(h.bed().solidTopY().isEmpty())throw new AssertionError("actual sample missing");
                sum^=Double.doubleToRawLongBits(h.bed().solidTopY().orElseThrow());
            }
            long wall=System.nanoTime()-wallStart;
            long cpu=cpuStart<0?-1:bean.getCurrentThreadCpuTime()-cpuStart;
            long bytes=allocationStart<0?-1:alloc.getThreadAllocatedBytes(tid)-allocationStart;
            System.out.println((i==0?"LEGACY_FIRST":"CANDIDATE_SECOND")+"\tseed="+GOLD+"\tcolumns="+points.size()+
                    "\twall_ns="+wall+"\tthread_cpu_ns="+cpu+"\tthread_allocated_bytes="+bytes+"\tchecksum="+Long.toHexString(sum));
        }
        System.out.println("ONE_PAIRED_SAMPLE_ONLY_ORDER_AND_JIT_CONFOUNDING_NO_PERFORMANCE_CONCLUSION");
    }
}

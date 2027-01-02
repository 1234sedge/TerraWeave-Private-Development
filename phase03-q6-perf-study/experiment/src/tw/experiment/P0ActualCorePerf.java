package tw.experiment;

import java.util.*;
import java.nio.file.*;
import java.lang.management.*;
import java.security.MessageDigest;
import java.time.*;
import jdk.jfr.*;
import jdk.jfr.consumer.*;
import tw.core.WorldKey;
import tw.geo.TectonicContext;
import tw.geo.MacroGrid4;
import tw.surface.InitialSurfaceH0;
import static tw.surface.SurfaceContract.*;

/** Single-run pure Java research measurement, not Minecraft or server TPS.
 * No new geographic algorithm, caching policy, or production hook. */
public final class P0ActualCorePerf {
    static final long GOLD=6542668978087074185L;
    static final String I2_SHA="a1cee49e7a647af97fc4b99f41e652b3038abb870874964f9b0b04fcdf020208";
    static final String[] ORDERS={"ABC","BCA","CAB","ACB"};
    static final int WARM=32;
    static final long MAIN_ID=Thread.currentThread().threadId();
    static final ThreadMXBean TM=ManagementFactory.getThreadMXBean();
    static final com.sun.management.ThreadMXBean ALLOC=TM instanceof com.sun.management.ThreadMXBean a?a:null;
    static int checks;
    static void ck(boolean b,String why){if(!b)throw new AssertionError(why);checks++;}
    record Chunk(int x,int z){}
    static final List<Chunk> CHUNKS=List.of(new Chunk(511,-705),new Chunk(512,-705),new Chunk(511,-704),new Chunk(512,-704));
    record Read(InitialSurfaceH0.Sample sample,WholeBlocks blocks){}
    record Timed(Chunk chunk,char arm,int order,long wall,long cpu,long alloc,long setup,long close,List<Read> results,long[] perColumn){}
    @Name("tw.research.ArmChunk") @Label("P0 timed arm/chunk")
    static final class ArmChunk extends Event {
        @Label("Arm") public String arm;
        @Label("Chunk index") public int index;
        @Label("ChunkX") public int chunkX;
        @Label("ChunkZ") public int chunkZ;
        @Label("Order slot") public int order;
    }
    static long cpu(){return TM.isCurrentThreadCpuTimeSupported()&&TM.isThreadCpuTimeEnabled()?TM.getCurrentThreadCpuTime():-1;}
    static long allocated(){return ALLOC!=null&&ALLOC.isThreadAllocatedMemorySupported()&&ALLOC.isThreadAllocatedMemoryEnabled()?ALLOC.getThreadAllocatedBytes(MAIN_ID):-1;}
    static long delta(long a,long b){return a<0||b<a?-1:b-a;}
    static List<Column> columns(Chunk q){
        var c=new ArrayList<Column>(256);
        for(int z=0;z<16;z++)for(int x=0;x<16;x++)c.add(new Column(q.x*16+x,q.z*16+z));
        return List.copyOf(c);
    }
    static InitialSurfaceH0.Mapping mapping(){
        return new InitialSurfaceH0.Mapping(new VerticalProfile(new WorldKey("09-public-macro-map",GOLD,"overworld","reference"),"S1a-test-overworld-v1",-64,320,63),0,160,64,304);
    }
    static Read evaluate(InitialSurfaceH0.Mapping m,MacroPrior p){
        var c=p.column();var r=m.revision();var s=InitialSurfaceH0.generate(m,r,c,p);
        return new Read(s,discretize(r,c,s.bed(),s.water()).orElseThrow());
    }
    static Read evaluate(InitialSurfaceH0.Mapping m,Column c,MacroGrid4.Sample s){
        return evaluate(m,new MacroPrior(m.revision().profile(),c,s));
    }
    // No validation, file access, stdout or profiling bookkeeping in the
    // measured body. A/B additionally take real per-column wall samples;
    // C is a bulk original API so no fictitious per-column percentile.
    static Timed run(InitialSurfaceH0.Mapping m,TectonicContext context,Chunk q,List<Column> cols,char arm,int chunkIndex,int order,boolean measure){
        var results=new ArrayList<Read>(cols.size());long[] lat=arm=='C'?new long[0]:new long[cols.size()];
        ArmChunk event=null;
        if(measure){event=new ArmChunk();event.arm=String.valueOf(arm);event.index=chunkIndex;event.chunkX=q.x;event.chunkZ=q.z;event.order=order;event.begin();}
        long startCpu=cpu(),startAlloc=allocated(),start=System.nanoTime();
        long open=0,close=0;
        switch(arm){
            case 'A' -> {
                for(int i=0;i<cols.size();i++){
                    var c=cols.get(i);long t=System.nanoTime();
                    var got=evaluate(m,c,context.macroHeight(c.point()));results.add(got);
                    lat[i]=System.nanoTime()-t;
                }
            }
            case 'B' -> {
                long begin=System.nanoTime();var session=context.openSession();open=System.nanoTime()-begin;
                try{
                    for(int i=0;i<cols.size();i++){
                        var c=cols.get(i);long t=System.nanoTime();
                        var got=evaluate(m,c,session.macroHeight(c.point()));results.add(got);
                        lat[i]=System.nanoTime()-t;
                    }
                }finally{long end=System.nanoTime();session.close();close=System.nanoTime()-end;}
            }
            case 'C' -> {
                // Entire batch's real public API owns its scratch and result list.
                // Preserve all original receipt and H0 validation operations.
                for(var p:samplePriors(m.revision().profile(),cols))results.add(evaluate(m,p));
            }
            default -> throw new IllegalArgumentException("arm");
        }
        long wall=System.nanoTime()-start,endAlloc=allocated(),endCpu=cpu();
        if(event!=null){event.end();event.commit();}
        return new Timed(q,arm,order,wall,delta(startCpu,endCpu),delta(startAlloc,endAlloc),open,close,List.copyOf(results),lat);
    }
    static String key(Column c){return c.x()+"/"+c.z();}
    static Map<String,Map<String,String>> readFixture(Path p)throws Exception{
        ck(HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(Files.readAllBytes(p))).equals(I2_SHA),"frozen I2 bytes");
        var rows=Files.readAllLines(p);var fields=rows.getFirst().split("\t",-1);
        var f=new HashMap<String,Map<String,String>>();
        for(var line:rows.subList(1,rows.size())){
            var v=line.split("\t",-1);var m=new HashMap<String,String>();for(int j=0;j<fields.length;j++)m.put(fields[j],v[j]);
            if(!m.get("seed").equals(Long.toString(GOLD))||!m.get("rules").equals("reference"))continue;
            ck(f.put(m.get("absoluteX")+"/"+m.get("absoluteZ"),Map.copyOf(m))==null,"unique fixed row");
        }
        ck(f.size()==1024,"fixed single seed reference only");
        return f;
    }
    static String y(OptionalDouble d){return d.isPresent()?Double.toHexString(d.getAsDouble()):"NA";}
    static String n(OptionalInt d){return d.isPresent()?Integer.toString(d.getAsInt()):"NA";}
    static void verify(Read a,Read b,Read c,Map<String,Map<String,String>> f,InitialSurfaceH0.Mapping m){
        var x=a.sample();var z=b.sample();var t=c.sample();var r=m.revision();
        ck(x.prior().equals(z.prior())&&x.prior().equals(t.prior())&&x.bed().equals(z.bed())&&x.bed().equals(t.bed())&&x.water().equals(z.water())&&x.water().equals(t.water()),"all actual stage receipts equal");
        ck(x.status()==z.status()&&x.status()==t.status()&&x.status()==InitialSurfaceH0.Status.RESOLVED_H0&&x.bed().revision().equals(r)&&x.water().revision().equals(r),"H0 resolved and exact revision");
        ck(x.water().state()==WaterState.UNKNOWN&&x.water().waterHeadY().isEmpty(),"actual water unknown");
        ck(a.blocks().firstAirAboveSolidY()==b.blocks().firstAirAboveSolidY()&&a.blocks().firstAirAboveSolidY()==c.blocks().firstAirAboveSolidY()&&a.blocks().highestSolidBlockY().equals(b.blocks().highestSolidBlockY())&&a.blocks().highestSolidBlockY().equals(c.blocks().highestSolidBlockY()),"original whole-block boundaries equal");
        for(var w:List.of(a.blocks(),b.blocks(),c.blocks()))ck(w.waterBlockCount().isEmpty()&&w.highestWaterBlockY().isEmpty()&&w.continuousWaterDepth().isEmpty(),"no actual water");
        var row=f.get(key(x.bed().column()));ck(row!=null,"existing fixed I2 row");
        ck(row.get("macroYHex").equals(y(x.prior().macroY()))&&row.get("H0YHex").equals(y(x.bed().solidTopY()))&&row.get("macroMode").equals(x.prior().source().mode().name())&&row.get("firstFreeSolidBoundary").equals(Integer.toString(a.blocks().firstAirAboveSolidY()))&&row.get("highestSolidCandidate").equals(n(a.blocks().highestSolidBlockY())),"I2 exact raw output");
        ck(row.get("identity").equals(r.profile().world().identity())&&row.get("dimension").equals(r.profile().world().dimension())&&row.get("profileVersion").equals(r.profile().version())&&row.get("producerVersion").equals(r.producerVersion())&&row.get("epoch").equals(Long.toString(r.epoch()))&&row.get("actualWater").equals("UNKNOWN"),"I2 exact identity");
    }
    static byte[] outputRows(List<Timed> runs,char arm){
        var out=new StringBuilder("identity\tseed\tdimension\trules\tprofile\tminY\tmaxYExclusive\tseaReferenceY\tproducerVersion\tepoch\tx\tz\tmacroStage\tmacroVersion\tmacroMode\tmacroHex\tH0Stage\tH0Status\tH0Hex\tfirstFreeSolid\thighestSolid\tactualWater\twaterHead\twaterCount\n");
        for(var t:runs)if(t.arm==arm)for(var rd:t.results){
            var h=rd.sample();var b=rd.blocks();var p=h.bed().revision().profile();var w=p.world();var r=h.bed().revision();var c=h.bed().column();var macro=h.prior().source();
            out.append(String.join("\t",w.identity(),Long.toString(w.seed()),w.dimension(),w.rules(),p.version(),Integer.toString(p.minBlockY()),Integer.toString(p.maxBlockYExclusive()),Integer.toString(p.seaSurfaceY()),r.producerVersion(),Long.toString(r.epoch()),Integer.toString(c.x()),Integer.toString(c.z()),macro.sourceStage(),macro.sourceVersion(),macro.mode().name(),y(h.prior().macroY()),h.stage(),h.status().name(),y(h.bed().solidTopY()),Integer.toString(b.firstAirAboveSolidY()),n(b.highestSolidBlockY()),h.water().state().name(),y(h.water().waterHeadY()),n(b.waterBlockCount()))).append('\n');
        }
        return out.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8);
    }
    static void receiptProof(List<Timed> runs,Path dir)throws Exception{
        var a=outputRows(runs,'A');
        for(char arm:"ABC".toCharArray()){
            var b=outputRows(runs,arm);
            ck(Arrays.equals(a,b),"actual canonical readback byte equality");
            System.out.println("READBACK "+arm+" SHA256="+HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(b)));
        }
        Files.write(dir.resolve("actual-readback.tsv"),a);
    }
    static long quantile(long[] x,double p){
        long[] a=x.clone();Arrays.sort(a);return a[(int)Math.ceil(a.length*p)-1];
    }
    static String metric(long x){return x<0?"NA":Long.toString(x);}
    static long sum(long[] a){long t=0;for(long x:a){if(x<0)return -1;t=Math.addExact(t,x);}return t;}
    static void summarize(List<Timed> runs,Path dir)throws Exception{
        var chunk=new StringBuilder("chunkX\tchunkZ\tarm\torderSlot\tcolumns\twallNs\tthreadCpuNs\tthreadAllocatedBytes\tsessionSetupNs\tsessionCloseNs\n");
        var col=new StringBuilder("chunkX\tchunkZ\tarm\tindex\tabsoluteX\tabsoluteZ\twallNs\n");
        for(var t:runs){
            chunk.append(t.chunk.x).append('\t').append(t.chunk.z).append('\t').append(t.arm).append('\t').append(t.order).append('\t').append(t.results.size()).append('\t').append(t.wall).append('\t').append(metric(t.cpu)).append('\t').append(metric(t.alloc)).append('\t').append(t.setup).append('\t').append(t.close).append('\n');
            for(int j=0;j<t.perColumn.length;j++){
                var c=t.results.get(j).sample().bed().column();
                col.append(t.chunk.x).append('\t').append(t.chunk.z).append('\t').append(t.arm).append('\t').append(j).append('\t').append(c.x()).append('\t').append(c.z()).append('\t').append(t.perColumn[j]).append('\n');
            }
        }
        Files.writeString(dir.resolve("chunk-timing.tsv"),chunk);Files.writeString(dir.resolve("column-timing.tsv"),col);
        for(char arm:"ABC".toCharArray()){
            var rr=runs.stream().filter(t->t.arm==arm).toList();
            var wall=rr.stream().mapToLong(Timed::wall).toArray();var cpu=rr.stream().mapToLong(Timed::cpu).toArray();var alloc=rr.stream().mapToLong(Timed::alloc).toArray();
            var per=rr.stream().flatMapToLong(t->Arrays.stream(t.perColumn)).toArray();
            System.out.printf(Locale.ROOT,"ARM %c chunks=%d cols=%d chunkP50_ns=%d chunkP95_ns=%d chunkP99_ns=%d totalWall_ns=%d totalThreadCPU_ns=%s totalThreadAllocated_bytes=%s%n",arm,rr.size(),rr.stream().mapToInt(t->t.results.size()).sum(),quantile(wall,.50),quantile(wall,.95),quantile(wall,.99),sum(wall),metric(sum(cpu)),metric(sum(alloc)));
            if(per.length>0)System.out.printf(Locale.ROOT,"COLUMN %c samples=%d p50_ns=%d p95_ns=%d p99_ns=%d%n",arm,per.length,quantile(per,.50),quantile(per,.95),quantile(per,.99));
            else System.out.println("COLUMN C NA bulk real batch");
        }
    }
    record Span(String arm,Instant begin,Instant end){}
    static String top(RecordedEvent e){
        var st=e.getStackTrace();if(st==null||st.getFrames().isEmpty())return "NO_STACK";
        var m=st.getFrames().getFirst().getMethod();
        return m.getType().getName()+"."+m.getName();
    }
    static String arm(List<Span> spans,Instant t){
        for(var s:spans)if(!t.isBefore(s.begin)&&t.isBefore(s.end))return s.arm;
        return "OUTSIDE_ARM";
    }
    static void profile(Path jfr,Path out)throws Exception{
        var spans=new ArrayList<Span>();
        try(var f=new RecordingFile(jfr)){while(f.hasMoreEvents()){
            var e=f.readEvent();if(e.getEventType().getName().equals("tw.research.ArmChunk"))spans.add(new Span(e.getString("arm"),e.getStartTime(),e.getEndTime()));
        }}
        var counts=new TreeMap<String,Long>();long gcCount=0,gcMillis=0;
        try(var f=new RecordingFile(jfr)){while(f.hasMoreEvents()){
            var e=f.readEvent();String name=e.getEventType().getName();
            if(name.equals("jdk.GarbageCollection")){gcCount++;gcMillis+=e.getDuration().toMillis();}
            if(!name.equals("jdk.ExecutionSample")&&!name.equals("jdk.ObjectAllocationSample"))continue;
            RecordedThread thread=e.getThread(name.equals("jdk.ExecutionSample")?"sampledThread":"eventThread");
            if(thread==null||thread.getJavaThreadId()!=MAIN_ID)continue;
            counts.merge(arm(spans,e.getStartTime())+"\t"+name+"\t"+top(e),1L,Long::sum);
        }}
        var text=new StringBuilder("arm\tevent\ttopFrame\tsampleCount\n");
        counts.forEach((k,v)->text.append(k).append('\t').append(v).append('\n'));
        Files.writeString(out,text);
        System.out.printf(Locale.ROOT,"JFR measurementSpans=%d uniqueSampleGroups=%d mainThreadSamples=%d recordingGlobalGC=%d gcDurationMsTruncated=%d%n",spans.size(),counts.size(),counts.values().stream().mapToLong(Long::longValue).sum(),gcCount,gcMillis);
    }
    public static void main(String[] args)throws Exception{
        if(args.length!=2)throw new IllegalArgumentException("I2 exact TSV output directory");
        Path dir=Path.of(args[1]);Files.createDirectory(dir);
        var f=readFixture(Path.of(args[0]));var m=mapping();var context=new TectonicContext(m.revision().profile().world());
        if(TM.isCurrentThreadCpuTimeSupported()&&!TM.isThreadCpuTimeEnabled())TM.setThreadCpuTimeEnabled(true);
        if(ALLOC!=null&&ALLOC.isThreadAllocatedMemorySupported()&&!ALLOC.isThreadAllocatedMemoryEnabled())ALLOC.setThreadAllocatedMemoryEnabled(true);
        System.out.println("ENV java="+Runtime.version()+" activeProcessors="+Runtime.getRuntime().availableProcessors()+" maxHeapBytes="+Runtime.getRuntime().maxMemory()+" threadCPU="+(cpu()>=0)+" threadAllocation="+(allocated()>=0)+" mainThread="+MAIN_ID+" quantile=nearest-rank");
        // One fixed, excluded warm-up, same 32 existing first chunk columns.
        var warm=columns(CHUNKS.getFirst()).subList(0,WARM);
        for(char a:"ABC".toCharArray()){var t=run(m,context,CHUNKS.getFirst(),warm,a,0,0,false);ck(t.results.size()==WARM,"warmup coverage");}
        System.out.println("WARMUP "+WARM+" perArm excluded");
        Recording recording=null;
        try{
            if(FlightRecorder.isAvailable()){
                FlightRecorder.register(ArmChunk.class);
                recording=new Recording(Configuration.getConfiguration("profile"));
                recording.setName("TW-P0-single-measurement");
                recording.setMaxSize(32L*1024*1024);
                recording.enable("tw.research.ArmChunk").withoutThreshold();
                recording.enable("jdk.ExecutionSample").withPeriod(Duration.ofMillis(20));
                recording.enable("jdk.ObjectAllocationSample");
                recording.start();
            }
        }catch(java.io.IOException|IllegalStateException|SecurityException e){
            System.out.println("JFR_UNAVAILABLE "+e.getClass().getSimpleName()+":"+e.getMessage());
            if(recording!=null)recording.close();recording=null;
        }
        var runs=new ArrayList<Timed>();
        try{
            for(int i=0;i<CHUNKS.size();i++){
                var q=CHUNKS.get(i);var cols=columns(q);var order=ORDERS[i];
                for(int j=0;j<order.length();j++)runs.add(run(m,context,q,cols,order.charAt(j),i,j,true));
            }
        }finally{
            if(recording!=null){
                recording.stop();recording.dump(dir.resolve("measurement.jfr"));recording.close();
            }
        }
        // Correctness gates and file output outside measured JFR segment.
        for(int i=0;i<CHUNKS.size();i++){
            var q=CHUNKS.get(i);var r=runs.stream().filter(t->t.chunk.equals(q)).toList();
            var a=r.stream().filter(t->t.arm=='A').findFirst().orElseThrow();
            var b=r.stream().filter(t->t.arm=='B').findFirst().orElseThrow();
            var c=r.stream().filter(t->t.arm=='C').findFirst().orElseThrow();
            ck(a.results.size()==256&&b.results.size()==256&&c.results.size()==256,"complete measured chunk");
            for(int j=0;j<256;j++)verify(a.results.get(j),b.results.get(j),c.results.get(j),f,m);
        }
        receiptProof(runs,dir);
        summarize(runs,dir);
        if(Files.isRegularFile(dir.resolve("measurement.jfr")))profile(dir.resolve("measurement.jfr"),dir.resolve("jfr-hotspots.tsv"));
        else System.out.println("JFR_UNVERIFIED");
        System.out.println("PASS_EQUALITY actualColumns=1024 perArm measuredArms=3 checks="+checks+" NO_MINECRAFT_PERFORMANCE");
    }
}

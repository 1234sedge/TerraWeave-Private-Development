package tw.experiment;

import java.util.*;
import java.util.concurrent.*;
import java.nio.file.*;
import tw.core.WorldKey;
import tw.core.HillResearchRule;
import tw.geo.AirReferenceScope;
import tw.geo.TectonicContext;
import tw.geo.MacroGrid4;
import tw.surface.InitialSurfaceH0;
import static tw.surface.SurfaceContract.*;

/** Pure-Java finite read-only chunk contract oracle. No actual MC heightmap
 * type, block placement, chunk lifecycle, materials or additional algorithm. */
public final class I2ChunkBoundaryActualGate {
    static final long GOLD=6542668978087074185L;
    static int checks,invalid;
    static void ck(boolean b,String why){if(!b)throw new AssertionError(why);checks++;}
    static void bad(Runnable r){try{r.run();}catch(IllegalArgumentException e){invalid++;return;}throw new AssertionError("expected rejection");}
    static void wrongState(Runnable r){try{r.run();}catch(IllegalStateException e){invalid++;return;}throw new AssertionError("expected state rejection");}
    static final String PROFILE="S1a-test-overworld-v1";
    record Chunk(int x,int z){}
    static InitialSurfaceH0.Mapping mapping(long seed,boolean style,long epoch,int min,String profile){
        var k=new WorldKey("09-public-macro-map",seed,"overworld","reference");
        if(style)k=HillResearchRule.candidateWorld(k);
        return new InitialSurfaceH0.Mapping(new VerticalProfile(k,profile,min,320,63),epoch,160,64,304);
    }
    // Address oracle only: Euclidean physical blocks, no local noise or
    // alternate geographical grid. Use exact multiplication, then real Column.
    static Column absolute(Chunk q,int lx,int lz){
        if(q==null||lx<0||lx>=16||lz<0||lz>=16)throw new IllegalArgumentException("invalid local chunk coordinate");
        // Existing ChunkSupportBudget requires complete legal 16x16
        // rectangle within public research coordinates, even for one row.
        long x=16L*q.x,z=16L*q.z;
        long bound=(long)TectonicContext.MAX_ABSOLUTE_WORLD_COORDINATE;
        if(x< -bound||z< -bound||x+15>bound||z+15>bound)
            throw new IllegalArgumentException("complete chunk outside public research coordinates");
        return new Column(Math.toIntExact(x+lx),Math.toIntExact(z+lz));
    }
    static List<Column> columns(Chunk q){
        var out=new ArrayList<Column>(256);for(int lz=0;lz<16;lz++)for(int lx=0;lx<16;lx++)out.add(absolute(q,lx,lz));
        return List.copyOf(out);
    }
    static List<Chunk> chunks(int x,int z){return List.of(new Chunk(x,z),new Chunk(x+1,z),new Chunk(x,z+1),new Chunk(x+1,z+1));}
    static void same(InitialSurfaceH0.Sample a,InitialSurfaceH0.Sample b){
        ck(a.status()==b.status()&&a.stage().equals(b.stage())&&a.prior().equals(b.prior())&&a.bed().equals(b.bed())&&a.water().equals(b.water()),"actual sample equality across order/cache");
    }
    static Map<Column,InitialSurfaceH0.Sample> independent(InitialSurfaceH0.Mapping m,List<Column> c){
        var scope=AirReferenceScope.sample(m,c);var out=new HashMap<Column,InitialSurfaceH0.Sample>();for(var col:c)out.put(col,scope.sampleAt(col));return out;
    }
    static String y(OptionalDouble x){return x.isPresent()?Double.toHexString(x.orElseThrow()):"NA";}
    static String i(OptionalInt x){return x.isPresent()?Integer.toString(x.orElseThrow()):"NA";}
    static void row(StringBuilder out,Chunk chunk,int lx,int lz,InitialSurfaceH0.Sample s,CandidateRevision rev){
        var c=absolute(chunk,lx,lz);var p=rev.profile();var w=p.world();
        ck(Math.floorDiv(c.x(),16)==chunk.x&&Math.floorMod(c.x(),16)==lx&&Math.floorDiv(c.z(),16)==chunk.z&&Math.floorMod(c.z(),16)==lz,"signed Euclidean round trip");
        ck(s.bed().column().equals(c)&&s.water().column().equals(c)&&s.prior().column().equals(c)&&s.bed().revision().equals(rev)&&s.water().revision().equals(rev)&&s.prior().profile().equals(p)&&s.prior().source().world().equals(w),"actual complete source identity");
        ck(s.prior().source().position().equals(c.point())&&TectonicContext.modelCoordinate(c.x())==2.0*c.x()&&TectonicContext.modelCoordinate(c.z())==2.0*c.z(),"absolute prior point and actual existing scale");
        ck(s.status()==InitialSurfaceH0.Status.RESOLVED_H0&&s.water().state()==WaterState.UNKNOWN&&s.water().waterHeadY().isEmpty(),"actual H0 resolved; no water authority");
        var a=discretize(rev,c,s.bed(),s.water()).orElseThrow();
        ck(a.bed()==s.bed()&&a.water()==s.water()&&a.waterBlockCount().isEmpty()&&a.quantizedWaterBoundaryY().isEmpty()&&a.highestWaterBlockY().isEmpty()&&a.continuousWaterDepth().isEmpty(),"actual original discretize preserves unknown water");
        double raw=s.bed().solidTopY().orElseThrow();
        int ceil=(int)Math.ceil(raw); // oracle for existing conversion, not a replacement
        ck(a.firstAirAboveSolidY()==ceil&&a.highestSolidBlockY().equals(ceil==p.minBlockY()?OptionalInt.empty():OptionalInt.of(ceil-1)),"pure solid geometric boundary not actual MC heightmap");
        out.append(String.join("\t",w.identity(),Long.toString(w.seed()),w.dimension(),w.rules(),p.version(),Integer.toString(p.minBlockY()),Integer.toString(p.maxBlockYExclusive()),Integer.toString(p.seaSurfaceY()),rev.producerVersion(),Long.toString(rev.epoch()),Integer.toString(chunk.x),Integer.toString(chunk.z),Integer.toString(lx),Integer.toString(lz),Integer.toString(c.x()),Integer.toString(c.z()),s.prior().source().sourceStage(),s.prior().source().sourceVersion(),s.prior().source().mode().name(),y(s.prior().macroY()),s.stage(),s.status().name(),y(s.bed().solidTopY()),Integer.toString(a.firstAirAboveSolidY()),i(a.highestSolidBlockY()),s.water().state().name(),y(s.water().waterHeadY()),i(a.waterBlockCount()),i(a.highestWaterBlockY()),"UNKNOWN","UNVERIFIED","HOLD")).append('\n');
    }
    static AirReferenceScope window(InitialSurfaceH0.Mapping m,List<Chunk> cs,boolean reverse,StringBuilder out)throws Exception{
        var all=new ArrayList<Column>();for(var q:cs)all.addAll(columns(q));
        ck(all.size()==1024&&new HashSet<>(all).size()==1024,"complete adjacent four chunks no duplicate/missing");
        var h=AirReferenceScope.sample(m,reverse?all.reversed():all);
        ck(h.columns().equals(new HashSet<>(all))&&h.revision().equals(m.revision()),"exact bounded registered footprint");
        // Independently cold-start each chunk, reverse order between chunks.
        for(var q:reverse?cs:cs.reversed()){
            var c=columns(q);var cold=independent(m,reverse?c:c.reversed());
            for(var col:c)same(h.sampleAt(col),cold.get(col));
        }
        // The actual owner-bound session shares bounded old scratch/memo
        // across neighboring chunks, then returns through all chosen columns.
        // Not an introduced cache, not a server threading simulation.
        var context=new TectonicContext(m.revision().profile().world());
        try(var warm=context.openSession()){
            for(var list:List.of(reverse?all.reversed():all,reverse?all:all.reversed()))for(var col:list){
                var src=warm.macroHeight(col.point());
                var a=InitialSurfaceH0.generate(m,m.revision(),col,new MacroPrior(m.revision().profile(),col,src));
                same(h.sampleAt(col),a);
            }
        }
        // Independent owner per thread, disjoint fixed chunks and exact
        // bounded results, no simultaneous use of one mutable scratch.
        var pool=Executors.newFixedThreadPool(2);
        try{
            var tasks=new ArrayList<Future<Map<Column,InitialSurfaceH0.Sample>>>();
            for(var q:cs)tasks.add(pool.submit(()->independent(m,columns(q).reversed())));
            for(var f:tasks)for(var e:f.get(60,TimeUnit.SECONDS).entrySet())same(h.sampleAt(e.getKey()),e.getValue());
            try(var s=context.openSession()){
                var f=pool.submit(()->{try{s.macroHeight(all.getFirst().point());return false;}catch(IllegalStateException expected){return true;}});
                ck(f.get(15,TimeUnit.SECONDS),"foreign thread scratch rejects");invalid++;
            }
        }finally{pool.shutdownNow();ck(pool.awaitTermination(10,TimeUnit.SECONDS),"bounded threads closed");}
        // All four shared cuts: neighboring cells distinct actual absolute
        // addresses. Never assert equal heights on adjacent sides or smooth.
        for(int j=0;j<16;j++){
            ck(absolute(cs.get(0),15,j).x()+1==absolute(cs.get(1),0,j).x(),"west-east upper adjacency");
            ck(absolute(cs.get(2),15,j).x()+1==absolute(cs.get(3),0,j).x(),"west-east lower adjacency");
            ck(absolute(cs.get(0),j,15).z()+1==absolute(cs.get(2),j,0).z(),"north-south west adjacency");
            ck(absolute(cs.get(1),j,15).z()+1==absolute(cs.get(3),j,0).z(),"north-south east adjacency");
        }
        for(var q:cs)for(int lz=0;lz<16;lz++)for(int lx=0;lx<16;lx++)row(out,q,lx,lz,h.sampleAt(absolute(q,lx,lz)),h.revision());
        return h;
    }
    static void compare(long seed,AirReferenceScope a,AirReferenceScope b,Column anchor){
        int changed=0,whole=0;double min=Double.POSITIVE_INFINITY,max=Double.NEGATIVE_INFINITY;
        for(var c:a.columns()){
            var sa=a.sampleAt(c);var sb=b.sampleAt(c);
            double ya=sa.bed().solidTopY().orElseThrow(),yb=sb.bed().solidTopY().orElseThrow();
            if(Double.doubleToRawLongBits(ya)!=Double.doubleToRawLongBits(yb))changed++;
            if(discretize(a.revision(),c,sa.bed(),sa.water()).orElseThrow().firstAirAboveSolidY()!=discretize(b.revision(),c,sb.bed(),sb.water()).orElseThrow().firstAirAboveSolidY())whole++;
            min=Math.min(min,yb-ya);max=Math.max(max,yb-ya);
        }
        var x=a.sampleAt(anchor);var z=b.sampleAt(anchor);
        String expectOld=seed==GOLD?"0x1.14f3643935a8bp7":"0x1.a4353d71e3a07p6";
        String expectNew=seed==GOLD?"0x1.0af3643935a8bp7":"0x1.90353d71e3a07p6";
        ck(y(x.bed().solidTopY()).equals(expectOld)&&y(z.bed().solidTopY()).equals(expectNew),"fixed actual prior B2b anchor exact");
        ck(changed>0&&a.revision().profile().world().seed()==b.revision().profile().world().seed()&&!a.revision().equals(b.revision()),"real effect isolated owner");
        System.out.printf(Locale.ROOT,"SEED %d columnsPerRule=%d H0Changed=%d boundaryChanged=%d deltaMin=%a deltaMax=%a anchor=%s->%s actualWater=UNKNOWN material=UNKNOWN MCHeightmaps=UNVERIFIED%n",seed,a.columns().size(),changed,whole,min,max,expectOld,expectNew);
        var ar=a.revision();var br=b.revision();
        bad(()->discretize(ar,anchor,x.bed(),z.water()));bad(()->discretize(br,anchor,x.bed(),z.water()));
        bad(()->InitialSurfaceH0.generate(mapping(seed,true,0,-64,PROFILE),br,anchor,x.prior()));
        var adjacent=new Column(anchor.x()-1,anchor.z());
        bad(()->discretize(ar,anchor,a.sampleAt(adjacent).bed(),x.water()));
        bad(()->discretize(ar,anchor,x.bed(),a.sampleAt(adjacent).water()));
        for(var wrong:List.of(mapping(seed,false,1,-64,PROFILE).revision(),mapping(seed,false,0,-64,"foreign-profile").revision(),mapping(seed,false,0,0,PROFILE).revision())){
            bad(()->discretize(wrong,anchor,x.bed(),x.water()));
            bad(()->InitialSurfaceH0.generate(mapping(seed,false,0,-64,PROFILE),wrong,anchor,x.prior()));
        }
        bad(()->a.sampleAt(new Column(0,0)));
        // Real source owns unknown water. A forged same-revision candidate
        // is accepted by *arithmetic-only* discretize, proving that caller
        // supplied WaterCandidate is NOT actual water authority. No such
        // caller input is exposed by this finite read-only gate.
        var forged=new WaterCandidate(ar,anchor,WaterState.DRY,OptionalDouble.empty());
        ck(discretize(ar,anchor,x.bed(),forged).orElseThrow().waterBlockCount().equals(OptionalInt.of(0))&&x.water().state()==WaterState.UNKNOWN&&discretize(ar,anchor,x.bed(),x.water()).orElseThrow().waterBlockCount().isEmpty(),"controlled forged candidate not actual water");
    }
    static void negatives(){
        for(int x:new int[]{-33,-32,-31,-17,-16,-15,-1,0,1,15,16,17,31,32,33}){
            int c=Math.floorDiv(x,16),l=Math.floorMod(x,16);
            ck(absolute(new Chunk(c,c),l,l).equals(new Column(x,x)),"signed integer partition");
            if(x<0&&x%16!=0)ck(x/16!=c&&x%16!=l,"truncating negative arithmetic wrong");
        }
        bad(()->absolute(new Chunk(0,0),-1,0));bad(()->absolute(new Chunk(0,0),16,0));
        bad(()->absolute(new Chunk(0,0),0,-1));bad(()->absolute(new Chunk(0,0),0,16));
        bad(()->absolute(new Chunk(Integer.MAX_VALUE,0),0,0));bad(()->absolute(new Chunk(Integer.MIN_VALUE,0),0,0));
        bad(()->absolute(new Chunk(1_875_000,0),1,0));bad(()->absolute(new Chunk(-1_875_001,0),15,0));
        bad(()->absolute(new Chunk(1_875_000,0),0,0));
        ck(absolute(new Chunk(1_874_999,-1_875_000),15,0).equals(new Column(29_999_999,-30_000_000)),"complete extreme research chunk");
        ck(new Column(30_000_000,-30_000_000).point().equals(new TectonicContext.Point(30_000_000,-30_000_000)),"single legal research point does not legalize whole chunk");
        bad(()->new WorldKey("09-public-macro-map",GOLD,"overworld",HillResearchRule.PREFIX+"wrong"));
        var m=mapping(42,false,0,-64,PROFILE);var c=new Column(-9168,-6244);var h=AirReferenceScope.sample(m,List.of(c)).sampleAt(c);
        ck(y(h.prior().macroY()).equals("-0x1.a1fe30c90bb62p5")&&h.status()==InitialSurfaceH0.Status.RESOLVED_H0&&y(h.bed().solidTopY()).equals("-0x1.a1fe30c90bb62p5"),"fixed actual negative H0");
        var w=discretize(m.revision(),c,h.bed(),h.water()).orElseThrow();
        ck(w.firstAirAboveSolidY()==-52&&w.highestSolidBlockY().equals(OptionalInt.of(-53))&&w.waterBlockCount().isEmpty(),"actual negative vertical, not integer truncation of highest");
        var wrong=mapping(42,false,0,0,"controlled-nonnegative-datum");
        var s=AirReferenceScope.sample(wrong,List.of(c)).sampleAt(c);
        ck(s.status()==InitialSurfaceH0.Status.UNREPRESENTABLE_DATUM&&s.bed().solidTopY().isEmpty()&&discretize(wrong.revision(),c,s.bed(),s.water()).isEmpty(),"actual negative H0 cannot become clamped numeric top");
        System.out.println("NEGATIVE_ACTUAL x=-9168 z=-6244 top="+y(h.bed().solidTopY())+" firstFree="+w.firstAirAboveSolidY()+" highestSolid="+i(w.highestSolidBlockY())+" nonnegativeProfile=UNREPRESENTABLE_DATUM noRuntimeHeightmap");
    }
    public static void main(String[] args)throws Exception{
        if(args.length!=2||!List.of("forward","reverse").contains(args[0]))throw new IllegalArgumentException("order output");
        boolean rev=args[0].equals("reverse");
        var out=new StringBuilder("identity\tseed\tdimension\trules\tprofileVersion\tminY\tmaxYExclusive\tseaReferenceY\tproducerVersion\tepoch\tchunkX\tchunkZ\tlocalX\tlocalZ\tabsoluteX\tabsoluteZ\tmacroStage\tmacroVersion\tmacroMode\tmacroYHex\tH0Stage\tH0Status\tH0YHex\tfirstFreeSolidBoundary\thighestSolidCandidate\tactualWater\twaterHead\twaterCount\thighestWater\tactualMaterial\tMCHeightmap\tplacement\n");
        var gold=chunks(511,-705);var two=chunks(-1441,-673);
        var a=window(mapping(GOLD,false,0,-64,PROFILE),gold,rev,out);var b=window(mapping(GOLD,true,0,-64,PROFILE),gold,rev,out);compare(GOLD,a,b,new Column(8192,-11264));
        var c=window(mapping(42,false,0,-64,PROFILE),two,rev,out);var d=window(mapping(42,true,0,-64,PROFILE),two,rev,out);compare(42,c,d,new Column(-23040,-10752));
        negatives();
        Files.writeString(Path.of(args[1]),out);
        System.out.println("PASS I2 actualOwnerColumns=4096 chunksPerSeedRule=4 checks="+checks+" invalid="+invalid+" HOLD");
    }
}

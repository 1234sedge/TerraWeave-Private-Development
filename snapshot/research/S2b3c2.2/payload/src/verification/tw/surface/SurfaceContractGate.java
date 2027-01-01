package tw.surface;

import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.*;
import java.util.concurrent.*;
import tw.core.WorldKey;
import tw.geo.TectonicContext;
import tw.geo.MacroGrid4;
import static tw.surface.SurfaceContract.*;

/** True V5 macro sources and independently fixed boundary examples. The
 * prior map deliberately publishes no candidate geometry; controlled bed
 * and head values are separate mathematical fixtures, not actual terrain. */
public final class SurfaceContractGate {
    private static final long GOLD=6542668978087074185L;
    private static final long THIRD=-6139345139156314073L;
    private static int checks,rejected;
    private static void ck(boolean valid,String what){if(!valid)throw new AssertionError(what);checks++;}
    private static void bit(double a,double b,String what){ck(Double.doubleToRawLongBits(a)==Double.doubleToRawLongBits(b),what+" "+a+" "+b);}
    private static void reject(Runnable f,String what){try{f.run();throw new AssertionError("accepted: "+what);}catch(IllegalArgumentException ok){checks++;rejected++;}}
    private static String sha(byte[] b)throws Exception{return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(b));}
    private static String y(OptionalDouble y){return y.isPresent()?Double.toHexString(y.getAsDouble()):"NA";}
    private static String n(OptionalInt y){return y.isPresent()?Integer.toString(y.getAsInt()):"NA";}
    private static WorldKey world(long seed){return new WorldKey("09-public-macro-map",seed,"overworld","reference");}
    private static VerticalProfile profile(long seed){return new VerticalProfile(world(seed),"S1a-test-overworld-v1",-64,320,63);}
    private static final Column TEST=new Column(-17,-33);
    private static CandidateRevision rev(VerticalProfile p,long epoch){return new CandidateRevision(p,"S1a-controlled-geometry-v1",epoch);}
    private static BedCandidate bed(CandidateRevision r,Column c,double y){return new BedCandidate(r,c,OptionalDouble.of(y));}
    private static BedCandidate missingBed(CandidateRevision r,Column c){return new BedCandidate(r,c,OptionalDouble.empty());}
    private static WaterCandidate water(CandidateRevision r,Column c,WaterState state){return new WaterCandidate(r,c,state,OptionalDouble.empty());}
    private static WaterCandidate wet(CandidateRevision r,Column c,double y){return new WaterCandidate(r,c,WaterState.WET,OptionalDouble.of(y));}
    private static WholeBlocks adapt(CandidateRevision r,Column c,BedCandidate b,WaterCandidate w){return discretize(r,c,b,w).orElseThrow();}
    private static WholeBlocks dry(CandidateRevision r,double y){return adapt(r,TEST,bed(r,TEST,y),water(r,TEST,WaterState.DRY));}
    private static void solidBoundary(CandidateRevision r,double top,int first){
        var b=dry(r,top);
        ck(b.firstAirAboveSolidY()==first,"first free solid index");
        ck(b.highestSolidBlockY().equals(first==r.profile().minBlockY()?OptionalInt.empty():OptionalInt.of(first-1)),"highest solid");
        ck(b.waterBlockCount().equals(OptionalInt.of(0))&&b.water().state()==WaterState.DRY&&b.highestWaterBlockY().isEmpty(),"explicit dry");
        bit(b.bed().solidTopY().orElseThrow(),top,"preserve continuous");
    }
    private static void testBoundaries(CandidateRevision r){
        for(int k=r.profile().minBlockY();k<=r.profile().maxBlockYExclusive();k++){
            solidBoundary(r,k,k);
            if(k>r.profile().minBlockY())solidBoundary(r,Math.nextDown((double)k),k);
            if(k<r.profile().maxBlockYExclusive())solidBoundary(r,Math.nextUp((double)k),k+1);
        }
        reject(()->bed(r,TEST,Math.nextDown((double)r.profile().minBlockY())),"one ULP below lower");
        reject(()->bed(r,TEST,Math.nextUp((double)r.profile().maxBlockYExclusive())),"one ULP above upper");
        reject(()->wet(r,TEST,Math.nextDown((double)r.profile().minBlockY())),"water below lower");
        reject(()->wet(r,TEST,Math.nextUp((double)r.profile().maxBlockYExclusive())),"water above upper");
        for(double invalid:new double[]{Double.NaN,Double.NEGATIVE_INFINITY,Double.POSITIVE_INFINITY}){
            reject(()->bed(r,TEST,invalid),"nonfinite known bed");reject(()->wet(r,TEST,invalid),"nonfinite head");
        }
    }
    private static void example(java.io.BufferedWriter out,String id,CandidateRevision r,BedCandidate bed,WaterCandidate water)throws Exception{
        var result=discretize(r,bed.column(),bed,water);
        var b=result.orElse(null);
        out.write(String.join("\t","CONTROLLED_S1A_ONLY",id,r.profile().world().identity(),Long.toString(r.profile().world().seed()),
                r.profile().world().dimension(),r.profile().world().rules(),r.profile().version(),r.producerVersion(),Long.toString(r.epoch()),
                Integer.toString(bed.column().x()),Integer.toString(bed.column().z()),y(bed.solidTopY()),water.state().name(),y(water.waterHeadY()),
                b==null?"UNRESOLVED_BED":"CANDIDATE_WHOLE_BLOCKS",b==null?"NA":Integer.toString(b.firstAirAboveSolidY()),
                b==null?"NA":n(b.highestSolidBlockY()),b==null?"NA":n(b.quantizedWaterBoundaryY()),b==null?"NA":n(b.waterBlockCount()),
                b==null?"NA":n(b.highestWaterBlockY()),b==null?"NA":y(b.continuousWaterDepth()),b==null?"NA":Boolean.toString(b.wetLostInWholeBlocks())));
        out.newLine();
    }
    private static void controlled(Path out)throws Exception{
        var p=profile(GOLD);var r=rev(p,7);
        ck(p.evidenceStatus().equals("TEST_PROFILE_UNVERIFIED_RUNTIME")&&r.stage().equals("RESEARCH_SURFACE_CANDIDATE"),"honest research labels");
        testBoundaries(r);
        var p2=new VerticalProfile(new WorldKey("translated-test",GOLD,"overworld","translated-only"),"S1a-test-translated-v1",64,448,191);
        var r2=rev(p2,7);testBoundaries(r2);
        // Entire datum and test inputs shifted together, no claim changing an
        // actual world's sea level preserves real geology.
        var a=adapt(r,TEST,bed(r,TEST,62.25),wet(r,TEST,63.5));
        var b=adapt(r2,TEST,bed(r2,TEST,190.25),wet(r2,TEST,191.5));
        ck(b.firstAirAboveSolidY()==a.firstAirAboveSolidY()+128&&b.highestSolidBlockY().orElseThrow()==a.highestSolidBlockY().orElseThrow()+128,"pure translated solid");
        ck(b.quantizedWaterBoundaryY().orElseThrow()==a.quantizedWaterBoundaryY().orElseThrow()+128&&b.highestWaterBlockY().orElseThrow()==a.highestWaterBlockY().orElseThrow()+128,"pure translated head");
        ck(b.waterBlockCount().equals(a.waterBlockCount()),"pure translated discrete water depth");
        bit(a.continuousWaterDepth().orElseThrow(),b.continuousWaterDepth().orElseThrow(),"pure translated continuous depth");
        // Integer range edges exercise sentinel and subtraction without overflow.
        var extreme=rev(new VerticalProfile(world(42),"lower-int-test",Integer.MIN_VALUE,Integer.MIN_VALUE+384,Integer.MIN_VALUE+127),0);
        solidBoundary(extreme,Integer.MIN_VALUE,Integer.MIN_VALUE);
        solidBoundary(extreme,Math.nextUp((double)Integer.MIN_VALUE),Integer.MIN_VALUE+1);
        var upper=rev(new VerticalProfile(world(42),"upper-int-test",Integer.MAX_VALUE-384,Integer.MAX_VALUE,Integer.MAX_VALUE-257),0);
        solidBoundary(upper,Integer.MAX_VALUE,Integer.MAX_VALUE);
        // Explicit independent knowledge, not automatic water from sea plane.
        var belowSea=bed(r,TEST,50.0);
        var dryBelow=adapt(r,TEST,belowSea,water(r,TEST,WaterState.DRY));
        var wetBelow=adapt(r,TEST,belowSea,wet(r,TEST,65.0));
        ck(dryBelow.waterBlockCount().equals(OptionalInt.of(0))&&wetBelow.waterBlockCount().equals(OptionalInt.of(15))&&wetBelow.highestWaterBlockY().equals(OptionalInt.of(64)),"same bed distinct independent dry/wet knowledge");
        var unmodeled=adapt(r,TEST,belowSea,water(r,TEST,WaterState.UNKNOWN));
        ck(unmodeled.waterBlockCount().isEmpty()&&unmodeled.continuousWaterDepth().isEmpty()&&unmodeled.highestWaterBlockY().isEmpty(),"UNKNOWN is not dry or zero");
        ck(discretize(r,TEST,missingBed(r,TEST),water(r,TEST,WaterState.UNKNOWN)).isEmpty(),"unknown bed no geometry");
        ck(discretize(r,TEST,missingBed(r,TEST),wet(r,TEST,65)).isEmpty(),"known head alone no block geometry");
        var thin=adapt(r,TEST,bed(r,TEST,62.125),wet(r,TEST,62.375));
        bit(thin.continuousWaterDepth().orElseThrow(),.25,"actual thin continuous depth");
        ck(thin.waterBlockCount().equals(OptionalInt.of(0))&&thin.highestWaterBlockY().isEmpty()&&thin.wetLostInWholeBlocks(),"thin water disappears not filled");
        var wet1=adapt(r,TEST,bed(r,TEST,62),wet(r,TEST,62.125));
        ck(wet1.waterBlockCount().equals(OptionalInt.of(1))&&wet1.highestWaterBlockY().equals(OptionalInt.of(62))&&!wet1.wetLostInWholeBlocks(),"one actual whole-block proxy");
        var wetNegative=adapt(r,TEST,bed(r,TEST,-10.25),wet(r,TEST,-9.75));
        ck(wetNegative.firstAirAboveSolidY()==-10&&wetNegative.waterBlockCount().orElseThrow()==1&&wetNegative.highestWaterBlockY().orElseThrow()==-10,"negative bed/head");
        var topThin=adapt(r,TEST,bed(r,TEST,319.75),wet(r,TEST,320));
        ck(topThin.firstAirAboveSolidY()==320&&topThin.highestSolidBlockY().orElseThrow()==319&&topThin.wetLostInWholeBlocks(),"top sentinel and thin head");
        reject(()->adapt(r,TEST,bed(r,TEST,63),wet(r,TEST,63)),"equal head not wet");
        reject(()->adapt(r,TEST,bed(r,TEST,63),wet(r,TEST,62)),"lower head not wet");
        reject(()->new WaterCandidate(r,TEST,WaterState.WET,OptionalDouble.empty()),"wet missing head");
        reject(()->new WaterCandidate(r,TEST,WaterState.DRY,OptionalDouble.of(63)),"dry with numeric head");
        reject(()->new WaterCandidate(r,TEST,WaterState.UNKNOWN,OptionalDouble.of(63)),"unknown with numeric head");
        reject(()->new VerticalProfile(null,"v",-64,320,63),"missing world");
        reject(()->new VerticalProfile(world(GOLD)," ",-64,320,63),"empty version");
        reject(()->new VerticalProfile(world(GOLD),"v",320,320,320),"empty vertical domain");
        reject(()->new VerticalProfile(world(GOLD),"v",320,-64,63),"inverted vertical domain");
        reject(()->new VerticalProfile(world(GOLD),"v",Integer.MIN_VALUE,Integer.MAX_VALUE,63),"span not representable");
        reject(()->new VerticalProfile(world(GOLD),"v",-64,320,-65),"sea below");
        reject(()->new VerticalProfile(world(GOLD),"v",-64,320,321),"sea above");
        reject(()->rev(p,-1),"negative epoch");
        reject(()->new CandidateRevision(p," ",0),"empty producer version");
        reject(()->new BedCandidate(r,TEST,null),"absent optional object");
        reject(()->new Column(30_000_001,0),"positive coordinate domain");
        reject(()->new Column(0,-30_000_001),"negative coordinate domain");
        ck(new Column(30_000_000,-30_000_000).point().equals(new TectonicContext.Point(30_000_000,-30_000_000)),"existing absolute anchor edge");
        bit(TectonicContext.modelCoordinate(TEST.x()),-34.0,"old X scale once");
        bit(TectonicContext.modelCoordinate(TEST.z()),-66.0,"old Z scale once");
        bit(dry(r,72.125).bed().solidTopY().orElseThrow(),72.125,"Y is not horizontal scale");
        // Full scope comparison, including same name but different datum values.
        var bads=List.of(rev(p,6),rev(p,8),new CandidateRevision(p,"other-producer-v1",7),
                rev(new VerticalProfile(p.world(),p.version(),-64,336,63),7),
                rev(new VerticalProfile(p.world(),"other-version",-64,320,63),7),
                rev(new VerticalProfile(new WorldKey("another",GOLD,"overworld","reference"),p.version(),-64,320,63),7),
                rev(new VerticalProfile(new WorldKey(p.world().identity(),42,"overworld","reference"),p.version(),-64,320,63),7),
                rev(new VerticalProfile(new WorldKey(p.world().identity(),GOLD,"other","reference"),p.version(),-64,320,63),7),
                rev(new VerticalProfile(new WorldKey(p.world().identity(),GOLD,"overworld","other-rules"),p.version(),-64,320,63),7));
        for(var wrong:bads){
            reject(()->discretize(r,TEST,bed(wrong,TEST,50),water(r,TEST,WaterState.DRY)),"foreign/stale bed scope");
            reject(()->discretize(r,TEST,bed(r,TEST,50),water(wrong,TEST,WaterState.UNKNOWN)),"foreign/stale water scope");
            reject(()->discretize(r,TEST,missingBed(wrong,TEST),water(r,TEST,WaterState.UNKNOWN)),"unknown cannot bypass scope");
        }
        var wrongColumn=new Column(TEST.x()+1,TEST.z());
        reject(()->discretize(r,TEST,bed(r,wrongColumn,50),water(r,TEST,WaterState.DRY)),"wrong bed absolute coordinate");
        reject(()->discretize(r,TEST,bed(r,TEST,50),water(r,wrongColumn,WaterState.UNKNOWN)),"wrong water absolute coordinate");
        try(var w=Files.newBufferedWriter(out,StandardCharsets.UTF_8,StandardOpenOption.CREATE_NEW)){
            w.write("evidence\tcase\tidentity\tseed\tdimension\trules\tprofileVersion\tproducerVersion\tepoch\tx\tz\tcandidateBedY\twaterState\tcontinuousHeadY\tgeometryState\tfirstAirAboveSolidY\thighestSolidBlockY\tquantizedWaterBoundaryY\twaterBlockCount\thighestWaterBlockY\tcontinuousDepth\tthinWaterLost\n");
            example(w,"empty-solid-not-unknown",r,bed(r,TEST,-64),water(r,TEST,WaterState.DRY));
            example(w,"upper-solid-no-air-cell",r,bed(r,TEST,320),water(r,TEST,WaterState.DRY));
            example(w,"unknown-bed",r,missingBed(r,TEST),water(r,TEST,WaterState.UNKNOWN));
            example(w,"known-head-missing-bed",r,missingBed(r,TEST),wet(r,TEST,65));
            example(w,"below-sea-dry-candidate",r,belowSea,water(r,TEST,WaterState.DRY));
            example(w,"same-bed-wet-candidate",r,belowSea,wet(r,TEST,65));
            example(w,"same-bed-unknown-head",r,belowSea,water(r,TEST,WaterState.UNKNOWN));
            example(w,"thin-water-discrete-zero",r,bed(r,TEST,62.125),wet(r,TEST,62.375));
            example(w,"one-water-block",r,bed(r,TEST,62),wet(r,TEST,62.125));
            example(w,"negative-bed-and-head",r,bed(r,TEST,-10.25),wet(r,TEST,-9.75));
            example(w,"top-boundary-positive-thin",r,bed(r,TEST,319.75),wet(r,TEST,320));
            example(w,"translated-datum-control",r2,bed(r2,TEST,190.25),wet(r2,TEST,191.5));
        }
        System.out.println("CONTROLLED_CASES 12; independent whole-block arithmetic, two profiles, thin water not filled; no actual terrain");
    }
    private static void checkSource(String[] t,MacroPrior prior){
        ck(prior.column().x()==Double.parseDouble(t[2])&&prior.column().z()==Double.parseDouble(t[3]),"absolute sample order");
        ck(prior.profile().world().seed()==Long.parseLong(t[1])&&prior.source().world().equals(prior.profile().world()),"actual complete source world");
        ck(prior.source().mode().name().equals(t[4]),"old mode");
        ck(prior.source().sourceStage().equals(MacroGrid4.STAGE)&&prior.source().sourceVersion().equals(MacroGrid4.VERSION),"old real source stage/version");
        if(t[5].equals("RESOLVED"))bit(prior.macroY().orElseThrow(),Double.parseDouble(t[6]),"native macro raw bits");
        else ck(t[5].equals("UNRESOLVED")&&prior.macroY().isEmpty(),"unknown native no fabricated height");
        bit(prior.nominalGridSpacingWorldBlocks(),2.0,"actual original grid spacing");
    }
    private static List<Column> grid(int x,int z,int size){
        var a=new ArrayList<Column>();for(int dz=0;dz<size;dz++)for(int dx=0;dx<size;dx++)a.add(new Column(x+dx,z+dz));return a;
    }
    private static void overlap(VerticalProfile p,int x,int z,Map<Column,MacroPrior> expected)throws Exception{
        var first=grid(x,z,8);var second=grid(x+4,z+4,8);
        var a=samplePriors(p,first);var b=samplePriors(p,second);
        for(var item:a)ck(item.equals(expected.get(item.column())),"fresh subwindow values equal");
        for(var item:b)ck(item.equals(expected.get(item.column())),"translated-overlap values equal");
        var reverse=new ArrayList<>(second);Collections.reverse(reverse);
        var pool=Executors.newFixedThreadPool(2);
        try{
            var f=pool.submit(()->samplePriors(p,first));var g=pool.submit(()->samplePriors(p,reverse));
            ck(f.get(30,TimeUnit.SECONDS).equals(a),"independent owner concurrent same window");
            var reversed=new ArrayList<>(g.get(30,TimeUnit.SECONDS));Collections.reverse(reversed);ck(reversed.equals(b),"independent owner concurrent reverse");
        }finally{pool.shutdownNow();ck(pool.awaitTermination(10,TimeUnit.SECONDS),"bounded test executor closes");}
        try{a.clear();throw new AssertionError("prior list mutable");}catch(UnsupportedOperationException pass){checks++;}
    }
    private static int windows(Path dir,Path output)throws Exception{
        String[] names={"s1a-gold-mountain-native.tsv","s1a-42-volcano-native.tsv","s1a-lowland-32-v5.tsv","s1a-independent-32-v5.tsv"};
        String[] hashes={"59daf3d35563d2f0d4a30e387236d17cb372344caca50def330b7b0d0b5939ac","39b607574403aad3b48dc66dd0b03ea351b245d4ed824dd4725a7733a9c99d41","ce6c9568dddace70a0b76339b14ce60221b579c70f3bd5aa68cb6353e522bc2f","a69e0c20ab97d2ba0c605a717458d25a548ff31824101c2e5fb606643a3e30b9"};
        int total=0;
        try(var w=Files.newBufferedWriter(output,StandardCharsets.UTF_8,StandardOpenOption.CREATE_NEW)){
            w.write("evidence\tregion\tidentity\tseed\tdimension\trules\tprofileVersion\tx\tz\tmacroStage\tmacroVersion\tmode\tmacroStatus\tmacroY\tsurfaceStatus\tsurfaceCandidateY\n");
            for(int i=0;i<names.length;i++){
                var f=dir.resolve(names[i]);ck(sha(Files.readAllBytes(f)).equals(hashes[i]),"frozen native fixture digest");
                var rows=Files.readAllLines(f);ck(rows.size()==(i<2?4226:1025),"fixed sample count");
                var raw=rows.subList(1,rows.size()).stream().map(line->line.split("\t")).toList();
                var p=profile(Long.parseLong(raw.getFirst()[1]));
                var columns=new ArrayList<Column>();
                for(var row:raw){
                    double x=Double.parseDouble(row[2]),z=Double.parseDouble(row[3]);
                    ck(x==Math.rint(x)&&z==Math.rint(z),"native integer anchors");
                    columns.add(new Column((int)x,(int)z));
                }
                var actual=samplePriors(p,columns);
                ck(actual.size()==raw.size(),"exact actual sample count");
                int known=0,unknown=0,above=0;
                double lo=Double.POSITIVE_INFINITY,hi=Double.NEGATIVE_INFINITY;
                var modes=new EnumMap<MacroGrid4.Mode,Integer>(MacroGrid4.Mode.class);
                var lookup=new HashMap<Column,MacroPrior>();
                for(int j=0;j<actual.size();j++){
                    var prior=actual.get(j);var row=raw.get(j);checkSource(row,prior);
                    ck(lookup.put(prior.column(),prior)==null,"fixed unique coordinates");
                    var h=prior.macroY();modes.merge(prior.source().mode(),1,Integer::sum);
                    if(h.isPresent()){known++;double v=h.getAsDouble();lo=Math.min(lo,v);hi=Math.max(hi,v);if(v>p.maxBlockYExclusive())above++;}else unknown++;
                    w.write(String.join("\t","ACTUAL_NATIVE_MACRO_PRIOR",row[0],p.world().identity(),Long.toString(p.world().seed()),p.world().dimension(),p.world().rules(),p.version(),
                            Integer.toString(prior.column().x()),Integer.toString(prior.column().z()),prior.source().sourceStage(),prior.source().sourceVersion(),prior.source().mode().name(),h.isPresent()?"RESOLVED":"UNRESOLVED",y(h),"PRIOR_ONLY","NA"));
                    w.newLine();
                }
                if(i==0)ck(above>0,"actual macro above world cap preserved as nonterminal prior");
                if(i>=2)overlap(p,columns.getFirst().x(),columns.getFirst().z(),lookup);
                ck(known+unknown==actual.size(),"all source statuses retained");
                System.out.println("ACTUAL_PRIORS "+raw.getFirst()[0]+" seed="+p.world().seed()+" samples="+actual.size()+" known="+known+" unknown="+unknown+" aboveProfileTop="+above+" range="+Double.toHexString(lo)+".."+Double.toHexString(hi)+" modes="+modes+" candidate=PRIOR_ONLY");
                total+=actual.size();
            }
        }
        return total;
    }
    private static void actualScope(){
        var p=profile(42);var col=new Column(-9424,-6244);
        var direct=new TectonicContext(p.world()).macroHeight(col.point());
        var captured=new MacroPrior(p,col,direct);
        ck(captured.source()==direct&&captured.equals(samplePriors(p,List.of(col)).getFirst()),"real source object reused");
        for(var w:List.of(new WorldKey("other",42,"overworld","reference"),new WorldKey(p.world().identity(),GOLD,"overworld","reference"),
                new WorldKey(p.world().identity(),42,"other","reference"),new WorldKey(p.world().identity(),42,"overworld","other-rules"))){
            var foreign=new VerticalProfile(w,p.version(),-64,320,63);
            reject(()->new MacroPrior(foreign,col,direct),"wrong prior full WorldKey");
        }
        reject(()->new MacroPrior(p,new Column(col.x()+1,col.z()),direct),"wrong absolute prior column");
        reject(()->new MacroPrior(p,col,null),"missing actual prior source");
        var fractional=new TectonicContext(p.world()).macroHeight(new TectonicContext.Point(col.x()+.5,col.z()));
        reject(()->new MacroPrior(p,col,fractional),"fractional source can't be relabeled integer anchor");
        reject(()->samplePriors(p,Collections.nCopies(TectonicContext.MAX_BATCH+1,col)),"oversized prior request");
        reject(()->samplePriors(p,Arrays.asList(col,null)),"null point");
        ck(samplePriors(p,List.of()).isEmpty(),"empty batch remains empty");
    }
    public static void main(String[] args)throws Exception{
        var dir=Path.of(args[0]);var out=Path.of(args[1]);Files.createDirectory(out);
        controlled(out.resolve("controlled-candidate-columns.tsv"));
        int samples=windows(dir,out.resolve("actual-macro-priors.tsv"));
        actualScope();ck(samples==10498,"actual fixed four windows");
        System.out.println("S1A_SURFACE_CONTRACT_PASS actualPriors="+samples+" controlledCases=12 checks="+checks+" rejected="+rejected+"; no final terrain, runtime or hydraulic result");
        for(String name:List.of("controlled-candidate-columns.tsv","actual-macro-priors.tsv"))
            System.out.println("EVIDENCE "+name+" "+sha(Files.readAllBytes(out.resolve(name))));
    }
}

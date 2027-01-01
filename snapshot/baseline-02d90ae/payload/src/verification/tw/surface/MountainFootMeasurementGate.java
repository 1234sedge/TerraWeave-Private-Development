package tw.surface;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.MessageDigest;
import java.lang.management.ManagementFactory;
import java.util.*;
import tw.core.WorldKey;
import tw.geo.MacroGrid4;
import tw.geo.TectonicContext;
import static tw.surface.SurfaceContract.*;
import static tw.surface.InitialSurfaceH0.*;

/** Test-only fixed S1b2a sampling plan. All new observations come from the
 * frozen real public macro and H0 APIs. No source geometry is changed; no
 * water, mountain boundary, floor/foot, or terminal terrain is certified. */
public final class MountainFootMeasurementGate {
    private static final long GOLD=6542668978087074185L, THIRD=-6139345139156314073L;
    private static final String BASE_SHA="ef5d8c9840eb1bdf06a0b8fb821153eb4be58afae17cfd4d6061c2cf28dbe650";
    private static final String HEADER="evidence\tregion\tidentity\tseed\tdimension\trules\tprofileVersion\tminBlockY\tmaxBlockYExclusive\tseaSurfacePlaneY\tproducerVersion\tepoch\tx\tz\tstep\tmacroStage\tmacroVersion\tmacroMode\tmacroStatus\tmacroY\th0Stage\th0Status\th0Y\tfirstAirAboveSolidY\thighestSolidBlockY\twaterState\twaterHeadY\twaterBlockCount\tpeakFootStatus";
    private static long checks;
    private static void ck(boolean yes,String why){if(!yes)throw new AssertionError(why);checks++;}
    private static String sha(Path file)throws Exception{return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(Files.readAllBytes(file)));}
    private static String y(OptionalDouble v){return v.isPresent()?Double.toHexString(v.getAsDouble()):"NA";}
    private static String n(OptionalInt v){return v.isPresent()?Integer.toString(v.getAsInt()):"NA";}
    private static String h(double v){return Double.toHexString(v);}
    private static Mapping mapping(long seed){return new Mapping(new VerticalProfile(new WorldKey("09-public-macro-map",seed,"overworld","reference"),"S1a-test-overworld-v1",-64,320,63),0,160,64,304);}
    private record Key(long seed, Column column){}
    // Local immutable text observation. Region name/pitch are sampling metadata,
    // never a second authority; same absolute source/revision must match bits.
    private record Row(List<String> fields){
        Row(String line){this(List.of(line.split("\t",-1)));}
        Key key(){return new Key(Long.parseLong(fields.get(3)),new Column(Integer.parseInt(fields.get(12)),Integer.parseInt(fields.get(13))));}
        String signature(){return String.join("\t",fields.subList(2,14))+"\t"+String.join("\t",fields.subList(15,29));}
        void write(BufferedWriter out)throws IOException{out.write(String.join("\t",fields));out.newLine();}
    }
    private static Row actual(Mapping m,Column col,MacroPrior prior,String label,int step){
        var sample=generate(m,m.revision(),col,prior);var p=m.revision().profile();
        ck(sample.prior()==prior&&p.equals(prior.profile())&&col.equals(prior.column()),"actual receipt lineage");
        ck(sample.bed().revision().equals(m.revision())&&sample.bed().column().equals(col)&&sample.water().revision().equals(m.revision())&&sample.water().column().equals(col),"candidate ownership");
        ck(sample.water().state()==WaterState.UNKNOWN&&sample.water().waterHeadY().isEmpty(),"no actual hydraulic decision");
        var top=sample.bed().solidTopY();var block=discretize(m.revision(),col,sample.bed(),sample.water()).orElse(null);
        if(sample.status()==Status.RESOLVED_H0){
            ck(prior.macroY().isPresent()&&top.isPresent()&&block!=null,"resolved actual H0 fields");
            ck(block.firstAirAboveSolidY()==(int)Math.ceil(top.orElseThrow())&&block.waterBlockCount().isEmpty(),"existing binary-compatible geometry contract");
            ck((prior.macroY().orElseThrow()>63)==(top.orElseThrow()>63)&&(prior.macroY().orElseThrow()<63)==(top.orElseThrow()<63),"source reference side preserved");
        }else ck(top.isEmpty()&&block==null,"unavailable data never becomes finite bed");
        return new Row(List.of("ACTUAL_H0_RESEARCH_ONLY",label,p.world().identity(),Long.toString(p.world().seed()),p.world().dimension(),p.world().rules(),p.version(),Integer.toString(p.minBlockY()),Integer.toString(p.maxBlockYExclusive()),Integer.toString(p.seaSurfaceY()),m.revision().producerVersion(),Long.toString(m.revision().epoch()),Integer.toString(col.x()),Integer.toString(col.z()),Integer.toString(step),prior.source().sourceStage(),prior.source().sourceVersion(),prior.source().mode().name(),prior.macroY().isPresent()?"RESOLVED":"UNRESOLVED",y(prior.macroY()),sample.stage(),sample.status().name(),y(top),block==null?"NA":Integer.toString(block.firstAirAboveSolidY()),block==null?"NA":n(block.highestSolidBlockY()),sample.water().state().name(),y(sample.water().waterHeadY()),block==null?"NA":n(block.waterBlockCount()),"OPEN_NOT_RECOGNIZED"));
    }
    private static void same(Row expected,Row measured,String reason){ck(expected!=null&&expected.key().equals(measured.key())&&expected.signature().equals(measured.signature()),reason+" at "+measured.key());}
    private static Map<Key,Row> baseline(Path input)throws Exception{
        ck(sha(input).equals(BASE_SHA),"exact frozen S1b1 source observation bytes");
        var rows=new LinkedHashMap<Key,Row>();var m=new HashMap<Long,Mapping>();int count=0;
        try(var in=Files.newBufferedReader(input,StandardCharsets.UTF_8)){
            ck(HEADER.equals(in.readLine()),"old exact data schema");String line;
            while((line=in.readLine())!=null){var r=new Row(line);var q=r.fields();ck(q.size()==29,"old row extent");var k=r.key();var revision=m.computeIfAbsent(k.seed(),MountainFootMeasurementGate::mapping).revision();var p=revision.profile();
                ck(q.get(0).equals("ACTUAL_H0_RESEARCH_ONLY")&&q.get(2).equals(p.world().identity())&&q.get(4).equals(p.world().dimension())&&q.get(5).equals(p.world().rules())&&q.get(6).equals(p.version())&&q.get(7).equals("-64")&&q.get(8).equals("320")&&q.get(9).equals("63")&&q.get(10).equals(revision.producerVersion())&&q.get(11).equals("0"),"frozen complete scope");
                ck(q.get(15).equals(MacroGrid4.STAGE)&&q.get(16).equals(MacroGrid4.VERSION)&&q.get(18).equals("RESOLVED")&&q.get(20).equals(STAGE)&&q.get(21).equals("RESOLVED_H0")&&q.get(25).equals("UNKNOWN")&&q.get(26).equals("NA")&&q.get(27).equals("NA")&&q.get(28).equals("OPEN_NOT_RECOGNIZED"),"frozen nonterminal observation");
                var prev=rows.putIfAbsent(k,r);if(prev!=null)same(prev,r,"old cross-window exact");count++;
            }
        }
        ck(count==22915&&rows.size()==21554&&m.size()==3,"all original observations/accounted duplicates");return rows;
    }
    private record Grid(String name,int x0,int x1,int z0,int z1,int step){
        List<Column> points(){
            var a=new ArrayList<Column>();for(int z=z0;z<=z1;z+=step)for(int x=x0;x<=x1;x+=step)a.add(new Column(x,z));
            ck(a.size()<=TectonicContext.MAX_BATCH&&(x1-x0)%step==0&&(z1-z0)%step==0,"fixed bounded grid");return a;
        }
    }
    private static List<Grid> primary(){return List.of(
        new Grid("east-priority16",19968,21504,-8704,-8352,16),
        new Grid("east-valley8",20864,21312,-8704,-8352,8),new Grid("peak8",20048,20112,-8576,-8512,8),
        new Grid("profile-central1",20064,21312,-8544,-8544,1),new Grid("profile-north1",20864,21312,-8704,-8704,1),new Grid("profile-south1",20864,21312,-8352,-8352,1),
        new Grid("peak1",20064,20096,-8544,-8512,1),new Grid("valley1",21072,21104,-8560,-8528,1),
        new Grid("core16-NW",19456,20480,-9216,-8192,16),new Grid("core16-NE",20480,21504,-9216,-8192,16),
        new Grid("core16-SW",19456,20480,-8192,-7168,16),new Grid("core16-SE",20480,21504,-8192,-7168,16));}
    private static BufferedWriter file(Path out,String name,String header)throws IOException{var w=Files.newBufferedWriter(out.resolve(name),StandardCharsets.UTF_8,StandardOpenOption.CREATE_NEW);w.write(header);w.newLine();return w;}
    private static long heap(){var x=ManagementFactory.getMemoryMXBean().getHeapMemoryUsage();return x.getUsed();}
    private static long cpu(){return ManagementFactory.getThreadMXBean().getCurrentThreadCpuTime();}
    private static void metric(BufferedWriter out,String label,int requests,long wall,long thread,long before)throws IOException{
        out.write(String.join("\t",label,Integer.toString(requests),Long.toString(System.nanoTime()-wall),Long.toString(cpu()-thread),Long.toString(before),Long.toString(heap())));out.newLine();out.flush();
    }
    private static int add(Grid grid,Mapping m,Map<Key,Row> rows,BufferedWriter observations,BufferedWriter ledger,BufferedWriter metrics)throws Exception{
        var all=grid.points();var novel=all.stream().filter(c->!rows.containsKey(new Key(GOLD,c))).toList();
        int resolved=0,unknown=0;long wall=System.nanoTime(),thread=cpu(),before=heap();
        var priors=samplePriors(m.revision().profile(),novel);ck(priors.size()==novel.size(),"every new request returned");
        for(int i=0;i<novel.size();i++){var row=actual(m,novel.get(i),priors.get(i),grid.name(),grid.step());ck(rows.putIfAbsent(row.key(),row)==null,"unique actual new coordinate");row.write(observations);
            if(row.fields().get(21).equals("RESOLVED_H0"))resolved++;else unknown++;}
        observations.flush();metric(metrics,grid.name(),novel.size(),wall,thread,before);
        ledger.write(String.join("\t",grid.name(),Integer.toString(grid.x0()),Integer.toString(grid.x1()),Integer.toString(grid.z0()),Integer.toString(grid.z1()),Integer.toString(grid.step()),Integer.toString(all.size()),Integer.toString(all.size()-novel.size()),Integer.toString(novel.size()),Integer.toString(resolved),Integer.toString(unknown)));ledger.newLine();ledger.flush();
        System.out.println("WINDOW "+grid.name()+" points="+all.size()+" reused="+(all.size()-novel.size())+" new="+novel.size()+" resolved="+resolved+" unavailable="+unknown);
        return novel.size();
    }
    private static List<Column> controlPoints(int x,int z,int n,int step){
        int m=n-1,c=n/2,a=n/4,b=3*n/4;
        int[][] pos={{0,0},{m,0},{0,m},{m,m},{c,0},{c,m},{0,c},{m,c},{a,a},{b,a},{a,b},{b,b},{a,c},{b,c},{c,a},{c,b}};
        return Arrays.stream(pos).map(p->new Column(x+p[0]*step,z+p[1]*step)).toList();
    }
    private record Control(String label,long seed,int x,int z,int n,int step){}
    private static void controls(Map<Key,Row> rows,BufferedWriter out,BufferedWriter metrics)throws Exception{
        int total=0;
        for(var q:List.of(new Control("control-gold-lowland",GOLD,20464,9200,32,1),new Control("control-third-lowland",THIRD,-10768,-23056,32,1),new Control("control-42-volcano",42,-9424,-6244,65,4),new Control("control-42-crossing",42,-9298,-6200,64,1))){
            var m=mapping(q.seed());var cols=controlPoints(q.x(),q.z(),q.n(),q.step());long wall=System.nanoTime(),thread=cpu(),before=heap();
            var actual=samplePriors(m.revision().profile(),cols);
            for(int i=0;i<cols.size();i++) {var r=actual(m,cols.get(i),actual.get(i),q.label(),q.step());same(rows.get(r.key()),r,"fixed S1b1 non-target control");r.write(out);total++;}
            metric(metrics,q.label(),cols.size(),wall,thread,before);
        }
        ck(total==64,"four full fixed control selections");System.out.println("CONTROLS all=64 exact frozen sources/H0; seeds=3");
    }
    private static List<Column> seam(){var points=new ArrayList<Column>();
        for(int i=0;i<64;i++)points.add(new Column(19456+32*i,-8192));
        for(int i=0;i<=64;i++)if(i!=32)points.add(new Column(20480,-9216+32*i));
        ck(new HashSet<>(points).size()==128,"fixed two shared tile boundaries");return points;}
    private static void seams(Mapping m,Map<Key,Row> rows,BufferedWriter out,BufferedWriter metrics)throws Exception{
        var forward=seam();var reversed=new ArrayList<>(forward);Collections.reverse(reversed);
        int count=0;
        for(var list:List.of(forward,reversed)){
            String label=count==0?"seam-cold-forward":"seam-cold-reverse";long wall=System.nanoTime(),thread=cpu(),before=heap();
            var priors=samplePriors(m.revision().profile(),list);
            for(int i=0;i<list.size();i++){var r=actual(m,list.get(i),priors.get(i),label,32);same(rows.get(r.key()),r,"independent cold sequence");r.write(out);count++;}
            metric(metrics,label,list.size(),wall,thread,before);
        }
        var p=m.revision().profile();try(var owner=new TectonicContext(p.world()).openSession()){
            for(var list:List.of(forward,reversed)){
                String label=count==256?"seam-owner-forward":"seam-owner-warm-reverse";long wall=System.nanoTime(),thread=cpu(),before=heap();
                for(var col:list){var r=actual(m,col,new MacroPrior(p,col,owner.macroHeight(col.point())),label,32);same(rows.get(r.key()),r,"same-owner cold/warm across tile boundaries");r.write(out);count++;}
                metric(metrics,label,list.size(),wall,thread,before);
            }
        }
        ck(count==512,"128 fixed coordinates times four independent/owner sequences");System.out.println("SEAM_CHECKS unique=128 replays="+count+" exact");
    }
    private static List<Column> anchors(){
        var a=new ArrayList<Column>();for(int z:new int[]{-8704,-8640,-8576,-8544,-8448,-8352})for(int x:new int[]{20064,20256,20512,20864,20992,21088,21184,21312})a.add(new Column(x,z));
        // Core edge and inward points on north/south/east/west; fixed before sampling.
        for(int i=0;i<8;i++){int off=(i%2)*32;
            switch(i/2){case 0->a.add(new Column(20064,-9216+off));case 1->a.add(new Column(20064,-7168-off));case 2->a.add(new Column(19456+off,-8544));case 3->a.add(new Column(21504-off,-8544));default->throw new AssertionError();}}
        ck(new HashSet<>(a).size()==56,"frozen raw macro anchors");return a;
    }
    private static void geology(Mapping m,Map<Key,Row> rows,BufferedWriter out,BufferedWriter metrics)throws Exception{
        var p=m.revision().profile();var a=anchors();int resolved=0,unknown=0;long wall=System.nanoTime(),thread=cpu(),before=heap();
        try(var owner=new TectonicContext(p.world()).openSession()){
            for(var col:a){var publicPrior=new MacroPrior(p,col,owner.macroHeight(col.point()));var checkRow=actual(m,col,publicPrior,"geology-public-recheck",32);same(rows.get(checkRow.key()),checkRow,"raw geology compared with exact public prior");
                ck(publicPrior.source().mode()==MacroGrid4.Mode.ALIGNED_EXACT,"raw anchor public aligned");var raw=owner.rawMacro(col.point());ck(raw.world().equals(p.world())&&raw.position().equals(col.point()),"exact raw source lineage");
                var values=raw.values();var geometry=raw.geometry().geometry();ck(values.isPresent()==geometry.isPresent()||values.isEmpty(),"resolved raw geometry source");
                var rawY=values.isPresent()?OptionalDouble.of(values.orElseThrow().macroY()):OptionalDouble.empty();ck(y(rawY).equals(y(publicPrior.macroY())),"aligned raw macro and authoritative prior agree bitwise");
                var fields=new ArrayList<>(List.of("RAW_ALIGNED_DIAGNOSTIC_ONLY",p.world().identity(),Long.toString(p.world().seed()),p.world().dimension(),p.world().rules(),p.version(),m.revision().producerVersion(),"0",Integer.toString(col.x()),Integer.toString(col.z()),publicPrior.source().mode().name(),publicPrior.source().sourceVersion(),y(publicPrior.macroY()),checkRow.fields().get(22),raw.sourceStage(),raw.sourceVersion(),raw.status().name(),y(rawY),"EXACT"));
                if(values.isPresent()){
                    var v=values.orElseThrow();var g=geometry.orElseThrow();var s=raw.geometry().sediment();var t=s.values().orElseThrow();var b=s.base();var bv=b.values().orElseThrow();var bg=b.pair().background();var bgv=bg.values().orElseThrow();
                    for(double q:new double[]{v.base(),v.tect(),v.detail(),v.hotspotRelief(),v.arcReliefRaw(),v.arcRelief(),v.coreBaseDelta(),v.uncappedY(),g.mountainEnvelope(),g.mountainDelta(),g.nominalSialThicknessKm(),g.nominalTotalThicknessKm(),g.folds(),g.basinRange(),g.hillRelief(),g.foreland(),g.coastCrust(),g.sedimentSag(),g.isoFull(),g.regionalDetail(),t.pairMtn(),t.foreland(),t.farComp(),t.land(),t.reactThicknessKm(),t.postReactMtn(),t.afterSagY(),bv.preSedimentBaseY(),bgv.crustProxy(),bgv.shiftedCoreProxy(),bg.frame().warpedXModel(),bg.frame().warpedZModel()}){ck(Double.isFinite(q),"finite raw component");fields.add(h(q));}
                    fields.add(Long.toString(bg.frame().winningPlateId()));fields.add(Integer.toString(bg.frame().active()));resolved++;
                }else{for(int i=0;i<34;i++)fields.add("NA");unknown++;}
                ck(fields.size()==53,"actual anchor schema");out.write(String.join("\t",fields));out.newLine();
            }
        }
        metric(metrics,"raw-geology",a.size()*2,wall,thread,before);
        System.out.println("GEOLOGY anchors="+a.size()+" exactPublicRaw="+resolved+" unavailable="+unknown+" (proxy only, no new height authority)");
    }
    public static void main(String[] args)throws Exception{
        if(args.length!=3||!(args[2].equals("primary")||args[2].equals("with-ring")))throw new IllegalArgumentException("usage: baseline.tsv output-directory primary|with-ring");
        var rows=baseline(Path.of(args[0]));var output=Path.of(args[1]);Files.createDirectory(output);var m=mapping(GOLD);boolean ring=args[2].equals("with-ring");
        var geoHeader="evidence\tidentity\tseed\tdimension\trules\tprofileVersion\tproducerVersion\tepoch\tx\tz\tmacroMode\tmacroVersion\tpriorY\th0Y\trawStage\trawVersion\trawStatus\trawMacroY\tmatch\tbase\ttect\tdetail\thotspotRelief\tarcReliefRaw\tarcRelief\tcoreBaseDelta\tuncappedY\tmountainEnvelope\tmountainDelta\tnominalSialThicknessKm\tnominalTotalThicknessKm\tfolds\tbasinRange\thillRelief\tforeland\tcoastCrust\tsedimentSag\tisoFull\tregionalDetail\tpairMtn\tsagForeland\tfarComp\tland\treactThicknessKm\tpostReactMtn\tafterSagY\tpreSedimentBaseY\tprepairCrustProxy\tprepairShiftedCoreProxy\twarpedXModel\twarpedZModel\twinnerPlate\tactivePlateSources";
        int total=0;
        try(var obs=file(output,"actual-h0-additions.tsv",HEADER);var ledger=file(output,"sampling-ledger.tsv","region\tx0\tx1\tz0\tz1\tstep\trequestedWindowPoints\treusedUnique\tnewActual\tnewResolved\tnewUnavailable");var metrics=file(output,"resource-observations.tsv","stage\tnativeQueryCalls\twallNs\tcurrentThreadCpuNs\theapUsedBeforeBytes\theapUsedAfterBytes");var follow=file(output,"control-seam-replays.tsv",HEADER);var geo=file(output,"geology-anchors.tsv",geoHeader)){
            for(var grid:primary())total+=add(grid,m,rows,obs,ledger,metrics);ck(total==15229,"exact all precommitted primary novel coordinates");System.out.println("PRIMARY complete new="+total+" all=BASE+PRIMARY; peakFoot=OPEN water=UNKNOWN");
            if(ring){int added=add(new Grid("outer-ring32",18944,22016,-9728,-6656,32),m,rows,obs,ledger,metrics);ck(added==5184,"fixed outer ring only missing unique coordinates");total+=added;}
            controls(rows,follow,metrics);seams(m,rows,follow,metrics);geology(m,rows,geo,metrics);
        }
        ck(rows.size()==21554+total,"all actual new coordinates accounted once");
        System.out.println("S1B2A_MEASUREMENT_PASS new="+total+" previousRows=22915 unique="+rows.size()+" controls=64 seam=512 rawAnchors=56 checks="+checks+"; no production change; no mountain foot certification");
        for(String f:new String[]{"actual-h0-additions.tsv","sampling-ledger.tsv","control-seam-replays.tsv","geology-anchors.tsv"})System.out.println("EVIDENCE "+f+" "+sha(output.resolve(f)));
    }
}

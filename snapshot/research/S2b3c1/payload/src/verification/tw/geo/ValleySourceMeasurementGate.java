package tw.geo;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.MessageDigest;
import java.lang.management.ManagementFactory;
import java.util.*;
import tw.core.WorldKey;
import tw.surface.InitialSurfaceH0;
import static tw.surface.SurfaceContract.*;
import static tw.surface.InitialSurfaceH0.*;

/** S1b2b verification only: fixed valley transition/peak measurements
 * and diagnostic replay of the actual same-call macro source ledger.
 * Does not change generation, classify a mountain foot, or solve water. */
public final class ValleySourceMeasurementGate {
    private static final long GOLD=6542668978087074185L;
    private static final String BASE="ef5d8c9840eb1bdf06a0b8fb821153eb4be58afae17cfd4d6061c2cf28dbe650",A="d7ef24999513e001309333a7bdc690f4f2b0daac80bfc654f5a794cf62534d8d";
    private static final String HEADER="evidence\tregion\tidentity\tseed\tdimension\trules\tprofileVersion\tminBlockY\tmaxBlockYExclusive\tseaSurfacePlaneY\tproducerVersion\tepoch\tx\tz\tstep\tmacroStage\tmacroVersion\tmacroMode\tmacroStatus\tmacroY\th0Stage\th0Status\th0Y\tfirstAirAboveSolidY\thighestSolidBlockY\twaterState\twaterHeadY\twaterBlockCount\tpeakFootStatus";
    private static final Mapping M=new Mapping(new VerticalProfile(new WorldKey("09-public-macro-map",GOLD,"overworld","reference"),"S1a-test-overworld-v1",-64,320,63),0,160,64,304);
    private static long checks;
    private static void ck(boolean ok,String label){if(!ok)throw new AssertionError(label);checks++;}
    private static void bit(double expected,double actual,String name){ck(Double.doubleToRawLongBits(expected)==Double.doubleToRawLongBits(actual),"same-source "+name+" expected="+Double.toHexString(expected)+" actual="+Double.toHexString(actual));}
    private static String sha(Path p)throws Exception{return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(Files.readAllBytes(p)));}
    private static String h(double v){return Double.toHexString(v);}
    private static String h(OptionalDouble v){return v.isPresent()?h(v.getAsDouble()):"NA";}
    private static String n(OptionalInt v){return v.isPresent()?Integer.toString(v.getAsInt()):"NA";}
    private static void line(BufferedWriter w,String... x)throws IOException{w.write(String.join("\t",x));w.newLine();}
    private static BufferedWriter file(Path out,String name,String header)throws IOException{var w=Files.newBufferedWriter(out.resolve(name),StandardCharsets.UTF_8,StandardOpenOption.CREATE_NEW);if(header!=null){w.write(header);w.newLine();}return w;}
    private record Key(long seed,Column col){}
    private record Row(List<String> v){
        Row(String s){this(List.of(s.split("\t",-1)));}
        Key key(){return new Key(Long.parseLong(v.get(3)),new Column(Integer.parseInt(v.get(12)),Integer.parseInt(v.get(13))));}
        boolean same(Row o){return o!=null&&v.getFirst().equals(o.v.getFirst())&&v.subList(2,14).equals(o.v.subList(2,14))&&v.subList(15,29).equals(o.v.subList(15,29));}
        void write(BufferedWriter out)throws IOException{line(out,v.toArray(String[]::new));}
    }
    private static void same(Row q,Row r,String why){ck(q!=null&&q.key().equals(r.key())&&q.same(r),why+" "+r.key());}
    private static int read(Path input,String expected,int expectedCount,boolean novel,Map<Key,Row> all)throws Exception{
        ck(sha(input).equals(expected),"frozen earlier evidence hash");int rows=0,added=0;
        try(var in=Files.newBufferedReader(input,StandardCharsets.UTF_8)){
            ck(HEADER.equals(in.readLine()),"earlier same data schema");String t;
            while((t=in.readLine())!=null){var r=new Row(t);var f=r.v();ck(f.size()==29,"earlier exact row extent");
                ck(f.get(0).equals("ACTUAL_H0_RESEARCH_ONLY")&&f.get(2).equals("09-public-macro-map")&&f.get(4).equals("overworld")&&f.get(5).equals("reference")&&f.get(6).equals("S1a-test-overworld-v1")&&f.get(7).equals("-64")&&f.get(8).equals("320")&&f.get(9).equals("63")&&f.get(10).equals(M.revision().producerVersion())&&f.get(11).equals("0"),"earlier complete identity and revision");
                ck(f.get(15).equals(MacroGrid4.STAGE)&&f.get(16).equals(MacroGrid4.VERSION)&&f.get(18).equals("RESOLVED")&&f.get(20).equals(InitialSurfaceH0.STAGE)&&f.get(21).equals("RESOLVED_H0")&&f.get(25).equals("UNKNOWN")&&f.get(26).equals("NA")&&f.get(27).equals("NA")&&f.get(28).equals("OPEN_NOT_RECOGNIZED"),"earlier resolved initial geometry only");
                var prev=all.putIfAbsent(r.key(),r);if(prev!=null){ck(!novel,"S1b2a new rows overlap original");same(prev,r,"earlier repeated coordinate");}else added++;rows++;
            }
        }
        ck(rows==expectedCount,"entire earlier table retained");return added;
    }
    private static Row actual(Column c,MacroPrior prior,String region,int pitch){
        var p=M.revision().profile();var s=generate(M,M.revision(),c,prior);var b=discretize(M.revision(),c,s.bed(),s.water()).orElse(null);
        ck(s.prior()==prior&&prior.profile().equals(p)&&prior.column().equals(c)&&s.bed().revision().equals(M.revision())&&s.water().revision().equals(M.revision()),"same authoritative receipt/revision");
        ck(s.water().state()==WaterState.UNKNOWN&&s.water().waterHeadY().isEmpty(),"no water conclusion");
        if(s.status()==InitialSurfaceH0.Status.RESOLVED_H0)ck(b!=null&&b.firstAirAboveSolidY()==(int)Math.ceil(s.bed().solidTopY().orElseThrow())&&b.waterBlockCount().isEmpty(),"shared candidate whole-block conversion");
        else ck(b==null&&s.bed().solidTopY().isEmpty(),"unavailable bed never gains numeric geometry");
        return new Row(List.of("ACTUAL_H0_RESEARCH_ONLY",region,p.world().identity(),Long.toString(p.world().seed()),p.world().dimension(),p.world().rules(),p.version(),Integer.toString(p.minBlockY()),Integer.toString(p.maxBlockYExclusive()),Integer.toString(p.seaSurfaceY()),M.revision().producerVersion(),Long.toString(M.revision().epoch()),Integer.toString(c.x()),Integer.toString(c.z()),Integer.toString(pitch),prior.source().sourceStage(),prior.source().sourceVersion(),prior.source().mode().name(),prior.macroY().isPresent()?"RESOLVED":"UNRESOLVED",h(prior.macroY()),s.stage(),s.status().name(),h(s.bed().solidTopY()),b==null?"NA":Integer.toString(b.firstAirAboveSolidY()),b==null?"NA":n(b.highestSolidBlockY()),s.water().state().name(),h(s.water().waterHeadY()),b==null?"NA":n(b.waterBlockCount()),"OPEN_NOT_RECOGNIZED"));
    }
    private record Grid(String name,int x0,int x1,int z0,int z1,int pitch,int expectedNew){
        List<Column> points(){var p=new ArrayList<Column>();for(int z=z0;z<=z1;z+=pitch)for(int x=x0;x<=x1;x+=pitch)p.add(new Column(x,z));return p;}
        List<Column> replays(){int u=(x1-x0)/pitch,v=(z1-z0)/pitch,x=u/2,z=v/2,a=u/4,b=3*u/4,c=v/4,d=3*v/4;int[][] q={{0,0},{u,0},{0,v},{u,v},{x,0},{x,v},{0,z},{u,z},{a,c},{b,c},{a,d},{b,d},{a,z},{b,z},{x,c},{x,d}};return Arrays.stream(q).map(i->new Column(x0+i[0]*pitch,z0+i[1]*pitch)).toList();}
    }
    private static final List<Grid> PLAN=List.of(new Grid("valley-north8",21120,21568,-8832,-8688,8,774),new Grid("valley-south8",21120,21568,-8336,-8192,8,823),new Grid("peak-west1",20040,20072,-8560,-8528,1,922));
    private static long cpu(){return ManagementFactory.getThreadMXBean().getCurrentThreadCpuTime();}
    private static long heap(){return ManagementFactory.getMemoryMXBean().getHeapMemoryUsage().getUsed();}
    private static void metric(BufferedWriter out,String stage,int calls,long t,long c,long before)throws IOException{line(out,stage,Integer.toString(calls),Long.toString(System.nanoTime()-t),Long.toString(cpu()-c),Long.toString(before),Long.toString(heap()));}
    private static int samples(Map<Key,Row> data,Set<Key> newKeys,BufferedWriter out,BufferedWriter ledger,BufferedWriter metric)throws Exception{
        for(var g:PLAN){var p=g.points();var missing=p.stream().filter(c->!data.containsKey(new Key(GOLD,c))).toList();ck(missing.size()==g.expectedNew()&&p.size()<=TectonicContext.MAX_BATCH,"fixed novel count "+g.name());
            long t=System.nanoTime(),c=cpu(),before=heap();var priors=samplePriors(M.revision().profile(),missing);ck(priors.size()==missing.size(),"all requested rows");int unknown=0;
            for(int i=0;i<missing.size();i++){var r=actual(missing.get(i),priors.get(i),g.name(),g.pitch());ck(data.putIfAbsent(r.key(),r)==null&&newKeys.add(r.key()),"new unique world coordinate");r.write(out);if(!r.v().get(21).equals("RESOLVED_H0"))unknown++;}
            line(ledger,g.name(),Integer.toString(g.x0()),Integer.toString(g.x1()),Integer.toString(g.z0()),Integer.toString(g.z1()),Integer.toString(g.pitch()),Integer.toString(p.size()),Integer.toString(p.size()-missing.size()),Integer.toString(missing.size()),Integer.toString(missing.size()-unknown),Integer.toString(unknown));metric(metric,g.name(),missing.size(),t,c,before);
            System.out.println("FIXED_WINDOW "+g.name()+" total="+p.size()+" new="+missing.size()+" unknown="+unknown);
        }
        return newKeys.size();
    }
    private static void replay(Map<Key,Row> data,Set<Key> newKeys,BufferedWriter out,BufferedWriter metrics)throws Exception{
        var points=new ArrayList<Column>();for(var g:PLAN)points.addAll(g.replays());ck(new HashSet<>(points).size()==48,"48 fixed unique repeat points");long fresh=points.stream().filter(c->newKeys.contains(new Key(GOLD,c))).count();ck(fresh>0&&fresh<48,"actual newly sampled plus reused fixed points");
        var reverse=new ArrayList<>(points);Collections.reverse(reverse);var p=M.revision().profile();int count=0;
        for(var cols:List.of(points,reverse)){String label=count==0?"cold-forward":"cold-reverse";long t=System.nanoTime(),c=cpu(),before=heap();var priors=samplePriors(p,cols);
            for(int i=0;i<cols.size();i++){var r=actual(cols.get(i),priors.get(i),label,1);same(data.get(r.key()),r,"actual cold independent repeat");r.write(out);count++;}metric(metrics,label,cols.size(),t,c,before);}
        try(var owner=new TectonicContext(p.world()).openSession()){
            for(var cols:List.of(points,reverse)){String label=count==96?"owner-forward":"owner-warm-reverse";long t=System.nanoTime(),c=cpu(),before=heap();
                for(var col:cols){var r=actual(col,new MacroPrior(p,col,owner.macroHeight(col.point())),label,1);same(data.get(r.key()),r,"same owner actual repeat");r.write(out);count++;}metric(metrics,label,cols.size(),t,c,before);}
        }
        ck(count==192,"fixed 48x4 actual repeat");System.out.println("REPLAY unique=48 previouslyNew="+fresh+" previouslyReused="+(48-fresh)+" actual=192 identical");
    }
    private record Anchor(String label,int x,int z){Column col(){return new Column(x,z);}}
    // Five pre-authorized aligned central samples, other explicitly fixed
    // earlier coarse peak/valley/adjacent rise and north/south trough endpoints.
    private static final List<Anchor> ANCHORS=List.of(
        new Anchor("central-slope-start",21040,-8544),new Anchor("central-slope",21056,-8544),new Anchor("central-slope-break",21072,-8544),new Anchor("central-fine-min",21096,-8544),new Anchor("central-east-rise",21408,-8544),
        new Anchor("coarse-peak",20064,-8544),new Anchor("coarse-valley",21088,-8544),new Anchor("near-east-rise",21184,-8544),new Anchor("far-east-rise",21312,-8544),new Anchor("peak8-observed",20056,-8544),new Anchor("peak8-near-tie",20048,-8552),
        new Anchor("north-trough-last",21232,-8736),new Anchor("north-next-east-trough",21392,-8752),new Anchor("south-trough-last",21216,-8288),new Anchor("south-next-east-trough",21424,-8272));
    private static void add(Map<String,String> f,String name,double value){ck(Double.isFinite(value)&&f.putIfAbsent(name,h(value))==null,"diagnostic finite/unique field "+name);}
    private static void add(Map<String,String> f,String name,String value){ck(f.putIfAbsent(name,value)==null,"unique diagnostic field "+name);}
    private static void geology(Map<Key,Row> all,BufferedWriter out,BufferedWriter terms,BufferedWriter plates,BufferedWriter metrics)throws Exception{
        var p=M.revision().profile();Set<Column> seen=new HashSet<>();List<String> header=null;int pairRows=0,plateRows=0;long t=System.nanoTime(),c=cpu(),before=heap();
        try(var owner=new TectonicContext(p.world()).openSession()){
            for(var a:ANCHORS){Column col=a.col();ck(seen.add(col),"fixed anchor unique");var prior=new MacroPrior(p,col,owner.macroHeight(col.point()));var observed=actual(col,prior,"aligned-raw-recheck",1);same(all.get(observed.key()),observed,"public aligned anchor equals same stored H0");
                ck(prior.source().mode()==MacroGrid4.Mode.ALIGNED_EXACT,"raw vs public only aligned");var raw=owner.rawMacro(col.point());ck(raw.world().equals(p.world())&&raw.position().equals(col.point())&&raw.status()==MacroHeight.Status.RESOLVED,"actual aligned source lineage/status");
                var v=raw.values().orElseThrow();bit(prior.macroY().orElseThrow(),v.macroY(),"aligned public vs raw height");var g=raw.geometry().geometry().orElseThrow();var src=raw.geometry().source();var sed=src.sediment();ck(raw.geometry().sediment()==sed,"original same-call sediment source");
                var s=sed.values().orElseThrow();var b=sed.base().values().orElseThrow();var st=src.pair().structure().structure().orElseThrow();var ps=src.pair().structure().sag().base();var os=ps.supportedPair().oceanSupport().orElseThrow();var lip=src.lip().orElseThrow();var bg=ps.supportedPair().pair().background();var term=ps.supportedPair().pair();var lv=sed.base().lateCrust().orElseThrow().values().orElseThrow();var bs=ps.baseSupport().orElseThrow();
                ck(term==sed.base().pair()&&bg.world().equals(p.world())&&bg.position().equals(col.point()),"existing common pair lineage");
                // Read actual existing noise primitive by the original source
                // formula; replay its scalar composition, not a new generator.
                double land=s.land(),mtn=s.postReactMtn(),mask=1.0-.96*Math.max(0,Math.min(1,os.backArcW()));
                double along=mtn>0?1+.30*PlateGeometry.noise(GOLD^0x3A11EL,bg.frame().warpedXModel(),bg.frame().warpedZModel(),3400,2):1;
                double ridge=st.thickRidgeKm()*along*mask,plateau=st.thickPlatKm()*mask;
                double sial=ridge+plateau+s.reactThicknessKm()+g.paleoThicknessKm()+lip.landLipThickKm();
                double total=b.nominalBaseThicknessKmProxy()+sial+st.accrThickKm()+lip.lipOcThickKm()+st.trThickKm();
                double buoy=b.nominalBuoyancyKmProxy()+((3.30-2.80)/3.30)*sial+((3.30-2.72)/3.30)*st.accrThickKm()+((3.30-2.92)/3.30)*(lip.lipOcThickKm()+st.trThickKm());
                double rep=b.arcRepresentationWeight(),wedge=rep>1e-4?(st.arcWedgeDb()/Math.max(1e-4,bs.arcRepW()))*rep:0.0;
                double cratH=s.landSag().map(SedimentBase.LandSag::cratH).orElse(0.0),swell=src.thermalSwell().orElseThrow(),gamma=1000.0/22.0;
                double thermal=b.thermalBuoyancyKmProxy()+wedge+swell+(st.shoulder()*land+cratH)/gamma;
                double sag=Math.max(0.0,b.preSedimentBaseY()-s.afterSagY());
                // Independent older literal Airy formula; deliberately does
                // not call IsostaticBase.airyElevation (the function tested).
                double seaBuoy=((3.30-2.80)/3.30)*33.0,db=buoy-seaBuoy+thermal,rad=Math.sqrt(db*db+.08*.08);
                double airy=63.0+.5*(gamma+24.2)*db+.5*(gamma-24.2)*(rad-.08),iso=airy-sag;
                bit(g.mountainEnvelope(),mtn*along*mask,"mountain envelope");bit(g.nominalSialThicknessKm(),sial,"nominal sial ledger");bit(g.nominalTotalThicknessKm(),total,"nominal total ledger");bit(g.buoyancyTotal(),buoy,"buoyancy ledger");bit(g.wedgeDb(),wedge,"wedge");bit(g.thermalTotal(),thermal,"thermal ledger");bit(g.sedimentSag(),sag,"sediment geometry sag");bit(g.isoFull(),iso,"Airy isostatic elevation");bit(v.uncappedY(),v.base()+v.tect()+v.detail(),"raw assembly");
                var f=new LinkedHashMap<String,String>();
                for(String[] kv:new String[][]{{"evidence","RAW_ALIGNED_SAME_SOURCE_LEDGER_ONLY"},{"anchor",a.label()},{"identity",p.world().identity()},{"seed",Long.toString(GOLD)},{"dimension",p.world().dimension()},{"rules",p.world().rules()},{"profileVersion",p.version()},{"producerVersion",M.revision().producerVersion()},{"epoch","0"},{"x",Integer.toString(a.x())},{"z",Integer.toString(a.z())},{"macroMode",prior.source().mode().name()},{"macroVersion",prior.source().sourceVersion()},{"rawVersion",raw.sourceVersion()},{"macroY",h(v.macroY())},{"h0Y",observed.v().get(22)},{"winnerPlate",Long.toString(bg.frame().winningPlateId())},{"activePlateSources",Integer.toString(bg.frame().active())},{"pairStatus",term.status().name()},{"pairTerms",Integer.toString(term.evaluatedTerms().size())},{"status","EXACT_SOURCE_LEDGER"}})add(f,kv[0],kv[1]);
                String[] names={"base","tect","detail","uncappedY","mountainEnvelope","mountainDelta","pairMtn","postReactMtn","alongFactor","backArcW","backArcSeaMask","structureRidgeKm","structurePlateauKm","adjustedRidgeKm","adjustedPlateauKm","reactThicknessKm","paleoThicknessKm","landLipThickKm","nominalSialKm","nominalBaseKm","accretionThicknessKm","oceanLipThickKm","transformThicknessKm","nominalTotalKm","baseBuoyancyKm","buoyancyTotalKm","baseThermalKm","wedgeDb","thermalSwellKm","shoulder","land","cratH","thermalTotalKm","seaBuoyKm","buoyancyAnomalyDb","airyBeforeSagY","sedimentSagY","isoFullY","foreland","folds","oceanRidgeProxy","oceanTrenchProxy","lipWeight","ridgeCoupledLipWeight","landLipWeight","oceanLipRel","landLipRel","microM2Rel","arcRepresentationWeight","arcRepSupportWeight","rawArcWedgeDb","preSedimentBaseY","afterSagY","warpedXModel","warpedZModel","pairDenominatorWeight"};
                double[] values={v.base(),v.tect(),v.detail(),v.uncappedY(),g.mountainEnvelope(),g.mountainDelta(),s.pairMtn(),mtn,along,os.backArcW(),mask,st.thickRidgeKm(),st.thickPlatKm(),ridge,plateau,s.reactThicknessKm(),g.paleoThicknessKm(),lip.landLipThickKm(),g.nominalSialThicknessKm(),b.nominalBaseThicknessKmProxy(),st.accrThickKm(),lip.lipOcThickKm(),st.trThickKm(),g.nominalTotalThicknessKm(),b.nominalBuoyancyKmProxy(),g.buoyancyTotal(),b.thermalBuoyancyKmProxy(),g.wedgeDb(),swell,st.shoulder(),land,cratH,g.thermalTotal(),seaBuoy,db,airy,g.sedimentSag(),g.isoFull(),g.foreland(),g.folds(),os.ridge(),os.trench(),lv.oceanLipWeight(),lv.ridgeCoupledLipWeight(),lip.landLipW(),lip.oceanLipRel(),lip.landLipRel(),lip.microM2Rel(),rep,bs.arcRepW(),st.arcWedgeDb(),b.preSedimentBaseY(),s.afterSagY(),bg.frame().warpedXModel(),bg.frame().warpedZModel(),term.denominatorWeight()};
                ck(names.length==values.length,"all diagnostic dimensions labeled");for(int i=0;i<names.length;i++)add(f,names[i],values[i]);
                var cols=List.copyOf(f.keySet());if(header==null){header=cols;line(out,cols.toArray(String[]::new));}else ck(cols.equals(header),"unchanged diagnostic schema");line(out,f.values().toArray(String[]::new));
                for(var q:term.evaluatedTerms()){line(terms,a.label(),Integer.toString(a.x()),Integer.toString(a.z()),Long.toString(q.plateA()),Long.toString(q.plateB()),h(q.eModel()),h(q.weight()),h(q.fade()),h(q.convergenceProxy()),h(q.shearProxy()),h(q.sideModel()),h(q.signedProxy()));pairRows++;}
                for(var q:bg.contributions()){line(plates,a.label(),Integer.toString(a.x()),Integer.toString(a.z()),Long.toString(q.plateId()),Boolean.toString(q.microPlate()),q.selection().name(),h(q.rawWeight()),h(q.deltaModel()),q.source().isPresent()?h(q.source().orElseThrow().crustProxy()):"NA");plateRows++;}
            }
        }
        ck(seen.size()==15,"all fixed aligned raw anchors");metric(metrics,"raw-aligned-source",seen.size()*2,t,c,before);System.out.println("RAW_SOURCE anchors=15 alignedExact=15 scalarLedgers="+(15*9)+" pairRows="+pairRows+" plateRows="+plateRows+" same-call proxies only");
    }
    public static void main(String[] args)throws Exception{
        if(args.length!=3)throw new IllegalArgumentException("usage: s1b1.tsv s1b2a.tsv output-directory");var data=new HashMap<Key,Row>();ck(read(Path.of(args[0]),BASE,22915,false,data)==21554,"old unique source rows");ck(read(Path.of(args[1]),A,20413,true,data)==20413&&data.size()==41967,"old S1b2a complete additions");var output=Path.of(args[2]);Files.createDirectory(output);var newKeys=new HashSet<Key>();
        try(var out=file(output,"actual-h0-additions.tsv",HEADER);var ledger=file(output,"sampling-ledger.tsv","region\tx0\tx1\tz0\tz1\tstep\trequestedWindowPoints\treusedUnique\tnewActual\tnewResolved\tnewUnavailable");var metrics=file(output,"resource-observations.tsv","stage\tnativeQueryCalls\twallNs\tcurrentThreadCpuNs\theapUsedBeforeBytes\theapUsedAfterBytes");var rep=file(output,"fixed-replays.tsv",HEADER);var geo=file(output,"source-ledger.tsv",null);var terms=file(output,"pair-terms.tsv","anchor\tx\tz\tplateA\tplateB\teModel\tweight\tfade\tconvergenceProxy\tshearProxy\tsideModel\tsignedProxy");var plates=file(output,"plate-contributions.tsv","anchor\tx\tz\tplateId\tmicroPlate\tselection\trawWeight\tdeltaModel\tcrustProxyOptional")){
            ck(samples(data,newKeys,out,ledger,metrics)==2519&&data.size()==44486,"all fixed new absolute anchors");replay(data,newKeys,rep,metrics);geology(data,geo,terms,plates,metrics);
        }
        System.out.println("S1B2B_VALLEY_SOURCE_PASS new=2519 totalUnique=44486 repeat=192 rawAnchors=15 checks="+checks+"; no certified mountain foot, no new source authority or generator change");
        for(String name:List.of("actual-h0-additions.tsv","sampling-ledger.tsv","fixed-replays.tsv","source-ledger.tsv","pair-terms.tsv","plate-contributions.tsv"))System.out.println("EVIDENCE "+name+" "+sha(output.resolve(name)));
    }
}

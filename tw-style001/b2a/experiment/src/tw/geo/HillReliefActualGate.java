package tw.geo;

import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.*;
import tw.core.WorldKey;
import static tw.geo.TectonicContext.Point;

/** Author test: pre-registered legacy actual samples, no synthetic geology. */
public final class HillReliefActualGate {
    private static final long GOLD=6542668978087074185L;
    private record Window(String id,long seed,int x,int z,boolean partial){}
    private static final List<Window> WINDOWS=List.of(
        new Window("gold_strong",GOLD,8192,-11264,false),
        new Window("gold_partial",GOLD,-18432,21504,true),
        new Window("gold_high",GOLD,20480,-8192,false),
        new Window("seed42_strong",42,-23040,-10752,false),
        new Window("seed42_partial",42,-15360,-18432,true),
        new Window("seed42_high",42,12288,-10752,false));
    private record Site(String id,long seed,Point p){}
    private record Observation(MacroHeight.Sample source,HillReliefExperiment.Result control,HillReliefExperiment.Result changed){}
    private int checks,invalid,positive,zero,coastRecomputed,volcanic;
    private void ck(boolean b,String msg){if(!b)throw new AssertionError(msg);checks++;}
    private void bits(double a,double b,String msg){ck(Double.doubleToRawLongBits(a)==Double.doubleToRawLongBits(b),msg);}
    private void close(double actual,double expected,double tol,String msg){
        ck(Double.isFinite(actual)&&Double.isFinite(expected)&&Math.abs(actual-expected)<=tol,msg+" "+actual+" != "+expected);}
    private void bad(Runnable f,String part){
        try{f.run();}catch(IllegalArgumentException e){ck(e.getMessage()!=null&&e.getMessage().contains(part),"wrong rejection "+e);invalid++;return;}
        throw new AssertionError("invalid accepted: "+part);
    }
    private static WorldKey world(long seed){return new WorldKey("09-public-macro-map",seed,"overworld","reference");}
    private static List<Site> sites(){
        List<Site> sites=new ArrayList<>();
        for(Window w:WINDOWS){
            for(int z=w.z-3;z<=w.z+3;z++)for(int x=w.x-3;x<=w.x+3;x++)
                sites.add(new Site(w.id,w.seed,new Point(x,z)));
            if(w.partial)for(int i=-3;i<=3;i++)if(i!=0){
                sites.add(new Site(w.id+"_x_transect",w.seed,new Point(w.x+i*64,w.z)));
                sites.add(new Site(w.id+"_z_transect",w.seed,new Point(w.x,w.z+i*64)));
            }
        }
        sites.add(new Site("gold_sea_diagnostic",GOLD,new Point(-11264,-20480)));
        sites.add(new Site("seed42_visible_volcano",42,new Point(7680,-7680)));
        // Two additional actual coastal adversarial witnesses first located
        // by the independent survey before the candidate gate ran.
        sites.add(new Site("gold_coast_positive_control",GOLD,new Point(-4608,-22272)));
        sites.add(new Site("seed42_coast_positive_control",42,new Point(7168,-8192)));
        return List.copyOf(sites);
    }
    private void config(){
        var k=world(GOLD);var old=HillReliefExperiment.bind(k,1);var newScope=HillReliefExperiment.bind(k,.75);
        ck(!old.digest().equals(newScope.digest()),"factor identity");
        ck(newScope.digest().equals(HillReliefExperiment.bind(world(42),.75).digest()),"config digest independent of seed");
        ck(newScope.canonical().contains("hill.factor=0x1.8p-1\n")&&newScope.canonical().contains(HillReliefExperiment.PARENT),"canonical factor/parent");
        ck(old.sourceWorld().equals(k)&&newScope.sourceWorld().equals(k),"owner unchanged");
        for(double f:new double[]{Double.NaN,Double.NEGATIVE_INFINITY,Double.POSITIVE_INFINITY,-0.0,0.0,-.75,.5,.8,Math.nextUp(.75),Math.nextDown(1.0)})
            bad(()->HillReliefExperiment.bind(k,f),"factor");
        bad(()->HillReliefExperiment.bind(null,.75),"source world");
        bad(()->HillReliefExperiment.bind(world(1),.75),"source world");
        bad(()->HillReliefExperiment.bind(new WorldKey("other",GOLD,"overworld","reference"),.75),"source world");
        bad(()->HillReliefExperiment.bind(new WorldKey(k.identity(),GOLD,"nether","reference"),.75),"source world");
        bad(()->HillReliefExperiment.bind(new WorldKey(k.identity(),GOLD,"overworld","future"),.75),"source world");
        bad(()->newScope.compare(null),"source receipt");
        var p=new Point(0,0);
        bad(()->newScope.compare(new TectonicContext(world(42)).rawMacro(p)),"source receipt");
        var other=new WorldKey("other",GOLD,"overworld","reference");
        bad(()->newScope.compare(new TectonicContext(other).rawMacro(p)),"source receipt");
        var otherRules=new WorldKey(k.identity(),GOLD,"overworld","future");
        bad(()->newScope.compare(new TectonicContext(otherRules).rawMacro(p)),"source receipt");
        System.out.println("EXPERIMENT_CONFIG\t"+newScope.digest()+"\t"+old.digest());
    }
    private static Observation assess(MacroHeight.Sample source,HillReliefExperiment.Scope control,HillReliefExperiment.Scope changed){
        return new Observation(source,control.compare(source),changed.compare(source));
    }
    private static Map<Site,Observation> observe(List<Site> points,boolean reverse,boolean warm){
        Map<Site,Observation> out=new HashMap<>();var order=reverse?points.reversed():points;
        for(long seed:new long[]{GOLD,42}){
            var k=world(seed);var control=HillReliefExperiment.bind(k,1);var changed=HillReliefExperiment.bind(k,.75);
            try(var session=new TectonicContext(k).openSession()){
                if(warm)for(Site s:points)if(s.seed==seed)session.rawMacro(s.p);
                for(Site s:order)if(s.seed==seed){
                    var source=session.rawMacro(s.p);
                    if(out.put(s,assess(source,control,changed))!=null)throw new AssertionError("duplicate site");
                }
            }
        }
        return out;
    }
    private void same(Observation a,Observation b){
        ck(a.source.equals(b.source),"raw source replay");
        ck(a.control.baseline().equals(b.control.baseline())&&a.control.candidate().equals(b.control.candidate()),"no-op replay");
        ck(a.changed.baseline().equals(b.changed.baseline())&&a.changed.candidate().equals(b.changed.candidate())
                &&a.changed.status()==b.changed.status()&&a.changed.digest().equals(b.changed.digest()),"conditional replay");
    }
    private void validate(Site site,Observation o,Map<Site,Double> frozen){
        var source=o.source;var one=o.control;var alt=o.changed;
        ck(source.status()==MacroHeight.Status.RESOLVED,"unresolved fixed source: "+site);
        ck(source.world().equals(world(site.seed))&&source.position().equals(site.p),"source identity");
        ck(one.source()==source&&alt.source()==source&&one.status()==HillReliefExperiment.Status.CONDITIONAL_CENTER_DIAGNOSTIC
                &&alt.status()==one.status(),"research receipt");
        var g=source.geometry().geometry().orElseThrow();
        var b=alt.baseline().orElseThrow();var c=alt.candidate().orElseThrow();
        ck(b.equals(source.geometry().centerBase().orElseThrow())&&b.equals(one.baseline().orElseThrow())
                &&b.equals(one.candidate().orElseThrow()),"old exact center and no-op");
        var raw=source.values().orElseThrow();
        if(frozen.containsKey(site))bits(raw.macroY(),frozen.get(site),"frozen actual macro anchor");
        ck(g.hillProvince()>=0&&g.hillProvince()<=1&&g.hillRelief()>=0&&g.hillRelief()<=20,
                "existing bounded hill source");
        bits(g.hillRelief(),g.hillProvince()*100*.20,"existing source formula");
        bits(b.base(),c.base(),"base unchanged");
        close(c.tect()-b.tect(),-.25*g.hillRelief(),16*(Math.ulp(c.tect())+Math.ulp(b.tect())+Math.ulp(g.hillRelief())+Math.ulp(g.isoFull())),"only direct hill tect decrement");
        var x=TectonicContext.modelCoordinate(site.p.worldX());var z=TectonicContext.modelCoordinate(site.p.worldZ());
        double coastGate=PairCrust.bell((c.base()+c.tect()+g.regionalDetail()-IsostaticBase.NATIVE_SEA_DATUM_Y)/30)*PairCrust.bell((g.coastCrust()-.55)/.42);
        double coastRel=coastGate>0?coastGate*22*PlateGeometry.perlinFbmP(site.seed^0xC0A58L,x,z,1024,6,.78):0;
        bits(c.coastGate(),coastGate,"new coast gate from corresponding recomposed tect");
        bits(c.coastRelief(),coastRel,"source-specific coast detail");
        bits(c.detail(),g.regionalDetail()+coastRel,"detail residual");
        bits(c.uncappedY(),c.base()+c.tect()+c.detail(),"conditional center arithmetic");
        bits(c.queryWithoutVisibleVolcanoY(),c.uncappedY(),"no visible volcanic terms");
        close(c.uncappedY()-b.uncappedY(),-.25*g.hillRelief()+coastRel-b.coastRelief(),
                32*(Math.ulp(c.uncappedY())+Math.ulp(b.uncappedY())+Math.ulp(g.isoFull())+Math.ulp(g.hillRelief())),"total delta incl coast feedback");
        if(g.hillRelief()==0){ck(b.equals(c),"zero hill support unchanged (all fields)");zero++;}
        else{
            positive++;
            if(b.coastGate()==0&&c.coastGate()==0)ck(c.uncappedY()<b.uncappedY(),"positive inland hill lowers center");
            if(b.coastGate()!=c.coastGate()||b.coastRelief()!=c.coastRelief())coastRecomputed++;
        }
        if(raw.hotspotRelief()!=0||raw.arcRelief()!=0||raw.coreBaseDelta()!=0)volcanic++;
        if(site.id.contains("high")||site.id.equals("gold_sea_diagnostic"))bits(g.hillRelief(),0,"registered inactive control");
        if(site.id.contains("strong"))ck(g.hillRelief()>0,"registered strong supported site");
        if(site.id.contains("coast_positive"))ck(g.hillRelief()>0&&b.coastGate()>0&&b.coastGate()!=c.coastGate(),"independent coastal adversarial support");
        if(site.id.equals("seed42_visible_volcano"))ck(raw.hotspotRelief()!=0||raw.arcRelief()!=0||raw.coreBaseDelta()!=0,"volcanic separation control");
    }
    private static Map<Site,Double> historical(List<Site> points,Path fixture)throws Exception{
        Map<String,Double> lookup=new HashMap<>();
        for(String line:Files.readAllLines(fixture).stream().skip(1).toList()){
            var t=line.split("\t",-1);
            if(!t[0].equals("OLD_REFERENCE"))continue;
            lookup.put(t[1]+":"+Double.parseDouble(t[2])+":"+Double.parseDouble(t[3]),Double.parseDouble(t[8]));
        }
        Map<Site,Double> out=new HashMap<>();
        for(Site s:points){Double known=lookup.get(s.seed+":"+s.p.worldX()+":"+s.p.worldZ());if(known!=null)out.put(s,known);}
        return out;
    }
    private static String hex(double d){return Double.toHexString(d);}
    private static String component(NonVolcanicMacro.Components v){return String.join("\t",hex(v.base()),hex(v.tect()),hex(v.detail()),
            hex(v.coastGate()),hex(v.coastRelief()),hex(v.uncappedY()),hex(v.queryWithoutVisibleVolcanoY()));}
    private void run(Path fixture,Path output,boolean reverse)throws Exception{
        config();var sites=sites();ck(sites.size()==322&&sites.stream().map(s->s.seed+":"+s.p).distinct().count()==322,"320 pre-registered plus 2 adversarial distinct sites");
        var historical=historical(sites,fixture);ck(historical.size()>=8,"actual frozen anchors");
        var actual=observe(sites,reverse,false);var warmed=observe(sites,!reverse,true);
        ExecutorService pool=Executors.newFixedThreadPool(2);
        try{
            List<Site> overlap=sites.stream().filter(s->s.p.worldX()==Math.rint(s.p.worldX())&&
                    ((int)s.p.worldX()&3)==0&&((int)s.p.worldZ()&3)==0).toList();
            var f=pool.submit(()->observe(overlap,reverse,false));var g=pool.submit(()->observe(overlap,!reverse,true));
            var a=f.get();var b=g.get();
            for(Site s:overlap){same(actual.get(s),a.get(s));same(a.get(s),b.get(s));}
            System.out.println("THREAD_OVERLAP\t"+overlap.size());
        }finally{pool.shutdownNow();}
        var rows=new ArrayList<String>();
        rows.add("site\tseed\tx\tz\trawStatus\tstatus\thillProvince\thillRelief\tlandProxy\tmountainEnvelope\tregionalDetail\tcoastCrust\tisoFull\thotspot\tarc\tcoreDelta\trawMacroY\tbase_base\tbase_tect\tbase_detail\tbase_coastGate\tbase_coastRelief\tbase_centerY\tbase_queryY\tcandidate_base\tcandidate_tect\tcandidate_detail\tcandidate_coastGate\tcandidate_coastRelief\tcandidate_centerY\tcandidate_queryY\tconfigDigest");
        for(Site s:sites){
            var a=actual.get(s);same(a,warmed.get(s));validate(s,a,historical);
            var src=a.source;var geo=src.geometry().geometry().orElseThrow();var v=src.values().orElseThrow();
            rows.add(String.join("\t",s.id,Long.toString(s.seed),hex(s.p.worldX()),hex(s.p.worldZ()),src.status().name(),a.changed.status().name(),
                    hex(geo.hillProvince()),hex(geo.hillRelief()),hex(src.geometry().sediment().values().orElseThrow().land()),
                    hex(geo.mountainEnvelope()),hex(geo.regionalDetail()),hex(geo.coastCrust()),hex(geo.isoFull()),
                    hex(v.hotspotRelief()),hex(v.arcRelief()),hex(v.coreBaseDelta()),hex(v.macroY()),
                    component(a.changed.baseline().orElseThrow()),component(a.changed.candidate().orElseThrow()),a.changed.digest()));
        }
        ck(positive>0&&zero>0&&coastRecomputed>=2&&volcanic>=1,"actual effect coverage");
        Files.writeString(output,String.join("\n",rows)+"\n",StandardCharsets.UTF_8);
        System.out.printf(Locale.ROOT,"B2A_CONDITIONAL_CENTER_PASS sites=%d historical=%d positive=%d zero=%d coastRecomputed=%d visibleVolcanoSites=%d checks=%d invalidRejected=%d%n",
                sites.size(),historical.size(),positive,zero,coastRecomputed,volcanic,checks,invalid);
    }
    public static void main(String[] args)throws Exception{
        if(args.length!=3||(!args[2].equals("forward")&&!args[2].equals("reverse")))throw new IllegalArgumentException("fixture output forward|reverse");
        new HillReliefActualGate().run(Path.of(args[0]),Path.of(args[1]),args[2].equals("reverse"));
    }
}

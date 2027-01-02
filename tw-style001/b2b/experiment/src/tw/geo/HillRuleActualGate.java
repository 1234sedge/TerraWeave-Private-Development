package tw.geo;

import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.*;
import java.util.concurrent.*;
import tw.core.*;
import tw.surface.InitialSurfaceH0;
import tw.surface.SurfaceContract;
import static tw.surface.SurfaceContract.*;
import static tw.geo.PlateGeometry.Scratch;
import static tw.geo.TectonicContext.Point;

/** Actual B2b authority regression. Original B2a samples are frozen, new
 * regional and exterior points use existing typed query contracts. */
public final class HillRuleActualGate {
    private static final long GOLD=6542668978087074185L;
    private record Position(long seed,Point p){}
    private record Site(String kind,Position position,String[] b2a){}
    private record Read(MacroHeight.Sample raw,MacroGrid4.Sample grid,InitialSurfaceH0.Sample h0){}
    private record Pair(Read old,Read next){}
    private record Halo(long seed,int ox,int oz,int corner,int dx,int dz,double x,double z,double expected){}
    private int checks,rejected,positive,rawChanged,gridChanged,h0Changed,seaCross,climateChanged,haloChanged,activeGuardChanged;
    private void ck(boolean b,String m){if(!b)throw new AssertionError(m);checks++;}
    private void bits(double a,double b,String m){ck(Double.doubleToRawLongBits(a)==Double.doubleToRawLongBits(b),m+" "+a+" != "+b);}
    private void bad(Runnable f){try{f.run();}catch(IllegalArgumentException ok){rejected++;checks++;return;}throw new AssertionError("accepted invalid");}
    private static String h(double x){return Double.toHexString(x);}
    private static double d(String[] a,int n){return Double.parseDouble(a[n]);}
    private static int i(String[] a,int n){return Integer.parseInt(a[n]);}
    private static WorldKey old(long seed){return new WorldKey("09-public-macro-map",seed,"overworld","reference");}
    private static WorldKey next(long seed){return HillResearchRule.candidateWorld(old(seed));}
    private static VerticalProfile profile(WorldKey k){return new VerticalProfile(k,"S1a-test-overworld-v1",-64,320,63);}
    private static InitialSurfaceH0.Mapping mapping(VerticalProfile p){return new InitialSurfaceH0.Mapping(p,0,160,64,304);}
    private void config()throws Exception{
        String digest=HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(HillResearchRule.CANONICAL.getBytes(StandardCharsets.UTF_8)));
        ck(digest.equals(HillResearchRule.DIGEST)&&HillResearchRule.RULES.equals(HillResearchRule.PREFIX+digest),"canonical exact digest");
        ck(HillResearchRule.CANONICAL.contains("hillReliefScale=0x1.8p-1\n"),"canonical actual scale");
        for(long s:new long[]{GOLD,42}){
            var a=old(s);var b=next(s);ck(!a.equals(b)&&a.identity().equals(b.identity())&&a.seed()==b.seed()&&a.dimension().equals(b.dimension()),"only rules change");
            bits(HillResearchRule.scaleFor(a),1,"old scale");bits(HillResearchRule.scaleFor(b),.75,"new scale");
            ck(b.equals(new WorldKey(a.identity(),s,a.dimension(),HillResearchRule.RULES)),"fixed exact identity reconstructs");
            bad(()->HillResearchRule.candidateWorld(b));
            var unknown=new WorldKey(a.identity(),s,a.dimension(),"opaque-old");
            bits(HillResearchRule.scaleFor(unknown),1,"opaque old rule preserved");
            bad(()->HillResearchRule.candidateWorld(unknown));
        }
        for(String r:List.of(HillResearchRule.PREFIX,HillResearchRule.PREFIX+"0",HillResearchRule.RULES+" ",HillResearchRule.RULES+"\n",
                HillResearchRule.PREFIX+HillResearchRule.DIGEST.toUpperCase(Locale.ROOT),HillResearchRule.PREFIX+"0".repeat(64)))
            bad(()->new WorldKey("research",GOLD,"overworld",r));
        bad(()->HillResearchRule.scaleFor(null));bad(()->HillResearchRule.candidateWorld(null));
    }
    private static List<Site> sites(Path b2a)throws Exception{
        var rows=Files.readAllLines(b2a);var sites=new LinkedHashMap<Position,Site>();
        for(String r:rows.subList(1,rows.size())){
            var a=r.split("\t",-1);var p=new Position(Long.parseLong(a[1]),new Point(d(a,2),d(a,3)));
            if(sites.put(p,new Site(a[0],p,a))!=null)throw new AssertionError("duplicate B2a prior");
        }
        if(sites.size()!=322)throw new AssertionError("B2a fixed plan");
        for(long seed:new long[]{GOLD,42}){
            int cx=seed==GOLD?-18368:-15296,cz=seed==GOLD?21568:-18368;
            for(int iz=-4;iz<=4;iz++)for(int ix=-4;ix<=4;ix++){
                var p=new Position(seed,new Point(cx+ix*128,cz+iz*128));sites.putIfAbsent(p,new Site("regional256",p,null));
            }
            // All four 1024 lattice nodes inside the fixed regional window.
            int x=seed==GOLD?-18176:-15104,z=seed==GOLD?21760:-18176;
            for(int dx:new int[]{-512,0})for(int dz:new int[]{-512,0}){
                var p=new Position(seed,new Point(x+dx,z+dz));sites.putIfAbsent(p,new Site("regional1024",p,null));
            }
        }
        return List.copyOf(sites.values());
    }
    private static Read read(TectonicContext.Session session,VerticalProfile p,InitialSurfaceH0.Mapping m,Point point){
        var a=session.rawMacro(point);var g=session.macroHeight(point);var c=new Column((int)point.worldX(),(int)point.worldZ());
        var prior=new MacroPrior(p,c,g);
        return new Read(a,g,InitialSurfaceH0.generate(m,m.revision(),c,prior));
    }
    private static Map<Position,Pair> observe(List<Site> sites,boolean reverse,boolean warm){
        var out=new HashMap<Position,Pair>();var ord=reverse?sites.reversed():sites;
        for(long seed:new long[]{GOLD,42}){
            var a=profile(old(seed));var b=profile(next(seed));var m=mapping(a);var n=mapping(b);
            try(var x=new TectonicContext(a.world()).openSession();var y=new TectonicContext(b.world()).openSession()){
                if(warm)for(Site s:sites)if(s.position.seed==seed){x.rawMacro(s.position.p);x.macroHeight(s.position.p);y.rawMacro(s.position.p);y.macroHeight(s.position.p);}
                for(Site s:ord)if(s.position.seed==seed){var p=s.position;
                    out.put(p,new Pair(read(x,a,m,p.p),read(y,b,n,p.p)));}
            }
        }
        return out;
    }
    private void same(Read a,Read b){
        ck(a.raw.equals(b.raw)&&a.grid.equals(b.grid),"native source order/cache/thread");
        ck(a.h0.prior().equals(b.h0.prior())&&a.h0.bed().equals(b.h0.bed())&&a.h0.water().equals(b.h0.water())&&a.h0.status()==b.h0.status(),"actual H0 repeat");
    }
    private void same(Pair a,Pair b){same(a.old,b.old);same(a.next,b.next);}
    private void allGeometry(NonVolcanicMacro.Geometry a,NonVolcanicMacro.Geometry b)throws Exception{
        for(var c:a.getClass().getRecordComponents()){
            double x=(double)c.getAccessor().invoke(a),y=(double)c.getAccessor().invoke(b);
            bits(y,c.getName().equals("hillRelief")?x*.75:x,"only effective Geometry hillRelief changes: "+c.getName());
        }
    }
    private void center(NonVolcanicMacro.Components a,String[] r,int offset){
        double[] c={a.base(),a.tect(),a.detail(),a.coastGate(),a.coastRelief(),a.uncappedY(),a.queryWithoutVisibleVolcanoY()};
        for(int j=0;j<c.length;j++)bits(c[j],d(r,offset+j),"B2a independently frozen center field "+j);
    }
    private void raw(Site s,Pair pair)throws Exception{
        var a=pair.old;var b=pair.next;var pos=s.position;
        ck(a.raw.world().equals(old(pos.seed))&&b.raw.world().equals(next(pos.seed))
                &&a.raw.position().equals(pos.p)&&b.raw.position().equals(pos.p),"actual raw same coordinate/different owner");
        ck(a.raw.status()==MacroHeight.Status.RESOLVED&&b.raw.status()==MacroHeight.Status.RESOLVED,"fixed real raw resolved");
        var x=a.raw.geometry().geometry().orElseThrow();var y=b.raw.geometry().geometry().orElseThrow();
        allGeometry(x,y);
        if(x.hillRelief()>0)positive++;
        var av=a.raw.values().orElseThrow();var bv=b.raw.values().orElseThrow();
        bits(av.hotspotRelief(),bv.hotspotRelief(),"visible source preserved");
        bits(av.arcReliefRaw(),bv.arcReliefRaw(),"raw arc source preserved");
        bits(av.arcRelief(),bv.arcRelief(),"attenuated arc preserved");
        var ac=a.raw.geometry().centerBase().orElseThrow();var bc=b.raw.geometry().centerBase().orElseThrow();
        if(s.b2a!=null){
            bits(av.macroY(),d(s.b2a,16),"legacy frozen B2a actual full macro");
            center(ac,s.b2a,17);center(bc,s.b2a,24);
        }
        var comp=NonVolcanicMacro.compose(pos.seed,TectonicContext.modelCoordinate(pos.p.worldX()),TectonicContext.modelCoordinate(pos.p.worldZ()),y,bv.hotspotRelief(),bv.arcRelief());
        bits(comp.queryWithoutVisibleVolcanoY(),bv.queryWithoutVisibleVolcanoY(),"new complete macro uses new geometry");
        bits(comp.base(),bv.base(),"full macro base");bits(comp.detail(),bv.detail(),"full macro dependent detail");
        bits(comp.tect()+bv.coreBaseDelta(),bv.tect(),"full tect + candidate core");
        bits(NonVolcanicMacro.cap(bv.base()+bv.tect()+bv.detail()),bv.macroY(),"native cap unchanged");
        if(av.macroY()!=bv.macroY())rawChanged++;
        ck(a.grid.world().equals(old(pos.seed))&&b.grid.world().equals(next(pos.seed))&&a.grid.mode()==b.grid.mode(),"native grid identity/mode");
        if(a.grid.mode()==MacroGrid4.Mode.ALIGNED_EXACT||a.grid.mode()==MacroGrid4.Mode.VOLCANO_EXACT||a.grid.mode()==MacroGrid4.Mode.FRACTIONAL_EXACT){
            bits(a.grid.heightY().orElseThrow(),av.macroY(),"legacy exact grid");
            bits(b.grid.heightY().orElseThrow(),bv.macroY(),"new exact grid");
        }
        var ah=a.h0;var bh=b.h0;
        ck(ah.prior().source()==a.grid&&bh.prior().source()==b.grid&&ah.status()==InitialSurfaceH0.Status.RESOLVED_H0
                &&bh.status()==InitialSurfaceH0.Status.RESOLVED_H0,"actual H0 same owner source");
        ck(ah.water().state()==WaterState.UNKNOWN&&bh.water().state()==WaterState.UNKNOWN
                &&ah.water().waterHeadY().isEmpty()&&bh.water().waterHeadY().isEmpty(),"water unmodeled");
        double ga=a.grid.heightY().orElseThrow(),gb=b.grid.heightY().orElseThrow(),ha=ah.bed().solidTopY().orElseThrow(),hb=bh.bed().solidTopY().orElseThrow();
        if(ga!=gb)gridChanged++;if(ha!=hb)h0Changed++;
        ck((ga<63)==(ha<63)&&(ga>63)==(ha>63)&&(gb<63)==(hb<63)&&(gb>63)==(hb>63),"H0 same datum side as own prior");
        ck(Math.abs(hb-ha)<=Math.abs(gb-ga)+16*(Math.ulp(ha)+Math.ulp(hb)),"old H0 nonamplifying mapping retained");
        if((ha<63)!=(hb<63)||(ha>63)!=(hb>63))seaCross++;
        if(ga==gb)bits(ha,hb,"unchanged actual prior unchanged mapped surface");
    }
    private void climate(List<Site> sites,Map<Position,Pair> actual){
        for(long seed:new long[]{GOLD,42}){
            var a=new ClimateTerrainSupport(old(seed));var b=new ClimateTerrainSupport(next(seed));
            for(Site s:sites)if(s.position.seed==seed&&s.kind.startsWith("regional")){
                Point p=s.position.p;Pair vals=actual.get(s.position);double oa,ob;
                if(s.kind.equals("regional256")){
                    int x=((int)p.worldX()-64)/128,z=((int)p.worldZ()-64)/128;
                    ck(x*128+64==p.worldX()&&z*128+64==p.worldZ(),"actual aligned climate256");
                    oa=a.cell256(x,z).orElseThrow();ob=b.cell256(x,z).orElseThrow();
                }else{
                    int x=((int)p.worldX()-256)/512,z=((int)p.worldZ()-256)/512;
                    ck(x*512+256==p.worldX()&&z*512+256==p.worldZ(),"actual aligned climate1024");
                    var aa=a.cell1024(x,z).orElseThrow();var bb=b.cell1024(x,z).orElseThrow();
                    oa=aa.h();ob=bb.h();
                    for(var t:List.of(aa,bb)){
                        bits(t.land(),BudgetA2Consumer.land(t.h()),"support land proxy");
                        bits(t.elevation(),BudgetA2Consumer.elevation(t.h()),"support elevation");
                        bits(t.depth(),BudgetA2Consumer.depth(t.h()),"support depth");
                    }
                }
                bits(oa,vals.old.grid.heightY().orElseThrow(),"climate old node actual grid");
                bits(ob,vals.next.grid.heightY().orElseThrow(),"climate new node actual grid");
                if(oa!=ob)climateChanged++;
            }
            // A valid 1024 node and true planetary corner point with same absolute coordinate.
            int x=seed==GOLD?(-18176-256)/512:(-15104-256)/512;
            int z=seed==GOLD?(21760-256)/512:(-18176-256)/512;
            for(var s:List.of(a,b)){
                var c=s.cell1024(x,z).orElseThrow();
                bits(MacroGrid4.planetaryNode(s.world,2*x+1,2*z+1,0,0,0,s.scratch).orElseThrow(),c.h(),"planetary shared real node exact");
                var opposite=s.world.rules().equals("reference")?next(seed):old(seed);
                bad(()->MacroGrid4.climateNode(opposite,x,z,1024,s.scratch));
                bad(()->MacroGrid4.planetaryNode(opposite,2*x+1,2*z+1,0,0,0,s.scratch));
                bits(s.cell1024(x,z).orElseThrow().h(),c.h(),"cross-owner failed without cached scalar contamination");
            }
        }
    }
    private static List<Halo> halos(Path file)throws Exception{
        var map=new LinkedHashMap<String,Halo>();
        for(String ln:Files.readAllLines(file)){
            var a=ln.split("\t",-1);if(!a[0].equals("NODE"))continue;long seed=Long.parseLong(a[1]);
            if(seed!=GOLD&&seed!=42)continue;double x=d(a,9),z=d(a,10);
            if(Math.max(Math.abs(x),Math.abs(z))<=60_000_000)continue;
            map.putIfAbsent(seed+":"+x+":"+z,new Halo(seed,i(a,2),i(a,3),i(a,4),i(a,7)-i(a,5),i(a,8)-i(a,6),x,z,d(a,11)));
        }
        return List.copyOf(map.values());
    }
    private static double halo(Halo h,WorldKey w,Scratch s){
        return MacroGrid4.planetaryNode(w,h.ox,h.oz,h.corner,h.dx,h.dz,s).orElseThrow();
    }
    private void exterior(Path path,Path output,boolean reverse)throws Exception{
        var points=halos(path);ck(points.size()==128,"frozen two-seed exterior unique node count");
        var values=new HashMap<Halo,double[]>();var ord=reverse?points.reversed():points;
        for(long seed:new long[]{GOLD,42}){
            WorldKey a=old(seed),b=next(seed);var x=new Scratch(seed);var y=new Scratch(seed);
            for(Halo p:ord)if(p.seed==seed){
                double oa=halo(p,a,x),ob=halo(p,b,y);bits(oa,p.expected,"legacy real exterior oracle");
                ck(Double.isFinite(ob)&&NonVolcanicMacro.isCappedHeight(ob),"candidate actual exterior finite raw cap");
                values.put(p,new double[]{oa,ob});
            }
            for(Halo p:ord.reversed())if(p.seed==seed){
                var v=values.get(p);bits(halo(p,a,x),v[0],"legacy warm halo");bits(halo(p,b,y),v[1],"candidate warm halo");
            }
            var p=ord.stream().filter(q->q.seed==seed).findFirst().orElseThrow();
            var v=values.get(p);bad(()->halo(p,b,x));bad(()->halo(p,a,y));
            bits(halo(p,a,new Scratch(seed)),v[0],"legacy cold halo");bits(halo(p,b,new Scratch(seed)),v[1],"candidate cold halo");
        }
        var rows=new ArrayList<String>();rows.add("seed\tparentX\tparentZ\tcorner\tdx\tdz\txModel\tzModel\tlegacy\tcandidate");
        for(Halo p:points){var v=values.get(p);if(v[0]!=v[1])haloChanged++;rows.add(String.join("\t",Long.toString(p.seed),""+p.ox,""+p.oz,""+p.corner,""+p.dx,""+p.dz,h(p.x),h(p.z),h(v[0]),h(v[1])));}
        Files.writeString(output,String.join("\n",rows)+"\n",StandardCharsets.UTF_8);
    }
    private void guardAndVolcano(Path fixture,Map<Position,Pair> actual)throws Exception{
        for(long seed:new long[]{GOLD,42}){
            var p=new Point(seed==GOLD?-18432:-15360,seed==GOLD?21504:-18432);var pair=actual.get(new Position(seed,p));
            ck(pair!=null,"registered actual positive guard");
            double modelX=TectonicContext.modelCoordinate(p.worldX()),modelZ=TectonicContext.modelCoordinate(p.worldZ());
            var a=old(seed);var b=next(seed);var s=new Scratch(seed);
            double oa=VolcanicMemo.guarded(a,s,modelX,modelZ).orElseThrow();bits(oa,pair.old.raw.geometry().centerBase().orElseThrow().uncappedY(),"legacy actual guarded memo");
            bits(VolcanicMemo.guarded(a,s,modelX,modelZ).orElseThrow(),oa,"legacy hot memo");
            double nb=VolcanicMemo.guarded(b,s,modelX,modelZ).orElseThrow();bits(nb,pair.next.raw.geometry().centerBase().orElseThrow().uncappedY(),"candidate actual guarded memo");
            bits(VolcanicMemo.guarded(b,s,modelX,modelZ).orElseThrow(),nb,"candidate hot memo");
            ck(nb!=oa,"positive guard effect");
            ck(s.volcanicMemo.world.equals(b)&&s.volcanicMemo.guardedHits>0,"candidate memo owner bound");
            bits(VolcanicMemo.guarded(a,s,modelX,modelZ).orElseThrow(),oa,"memo owner reset restores legacy");
        }
        // Fixed historical real core-positive fixtures. No cherry-picking new
        // output. Separate scope for each old/new owner, inspect actual guarded
        // source misses (the original core actually called that memo).
        int active=0;
        for(String ln:Files.readAllLines(fixture).stream().skip(1).toList()){
            var f=ln.split("\t",-1);long seed=Long.parseLong(f[1]);if((seed!=GOLD&&seed!=42)||d(f,9)==0)continue;
            Point p=new Point(d(f,2),d(f,3));double x=TectonicContext.modelCoordinate(p.worldX()),z=TectonicContext.modelCoordinate(p.worldZ());
            var a=old(seed);var b=next(seed);var sa=new Scratch(seed);var sb=new Scratch(seed);
            var oa=MacroHeight.sample(a,p,x,z,sa).values().orElseThrow();
            var nb=MacroHeight.sample(b,p,x,z,sb).values().orElseThrow();
            bits(oa.coreBaseDelta(),d(f,9),"legacy nonzero actual volcanic core");
            ck(sa.volcanicMemo!=null&&sb.volcanicMemo!=null&&sa.volcanicMemo.guardedMisses>0&&sb.volcanicMemo.guardedMisses>0,"actual active guarded core path");
            active++;
            if(oa.coreBaseDelta()!=nb.coreBaseDelta())activeGuardChanged++;
            System.out.println(String.join("\t","ACTIVE_CORE",Long.toString(seed),h(p.worldX()),h(p.worldZ()),h(oa.coreBaseDelta()),h(nb.coreBaseDelta()),Long.toString(sa.volcanicMemo.guardedMisses),Long.toString(sb.volcanicMemo.guardedMisses)));
        }
        ck(active>0,"active volcanic guard witness");
    }
    private void priorOwnerNegative(Map<Position,Pair> actual){
        var p=new Position(GOLD,new Point(8192,-11264));var pair=actual.get(p);
        var a=pair.old.h0.prior();var b=pair.next.h0.prior();var m=mapping(a.profile());var n=mapping(b.profile());
        ck(!m.revision().equals(n.revision()),"full candidate revision distinct owner");
        bad(()->new MacroPrior(a.profile(),a.column(),b.source()));bad(()->new MacroPrior(b.profile(),b.column(),a.source()));
        bad(()->InitialSurfaceH0.generate(m,m.revision(),a.column(),b));bad(()->InitialSurfaceH0.generate(n,n.revision(),b.column(),a));
        bad(()->InitialSurfaceH0.generate(n,m.revision(),b.column(),b));
        bad(()->InitialSurfaceH0.generate(m,n.revision(),a.column(),a));
        var s=new Scratch(GOLD);var ga=MacroGrid4.sample(a.profile().world(),p.p,TectonicContext.modelCoordinate(p.p.worldX()),TectonicContext.modelCoordinate(p.p.worldZ()),s);
        bad(()->MacroGrid4.sample(b.profile().world(),p.p,TectonicContext.modelCoordinate(p.p.worldX()),TectonicContext.modelCoordinate(p.p.worldZ()),s));
        ck(MacroGrid4.sample(a.profile().world(),p.p,TectonicContext.modelCoordinate(p.p.worldX()),TectonicContext.modelCoordinate(p.p.worldZ()),s).equals(ga),"wrong owner unchanged warm grid");
    }
    private void run(Path b2a,Path fixtures,Path out,boolean reverse)throws Exception{
        config();
        var digest=HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(Files.readAllBytes(b2a)));
        ck(digest.equals("e2374923e60041206721d79a682692c514ab400fe07e0ded50390cc1949baf86"),"fixed B2a real oracle");
        var sites=sites(b2a);ck(sites.size()==492,"322 B2a + 162 regional256 + 8 regional1024");
        var actual=observe(sites,reverse,false);var warm=observe(sites,!reverse,true);
        var overlap=sites.stream().filter(s->s.kind.startsWith("regional")&&((int)s.position.p.worldX()&511)==64).limit(20).toList();
        var ex=Executors.newFixedThreadPool(2);
        try{var a=ex.submit(()->observe(overlap,reverse,false));var b=ex.submit(()->observe(overlap,!reverse,false));var aa=a.get();var bb=b.get();
            for(Site s:overlap){same(actual.get(s.position),aa.get(s.position));same(aa.get(s.position),bb.get(s.position));}
        }finally{ex.shutdownNow();}
        // Also exercise the actual public batch prior API, not only a directly
        // constructed prior with an authentic source and the same session.
        for(long seed:new long[]{GOLD,42})for(WorldKey k:List.of(old(seed),next(seed))){
            var segment=sites.stream().filter(s->s.position.seed==seed).toList();
            var cols=segment.stream().map(s->new Column((int)s.position.p.worldX(),(int)s.position.p.worldZ())).toList();
            var p=profile(k);var m=mapping(p);var priors=SurfaceContract.samplePriors(p,cols);
            for(int j=0;j<segment.size();j++){var pair=actual.get(segment.get(j).position);
                var read=k.rules().equals("reference")?pair.old:pair.next;
                var prior=priors.get(j);ck(prior.equals(read.h0.prior()),"public actual batch prior same");
                ck(InitialSurfaceH0.generate(m,m.revision(),cols.get(j),prior).bed().equals(read.h0.bed()),"public H0 batch same");
            }
        }
        var rows=new ArrayList<String>();
        rows.add("site\tseed\tx\tz\tlegacyHill\tcandidateHill\tlegacyCenter\tcandidateCenter\tlegacyRaw\tcandidateRaw\tmode\tlegacyGrid\tcandidateGrid\tlegacyH0\tcandidateH0\tlegacyCore\tcandidateCore\twater\trules");
        for(var s:sites){
            var p=s.position;var q=actual.get(p);same(q,warm.get(p));raw(s,q);
            var a=q.old;var b=q.next;var av=a.raw.values().orElseThrow();var bv=b.raw.values().orElseThrow();
            rows.add(String.join("\t",s.kind,Long.toString(p.seed),h(p.p.worldX()),h(p.p.worldZ()),
                h(a.raw.geometry().geometry().orElseThrow().hillRelief()),h(b.raw.geometry().geometry().orElseThrow().hillRelief()),
                h(a.raw.geometry().centerBase().orElseThrow().uncappedY()),h(b.raw.geometry().centerBase().orElseThrow().uncappedY()),
                h(av.macroY()),h(bv.macroY()),a.grid.mode().name(),h(a.grid.heightY().orElseThrow()),h(b.grid.heightY().orElseThrow()),
                h(a.h0.bed().solidTopY().orElseThrow()),h(b.h0.bed().solidTopY().orElseThrow()),h(av.coreBaseDelta()),h(bv.coreBaseDelta()),"UNKNOWN",b.raw.world().rules()));
        }
        priorOwnerNegative(actual);climate(sites,actual);exterior(fixtures.resolve("planetary-native.tsv"),out.resolve("halo.tsv"),reverse);
        guardAndVolcano(fixtures.resolve("volcanic-visible-native.tsv"),actual);
        ck(positive>0&&rawChanged>0&&gridChanged>0&&h0Changed>0&&climateChanged>0,"actual route effect not merely label");
        Files.writeString(out.resolve("actual.tsv"),String.join("\n",rows)+"\n",StandardCharsets.UTF_8);
        System.out.printf(Locale.ROOT,"B2B_ACTUAL_AUTHORITY_PASS sites=%d overlapThreads=%d positiveHill=%d rawChanged=%d gridChanged=%d h0Changed=%d seaSideChanged=%d climateChanged=%d haloChanged=%d activeCoreDeltaChanged=%d checks=%d invalidRejected=%d\n",
                sites.size(),overlap.size(),positive,rawChanged,gridChanged,h0Changed,seaCross,climateChanged,haloChanged,activeGuardChanged,checks,rejected);
    }
    public static void main(String[] a)throws Exception{
        if(a.length!=4||(!a[3].equals("forward")&&!a[3].equals("reverse")))throw new IllegalArgumentException("b2aTSV fixtureDir outputDir forward|reverse");
        new HillRuleActualGate().run(Path.of(a[0]),Path.of(a[1]),Path.of(a[2]),a[3].equals("reverse"));
    }
}

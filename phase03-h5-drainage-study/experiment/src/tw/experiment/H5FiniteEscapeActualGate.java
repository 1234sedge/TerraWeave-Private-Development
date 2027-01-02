package tw.experiment;

import java.util.*;
import java.nio.file.*;
import java.math.BigDecimal;
import tw.core.WorldKey;
import tw.geo.AirReferenceScope;
import tw.hydro.SurfaceDrainage;
import tw.hydro.BasinStorage;
import tw.surface.InitialSurfaceH0;
import static tw.surface.SurfaceContract.*;
import static tw.hydro.SurfaceDrainage.*;

/** Fixed real finite cut geometry audit. Reuses original H3 binding,
 * SurfaceDrainage and BasinStorage. Test-only threshold connectivity
 * witness verifies a returned geometric bound; not a new drainage solver,
 * no water volume inputs, terrain filling or physical outlet assumptions. */
public final class H5FiniteEscapeActualGate {
    static final long GOLD=6542668978087074185L;
    static int checks,invalid;
    static final int[][] D4={{-1,0},{1,0},{0,-1},{0,1}},D8={{-1,-1},{0,-1},{1,-1},{-1,0},{1,0},{-1,1},{0,1},{1,1}};
    record Window(long seed,Column anchor,List<Grid> g){}
    static final List<Window> WINDOWS=List.of(
        new Window(GOLD,new Column(20864,-9600),List.of(new Grid(20860,-9604,9,9,1),new Grid(20856,-9608,17,17,1),new Grid(20852,-9612,25,25,1))),
        new Window(42,new Column(-9297,-6114),List.of(new Grid(-9301,-6118,9,9,1),new Grid(-9305,-6122,17,17,1),new Grid(-9308,-6128,25,25,1))));
    static void ck(boolean b,String why){if(!b)throw new AssertionError(why);checks++;}
    static void bad(Runnable r){try{r.run();}catch(IllegalArgumentException e){invalid++;return;}throw new AssertionError("expected rejection");}
    static InitialSurfaceH0.Mapping mapping(long seed,long epoch){
        return new InitialSurfaceH0.Mapping(new VerticalProfile(new WorldKey("09-public-macro-map",seed,"overworld","reference"),"S1a-test-overworld-v1",-64,320,63),epoch,160,64,304);
    }
    static List<Column> columns(Grid g){var out=new ArrayList<Column>();for(int i=0;i<g.size();i++)out.add(g.column(i));return out;}
    static boolean inside(Grid g,Column c){return c.x()>=g.x0()&&c.x()<g.x0()+g.width()&&c.z()>=g.z0()&&c.z()<g.z0()+g.height();}
    static boolean edge(Grid g,Column c){return c.x()==g.x0()||c.x()==g.x0()+g.width()-1||c.z()==g.z0()||c.z()==g.z0()+g.height()-1;}
    static String y(OptionalDouble x){return x.isPresent()?Double.toHexString(x.getAsDouble()):"NA";}
    static String n(OptionalInt x){return x.isPresent()?Integer.toString(x.getAsInt()):"NA";}
    static double height(Result r,Column c){return r.node(c).bed().solidTopY().orElseThrow();}
    static double escape(Result r,Column c){return r.node(c).hypotheticalEscapeY().orElseThrow();}
    static String cc(Column c){return c.x()+","+c.z();}
    static BigDecimal exact(double v){return new BigDecimal(v);}
    static Result crop(AirReferenceScope scope,Grid g,boolean reverse){
        var r=H3AssumedRunoff.bind(scope,scope.revision(),g).geometry();
        ck(r.nodes().size()==g.size()&&r.boundaries().size()==g.boundaryFaces(),"full beds and cardinal exterior");
        ck(r.boundaries().stream().allMatch(x->x.kind()==BoundaryKind.OPEN_UNKNOWN&&x.outsideBarrierY().isEmpty()),"only unknown exterior");
        for(var node:r.nodes()){
            var c=node.bed().column();var h=scope.sampleAt(c);
            ck(node.bed()==h.bed()&&h.water().state()==WaterState.UNKNOWN&&h.water().waterHeadY().isEmpty()&&h.status()==InitialSurfaceH0.Status.RESOLVED_H0,"exact original H0 object, actual water unknown");
            ck(node.hypotheticalEscapeY().isPresent()&&node.declaredEscapeY().isEmpty()&&escape(r,c)>=height(r,c),"conditional minimax exists, declared escape absent");
            if(edge(g,c))ck(node.route()==Route.OPEN_BOUNDARY&&node.receiver().isEmpty(),"finite crop not true outlet");
        }
        var beds=r.nodes().stream().map(Node::bed).toList();
        var re=SurfaceDrainage.analyze(r.revision(),g,reverse?beds:beds.reversed(),reverse?r.boundaries():r.boundaries().reversed());
        ck(re.nodes().equals(r.nodes())&&re.boundaries().equals(r.boundaries()),"original analyze order deterministic");
        return r;
    }
    /** Independent test-only flood at one GIVEN ceiling; no cost relaxation,
     * no alternative escape value selection. All actual test beds complete,
     * p=1. Used for exact E and preceding representable value and for a
     * separate strict-D4 geometry observation check. */
    static Map<Column,Column> reach(Result r,Column start,double ceiling,boolean strict,int[][] dirs){
        var g=r.grid();var visited=new HashMap<Column,Column>();
        if(!inside(g,start)||!(strict?height(r,start)<ceiling:height(r,start)<=ceiling))return visited;
        visited.put(start,start);var q=new ArrayDeque<Column>();q.add(start);
        while(!q.isEmpty()){
            var c=q.removeFirst();
            for(var d:dirs){
                var v=new Column(c.x()+d[0],c.z()+d[1]);
                if(!inside(g,v)||visited.containsKey(v)||!(strict?height(r,v)<ceiling:height(r,v)<=ceiling))continue;
                visited.put(v,c);q.add(v);
            }
        }
        return visited;
    }
    static List<Column> witness(Result r,Column anchor,double e){
        var at=reach(r,anchor,e,false,D8);var prior=reach(r,anchor,Math.nextDown(e),false,D8);
        ck(at.keySet().stream().anyMatch(c->edge(r.grid(),c))&&prior.keySet().stream().noneMatch(c->edge(r.grid(),c)),"original E has path; nextDown(E) cannot escape this cut");
        // Canonical first reachable finite edge witness (not an external path).
        var end=at.keySet().stream().filter(c->edge(r.grid(),c)).min(Comparator.comparingInt(Column::z).thenComparingInt(Column::x)).orElseThrow();
        var p=new ArrayList<Column>();var c=end;while(!c.equals(anchor)){p.add(c);c=at.get(c);ck(p.size()<=r.grid().size(),"bounded independent witness");}p.add(anchor);Collections.reverse(p);
        double max=p.stream().mapToDouble(v->height(r,v)).max().orElseThrow();
        ck(Double.doubleToRawLongBits(max)==Double.doubleToRawLongBits(e),"witness true max equals reported bound");
        return p;
    }
    static void compare(Result small,Result big){
        int rise=0,stable=0,terminalChange=0;double max=0;
        for(var n:small.nodes()){
            var c=n.bed().column();ck(inside(big.grid(),c),"nested finite crop");var other=big.node(c);
            ck(n.bed()==other.bed(),"exact same H0 authority in overlapping crop");
            double e=escape(small,c),f=escape(big,c);
            ck(f>=e,"nested larger exterior cannot lower finite minimax bound");
            if(f>e)rise++;max=Math.max(max,f-e);
            if(n.route()!=other.route()||!n.receiver().equals(other.receiver()))terminalChange++;
            if(!edge(small.grid(),c)&&(n.route()==Route.DOWNHILL||n.route()==Route.LOCAL_NO_DESCENT)){
                ck(n.route()==other.route()&&n.receiver().equals(other.receiver()),"strict-known interior original route unchanged");stable++;
            }
        }
        System.out.printf(Locale.ROOT,"OVERLAP seed=%d small=%d large=%d count=%d rise=%d maxRise=%a routeReceiverChanged=%d strictInteriorStable=%d%n",small.revision().profile().world().seed(),small.grid().width(),big.grid().width(),small.grid().size(),rise,max,terminalChange,stable);
    }
    static void observe(Result r,Column anchor,double level,String label,StringBuilder out){
        var a=BasinStorage.observe(r,anchor,level);
        ck(a.scope()==BasinStorage.Scope.OBSERVED_RESEARCH_COMPONENT&&a.revision().equals(r.revision())&&a.grid().equals(r.grid())&&a.anchor().equals(anchor)&&a.declaredTrialSpill().isEmpty(),"original observations only");
        var cap=a.conditionalCapacityWorld3();var d=a.diagnostic();
        var c4=reach(r,anchor,level,true,D4);var c8=reach(r,anchor,level,true,D8);
        if(d.isPresent()){
            var x=d.orElseThrow();ck(x.componentBelow4()==c4.size()&&x.componentBelow8()==c8.size(),"strict geometry below counts");
            ck(x.componentTouchesSampleEdge()==c4.keySet().stream().anyMatch(c->edge(r.grid(),c)),"actual finite edge touch");
        }else ck(c4.isEmpty(),"no diagnostic because anchor not below");
        if(cap.isPresent()){
            ck(a.status()==BasinStorage.GeometryStatus.CONDITIONAL_COMPONENT_CAPACITY,"only original strict conditional capacity");
            BigDecimal sum=BigDecimal.ZERO;for(var c:c4.keySet())sum=sum.add(exact(level).subtract(exact(height(r,c))));
            ck(sum.compareTo(cap.orElseThrow())==0,"independent exact unit-area geometry capacity");
            ck(d.orElseThrow().openFacesAtOrBelow()==0&&!d.orElseThrow().componentTouchesSampleEdge(),"no finite exterior contact in observed component");
        }else ck(a.status()!=BasinStorage.GeometryStatus.CONDITIONAL_COMPONENT_CAPACITY,"no fabricated capacity");
        out.append(String.join("\t",Long.toString(r.revision().profile().world().seed()),Integer.toString(r.grid().width()),label,cc(anchor),Double.toHexString(level),a.status().name(),cap.map(BigDecimal::toPlainString).orElse("NA"),
                d.map(x->Integer.toString(x.componentBelow4())).orElse("NA"),d.map(x->Integer.toString(x.componentBelow8())).orElse("NA"),d.map(x->Integer.toString(x.openFacesAtOrBelow())).orElse("NA"),d.map(x->y(x.ringMinimumY())).orElse("NA"),d.map(x->Boolean.toString(x.componentTouchesSampleEdge())).orElse("NA"),"UNKNOWN","NA","CONDITIONAL_ONLY")).append('\n');
        System.out.printf(Locale.ROOT,"BASIN seed=%d cut=%d label=%s anchor=%s level=%a status=%s capacity=%s%n",r.revision().profile().world().seed(),r.grid().width(),label,cc(anchor),level,a.status(),cap.map(BigDecimal::toPlainString).orElse("NA"));
    }
    static void emit(Result r,Column anchor,String label,StringBuilder nodes,StringBuilder path,StringBuilder basins){
        var rev=r.revision();var p=rev.profile();var w=p.world();var g=r.grid();double e=escape(r,anchor);
        var proof=witness(r,anchor,e);var d4at=reach(r,anchor,e,false,D4);
        boolean d4Open=d4at.keySet().stream().anyMatch(c->edge(g,c));
        var next=anchor;var seen=new HashSet<Column>();int count=0;
        while(true){ck(seen.add(next)&&seen.size()<=g.size(),"bounded original route chain");count++;var n=r.node(next);if(n.receiver().isEmpty())break;next=n.receiver().orElseThrow();}
        System.out.printf(Locale.ROOT,"CUT seed=%d label=%s origin=%d,%d size=%d anchor=%s bed=%a E_D8=%a D4AtE=%s pathCells=%d D8RouteTerminal=%s terminal=%s routeLength=%d actualWater=UNKNOWN%n",w.seed(),label,g.x0(),g.z0(),g.width(),cc(anchor),height(r,anchor),e,d4Open,proof.size(),r.node(next).route(),cc(next),count);
        for(var n:r.nodes()){
            var c=n.bed().column();
            nodes.append(String.join("\t",label,w.identity(),Long.toString(w.seed()),w.dimension(),w.rules(),p.version(),Integer.toString(p.minBlockY()),Integer.toString(p.maxBlockYExclusive()),Integer.toString(p.seaSurfaceY()),rev.producerVersion(),Long.toString(rev.epoch()),Integer.toString(g.x0()),Integer.toString(g.z0()),Integer.toString(g.width()),Integer.toString(c.x()),Integer.toString(c.z()),Double.toHexString(height(r,c)),n.route().name(),n.receiver().map(H5FiniteEscapeActualGate::cc).orElse("NA"),n(n.plateauRank()),y(n.hypotheticalEscapeY()),y(n.declaredEscapeY()),"UNKNOWN","NA","FINITE_GEOMETRY_ONLY")).append('\n');
        }
        for(int i=0;i<proof.size();i++){var c=proof.get(i);path.append(String.join("\t",Long.toString(w.seed()),label,Integer.toString(i),cc(c),Double.toHexString(height(r,c)),Double.toHexString(e),Boolean.toString(edge(g,c)),Boolean.toString(d4Open),"D8_FINITE_EXTERIOR_WITNESS_NOT_PHYSICAL_OUTLET")).append('\n');}
        if(label.equals("legacy11")){
            ck(e==132.55177050483874&&d4Open,"frozen H3 independent legacy11 D8/D4 threshold reproduced");
            ck(reach(r,anchor,Math.nextDown(e),false,D4).keySet().stream().noneMatch(c->edge(g,c)),"legacy11 D4 immediately preceding threshold blocked");
            return;
        }
        for(var level:List.of(Math.nextDown(e),e,Math.nextUp(e))){
            observe(r,anchor,level,level<e?"E-minus-ulp":level>e?"E-plus-ulp":"E",basins);
        }
        if(w.seed()==42){
            for(double u:new double[]{133.10839161263326,136.01862699915364})observe(r,anchor,u,"fixed-H3-ceiling",basins);
            if(g.width()==25){
                ck(e==140.2533160845723&&!d4Open,"frozen H3 25 D8 threshold and D4 distinction reproduced");
                double d4Independent=140.71365490436403;
                ck(reach(r,anchor,d4Independent,false,D4).keySet().stream().anyMatch(c->edge(g,c))&&reach(r,anchor,Math.nextDown(d4Independent),false,D4).keySet().stream().noneMatch(c->edge(g,c)),"frozen independent D4 threshold verified at fixed level, no new minimax solver");
                // Original H3 observation used different anchor from sink.
                observe(r,new Column(-9296,-6116),133.10839161263326,"old-H3-observation",basins);
                observe(r,new Column(-9296,-6116),136.01862699915364,"old-H3-observation",basins);
            }
        }
    }
    static void negatives(AirReferenceScope scope,Result r,Column anchor){
        var g=r.grid();var rev=r.revision();double e=escape(r,anchor);var beds=r.nodes().stream().map(Node::bed).toList();var boundaries=r.boundaries();
        bad(()->BasinStorage.observe(r,new Column(g.x0()-1,g.z0()),e));
        bad(()->BasinStorage.observe(r,anchor,Double.NaN));
        bad(()->BasinStorage.observe(r,anchor,rev.profile().maxBlockYExclusive()+1));
        bad(()->SurfaceDrainage.analyze(rev,g,beds.subList(1,beds.size()),boundaries));
        var dup=new ArrayList<>(beds);dup.set(0,dup.get(1));bad(()->SurfaceDrainage.analyze(rev,g,dup,boundaries));
        var wrong=mapping(rev.profile().world().seed(),1).revision();
        bad(()->SurfaceDrainage.analyze(wrong,g,beds,boundaries));
        bad(()->H3AssumedRunoff.bind(scope,wrong,g));
        bad(()->SurfaceDrainage.analyze(rev,g,beds,boundaries.subList(1,boundaries.size())));
        var unknown=new ArrayList<>(beds);var old=unknown.getFirst();unknown.set(0,new BedCandidate(rev,old.column(),OptionalDouble.empty()));
        var missing=SurfaceDrainage.analyze(rev,g,unknown,boundaries);
        ck(missing.node(old.column()).route()==Route.UNKNOWN_BED,"controlled unknown source not zero");
        ck(BasinStorage.observe(missing,anchor,e).status()==BasinStorage.GeometryStatus.UNAVAILABLE_BED&&BasinStorage.observe(missing,anchor,e).conditionalCapacityWorld3().isEmpty(),"controlled unavailable bed no basin capacity");
        // Explicit controlled assumption on one actual exterior face,
        // only to prove observe rejects declared outlet; not a real sill.
        var fabricated=new ArrayList<>(boundaries);var b=fabricated.getFirst();
        fabricated.set(0,new Boundary(rev,b.column(),1,b.face(),BoundaryKind.DECLARED_OUTLET,OptionalDouble.of(e)));
        var declared=SurfaceDrainage.analyze(rev,g,beds,fabricated);
        bad(()->BasinStorage.observe(declared,anchor,e));
        // Actual registered p2 subset but old BasinStorage requires unit cells.
        var coarse=new Grid(g.x0(),g.z0(),2,2,2);var cb=columns(coarse).stream().map(scope::sampleAt).map(InitialSurfaceH0.Sample::bed).toList();
        var cf=new ArrayList<Boundary>();for(int j=0;j<4;j++){var c=coarse.column(j);if(j<2)cf.add(new Boundary(rev,c,2,Face.NORTH,BoundaryKind.OPEN_UNKNOWN,OptionalDouble.empty()));else cf.add(new Boundary(rev,c,2,Face.SOUTH,BoundaryKind.OPEN_UNKNOWN,OptionalDouble.empty()));if(j%2==0)cf.add(new Boundary(rev,c,2,Face.WEST,BoundaryKind.OPEN_UNKNOWN,OptionalDouble.empty()));else cf.add(new Boundary(rev,c,2,Face.EAST,BoundaryKind.OPEN_UNKNOWN,OptionalDouble.empty()));}
        var cr=SurfaceDrainage.analyze(rev,coarse,cb,cf);bad(()->BasinStorage.observe(cr,coarse.column(0),e));
    }
    public static void main(String[] args)throws Exception{
        if(args.length!=2||!List.of("forward","reverse").contains(args[0]))throw new IllegalArgumentException("order output directory");
        boolean reverse=args[0].equals("reverse");Path out=Path.of(args[1]);Files.createDirectory(out);
        var nodes=new StringBuilder("cut\tidentity\tseed\tdimension\trules\tprofile\tminY\tmaxYExclusive\tseaReferenceY\tproducerVersion\tepoch\tx0\tz0\tsize\tx\tz\tH0Hex\troute\treceiver\tplateauRank\thypotheticalEscapeHex\tdeclaredEscapeHex\tactualWater\tactualHead\tstatus\n");
        var path=new StringBuilder("seed\tcut\tindex\tcolumn\tH0Hex\tEHex\tfiniteEdge\tD4ReachAtD8E\tstatus\n");
        var basins=new StringBuilder("seed\tcutSize\tlabel\tanchor\tlevelHex\tgeometryStatus\tconditionalCapacityWorld3\tcomponent4\tcomponent8\topenFacesAtOrBelow\tringMinimumHex\ttouchesFiniteEdge\tactualWater\tactualHead\tpublication\n");
        for(var w:WINDOWS){
            var m=mapping(w.seed,0);var cols=columns(w.g.getLast());
            var scope=AirReferenceScope.sample(m,reverse?cols.reversed():cols);
            ck(scope.columns().size()==625,"fixed maximum actual sample scope");
            var cuts=new ArrayList<Result>();
            for(var g:w.g){var r=crop(scope,g,reverse);cuts.add(r);emit(r,w.anchor,"primary"+g.width(),nodes,path,basins);}
            compare(cuts.get(0),cuts.get(1));compare(cuts.get(1),cuts.get(2));compare(cuts.get(0),cuts.get(2));
            negatives(scope,cuts.getFirst(),w.anchor);
            if(w.seed==42){
                var legacy=crop(scope,new Grid(-9302,-6119,11,11,1),reverse);emit(legacy,w.anchor,"legacy11",nodes,path,basins);compare(legacy,cuts.getLast());
            }
        }
        Files.writeString(out.resolve("nodes.tsv"),nodes);Files.writeString(out.resolve("paths.tsv"),path);Files.writeString(out.resolve("basins.tsv"),basins);
        System.out.println("PASS H5 actualUniqueColumns=1250 primaryCuts=6 legacy11Subset=1 checks="+checks+" invalid="+invalid+" FINITE_GEOMETRY_ONLY HOLD_NO_ACTUAL_WATER");
    }
}

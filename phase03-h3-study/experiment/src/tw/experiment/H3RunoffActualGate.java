package tw.experiment;

import java.math.BigDecimal;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.*;
import tw.core.WorldKey;
import tw.geo.AirReferenceScope;
import tw.hydro.BasinStorage;
import tw.surface.InitialSurfaceH0;
import static tw.surface.SurfaceContract.*;
import static tw.hydro.SurfaceDrainage.*;
import static tw.experiment.H3AssumedRunoff.*;

/** Actual fixed H0 windows; independent per-source path oracle, not the
 * candidate's topological accumulation implementation. */
public final class H3RunoffActualGate {
    private static final long GOLD=6542668978087074185L;
    private record Window(String id,long seed,Grid grid,Column anchor){}
    private static final List<Window> WINDOWS=List.of(
        new Window("gold_open",GOLD,new Grid(20860,-9604,9,9,1),new Column(20864,-9600)),
        new Window("seed42_basin",42,new Grid(-9308,-6128,25,25,1),new Column(-9296,-6116)));
    private int checks,rejected,unknown,overflow,scenarios;
    private void ck(boolean ok,String why){if(!ok)throw new AssertionError(why);checks++;}
    private void bad(Runnable f,String reason){
        try{f.run();}catch(IllegalArgumentException e){ck(e.getMessage()!=null&&e.getMessage().contains(reason),"wrong rejection "+e);rejected++;return;}
        throw new AssertionError("accepted invalid "+reason);
    }
    private static InitialSurfaceH0.Mapping mapping(long seed,long epoch,String rules){
        return new InitialSurfaceH0.Mapping(new VerticalProfile(new WorldKey("09-public-macro-map",seed,"overworld",rules),
                "S1a-test-overworld-v1",-64,320,63),epoch,160,64,304);
    }
    private static OptionalLong o(long n){return OptionalLong.of(n);}
    private static OptionalLong missing(){return OptionalLong.empty();}
    private static List<Column> columns(Grid g){
        var out=new ArrayList<Column>();for(int i=0;i<g.size();i++)out.add(g.column(i));return out;
    }
    private static List<Supply> supplies(CandidateRevision r,Grid g,String pattern,Column focus){
        var out=new ArrayList<Supply>();for(int i=0;i<g.size();i++){
            var c=g.column(i);long p,l;
            switch(pattern){
                case "uniform" -> {p=4;l=1;}
                case "zero" -> {p=0;l=0;}
                case "point" -> {p=c.equals(focus)?64:0;l=c.equals(focus)?5:0;}
                case "nonuniform" -> {p=i%13;l=p/3;}
                case "single-max" -> {p=c.equals(focus)?Long.MAX_VALUE:0;l=0;}
                default -> throw new IllegalArgumentException("unknown gate supply pattern");
            }
            out.add(new Supply(r,c,o(p),o(l)));
        }return out;
    }
    private void geometry(Window w,AirReferenceScope h,Scope scope){
        var g=scope.geometry();ck(g.revision().equals(h.revision())&&g.grid().equals(w.grid),"actual scope identity");
        ck(g.nodes().size()==w.grid.size()&&g.boundaries().size()==w.grid.boundaryFaces(),"complete actual beds and exterior");
        for(var b:g.boundaries())ck(b.kind()==BoundaryKind.OPEN_UNKNOWN&&b.outsideBarrierY().isEmpty()&&b.revision().equals(h.revision()),"no assumed outlet/wall");
        int downhill=0,open=0,lowest=0,diagonal=0;
        for(var n:g.nodes()){
            var c=n.bed().column();var s=h.sampleAt(c);
            ck(n.bed()==s.bed()&&s.water().state()==WaterState.UNKNOWN&&s.water().waterHeadY().isEmpty(),"real H0 source and unresolved water");
            ck(n.bed().solidTopY().isPresent(),"known actual fixed bed");
            if(n.route()==Route.DOWNHILL){downhill++;var next=n.receiver().orElseThrow();if(c.x()!=next.x()&&c.z()!=next.z())diagonal++;}
            if(n.route()==Route.OPEN_BOUNDARY)open++;
            if(n.route()==Route.LOCAL_NO_DESCENT)lowest++;
        }
        if(w.seed==GOLD)ck(downhill==49&&open==32&&lowest==0&&diagonal==49,"frozen gold actual route counts");
        else ck(downhill==528&&open==96&&lowest==1&&diagonal==275,"frozen 42 actual route counts");
        System.out.printf(Locale.ROOT,"GEOMETRY %s columns=%d downhill=%d diagonalD8=%d open=%d localMin=%d actualWater=UNKNOWN%n",w.id,w.grid.size(),downhill,diagonal,open,lowest);
    }
    /** Slow independent finite reference: for each supplied net amount,
     * follow its issued route and add to every touched node. Aggregate
     * inventory only at terminal. This explicitly is not a new D8 choice. */
    private Ledger verify(Scope scope,Scenario scenario,List<Supply> input,boolean reverse){
        var result=scope.route(scenario,reverse?input.reversed():input);
        ck(result.status()==Status.MODEL_ASSUMED_ROUTED&&result.ledger().isPresent(),"assumed ledger issued "+scenario.id());
        var ledger=result.ledger().orElseThrow();
        ck(ledger.scenario().equals(scenario)&&ledger.nodes().size()==scope.geometry().grid().size(),"bounded canonical ledger");
        var reverseReplay=scope.route(scenario,reverse?input:input.reversed());
        ck(reverseReplay.status()==result.status()&&reverseReplay.ledger().orElseThrow().equals(ledger),"pure repeat/order same no accumulation");
        var g=scope.geometry();var p=new HashMap<Column,Supply>();var throughput=new HashMap<Column,Long>();
        var terminal=new HashMap<Column,Long>();
        long totalP=0,totalL=0;int longest=0,edges=0;
        for(var s:input){ck(p.put(s.column(),s)==null,"oracle input unique");
            totalP=Math.addExact(totalP,s.suppliedQuanta().orElseThrow());totalL=Math.addExact(totalL,s.localLossQuanta().orElseThrow());}
        for(var row:input){
            long net=Math.subtractExact(row.suppliedQuanta().orElseThrow(),row.localLossQuanta().orElseThrow());
            Column c=row.column();Set<Column> seen=new HashSet<>();
            while(true){
                ck(seen.add(c)&&seen.size()<=g.grid().size(),"oracle original path acyclic");
                throughput.merge(c,net,Math::addExact);var n=g.node(c);
                if(n.route()==Route.DOWNHILL||n.route()==Route.PLATEAU_RANK)c=n.receiver().orElseThrow();
                else{ck(n.receiver().isEmpty(),"terminal no receiver");terminal.merge(c,net,Math::addExact);break;}
            }
            longest=Math.max(longest,seen.size());
        }
        long open=0,min=0,unresolved=0,held=0,max=0;
        for(int i=0;i<ledger.nodes().size();i++){
            var row=ledger.nodes().get(i);var c=g.grid().column(i);var source=p.get(c);var orig=g.node(c);
            long p0=source.suppliedQuanta().orElseThrow(),l0=source.localLossQuanta().orElseThrow(),tr=throughput.getOrDefault(c,0L);
            long incoming=Math.subtractExact(tr,Math.subtractExact(p0,l0)),hold=terminal.getOrDefault(c,0L);
            ck(row.column().equals(c)&&row.route()==orig.route()&&row.receiver().equals(orig.receiver()),"original route canonical order");
            ck(row.localSuppliedQuanta()==p0&&row.localLossQuanta()==l0&&row.incomingQuanta()==incoming&&row.throughputQuanta()==tr&&row.terminalHeldQuanta()==hold,"independent exact path oracle");
            ck(row.actualWater()==WaterState.UNKNOWN&&row.actualWaterHeadY().isEmpty(),"not actual water");
            var disp=switch(orig.route()){
                case DOWNHILL,PLATEAU_RANK -> {edges++;yield Disposition.ROUTED_VIEW_ONLY;}
                case OPEN_BOUNDARY,OPEN_NEIGHBOR -> {open=Math.addExact(open,hold);yield Disposition.OPEN_PENDING_UNASSIGNED;}
                case LOCAL_NO_DESCENT -> {min=Math.addExact(min,hold);yield Disposition.LOCAL_MINIMUM_PENDING_POTENTIAL;}
                case UNKNOWN_BED,NO_SOLID_BED,AMBIGUOUS_DESCENT,UNRESOLVED_FLAT -> {unresolved=Math.addExact(unresolved,hold);yield Disposition.UNRESOLVED_PENDING_UNASSIGNED;}
                default -> throw new AssertionError("impermissible observed outlet");
            };
            ck(row.disposition()==disp,"explicit terminal semantics");
            held=Math.addExact(held,hold);max=Math.max(max,tr);
        }
        var t=ledger.totals();ck(t.suppliedQuanta()==totalP&&t.localLossQuanta()==totalL&&t.heldQuanta()==held
                &&t.openPendingQuanta()==open&&t.localMinimumPendingQuanta()==min&&t.unresolvedPendingQuanta()==unresolved
                &&Math.subtractExact(Math.subtractExact(totalP,totalL),held)==0&&t.residualQuanta()==0
                &&t.visitedColumns()==g.grid().size()&&t.routedEdges()==edges,"independent exact closing budget");
        if(scenario.id().endsWith("/uniform")){
            if(g.grid().size()==81)ck(held==243&&open==243&&min==0&&unresolved==0&&longest==8,"fixed actual Gold terminal oracle");
            else{
                ck(held==1875&&open==1278&&min==597&&unresolved==0&&longest==14,"fixed actual seed42 terminal oracle");
                ck(terminal.get(new Column(-9297,-6114))==597,"actual local minimum held potential");
            }
            System.out.printf(Locale.ROOT,"UNIFORM %s supply=%d loss=%d held=%d open=%d localPending=%d unresolved=%d pathNodesMax=%d throughputMax=%d%n",
                    scenario.id(),totalP,totalL,held,open,min,unresolved,longest,max);
        }
        scenarios++;return ledger;
    }
    private void noLedger(Scope s,Scenario sc,List<Supply> rows,Status expected){
        var t=s.route(sc,rows);ck(t.status()==expected&&t.ledger().isEmpty(),"no partial ledger "+expected);
        if(expected==Status.UNKNOWN_INPUT)unknown++;else overflow++;
    }
    private void negatives(Scope s,Scenario scene,List<Supply> original,Window w){
        var r=scene.revision();var g=w.grid;var c=original.getFirst().column();
        var miss=new ArrayList<>(original);miss.set(0,new Supply(r,c,missing(),o(1)));
        noLedger(s,scene,miss,Status.UNKNOWN_INPUT);
        var missLoss=new ArrayList<>(original);missLoss.set(0,new Supply(r,c,o(4),missing()));
        noLedger(s,scene,missLoss,Status.UNKNOWN_INPUT);
        var missBoth=new ArrayList<>(original);missBoth.set(0,new Supply(r,c,missing(),missing()));
        noLedger(s,scene,missBoth,Status.UNKNOWN_INPUT);
        var duplicate=new ArrayList<>(miss);duplicate.set(1,duplicate.getFirst());
        bad(()->s.route(scene,duplicate),"duplicate H3 supply column");
        bad(()->s.route(scene,original.subList(0,original.size()-1)),"complete explicit H3 supply list");
        var extra=new ArrayList<>(original);extra.add(original.getFirst());bad(()->s.route(scene,extra),"complete explicit H3 supply list");
        var off=new ArrayList<>(miss);off.set(1,new Supply(r,new Column(g.x0()-1,g.z0()),o(4),o(1)));
        bad(()->s.route(scene,off),"outside unit grid");
        var other=mapping(w.seed,1,"reference").revision();var foreign=new ArrayList<>(miss);
        foreign.set(1,new Supply(other,original.get(1).column(),o(4),o(1)));
        bad(()->s.route(scene,foreign),"foreign H3 supply revision");
        var nullRow=new ArrayList<>(miss);nullRow.set(1,null);bad(()->s.route(scene,nullRow),"missing H3 supply row");
        bad(()->s.route(scene,null),"complete explicit H3 supply list");
        bad(()->new Supply(r,c,o(-1),o(0)),"negative H3 supply");
        bad(()->new Supply(r,c,o(1),o(-1)),"negative H3 local loss");
        bad(()->new Supply(r,c,o(1),o(2)),"local loss exceeds local supply");
        bad(()->new Supply(r,c,null,o(0)),"missing H3 supply");
        bad(()->new H3AssumedRunoff.Scenario("",r,g,0,1),"invalid H3 scenario");
        bad(()->new H3AssumedRunoff.Scenario("bad",r,g,1,1),"invalid H3 scenario");
        bad(()->s.route(new H3AssumedRunoff.Scenario("other",other,g,0,1),original),"foreign or missing H3 scenario");
        bad(()->s.route(new H3AssumedRunoff.Scenario("other",r,new Grid(g.x0(),g.z0(),1,1,1),0,1),original),"foreign or missing H3 scenario");
        bad(()->s.route(null,original),"foreign or missing H3 scenario");
        // Net is ZERO at every cell, but both gross totals overflow.
        var gross=new ArrayList<>(supplies(r,g,"zero",w.anchor));
        for(int i=0;i<2;i++)gross.set(i,new Supply(r,g.column(i),o(Long.MAX_VALUE),o(Long.MAX_VALUE)));
        noLedger(s,scene,gross,Status.UNKNOWN_MODEL_LIMIT);
        var massive=new ArrayList<>(gross);massive.set(0,new Supply(r,g.column(0),o(Long.MAX_VALUE),o(0)));
        massive.set(1,new Supply(r,g.column(1),o(1),o(0)));
        noLedger(s,scene,massive,Status.UNKNOWN_MODEL_LIMIT);
        // Rejection never poisons an immutable scope or a subsequent valid
        // counterfactual request.
        ck(s.route(scene,original).ledger().orElseThrow().totals().residualQuanta()==0,"recovery after rejected scenario");
    }
    private static String vol(long x){return BigDecimal.valueOf(x).divide(BigDecimal.valueOf(QUANTA_PER_WORLD_BLOCK3)).toPlainString();}
    private void run(Path output,boolean reverse)throws Exception{
        var rows=new ArrayList<String>();
        rows.add("window\tseed\tx\tz\tbedY\troute\treceiverX\treceiverZ\tsuppliedQ\tlossQ\tincomingQ\tthroughputQ\theldQ\theldWorld3\tdisposition\tactualWater");
        for(Window w:WINDOWS){
            var m=mapping(w.seed,0,"reference");var cols=columns(w.grid);
            var h=AirReferenceScope.sample(m,reverse?cols.reversed():cols);var scope=bind(h,m.revision(),w.grid);
            geometry(w,h,scope);
            Ledger uniform=null;
            for(String type:List.of("uniform","zero","point","nonuniform","single-max")){
                var sc=new H3AssumedRunoff.Scenario(w.id+"/"+type,m.revision(),w.grid,0,1);
                var input=supplies(m.revision(),w.grid,type,w.anchor);var l=verify(scope,sc,input,reverse);
                if(type.equals("uniform"))uniform=l;
                if(type.equals("zero"))ck(l.totals().heldQuanta()==0&&l.nodes().stream().allMatch(x->x.throughputQuanta()==0),"zero explicitly routed, not unknown");
                if(type.equals("single-max"))ck(l.totals().heldQuanta()==Long.MAX_VALUE,"large exact finite single source");
            }
            var sc=new H3AssumedRunoff.Scenario(w.id+"/invalid",m.revision(),w.grid,0,1);
            negatives(scope,sc,supplies(m.revision(),w.grid,"uniform",w.anchor),w);
            bad(()->bind(h,mapping(w.seed,1,"reference").revision(),w.grid),"foreign or missing H3");
            bad(()->bind(h,mapping(w.seed,0,"other").revision(),w.grid),"foreign or missing H3");
            bad(()->bind(h,m.revision(),new Grid(w.grid.x0(),w.grid.z0(),2,2,2)),"unit pitch");
            bad(()->bind(h,m.revision(),new Grid(w.grid.x0()+100,w.grid.z0(),1,1,1)),"unregistered absolute column");
            var all=supplies(m.revision(),w.grid,"uniform",w.anchor);var parallel=new H3AssumedRunoff.Scenario(w.id+"/parallel",m.revision(),w.grid,0,1);
            var expected=scope.route(parallel,all).ledger().orElseThrow();
            try(var pool=Executors.newFixedThreadPool(2)){
                var a=pool.submit(()->scope.route(parallel,all).ledger().orElseThrow());
                var b=pool.submit(()->scope.route(parallel,all.reversed()).ledger().orElseThrow());
                ck(a.get().equals(expected)&&b.get().equals(expected),"two concurrent pure replays");
            }
            if(w.seed==42){
                var b=scope.observeCapacity(w.anchor,133.10839161263326);
                ck(b.scope()==BasinStorage.Scope.OBSERVED_RESEARCH_COMPONENT&&b.status()==BasinStorage.GeometryStatus.CONDITIONAL_COMPONENT_CAPACITY
                        &&b.conditionalCapacityWorld3().orElseThrow().toPlainString().equals("20.433717076475431895232759416103363037109375000"),
                        "existing real conditional basin capacity");
                ck(b.declaredTrialSpill().isEmpty(),"no declared spill");
                var bad=scope.observeCapacity(w.anchor,136.01862699915364);
                ck(bad.status()==BasinStorage.GeometryStatus.SECOND_SINK_OR_NESTED&&bad.conditionalCapacityWorld3().isEmpty(),"nested geometry unresolved not lake");
                System.out.println("CAPACITY seed42 conditionalWorld3="+b.conditionalCapacityWorld3().orElseThrow().toPlainString()+" nested="+bad.status()+" noHead");
            }
            ck(uniform!=null,"uniform actual evidence");
            for(var row:uniform.nodes()){
                var c=row.column();var receiver=row.receiver();String rx=receiver.map(x->Integer.toString(x.x())).orElse("NA"),rz=receiver.map(x->Integer.toString(x.z())).orElse("NA");
                rows.add(String.join("\t",w.id,Long.toString(w.seed),Integer.toString(c.x()),Integer.toString(c.z()),
                    Double.toHexString(h.sampleAt(c).bed().solidTopY().orElseThrow()),row.route().name(),rx,rz,
                    Long.toString(row.localSuppliedQuanta()),Long.toString(row.localLossQuanta()),Long.toString(row.incomingQuanta()),
                    Long.toString(row.throughputQuanta()),Long.toString(row.terminalHeldQuanta()),vol(row.terminalHeldQuanta()),row.disposition().name(),row.actualWater().name()));
            }
        }
        Files.writeString(output,String.join("\n",rows)+"\n",StandardCharsets.UTF_8);
        System.out.printf(Locale.ROOT,"H3_ASSUMED_D8_PASS columns=706 scenarios=%d checks=%d rejected=%d unknown=%d overflow=%d; QUANTA_1_256_WORLD3_NO_ACTUAL_WATER_NO_OUTFLOW_NO_HEAD%n",
                scenarios,checks,rejected,unknown,overflow);
    }
    public static void main(String[] args)throws Exception{
        if(args.length!=2||!List.of("forward","reverse").contains(args[1]))throw new IllegalArgumentException("output forward|reverse");
        new H3RunoffActualGate().run(Path.of(args[0]),args[1].equals("reverse"));
    }
}

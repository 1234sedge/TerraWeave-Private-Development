package tw.hydro.mobile;

import java.math.BigDecimal;
import java.util.*;
import tw.core.WorldKey;
import tw.geo.MacroHeight;
import tw.geo.MarinePotential;
import tw.geo.TectonicContext;
import tw.hydro.BasinStorage;
import tw.hydro.SurfaceDrainage;
import tw.surface.InitialSurfaceH0;
import static tw.surface.SurfaceContract.*;
import static tw.hydro.SurfaceDrainage.*;
import static tw.hydro.BasinStorage.*;

/** TW-009 standalone verification overlay. Tests the frozen public APIs;
 * all numerical basin fixtures are assumed, not actual water or simulation. */
public final class MobileHydroAuthorityGate {
    private static final CandidateRevision TEST = new CandidateRevision(
            new VerticalProfile(new WorldKey("TW009-mobile-fixture",42,"synthetic","controlled"), "fixture-datum",-64,320,63),
            "controlled-bed",0);
    private static int checks, rejected;
    private static void check(boolean ok,String label){
        if(!ok) throw new AssertionError(label);
        checks++;
    }
    private static void reject(Runnable task,String label){
        try { task.run(); } catch(IllegalArgumentException expected){
            checks++; rejected++; return;
        }
        throw new AssertionError("accepted invalid "+label);
    }
    private static void decimal(Optional<BigDecimal> actual, long expected, String label){
        check(actual.isPresent() && actual.get().compareTo(BigDecimal.valueOf(expected))==0,label+" actual="+actual);
    }
    private static List<Column> columns(Grid g){
        return java.util.stream.IntStream.range(0,g.size()).mapToObj(g::column).toList();
    }
    private static Column adjacent(Column c,Face f){
        return switch(f){
            case NORTH -> new Column(c.x(),c.z()-1);
            case EAST -> new Column(c.x()+1,c.z());
            case SOUTH -> new Column(c.x(),c.z()+1);
            case WEST -> new Column(c.x()-1,c.z());
        };
    }
    private static boolean inside(Grid g,Column c){return columns(g).contains(c);}
    private static List<Boundary> outside(CandidateRevision r,Grid g,BoundaryKind kind){
        var out=new ArrayList<Boundary>();
        for(var c:columns(g)) for(var f:Face.values()){
            var n=switch(f){case NORTH->new Column(c.x(),c.z()-g.pitch());case SOUTH->new Column(c.x(),c.z()+g.pitch());case WEST->new Column(c.x()-g.pitch(),c.z());case EAST->new Column(c.x()+g.pitch(),c.z());};
            if(!inside(g,n)) out.add(new Boundary(r,c,g.pitch(),f,kind,
                    kind==BoundaryKind.DECLARED_OUTLET?OptionalDouble.of(r.profile().seaSurfaceY()):OptionalDouble.empty()));
        }
        check(out.size()==g.boundaryFaces(),"complete exterior");
        return out;
    }
    private static List<BedCandidate> beds(Grid g,double... heights){
        check(heights.length==g.size(),"fixture dimensions");
        var out=new ArrayList<BedCandidate>();
        for(int i=0;i<heights.length;i++) out.add(new BedCandidate(TEST,g.column(i),OptionalDouble.of(heights[i])));
        return out;
    }
    private static List<Area> areas(Grid g,double... areas){
        check(areas.length==g.size(),"area fixture dimensions");
        var out=new ArrayList<Area>();
        for(int i=0;i<areas.length;i++) out.add(new Area(TEST,g.column(i),areas[i]));
        return out;
    }
    private static <T> List<T> reverse(List<T> input){
        var copy=new ArrayList<>(input); Collections.reverse(copy);return copy;
    }
    private static void same(SurfaceDrainage.Result a,SurfaceDrainage.Result b){
        check(a.grid().equals(b.grid())&&a.revision().equals(b.revision())
                &&a.nodes().equals(b.nodes())&&a.boundaries().equals(b.boundaries()),"reordered complete original geometry");
    }
    private static void unsupported(BasinStorage.Assessment a,GeometryStatus s){
        check(a.status()==s&&a.conditionalCapacityWorld3().isEmpty(),"expected "+s+" got "+a.status());
    }
    private static void saddles(){
        var g=new Grid(-3,-2,5,3,1);
        var h=beds(g,9,9,9,9,9, 9,0,5,0,9, 9,9,9,9,9);
        var open=outside(TEST,g,BoundaryKind.OPEN_UNKNOWN);
        var a=SurfaceDrainage.analyze(TEST,g,h,open);
        same(a,SurfaceDrainage.analyze(TEST,g,reverse(h),reverse(open)));
        var l=g.column(6);var r=g.column(8);var saddle=g.column(7);
        unsupported(observe(a,saddle,5),GeometryStatus.ANCHOR_NOT_BELOW_LEVEL);
        unsupported(observe(a,l,5),GeometryStatus.CORNER_OR_LEVEL_MERGE);
        unsupported(observe(a,r,5),GeometryStatus.CORNER_OR_LEVEL_MERGE);
        unsupported(observe(a,l,Math.nextUp(5.0)),GeometryStatus.SECOND_SINK_OR_NESTED);
        for(var c:List.of(l,r)){
            var separated=observe(a,c,4);
            check(separated.status()==GeometryStatus.CONDITIONAL_COMPONENT_CAPACITY,"separate strict basin below saddle");
            var diag=separated.diagnostic().orElseThrow();
            check(diag.componentBelow4()==1&&diag.outsideLow()==1&&diag.otherLowAtLevel()==0,"other pit excluded");
            decimal(separated.conditionalCapacityWorld3(),4,"single unit area, depth4");
            check(separated.scope()==Scope.OBSERVED_RESEARCH_COMPONENT&&separated.declaredTrialSpill().isEmpty(),"not an external spill proof");
            reject(()->solveAssumed(separated,v("observed",0,OptionalDouble.of(1),0)),"using observed component as assumed trial");
            var justBelow=observe(a,c,Math.nextDown(5.0));
            check(justBelow.status()==GeometryStatus.CONDITIONAL_COMPONENT_CAPACITY
                    &&justBelow.conditionalCapacityWorld3().orElseThrow().compareTo(new BigDecimal(Math.nextDown(5.0)))==0,"strict ULP below saddle");
        }
        var closed=SurfaceDrainage.analyze(TEST,g,h,outside(TEST,g,BoundaryKind.DECLARED_CLOSED));
        var ar=areas(g,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1);
        unsupported(assume(closed,l,5,ar,Optional.empty()),GeometryStatus.DISCONNECTED_LOW_CELLS);
        check(a.node(l).hypotheticalEscapeY().orElseThrow()==9&&a.node(l).declaredEscapeY().isEmpty(),"optimistic geometric escape only");
        check(closed.node(l).hypotheticalEscapeY().isEmpty()&&closed.node(l).declaredEscapeY().isEmpty(),"closure assumption provides no escape");
        System.out.println("SADDLES PASS negative coords, strict ULP, anchor=spill, equal-level merge, isolated pits, assumed closure");
    }
    private static IntegratedVolumes v(String id,double initial,OptionalDouble incoming,double loss){
        return new IntegratedVolumes(id,TEST,7,9,OptionalDouble.of(initial),incoming,OptionalDouble.of(loss));
    }
    private static void noSettlement(Trial a,TrialStatus s){
        check(a.status()==s&&a.storedWorld3().isEmpty()&&a.overflowWorld3().isEmpty()&&a.conditionalHead().isEmpty(),"no unauthorized volume/head: "+a.status());
    }
    private static void assumedBalance(){
        var g=new Grid(-8,-5,3,2,1);
        var h=beds(g,0,1,5, 1,2,6);
        var f=outside(TEST,g,BoundaryKind.DECLARED_CLOSED);
        var ar=areas(g,2,3,1,2,4,1);
        var s=SurfaceDrainage.analyze(TEST,g,h,f);
        var b=assume(s,g.column(0),4,ar,Optional.empty());
        check(b.status()==GeometryStatus.ASSUMED_CLOSED_CAPACITY,"explicit controlled basin");
        decimal(b.conditionalCapacityWorld3(),31,"literal weighted capacity: 8+9+6+8");
        var r=assume(SurfaceDrainage.analyze(TEST,g,reverse(h),reverse(f)),g.column(0),4,reverse(ar),Optional.empty());
        check(r.status()==b.status()&&r.conditionalCapacityWorld3().equals(b.conditionalCapacityWorld3()),"weighted reordering");
        var ok=solveAssumed(b,v("weighted-9",2,OptionalDouble.of(8),1));
        check(ok.status()==TrialStatus.PARTIAL_ASSUMED,"integrated 2+8-1=9 partial");
        decimal(ok.storedWorld3(),9,"stored");decimal(ok.overflowWorld3(),0,"no spill");
        var head=ok.conditionalHead().orElseThrow();
        check(head.approximateY().compareTo(BigDecimal.valueOf(2))==0&&head.quality()==HeadQuality.EXACT_VOLUME_MATCH,"literal at Y2: 2*2+3*1+2*1=9");
        var unknown=solveAssumed(b,v("unknown-in",0,OptionalDouble.empty(),0));
        noSettlement(unknown,TrialStatus.UNKNOWN_INPUT);
        check(unknown.availableWorld3().isEmpty(),"unknown inflow cannot be replaced with zero");
        var zero=solveAssumed(b,v("known-zero-in",0,OptionalDouble.of(0),0));
        check(zero.status()==TrialStatus.EMPTY_ASSUMED&&zero.conditionalHead().isEmpty(),"known zero remains an empty assumed state");
        decimal(zero.storedWorld3(),0,"known zero");
        var above=solveAssumed(b,v("closed-over-cap",30,OptionalDouble.of(4),0));
        noSettlement(above,TrialStatus.ABOVE_CLOSED_TEST_LEVEL);decimal(above.availableWorld3(),34,"unassigned excess stays explicit");
        var outside=outside(TEST,g,BoundaryKind.OPEN_UNKNOWN);
        var observed=SurfaceDrainage.analyze(TEST,g,h,outside);
        unsupported(observe(observed,g.column(0),4),GeometryStatus.OPEN_SURFACE_BOUNDARY);
        var dup=new ArrayList<>(ar);dup.set(0,ar.get(1));
        reject(()->assume(s,g.column(0),4,dup,Optional.empty()),"duplicate areas");
        var stale=new CandidateRevision(TEST.profile(),TEST.producerVersion(),1);
        reject(()->solveAssumed(b,new IntegratedVolumes("stale",stale,7,9,OptionalDouble.of(0),OptionalDouble.of(1),OptionalDouble.of(0))),"stale volumes");
        System.out.println("ASSUMED_BALANCE PASS exact capacity31, head2/storage9, UNKNOWN!=0, above-cap unassigned");
    }
    /** Independent finite threshold enumeration for fully known fixtures:
     * determine reachability at each literal level using an unweighted flood.
     * No priority queue or reimplementation of production route decisions. */
    private static OptionalDouble[] thresholdOracle(Grid g,List<BedCandidate> h,List<Boundary> faces,boolean optimistic){
        int n=g.size(); var levels=new TreeSet<Double>();for(var b:h) levels.add(b.solidTopY().orElseThrow());
        for(var f:faces) f.outsideBarrierY().ifPresent(levels::add);
        var expected=new OptionalDouble[n];Arrays.fill(expected,OptionalDouble.empty());
        var cs=columns(g);
        for(double u:levels){
            var seen=new boolean[n];var q=new ArrayDeque<Integer>();
            for(var f:faces){
                int i=cs.indexOf(f.column());
                boolean eligible=f.kind()==BoundaryKind.DECLARED_OUTLET&&f.outsideBarrierY().orElseThrow()<=u
                        || optimistic&&f.kind()==BoundaryKind.OPEN_UNKNOWN;
                if(eligible&&h.get(i).solidTopY().orElseThrow()<=u&&!seen[i]){seen[i]=true;q.add(i);}
            }
            while(!q.isEmpty()){
                int i=q.remove();var c=cs.get(i);
                for(int j=0;j<n;j++) if(!seen[j]&&h.get(j).solidTopY().orElseThrow()<=u){
                    var k=cs.get(j);
                    if(Math.max(Math.abs(k.x()-c.x()),Math.abs(k.z()-c.z()))==g.pitch()){
                        seen[j]=true;q.add(j);
                    }
                }
            }
            for(int i=0;i<n;i++) if(seen[i]&&expected[i].isEmpty())expected[i]=OptionalDouble.of(u);
        }
        return expected;
    }
    private static void thresholdTrials(){
        var rng=new Random(210009L);var g=new Grid(-21,-13,4,3,2);
        var hs=new double[g.size()];
        for(int run=0;run<48;run++){
            for(int i=0;i<hs.length;i++) hs[i]=rng.nextInt(12)-3;
            var h=beds(g,hs);var f=outside(TEST,g,BoundaryKind.DECLARED_CLOSED);
            // Vary literal caller-supplied assumptions. No numerical
            // threshold is ever assigned to an unknown or closed face.
            for(int i=0;i<f.size();i++){
                var e=f.get(i);int k=rng.nextInt(3);
                if(run%8==0) k=0;
                if(k==1) f.set(i,new Boundary(TEST,e.column(),g.pitch(),e.face(),BoundaryKind.OPEN_UNKNOWN,OptionalDouble.empty()));
                if(k==2) f.set(i,new Boundary(TEST,e.column(),g.pitch(),e.face(),BoundaryKind.DECLARED_OUTLET,OptionalDouble.of(rng.nextInt(16)-4)));
            }
            var possible=thresholdOracle(g,h,f,true);var declared=thresholdOracle(g,h,f,false);
            var actual=SurfaceDrainage.analyze(TEST,g,h,f);
            var mixedH=new ArrayList<>(h);var mixedF=new ArrayList<>(f);Collections.shuffle(mixedH,rng);Collections.shuffle(mixedF,rng);
            same(actual,SurfaceDrainage.analyze(TEST,g,mixedH,mixedF));
            for(int i=0;i<g.size();i++){
                var node=actual.node(g.column(i));
                check(node.hypotheticalEscapeY().equals(possible[i]),"threshold enumeration optimistic");
                check(node.declaredEscapeY().equals(declared[i]),"threshold enumeration declared");
                check(node.bed().equals(h.get(i)),"no changed bed");
            }
            if(run==0){
                reject(()->SurfaceDrainage.analyze(TEST,g,h,f.subList(1,f.size())),"missing explicit face");
                var dup=new ArrayList<>(f);dup.set(0,dup.get(1));
                reject(()->SurfaceDrainage.analyze(TEST,g,h,dup),"duplicate exterior despite equal count");
                var fake=new ArrayList<>(f);fake.set(0,new Boundary(TEST,g.column(5),2,Face.NORTH,BoundaryKind.DECLARED_CLOSED,OptionalDouble.empty()));
                reject(()->SurfaceDrainage.analyze(TEST,g,h,fake),"interior mistaken as exterior");
                reject(()->observe(actual,g.column(0),5),"coarse lattice not unit basin");
            }
        }
        System.out.println("THRESHOLD_ORACLE PASS fixtures=48, columns=576, independent escape comparisons=1152, pitch2 negative, order invariant");
    }
    private static final Comparator<Column> ORDER=Comparator.comparingInt(Column::z).thenComparingInt(Column::x);
    private static List<Column> sorted(Collection<Column> c){return c.stream().sorted(ORDER).toList();}
    private static List<InitialSurfaceH0.Sample> samples(Map<Column,InitialSurfaceH0.Sample> all,Collection<Column> c){
        return sorted(c).stream().map(all::get).toList();
    }
    private static void marine(){
        // Published root coordinates/revision from old MarinePartitionRiskGate.
        // No historical output is fabricated or imported as a proof. Re-read actual native bed.
        var w=new WorldKey("09-public-macro-map",6542668978087074185L,"overworld","reference");
        var key=new MarinePotential.RootKey(w,42,-19);
        var m=new InitialSurfaceH0.Mapping(new VerticalProfile(w,"S1a-test-overworld-v1",-64,320,63),0,160,64,304);
        var rev=m.revision();
        var scope=new HashSet<>(MarinePotential.wideColumns(key));scope.addAll(MarinePotential.patchColumns(key));
        var cs=sorted(scope);check(cs.size()==337,"registered root source union");
        var p=samplePriors(rev.profile(),cs);var all=new HashMap<Column,InitialSurfaceH0.Sample>();
        for(int i=0;i<cs.size();i++){
            var c=cs.get(i);var h=InitialSurfaceH0.generate(m,rev,c,p.get(i));
            check(h.status()==InitialSurfaceH0.Status.RESOLVED_H0&&h.water().state()==WaterState.UNKNOWN
                    &&h.water().waterHeadY().isEmpty(),"actual H0, unknown water; no true allocation");
            check(discretize(rev,c,h.bed(),h.water()).orElseThrow().waterBlockCount().isEmpty(),"no actual water blocks");
            check(all.put(c,h)==null,"unique native source");
        }
        var raw=new ArrayList<MacroHeight.Sample>();
        try(var owner=new TectonicContext(w).openSession()){
            for(var c:sorted(MarinePotential.geologyColumns(key)))raw.add(owner.rawMacro(c.point()));
        }
        check(raw.size()==5,"five actual geology anchors");
        var model=MarinePotential.qualifyRoot(key,rev,samples(all,MarinePotential.wideColumns(key)),
                samples(all,MarinePotential.patchColumns(key)),raw).root().orElseThrow();
        check(model.revision().equals(rev)&&model.boundaryModel().equals("FIXED_HEAD_UNLIMITED_MODEL_RESERVOIR_NOT_ACTUAL_WATER"),"root expressly conditional, not true water");
        var full=new Grid(key.column().x()-8,key.column().z()-8,17,17,1);
        var exterior=outside(rev,full,BoundaryKind.OPEN_UNKNOWN);var whole=samples(all,columns(full));
        var base=MarinePotential.analyze(rev,full,whole,exterior,Optional.of(model),289);
        check(base.visited()==289&&base.cells().stream().allMatch(c->c.state()==MarinePotential.State.SEA_CONNECTED_POTENTIAL
                &&c.extent()==MarinePotential.Extent.OPEN_UNKNOWN),"289 finite source columns, not global sea authority");
        var partial=MarinePotential.analyze(rev,full,whole,exterior,Optional.of(model),73);
        check(partial.visited()==73&&partial.cells().stream().filter(c->c.state()==MarinePotential.State.SEA_CONNECTED_POTENTIAL).count()==73,
                "explicit traversal budget limits witnessed potential");
        var x0=full.x0();var z0=full.z0();
        var variants=List.of(List.of(new Grid(x0,z0,17,8,1),new Grid(x0,z0+8,17,9,1)),
                List.of(new Grid(x0,z0,8,8,1),new Grid(x0+8,z0,9,8,1),new Grid(x0,z0+8,8,9,1),new Grid(x0+8,z0+8,9,9,1)));
        for(var parts:variants){
            var merged=new ArrayList<InitialSurfaceH0.Sample>();var outer=new ArrayList<Boundary>();var cut=new HashSet<List<Column>>();
            for(var g:parts){
                var h=samples(all,columns(g));var b=outside(rev,g,BoundaryKind.OPEN_UNKNOWN);
                boolean ownsRoot=inside(g,key.column());
                var local=MarinePotential.analyze(rev,g,h,b,ownsRoot?Optional.of(model):Optional.empty(),g.size());
                check(local.visited()==g.size(),"all scoped positive cells");
                check(local.cells().stream().allMatch(c->c.state()==(ownsRoot?MarinePotential.State.SEA_CONNECTED_POTENTIAL:MarinePotential.State.OPEN_UNKNOWN)),
                        "no authority minted on disconnected partition");
                if(!ownsRoot)reject(()->MarinePotential.analyze(rev,g,h,b,Optional.of(model),g.size()),"root outside partition");
                merged.addAll(h);
                for(var f:b){
                    var n=adjacent(f.column(),f.face());
                    if(!inside(full,n))outer.add(f);
                    else check(cut.add(List.of(f.column(),n)),"unique directed seam");
                }
            }
            check(merged.size()==289&&merged.stream().map(h->h.bed().column()).distinct().count()==289,"complete disjoint reassembly of source");
            check(outer.size()==68&&new HashSet<>(outer).equals(new HashSet<>(exterior)),"only true exterior remains");
            check(cut.size()==(parts.size()==2?34:68),"paired directed seam count");
            for(var pair:cut){
                check(cut.contains(List.of(pair.get(1),pair.get(0))),"opposite shared-face declaration");
                var a=MarinePotential.positiveFace(rev,all.get(pair.get(0)),all.get(pair.get(1))).orElseThrow();
                check(a.continuousDepth()>0&&a.wholeDepth()>0,"actual positive cardinal seam geometry");
            }
            for(int budget:new int[]{73,289}){
                var result=MarinePotential.analyze(rev,full,reverse(merged),reverse(outer),Optional.of(model),budget);
                var expected=budget==73?partial:base;
                check(result.visited()==expected.visited()&&result.cells().equals(expected.cells()),"original source re-solve exact, no receipt transfer");
            }
            reject(()->MarinePotential.analyze(rev,full,merged,outer.subList(1,outer.size()),Optional.of(model),289),"missing exterior after reassembly");
        }
        var out=MarinePotential.analyze(rev,full,whole,outside(rev,full,BoundaryKind.DECLARED_OUTLET),Optional.empty(),289);
        check(out.cells().stream().allMatch(c->c.state()==MarinePotential.State.OPEN_UNKNOWN&&c.root().isEmpty()),"declared path threshold is not a marine root");
        System.out.println("MARINE PASS actual H0=337, raw anchors=5, folds horizontal+4-quadrant, 51 shared physical seams across trials, budgets73/289; ACTUAL_WATER_UNKNOWN");
    }
    public static void main(String[] args){
        saddles();assumedBalance();thresholdTrials();marine();
        System.out.println("PASS_MOBILE_HYDRO_AUTHORITY checks="+checks+" rejected="+rejected
                +" NOT_MODELED=actual_rain,groundwater,actual_outflow,physical_head,cross_epoch_hydraulic_receipts,global_basin_or_server_authority");
    }
}

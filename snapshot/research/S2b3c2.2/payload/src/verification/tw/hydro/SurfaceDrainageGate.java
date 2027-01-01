package tw.hydro;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.MessageDigest;
import java.lang.management.ManagementFactory;
import java.util.*;
import java.util.concurrent.*;
import tw.core.WorldKey;
import tw.geo.MacroGrid4;
import tw.surface.InitialSurfaceH0;
import static tw.surface.SurfaceContract.*;
import static tw.hydro.SurfaceDrainage.*;

/** Independent fixed synthetic counterexamples and six real H0 windows.
 * Uses existing typed actual macro receipts, not a reconstructed fake bed.
 * Geometric routes/conditional thresholds only; all actual boundaries OPEN. */
public final class SurfaceDrainageGate {
    private static final long GOLD=6542668978087074185L, THIRD=-6139345139156314073L;
    private static final String BASE_SHA="ef5d8c9840eb1bdf06a0b8fb821153eb4be58afae17cfd4d6061c2cf28dbe650";
    private static final CandidateRevision CONTROL=new CandidateRevision(new VerticalProfile(new WorldKey("S2a-controlled-fixtures",0,"synthetic","geometry-only"),"controlled-datum",-64,320,63),"controlled-continuous-bed-v1",0);
    private static long checks;private static int rejected,controlledCases;
    private static void ck(boolean ok,String name){if(!ok)throw new AssertionError(name);checks++;}
    private static void bit(double a,double b,String name){ck(Double.doubleToRawLongBits(a)==Double.doubleToRawLongBits(b),name+" "+Double.toHexString(a)+" != "+Double.toHexString(b));}
    private static void reject(Runnable r,String name){try{r.run();throw new AssertionError("accepted "+name);}catch(IllegalArgumentException expected){rejected++;checks++;}}
    private static String sha(Path p)throws Exception{return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(Files.readAllBytes(p)));}
    private static String h(double x){return Double.toHexString(x);}
    private static String h(OptionalDouble x){return x.isPresent()?h(x.getAsDouble()):"NA";}
    private static String n(OptionalInt x){return x.isPresent()?Integer.toString(x.getAsInt()):"NA";}
    private static void line(BufferedWriter out,String... fields)throws IOException{out.write(String.join("\t",fields));out.newLine();}
    private static BufferedWriter file(Path p,String name,String header)throws IOException{var out=Files.newBufferedWriter(p.resolve(name),StandardCharsets.UTF_8,StandardOpenOption.CREATE_NEW);out.write(header);out.newLine();return out;}
    private record FaceKey(Column c,Face f){}
    private record Condition(BoundaryKind kind,OptionalDouble y){}
    private static Condition outlet(double y){return new Condition(BoundaryKind.DECLARED_OUTLET,OptionalDouble.of(y));}
    private static Condition open(){return new Condition(BoundaryKind.OPEN_UNKNOWN,OptionalDouble.empty());}
    private static Condition closed(){return new Condition(BoundaryKind.DECLARED_CLOSED,OptionalDouble.empty());}
    private static List<Boundary> boundaries(CandidateRevision rev,Grid g,Condition defaultKind,Map<FaceKey,Condition> overrides){
        var result=new ArrayList<Boundary>();int lastX=g.x0()+(g.width()-1)*g.pitch(),lastZ=g.z0()+(g.height()-1)*g.pitch();
        for(int i=0;i<g.size();i++){var c=g.column(i);for(Face face:Face.values()){
            boolean exterior=switch(face){case NORTH->c.z()==g.z0();case EAST->c.x()==lastX;case SOUTH->c.z()==lastZ;case WEST->c.x()==g.x0();};
            if(exterior){var s=overrides.getOrDefault(new FaceKey(c,face),defaultKind);result.add(new Boundary(rev,c,g.pitch(),face,s.kind(),s.y()));}
        }}ck(result.size()==g.boundaryFaces(),"independent exterior face enumeration");return result;
    }
    private static List<BedCandidate> beds(CandidateRevision revision,Grid g,double... ys){
        ck(ys.length==g.size(),"controlled fixture scope");var r=new ArrayList<BedCandidate>();for(int i=0;i<ys.length;i++)r.add(new BedCandidate(revision,g.column(i),Double.isNaN(ys[i])?OptionalDouble.empty():OptionalDouble.of(ys[i])));return r;
    }
    private static Result control(Grid g,double[] hs,Map<FaceKey,Condition> faces){return analyze(CONTROL,g,beds(CONTROL,g,hs),boundaries(CONTROL,g,closed(),faces));}
    private static void same(Result a,Result b,String msg){ck(a.revision().equals(b.revision())&&a.grid().equals(b.grid())&&a.nodes().equals(b.nodes())&&a.boundaries().equals(b.boundaries())&&a.sourceVersion().equals(b.sourceVersion()),msg);}
    private static void reverse(Result r){var b=new ArrayList<>(r.nodes().stream().map(Node::bed).toList());Collections.reverse(b);var f=new ArrayList<>(r.boundaries());Collections.reverse(f);same(r,analyze(r.revision(),r.grid(),b,f),"reverse bed and face enumeration exact");}
    private static void verifyRoutes(Result r){
        var g=r.grid();var positions=new HashMap<Column,Integer>();for(int i=0;i<g.size();i++)positions.put(g.column(i),i);
        for(var v:r.nodes()){
            ck(v.bed().revision().equals(r.revision()),"bed retained same exact candidate revision");
            if(v.bed().solidTopY().isEmpty()||v.bed().solidTopY().orElseThrow()==v.bed().revision().profile().minBlockY())ck(v.route()==(v.bed().solidTopY().isEmpty()?Route.UNKNOWN_BED:Route.NO_SOLID_BED)&&v.receiver().isEmpty()&&v.plateauRank().isEmpty()&&v.hypotheticalEscapeY().isEmpty()&&v.declaredEscapeY().isEmpty(),"unknown or known empty solid bed has no traversable route/threshold");
            else{
                double h=v.bed().solidTopY().orElseThrow();if(v.hypotheticalEscapeY().isPresent())ck(v.hypotheticalEscapeY().orElseThrow()>=h,"hypothetical threshold never changes actual bed");
                if(v.declaredEscapeY().isPresent())ck(v.hypotheticalEscapeY().isPresent()&&v.declaredEscapeY().orElseThrow()>=v.hypotheticalEscapeY().orElseThrow(),"optimistic <= known conditional threshold");
            }
            if(v.route()==Route.DOWNHILL||v.route()==Route.PLATEAU_RANK){var to=r.node(v.receiver().orElseThrow());double a=v.bed().solidTopY().orElseThrow(),b=to.bed().solidTopY().orElseThrow();var x=v.bed().column();var y=to.bed().column();int dx=Math.abs(x.x()-y.x()),dz=Math.abs(x.z()-y.z());ck(Math.max(dx,dz)==g.pitch()&&(dx==0||dx==g.pitch())&&(dz==0||dz==g.pitch()),"one sampled D8 edge");
                if(dx!=0&&dz!=0)ck(r.node(new Column(x.x(),y.z())).bed().solidTopY().isPresent()&&r.node(new Column(y.x(),x.z())).bed().solidTopY().isPresent(),"known-only diagonal intermediaries");
                if(v.route()==Route.DOWNHILL)ck(a>b&&v.plateauRank().orElseThrow()==0,"continuous strict lowering");else ck(a==b&&v.plateauRank().orElseThrow()>0&&to.plateauRank().orElseThrow()==v.plateauRank().orElseThrow()-1,"same exact continuous height and strictly decreasing rank");
            }else{ck(v.receiver().isEmpty(),"non-route state cannot claim directed edge");if(v.route()!=Route.DECLARED_OUTLET_AVAILABLE)ck(v.plateauRank().isEmpty(),"unresolved state cannot gain rank");}
        }
        // Global acyclicity on the graph, independently of local rank assertions.
        byte[] visiting=new byte[g.size()];for(int i=0;i<g.size();i++){int cur=i;var path=new ArrayList<Integer>();while(visiting[cur]==0&&r.nodes().get(cur).receiver().isPresent()){
            visiting[cur]=1;path.add(cur);cur=positions.get(r.nodes().get(cur).receiver().orElseThrow());}
            ck(visiting[cur]!=1,"cycle in finite conditional local route");visiting[cur]=2;for(int j:path)visiting[j]=2;
        }
    }
    private static void showControlled(BufferedWriter out,String label,Result r)throws IOException{
        controlledCases++;verifyRoutes(r);reverse(r);for(var v:r.nodes()){var to=v.receiver().orElse(null);var c=v.bed().column();line(out,"CONTROLLED_FIXTURE_ONLY",label,Integer.toString(c.x()),Integer.toString(c.z()),Integer.toString(r.grid().pitch()),h(v.bed().solidTopY()),v.route().name(),to==null?"NA":Integer.toString(to.x()),to==null?"NA":Integer.toString(to.z()),n(v.plateauRank()),h(v.hypotheticalEscapeY()),h(v.declaredEscapeY()),"NO_WATER_SOLVE");}
    }
    private static void controls(BufferedWriter out)throws Exception{
        var ramp=new Grid(0,0,32,1,1);double[] yy=new double[32];for(int i=0;i<32;i++)yy[i]=64.8-.01*i;
        var a=control(ramp,yy,Map.of(new FaceKey(ramp.column(31),Face.EAST),outlet(64)));
        for(int i=0;i<31;i++){ck(a.nodes().get(i).route()==Route.DOWNHILL&&a.nodes().get(i).receiver().orElseThrow().equals(ramp.column(i+1)),"weak continuous ramp still directs");ck(Math.ceil(yy[i])==Math.ceil(yy[i+1]),"ramp same integer bed");}
        ck(a.nodes().getLast().route()==Route.DECLARED_OUTLET_AVAILABLE,"controlled actual declared exit");showControlled(out,"shallow-ramp",a);
        var flat=new Grid(-10,0,6,1,1);a=control(flat,new double[]{10.25,10.25,10.25,10.25,10.25,9.5},Map.of(new FaceKey(flat.column(5),Face.EAST),outlet(9)));
        for(int i=0;i<4;i++)ck(a.nodes().get(i).route()==Route.PLATEAU_RANK&&a.nodes().get(i).plateauRank().orElseThrow()==4-i&&a.nodes().get(i).receiver().orElseThrow().equals(flat.column(i+1)),"true flat reaches confirmed downhill seed");ck(a.nodes().get(4).route()==Route.DOWNHILL&&a.nodes().get(4).plateauRank().orElseThrow()==0&&a.nodes().get(5).route()==Route.DECLARED_OUTLET_AVAILABLE,"flat/lower outlet endpoint");showControlled(out,"flat-known-descent",a);
        var pureFlat=new Grid(-10,-10,5,1,1);var fh=new double[]{12,12,12,12,12};a=control(pureFlat,fh,Map.of(new FaceKey(pureFlat.column(4),Face.EAST),outlet(12)));
        for(int i=0;i<4;i++)ck(a.nodes().get(i).route()==Route.PLATEAU_RANK&&a.nodes().get(i).plateauRank().orElseThrow()==4-i,"true flat rank to own declared boundary");showControlled(out,"flat-known-exit",a);
        var shifted=new Grid(101,-300,5,1,1);var translated=control(shifted,fh,Map.of(new FaceKey(shifted.column(4),Face.EAST),outlet(12)));for(int i=0;i<5;i++){var x=a.nodes().get(i);var y=translated.nodes().get(i);ck(x.route()==y.route()&&x.plateauRank().equals(y.plateauRank())&&x.hypotheticalEscapeY().equals(y.hypotheticalEscapeY())&&x.declaredEscapeY().equals(y.declaredEscapeY())&&x.receiver().isPresent()==y.receiver().isPresent(),"translation invariant route/threshold");if(x.receiver().isPresent())ck(x.receiver().orElseThrow().x()-x.bed().column().x()==y.receiver().orElseThrow().x()-y.bed().column().x()&&x.receiver().orElseThrow().z()-x.bed().column().z()==y.receiver().orElseThrow().z()-y.bed().column().z(),"translation invariant relative receiver");}
        a=control(pureFlat,fh,Map.of());for(var v:a.nodes())ck(v.route()==Route.UNRESOLVED_FLAT&&v.hypotheticalEscapeY().isEmpty()&&v.declaredEscapeY().isEmpty(),"closed flat no invented route");showControlled(out,"flat-closed",a);
        a=control(pureFlat,fh,Map.of(new FaceKey(pureFlat.column(4),Face.EAST),open()));for(int i=0;i<5;i++){var v=a.nodes().get(i);ck(v.route()==(i==4?Route.OPEN_BOUNDARY:Route.UNRESOLVED_FLAT)&&v.plateauRank().isEmpty()&&v.declaredEscapeY().isEmpty()&&v.hypotheticalEscapeY().orElseThrow()==12,"unknown boundary not a confirmed flat exit");}showControlled(out,"flat-unknown-boundary",a);
        var basin=new Grid(0,5,3,1,1);a=control(basin,new double[]{62,61,62},Map.of());ck(a.nodes().get(1).route()==Route.LOCAL_NO_DESCENT&&a.nodes().stream().allMatch(x->x.declaredEscapeY().isEmpty()&&x.hypotheticalEscapeY().isEmpty()),"below sea closed local depression not an automatic outlet");showControlled(out,"closed-lowland",a);
        var full=new Grid(0,0,4,1,1);var all=control(full,new double[]{1,2,5,0},Map.of(new FaceKey(full.column(3),Face.EAST),outlet(0)));for(int i=0;i<3;i++)bit(5,all.nodes().get(i).declaredEscapeY().orElseThrow(),"whole-domain known barrier");bit(0,all.nodes().get(3).declaredEscapeY().orElseThrow(),"declared outlet threshold");showControlled(out,"whole-barrier",all);
        var cut=new Grid(0,0,2,1,1);var partial=control(cut,new double[]{1,2},Map.of(new FaceKey(cut.column(1),Face.EAST),open()));for(var v:partial.nodes())ck(v.hypotheticalEscapeY().orElseThrow()==2&&v.declaredEscapeY().isEmpty(),"cropped unknown boundary cannot invent outside threshold5");showControlled(out,"cut-unknown",partial);
        var exact=control(cut,new double[]{1,2},Map.of(new FaceKey(cut.column(1),Face.EAST),outlet(5)));for(int i=0;i<2;i++)ck(exact.nodes().get(i).declaredEscapeY().equals(all.nodes().get(i).declaredEscapeY()),"actual controlled exterior path threshold partition reproduces whole minimax");ck(exact.nodes().get(0).route()==all.nodes().get(0).route()&&exact.nodes().get(1).receiver().equals(all.nodes().get(1).receiver()),"preserve local existing directed path across known cut");showControlled(out,"cut-with-outside-barrier",exact);
        var t=new Grid(-5,-5,3,3,1);a=control(t,new double[]{6,6,6,4,5,4,6,6,6},Map.of());ck(a.nodes().get(4).route()==Route.AMBIGUOUS_DESCENT&&a.nodes().get(4).receiver().isEmpty(),"equally steep positive descents remain ambiguous not flat or sink");showControlled(out,"positive-tie",a);
        var corner=new Grid(0,0,2,2,1);a=control(corner,new double[]{2,Double.NaN,3,0},Map.of(new FaceKey(corner.column(3),Face.EAST),outlet(0)));
        ck(a.nodes().get(0).route()==Route.OPEN_NEIGHBOR&&a.nodes().get(0).hypotheticalEscapeY().orElseThrow()==2&&a.nodes().get(0).declaredEscapeY().orElseThrow()==3,"missing orthogonal intermediate blocks diagonal shortcut in minimax");ck(a.nodes().get(1).route()==Route.UNKNOWN_BED,"explicit unknown no fake zero");showControlled(out,"unknown-corner",a);
        a=control(corner,new double[]{10,11,11,0},Map.of(new FaceKey(corner.column(3),Face.EAST),outlet(0)));ck(a.nodes().get(0).route()==Route.DOWNHILL&&a.nodes().get(0).receiver().orElseThrow().equals(corner.column(3))&&a.nodes().get(0).declaredEscapeY().orElseThrow()==10,"known D8 permits geometry-only diagonal even between higher face intermediates; D4 path barrier would be 11");showControlled(out,"known-diagonal-proxy",a);
        var one=new Grid(0,0,1,1,1);a=control(one,new double[]{4},Map.of(new FaceKey(one.column(0),Face.EAST),outlet(3),new FaceKey(one.column(0),Face.NORTH),open()));ck(a.nodes().getFirst().route()==Route.OPEN_BOUNDARY&&a.nodes().getFirst().declaredEscapeY().orElseThrow()==4,"declared reachable path does not resolve unknown competing face");showControlled(out,"mixed-open-and-declared",a);
        a=control(one,new double[]{10},Map.of(new FaceKey(one.column(0),Face.EAST),outlet(11),new FaceKey(one.column(0),Face.NORTH),open()));ck(a.nodes().getFirst().route()==Route.OPEN_BOUNDARY&&a.nodes().getFirst().hypotheticalEscapeY().orElseThrow()==10&&a.nodes().getFirst().declaredEscapeY().orElseThrow()==11,"higher declared barrier vs optimistic open at surface");showControlled(out,"mixed-higher-declared-barrier",a);
        a=control(one,new double[]{Double.NaN},Map.of(new FaceKey(one.column(0),Face.EAST),outlet(0)));ck(a.nodes().getFirst().route()==Route.UNKNOWN_BED&&a.nodes().getFirst().hypotheticalEscapeY().isEmpty()&&a.nodes().getFirst().declaredEscapeY().isEmpty(),"declared face cannot create unknown bed or barrier");showControlled(out,"unknown-bed-with-declaration",a);var emptyEdge=new Grid(0,0,2,1,1);a=control(emptyEdge,new double[]{2,-64},Map.of(new FaceKey(emptyEdge.column(1),Face.EAST),outlet(-64)));ck(a.nodes().get(1).route()==Route.NO_SOLID_BED&&a.nodes().get(1).bed().solidTopY().orElseThrow()==-64&&a.nodes().get(1).declaredEscapeY().isEmpty()&&a.nodes().get(0).route()==Route.OPEN_NEIGHBOR&&a.nodes().get(0).hypotheticalEscapeY().orElseThrow()==2&&a.nodes().get(0).declaredEscapeY().isEmpty(),"S1a explicitly empty solid column retains original value but cannot act as physical bed or even declared route");showControlled(out,"known-empty-solid-column",a);
        var localFlat=new Grid(10,0,3,1,1);a=control(localFlat,new double[]{2,2,1},Map.of());ck(a.nodes().getFirst().route()==Route.PLATEAU_RANK&&a.nodes().getFirst().plateauRank().orElseThrow()==1&&a.nodes().get(1).route()==Route.DOWNHILL&&a.nodes().get(2).route()==Route.LOCAL_NO_DESCENT&&a.nodes().stream().allMatch(v->v.hypotheticalEscapeY().isEmpty()&&v.declaredEscapeY().isEmpty()),"plateau routing to local sink proves no exterior path");showControlled(out,"closed-flat-descends-to-local-sink",a);
        // Caller-declaration counterexample: separately treating mutually
        // adjoining faces as exterior outlets does NOT prove an exterior
        // path. The combined physically closed synthetic domain has none.
        var l=new Grid(-1,0,1,1,1);var rr=control(l,new double[]{10},Map.of(new FaceKey(l.column(0),Face.EAST),outlet(10)));showControlled(out,"assumption-only-left",rr);
        var right=control(one,new double[]{10},Map.of(new FaceKey(one.column(0),Face.WEST),outlet(10)));showControlled(out,"assumption-only-right",right);
        var combined=new Grid(-1,0,2,1,1);var joined=control(combined,new double[]{10,10},Map.of());ck(rr.nodes().getFirst().declaredEscapeY().orElseThrow()==10&&right.nodes().getFirst().declaredEscapeY().orElseThrow()==10&&joined.nodes().stream().allMatch(v->v.declaredEscapeY().isEmpty()&&v.hypotheticalEscapeY().isEmpty()),"two mutually circular caller declarations not certified true exits");showControlled(out,"combined-closed-no-real-outlet",joined);
        var large=new Grid(-8192,0,MAX_COLUMNS,1,1);double[] largeFlat=new double[MAX_COLUMNS];Arrays.fill(largeFlat,1.0);a=control(large,largeFlat,Map.of(new FaceKey(large.column(MAX_COLUMNS-1),Face.EAST),outlet(1)));ck(a.nodes().getFirst().plateauRank().orElseThrow()==MAX_COLUMNS-1&&a.nodes().getLast().route()==Route.DECLARED_OUTLET_AVAILABLE,"full bounded domain rank and terminal");verifyRoutes(a);reverse(a);controlledCases++;
        var tiny=new Grid(0,0,2,1,10);a=control(tiny,new double[]{Double.MIN_VALUE,0},Map.of());ck(a.nodes().getFirst().route()==Route.DOWNHILL,"positive subnormal slope must not disappear via division by pitch");showControlled(out,"positive-subnormal",a);
        // Different input order, independently copied definitions, and no
        // mutation of caller lists or of published immutable results.
        var mutable=new ArrayList<>(beds(CONTROL,cut,1,2));var fs=new ArrayList<>(boundaries(CONTROL,cut,closed(),Map.of()));var saved=analyze(CONTROL,cut,mutable,fs);mutable.clear();fs.clear();ck(saved.nodes().size()==2&&saved.boundaries().size()==6,"original collections detached");try{saved.nodes().clear();throw new AssertionError("result mutable");}catch(UnsupportedOperationException expected){checks++;}
        var c0=cut.column(0);var c1=cut.column(1);var bb=beds(CONTROL,cut,1,2);var ff=boundaries(CONTROL,cut,closed(),Map.of());
        var another=new CandidateRevision(new VerticalProfile(new WorldKey("another",0,"synthetic","geometry-only"),"controlled-datum",-64,320,63),CONTROL.producerVersion(),0);
        var stale=new CandidateRevision(CONTROL.profile(),CONTROL.producerVersion(),1);
        var foreignDim=new CandidateRevision(new VerticalProfile(new WorldKey(CONTROL.profile().world().identity(),0,"another-dimension","geometry-only"),"controlled-datum",-64,320,63),CONTROL.producerVersion(),0);
        var foreignProfile=new CandidateRevision(new VerticalProfile(CONTROL.profile().world(),"different-profile",-64,320,63),CONTROL.producerVersion(),0);
        reject(()->analyze(CONTROL,cut,beds(foreignDim,cut,1,2),ff),"bed dimension mismatch");reject(()->analyze(CONTROL,cut,bb,boundaries(foreignProfile,cut,closed(),Map.of())),"boundary profile mismatch");
        reject(()->analyze(CONTROL,cut,beds(another,cut,1,2),ff),"foreign bed world");reject(()->analyze(CONTROL,cut,beds(stale,cut,1,2),ff),"stale bed revision");
        reject(()->analyze(CONTROL,cut,bb,boundaries(another,cut,closed(),Map.of())),"foreign boundary world");reject(()->analyze(CONTROL,cut,bb,boundaries(stale,cut,closed(),Map.of())),"stale external threshold revision");
        reject(()->analyze(CONTROL,cut,List.of(bb.getFirst()),ff),"missing bed");reject(()->analyze(CONTROL,cut,List.of(bb.getFirst(),bb.getFirst()),ff),"duplicate bed");reject(()->analyze(CONTROL,cut,List.of(bb.getFirst(),new BedCandidate(CONTROL,new Column(5,5),OptionalDouble.of(2))),ff),"off-grid bed");
        reject(()->analyze(CONTROL,cut,bb,ff.subList(1,ff.size())),"missing exterior face");var duplicate=new ArrayList<>(ff);duplicate.set(0,duplicate.get(1));reject(()->analyze(CONTROL,cut,bb,duplicate),"duplicate face");
        var interior=new ArrayList<>(ff);interior.set(0,new Boundary(CONTROL,c0,1,Face.EAST,BoundaryKind.DECLARED_CLOSED,OptionalDouble.empty()));reject(()->analyze(CONTROL,cut,bb,interior),"not exterior face");
        var wrongPitch=new ArrayList<>(ff);wrongPitch.set(0,new Boundary(CONTROL,ff.getFirst().column(),2,ff.getFirst().face(),BoundaryKind.DECLARED_CLOSED,OptionalDouble.empty()));reject(()->analyze(CONTROL,cut,bb,wrongPitch),"different pitch even at same coordinate");
        reject(()->new Boundary(CONTROL,c1,1,Face.EAST,BoundaryKind.DECLARED_OUTLET,OptionalDouble.empty()),"known threshold missing");reject(()->new Boundary(CONTROL,c1,1,Face.EAST,BoundaryKind.OPEN_UNKNOWN,OptionalDouble.of(1)),"unknown cannot carry threshold");reject(()->new Boundary(CONTROL,c1,1,Face.EAST,BoundaryKind.DECLARED_OUTLET,OptionalDouble.of(1000)),"external threshold not same datum");reject(()->new Boundary(CONTROL,c1,1,Face.EAST,BoundaryKind.DECLARED_OUTLET,OptionalDouble.of(Double.NaN)),"nonfinite threshold");
        reject(()->new Grid(0,0,129,129,1),"bounded work");reject(()->new Grid(0,0,0,1,1),"empty grid");reject(()->new Grid(Integer.MAX_VALUE,0,2,1,1),"coordinate overflow");reject(()->new Grid(0,0,2,1,0),"positive pitch required");
        System.out.println("CONTROLLED_TOPOLOGY_PASS cases="+controlledCases+" negatives="+rejected+"; no actual water or bed changes");
    }
    private record Window(String name,long seed,Grid grid,int unique,int sameInt,int lowerInt,int noInt,int diagonals,int oldFlatAlt,int missingIntBridge,int missingContinuousBridge,int reachEdge,int stopInterior,int distinct,int maxPath,int raised,double maxRise){}
    private static final List<Window> WINDOWS=List.of(
        new Window("s1b1-gold-center64-p1",GOLD,new Grid(20448,-8224,64,64,1),3844,3277,567,3270,3699,7,0,0,3844,0,123,62,0,0),
        new Window("s1b1-42-crossing64-p1",42,new Grid(-9298,-6200,64,64,1),3844,1,3843,0,1768,1,0,0,3844,0,104,62,0,0),
        new Window("s1a-lowland-32-v5",GOLD,new Grid(20464,9200,32,32,1),900,858,42,855,564,3,0,0,900,0,29,30,0,0),
        new Window("s1a-independent-32-v5",THIRD,new Grid(-10768,-23056,32,32,1),900,863,37,863,740,0,0,0,900,0,62,30,0,0),
        new Window("42-volcano",42,new Grid(-9424,-6244,65,65,4),3962,98,3864,94,1629,11,2,5,2505,1457,144,53,51,5.820470773040739),
        new Window("gold-mountain",GOLD,new Grid(19968,-8704,65,65,16),3969,246,3723,201,2314,45,0,0,3969,0,192,50,0,0));
    private static boolean perimeter(Grid g,Column c){return c.x()==g.x0()||c.z()==g.z0()||c.x()==g.x0()+(g.width()-1)*g.pitch()||c.z()==g.z0()+(g.height()-1)*g.pitch();}
    private static InitialSurfaceH0.Mapping mapping(long seed){return new InitialSurfaceH0.Mapping(new VerticalProfile(new WorldKey("09-public-macro-map",seed,"overworld","reference"),"S1a-test-overworld-v1",-64,320,63),0,160,64,304);}
    private static Map<String,List<String[]>> frozen(Path input)throws Exception{
        ck(sha(input).equals(BASE_SHA),"frozen actual H0 source SHA");var result=new HashMap<String,List<String[]>>();int count=0;
        try(var in=Files.newBufferedReader(input,StandardCharsets.UTF_8)){String header=in.readLine();ck(header.startsWith("evidence\tregion\tidentity\tseed\t"),"source data header");String line;while((line=in.readLine())!=null){var f=line.split("\t",-1);ck(f.length==29,"fixed row fields");result.computeIfAbsent(f[1],k->new ArrayList<>()).add(f);count++;}}
        ck(count==22915,"all original S1b1 real table rows");return result;
    }
    private static long cpu(){return ManagementFactory.getThreadMXBean().getCurrentThreadCpuTime();}
    private static long heap(){return ManagementFactory.getMemoryMXBean().getHeapMemoryUsage().getUsed();}
    private static void actualWindow(Window w,List<String[]> old,BufferedWriter out,BufferedWriter summary,BufferedWriter metrics)throws Exception{
        var g=w.grid();var m=mapping(w.seed());var rev=m.revision();var p=rev.profile();ck(old.size()==g.size(),"fixed original full window");
        var cols=new ArrayList<Column>();for(int i=0;i<g.size();i++)cols.add(g.column(i));long start=System.nanoTime(),thread=cpu(),before=heap();var sampled=samplePriors(p,cols);
        var beds=new ArrayList<BedCandidate>();var H=new LinkedHashMap<Column,Double>();var whole=new HashMap<Column,Integer>();var modes=new HashMap<Column,MacroGrid4.Mode>();
        for(int i=0;i<g.size();i++){var c=cols.get(i);var prior=sampled.get(i);var f=old.get(i);ck(f[2].equals(p.world().identity())&&Long.parseLong(f[3])==w.seed()&&f[4].equals(p.world().dimension())&&f[5].equals(p.world().rules())&&f[6].equals(p.version())&&f[7].equals("-64")&&f[8].equals("320")&&f[9].equals("63")&&f[10].equals(rev.producerVersion())&&f[11].equals("0")&&Integer.parseInt(f[12])==c.x()&&Integer.parseInt(f[13])==c.z()&&Integer.parseInt(f[14])==g.pitch(),"same original full scope and sample grid");
            bit(Double.parseDouble(f[19]),prior.macroY().orElseThrow(),"actual regenerated macro prior exact");ck(prior.source().mode().name().equals(f[17]),"same actual sampling mode");
            var s=InitialSurfaceH0.generate(m,rev,c,prior);ck(s.status()==InitialSurfaceH0.Status.RESOLVED_H0&&s.water().state()==WaterState.UNKNOWN&&s.water().waterHeadY().isEmpty()&&f[25].equals("UNKNOWN"),"actual frozen surface and water unknown");
            double h=s.bed().solidTopY().orElseThrow();bit(Double.parseDouble(f[22]),h,"actual regenerated H0 exact");var b=discretize(rev,c,s.bed(),s.water()).orElseThrow();ck(b.highestSolidBlockY().orElseThrow()==Integer.parseInt(f[24])&&b.waterBlockCount().isEmpty(),"original candidate whole block data");
            beds.add(s.bed());H.put(c,h);whole.put(c,b.highestSolidBlockY().orElseThrow());modes.put(c,prior.source().mode());
        }
        var face=boundaries(rev,g,open(),Map.of());var r=analyze(rev,g,beds,face);verifyRoutes(r);reverse(r);
        if(w.name().equals("s1a-lowland-32-v5")){var workers=Executors.newFixedThreadPool(2);try{
            var a=workers.submit(()->analyze(rev,g,beds,face));var revBeds=new ArrayList<>(beds);Collections.reverse(revBeds);var revFaces=new ArrayList<>(face);Collections.reverse(revFaces);var b=workers.submit(()->analyze(rev,g,revBeds,revFaces));same(r,a.get(15,TimeUnit.SECONDS),"actual independent worker A");same(r,b.get(15,TimeUnit.SECONDS),"actual independent reversed worker B");
        }finally{workers.shutdownNow();ck(workers.awaitTermination(10,TimeUnit.SECONDS),"bounded test executor released");}}
        int unique=0,eq=0,lower=0,noInt=0,diag=0,alt=0,noIntBridge=0,noContBridge=0,noDescent=0,tie=0,raised=0,ranked=0,perim=0;double maxRise=0;var arcs=new HashMap<Column,Column>();
        for(int i=0;i<g.size();i++){var c=cols.get(i);var v=r.nodes().get(i);ck(v.bed()==beds.get(i)&&v.declaredEscapeY().isEmpty()&&v.hypotheticalEscapeY().isPresent(),"actual windows no declared outlet and original receipt retained");double hh=H.get(c),escape=v.hypotheticalEscapeY().orElseThrow();if(escape>hh){raised++;maxRise=Math.max(maxRise,escape-hh);}
            if(perimeter(g,c)){perim++;ck(v.route()==Route.OPEN_BOUNDARY&&v.receiver().isEmpty(),"actual computational perimeter not real outlet");}
            else{
                double best=0,ibest=0;Column chosen=null;boolean tied=false;
                // Separate literal reference using ordinary drop / actual
                // Euclidean pitch distance, not production normalized score.
                for(int dz=-1;dz<=1;dz++)for(int dx=-1;dx<=1;dx++)if(dx!=0||dz!=0){var to=new Column(c.x()+dx*g.pitch(),c.z()+dz*g.pitch());double dist=Math.hypot(dx*g.pitch(),dz*g.pitch());double s=(hh-H.get(to))/dist,si=(whole.get(c)-whole.get(to))/dist;ibest=Math.max(ibest,si);
                    if(s>best){best=s;chosen=to;tied=false;}else if(s>0&&s==best)tied=true;}
                if(ibest<=0)noInt++;
                if(chosen==null){noDescent++;ck(v.route()==Route.LOCAL_NO_DESCENT||v.route()==Route.UNRESOLVED_FLAT||v.route()==Route.PLATEAU_RANK,"actual no direct strict descent separately classified");if(v.route()==Route.PLATEAU_RANK)ranked++;}
                else if(tied){tie++;ck(v.route()==Route.AMBIGUOUS_DESCENT,"actual tied strict slopes unresolved");}
                else{unique++;ck(v.route()==Route.DOWNHILL&&v.receiver().orElseThrow().equals(chosen),"existing continuous D8 unique receiver preserved");arcs.put(c,chosen);int u=whole.get(c),b=whole.get(chosen);ck(u>=b,"integer representation cannot reverse continuous descent");if(u==b){eq++;if(ibest>0)alt++;}else lower++;
                    if(c.x()!=chosen.x()&&c.z()!=chosen.z()){diag++;var x=new Column(c.x(),chosen.z());var z=new Column(chosen.x(),c.z());int ix=whole.get(x),iz=whole.get(z);if(!(u>=ix&&ix>=b)&&!(u>=iz&&iz>=b))noIntBridge++;double a=H.get(x),j=H.get(z),t=H.get(chosen);if(!(hh>=a&&a>=t)&&!(hh>=j&&j>=t))noContBridge++;}
                }
            }
            var rec=v.receiver().orElse(null);var f=old.get(i);line(out,"ACTUAL_H0_TOPOLOGY_RESEARCH_ONLY",w.name(),p.world().identity(),Long.toString(w.seed()),p.world().dimension(),p.world().rules(),p.version(),rev.producerVersion(),Long.toString(rev.epoch()),VERSION,Integer.toString(c.x()),Integer.toString(c.z()),Integer.toString(g.pitch()),modes.get(c).name(),f[19],h(hh),Integer.toString(whole.get(c)),v.route().name(),rec==null?"NA":Integer.toString(rec.x()),rec==null?"NA":Integer.toString(rec.z()),n(v.plateauRank()),h(v.hypotheticalEscapeY()),h(v.declaredEscapeY()),"UNKNOWN","COMPUTATIONAL_BOUNDARY_ONLY");
        }
        int edge=0,interior=0,maxPath=0;var targets=new HashSet<Column>();for(Column c:arcs.keySet()){int steps=0;while(arcs.containsKey(c)){c=arcs.get(c);steps++;ck(steps<=g.size(),"strict continuous topology cycle");}if(perimeter(g,c))edge++;else interior++;maxPath=Math.max(maxPath,steps);targets.add(c);}
        ck(unique==w.unique()&&eq==w.sameInt()&&lower==w.lowerInt()&&noInt==w.noInt()&&diag==w.diagonals()&&alt==w.oldFlatAlt()&&noIntBridge==w.missingIntBridge()&&noContBridge==w.missingContinuousBridge(),"independent prior real ARC counts "+w.name());
        ck(edge==w.reachEdge()&&interior==w.stopInterior()&&targets.size()==w.distinct()&&maxPath==w.maxPath()&&raised==w.raised(),"independent prior real terminal/condition counts "+w.name());bit(w.maxRise(),maxRise,"independent actual conditional worst geometric rise");
        ck(noDescent+tie+unique==g.size()-perim&&tie==0,"all actual interior nodes accounted");
        line(summary,w.name(),Integer.toString(w.seed()==GOLD?1:0),Long.toString(w.seed()),Integer.toString(g.pitch()),Integer.toString(g.size()),Integer.toString(perim),Integer.toString(unique),Integer.toString(noDescent),Integer.toString(tie),Integer.toString(ranked),Integer.toString(eq),Integer.toString(lower),Integer.toString(noInt),Integer.toString(alt),Integer.toString(diag),Integer.toString(noIntBridge),Integer.toString(noContBridge),Integer.toString(edge),Integer.toString(interior),Integer.toString(targets.size()),Integer.toString(maxPath),Integer.toString(raised),h(maxRise),"0","UNKNOWN");
        line(metrics,w.name(),Integer.toString(g.size()),Long.toString(System.nanoTime()-start),Long.toString(cpu()-thread),Long.toString(before),Long.toString(heap()));
        System.out.println("ACTUAL_TOPOLOGY "+w.name()+" n="+g.size()+" openPerimeter="+perim+" strict="+unique+" noDescent="+noDescent+" tied="+tie+" plateausRanked="+ranked+" sameInteger="+eq+" lowerInteger="+lower+" noIntegerDescent="+noInt+" conditionalRaised="+raised+" maxRise="+h(maxRise)+" declaredOutlets=0 trueOutlets=0 water=UNKNOWN");
    }
    public static void main(String[] args)throws Exception{
        if(args.length!=2)throw new IllegalArgumentException("usage: frozen-S1b1-actual.tsv new-output-directory");var old=frozen(Path.of(args[0]));var out=Path.of(args[1]);Files.createDirectory(out);int total=0;
        try(var controlled=file(out,"controlled-topology.tsv","evidence\tcase\tx\tz\tpitch\tcontinuousBedY\troute\treceiverX\treceiverZ\tplateauRank\thypotheticalEscapeY\tdeclaredEscapeY\twater");var actual=file(out,"actual-topology.tsv","evidence\tregion\tidentity\tseed\tdimension\trules\tprofileVersion\tbedProducerVersion\tbedEpoch\trouteVersion\tx\tz\tpitch\tmacroMode\tmacroY\tcontinuousBedY\thighestSolidBlockY\troute\treceiverX\treceiverZ\tplateauRank\thypotheticalEscapeY\tdeclaredEscapeY\twater\tboundaryScope");var summary=file(out,"actual-summary.tsv","region\tgoldSeed\tseed\tpitch\tpoints\topenPerimeter\tstrictUnique\tstrictNoDescent\tstrictTies\tplateausRanked\tsameIntegerAlongStrict\tlowerIntegerAlongStrict\tnoIntegerDescentAll\tolduseFlatIntegerAlt\tdiagonals\tnoWeakIntegerFaceBridge\tnoWeakContinuousFaceBridge\tstrictTraceReachesPerimeter\tstrictTraceInteriorStops\tstrictDistinctTargets\tstrictLongestPath\thypotheticalRaisedPoints\tmaxHypotheticalRise\tdeclaredOutlets\twater");var metrics=file(out,"resource-observations.tsv","region\tactualPriorCalls\twallNs\tcurrentThreadCpuNs\theapUsedBeforeBytes\theapUsedAfterBytes")){
            controls(controlled);for(var w:WINDOWS){actualWindow(w,old.get(w.name()),actual,summary,metrics);total+=w.grid().size();}
        }
        ck(total==18690,"all six fixed actual H0 windows");System.out.println("S2A_DRAINAGE_PASS actual="+total+" windows=6 checks="+checks+" rejected="+rejected+" declaredOutlets=0 trueOutlets=0 actualWater=UNKNOWN; geometry-only; no modified bed");
        for(String name:List.of("controlled-topology.tsv","actual-topology.tsv","actual-summary.tsv"))System.out.println("EVIDENCE "+name+" "+sha(out.resolve(name)));
    }
}

package tw.experiment;

import java.util.*;
import java.nio.file.*;
import tw.core.WorldKey;
import tw.geo.AirReferenceScope;
import tw.surface.InitialSurfaceH0;
import tw.hydro.SurfaceDrainage;
import static tw.surface.SurfaceContract.*;
import static tw.hydro.SurfaceDrainage.*;
import static tw.experiment.H6TileJoin.*;

/** Actual bounded 32x32 real H0, two distinct tile layouts. Compare the
 * privately reassembled geometry to direct independently sampled whole
 * H3 geometry; local tile analysis is test-only to expose cut artefacts. */
public final class H6TileJoinActualGate {
    static final long GOLD=6542668978087074185L;
    static int checks,invalid;
    static void ck(boolean b,String why){if(!b)throw new AssertionError(why);checks++;}
    static void bad(Runnable r){try{r.run();}catch(IllegalArgumentException e){invalid++;return;}throw new AssertionError("expected reject");}
    static InitialSurfaceH0.Mapping mapping(long seed,long epoch,String rules,String profile){
        return new InitialSurfaceH0.Mapping(new VerticalProfile(new WorldKey("09-public-macro-map",seed,"overworld",rules),profile,-64,320,63),epoch,160,64,304);
    }
    static final String PROFILE="S1a-test-overworld-v1";
    static Grid domain(long seed){return seed==GOLD?new Grid(20848,-9616,32,32,1):new Grid(-9312,-6128,32,32,1);}
    static List<Column> columns(Grid g){var c=new ArrayList<Column>();for(int i=0;i<g.size();i++)c.add(g.column(i));return c;}
    static boolean inside(Grid g,Column c){return c.x()>=g.x0()&&c.x()<g.x0()+g.width()&&c.z()>=g.z0()&&c.z()<g.z0()+g.height();}
    static boolean edge(Grid g,Column c){return c.x()==g.x0()||c.x()==g.x0()+g.width()-1||c.z()==g.z0()||c.z()==g.z0()+g.height()-1;}
    static String cc(Column c){return c.x()+","+c.z();}
    static String y(OptionalDouble x){return x.isPresent()?Double.toHexString(x.orElseThrow()):"NA";}
    static String n(OptionalInt x){return x.isPresent()?Integer.toString(x.orElseThrow()):"NA";}
    static Column other(Column c,Face f){
        return switch(f){
            case NORTH ->new Column(c.x(),c.z()-1);
            case SOUTH ->new Column(c.x(),c.z()+1);
            case WEST ->new Column(c.x()-1,c.z());
            case EAST ->new Column(c.x()+1,c.z());
        };
    }
    static String faceKey(Column a,Column b){
        int order=Comparator.comparingInt(Column::x).thenComparingInt(Column::z).compare(a,b);
        return order<0?cc(a)+"|"+cc(b):cc(b)+"|"+cc(a);
    }
    record Eval(Scope scope,List<Tile> tiles,SurfaceDrainage.Result joined){}
    static Eval joined(InitialSurfaceH0.Mapping m,Grid full,Layout layout,boolean reverse){
        var scope=bind(m,m.revision(),full,layout);
        var t=new ArrayList<Tile>();
        for(var g:reverse?scope.tiles().reversed():scope.tiles())t.add(scope.issue(g));
        var r=scope.join(reverse?t:t.reversed());
        var replay=scope.join(reverse?t.reversed():t);
        ck(r.nodes().equals(replay.nodes())&&r.boundaries().equals(replay.boundaries()),"pure joined replay independent of supplied tile order");
        return new Eval(scope,List.copyOf(t),r);
    }
    /** Original local graph from the already issued private tile samples,
     * test witness only. These results are deliberately NOT join inputs. */
    static SurfaceDrainage.Result local(Tile tile){
        var g=tile.grid();var rev=tile.revision();var beds=new ArrayList<BedCandidate>();var b=new ArrayList<Boundary>();
        for(int i=0;i<g.size();i++){
            var c=g.column(i);int x=i%g.width(),z=i/g.width();beds.add(tile.sampleAt(c).bed());
            if(z==0)b.add(new Boundary(rev,c,1,Face.NORTH,BoundaryKind.OPEN_UNKNOWN,OptionalDouble.empty()));
            if(x==g.width()-1)b.add(new Boundary(rev,c,1,Face.EAST,BoundaryKind.OPEN_UNKNOWN,OptionalDouble.empty()));
            if(z==g.height()-1)b.add(new Boundary(rev,c,1,Face.SOUTH,BoundaryKind.OPEN_UNKNOWN,OptionalDouble.empty()));
            if(x==0)b.add(new Boundary(rev,c,1,Face.WEST,BoundaryKind.OPEN_UNKNOWN,OptionalDouble.empty()));
        }
        return SurfaceDrainage.analyze(rev,g,beds,b);
    }
    static void compare(Eval eval,SurfaceDrainage.Result direct,AirReferenceScope whole,StringBuilder out){
        var r=eval.joined();var full=r.grid();var rev=r.revision();var layout=eval.scope().layout();
        ck(full.equals(direct.grid())&&rev.equals(direct.revision())&&r.sourceVersion().equals(direct.sourceVersion()),"same whole requested domain/revision and original algorithm");
        ck(r.nodes().equals(direct.nodes())&&r.boundaries().equals(direct.boundaries()),"ALL(original bed/route/receiver/rank/escape/boundary) exact equals direct full solve");
        var tileByColumn=new HashMap<Column,Tile>();var localByColumn=new HashMap<Column,Node>();var internalFaces=new HashMap<String,Integer>();var outer=new HashSet<Boundary>();
        int rawTileFaces=0;
        for(var t:eval.tiles()){
            var loc=local(t);rawTileFaces+=loc.boundaries().size();
            for(var n:loc.nodes()){
                var c=n.bed().column();ck(tileByColumn.put(c,t)==null&&localByColumn.put(c,n)==null,"complete nonoverlap local witnesses");
            }
            for(var b:loc.boundaries()){
                ck(b.kind()==BoundaryKind.OPEN_UNKNOWN&&b.outsideBarrierY().isEmpty(),"original finite tile cut, not physical outlet");
                var adjacent=other(b.column(),b.face());
                if(inside(full,adjacent))internalFaces.merge(faceKey(b.column(),adjacent),1,Integer::sum);
                else ck(outer.add(b),"unique original outer face");
            }
        }
        ck(tileByColumn.size()==1024&&localByColumn.size()==1024&&outer.size()==128,"complete local finite geometry");
        ck(outer.equals(new HashSet<>(r.boundaries())),"joined outer faces only actual outer perimeter");
        int expectedShared=layout==Layout.FOUR_CHUNKS?64:32;
        ck(internalFaces.size()==expectedShared&&internalFaces.values().stream().allMatch(x->x==2)&&rawTileFaces-outer.size()==2*expectedShared,"each internal cardinal seam exactly one physical geometry edge / two removed directed cut faces");
        int reclassified=0,changed=0,down=0,cross=0,crossDiagonal=0,crossCardinal=0,corner=0,escapeChanged=0;
        for(var n:r.nodes()){
            var c=n.bed().column();var t=tileByColumn.get(c);var child=t.sampleAt(c);var dr=direct.node(c);var h=whole.sampleAt(c);var prior=localByColumn.get(c);
            ck(n.bed()==child.bed()&&n.bed()==prior.bed()&&n.bed()!=dr.bed()&&dr.bed()==h.bed(),"authentic child bed ref retained; independent whole bed separate");
            ck(child.prior().equals(h.prior())&&child.bed().equals(h.bed())&&child.water().equals(h.water())&&child.status()==h.status(),"actual independently acquired full H0 exact");
            ck(child.water().state()==WaterState.UNKNOWN&&child.water().waterHeadY().isEmpty()&&n.declaredEscapeY().isEmpty(),"no water or declared outlet");
            ck(y(n.hypotheticalEscapeY()).equals(y(dr.hypotheticalEscapeY()))&&y(n.declaredEscapeY()).equals(y(dr.declaredEscapeY()))&&n(n.plateauRank()).equals(n(dr.plateauRank()))&&n.route()==dr.route()&&n.receiver().equals(dr.receiver())&&y(n.bed().solidTopY()).equals(y(dr.bed().solidTopY())),"exact serialized node field equality");
            if(edge(full,c))ck(n.route()==Route.OPEN_BOUNDARY,"only final unknown exterior");
            if(!edge(full,c)&&prior.route()==Route.OPEN_BOUNDARY){reclassified++;ck(n.route()!=Route.OPEN_BOUNDARY,"former internal artificial cut is gone");}
            if(n.route()!=prior.route()||!n.receiver().equals(prior.receiver()))changed++;
            if(!n.hypotheticalEscapeY().equals(prior.hypotheticalEscapeY()))escapeChanged++;
            if(n.route()==Route.DOWNHILL)down++;
            if(n.receiver().isPresent()){
                var receiver=n.receiver().orElseThrow();
                ck(inside(full,receiver),"known joined receiver inside final finite domain");
                var a=t.grid();var b=tileByColumn.get(receiver).grid();
                if(!a.equals(b)){
                    cross++;
                    if(c.x()!=receiver.x()&&c.z()!=receiver.z())crossDiagonal++;else crossCardinal++;
                    if(a.x0()!=b.x0()&&a.z0()!=b.z0())corner++;
                }
            }
            out.append(String.join("\t",Long.toString(rev.profile().world().seed()),layout.name(),rev.profile().world().identity(),rev.profile().world().dimension(),rev.profile().world().rules(),rev.profile().version(),rev.producerVersion(),Long.toString(rev.epoch()),Integer.toString(full.x0()),Integer.toString(full.z0()),Integer.toString(t.grid().x0()),Integer.toString(t.grid().z0()),Integer.toString(t.grid().width()),Integer.toString(t.grid().height()),Integer.toString(c.x()),Integer.toString(c.z()),y(child.prior().macroY()),child.prior().source().mode().name(),y(n.bed().solidTopY()),prior.route().name(),prior.receiver().map(H6TileJoinActualGate::cc).orElse("NA"),y(prior.hypotheticalEscapeY()),n.route().name(),n.receiver().map(H6TileJoinActualGate::cc).orElse("NA"),n(n.plateauRank()),y(n.hypotheticalEscapeY()),y(n.declaredEscapeY()),"UNKNOWN","NA","FINITE_GEOMETRY_ONLY")).append('\n');
        }
        ck(reclassified>0&&cross>0,"actual seam repair and crossing receiver witness");
        // Previously observed H5 internal cross-corner/orthogonal routes.
        if(layout==Layout.FOUR_CHUNKS){
            var a=rev.profile().world().seed()==GOLD?new Column(20863,-9600):new Column(-9297,-6118);
            var b=rev.profile().world().seed()==GOLD?new Column(20864,-9601):new Column(-9296,-6118);
            ck(r.node(a).receiver().orElseThrow().equals(b)&&tileByColumn.get(a)!=tileByColumn.get(b),"frozen actual H5 cross-layout receiver");
        }
        System.out.printf(Locale.ROOT,"LAYOUT seed=%d %s cells=%d tiles=%d tileBoundaryFaces=%d internalSharedCardinalFaces=%d removedDirectedCutFaces=%d outerFaces=%d internalOpenReclassified=%d changedRouteReceiver=%d changedHypotheticalEscape=%d downhill=%d crossReceivers=%d cardinal=%d diagonal=%d corner=%d directEqual=true actualWater=UNKNOWN%n",rev.profile().world().seed(),layout,full.size(),eval.tiles().size(),rawTileFaces,internalFaces.size(),rawTileFaces-outer.size(),outer.size(),reclassified,changed,escapeChanged,down,cross,crossCardinal,crossDiagonal,corner);
    }
    static void negatives(InitialSurfaceH0.Mapping m,Eval ev,Eval other){
        var s=ev.scope();var g=s.full();var t=ev.tiles();var first=t.getFirst();var r=ev.joined();var rev=r.revision();
        bad(()->s.join(t.subList(1,t.size())));
        var duplicate=new ArrayList<>(t);duplicate.set(1,duplicate.get(0));bad(()->s.join(duplicate));
        var reissued=s.issue(first.grid());var overlapping=new ArrayList<>(t);overlapping.set(1,reissued);bad(()->s.join(overlapping));
        var foreignLayout=new ArrayList<>(t);foreignLayout.set(0,other.tiles().getFirst());bad(()->s.join(foreignLayout));
        var same=s.tiles().getFirst();var foreignOwner=bind(m,m.revision(),g,s.layout()).issue(same);
        var wrong=new ArrayList<>(t);wrong.set(0,foreignOwner);bad(()->s.join(wrong)); // even exact same world and grid
        var none=new ArrayList<>(t);none.set(0,null);bad(()->s.join(none));
        bad(()->s.issue(new Grid(g.x0()+1,g.z0(),16,16,1))); // overlap offset
        bad(()->s.issue(new Grid(g.x0()-16,g.z0(),16,16,1))); // out of domain
        bad(()->s.issue(new Grid(g.x0(),g.z0(),8,8,2))); // different pitch
        bad(()->s.issue(new Grid(g.x0(),g.z0(),16,15,1))); // gap shape
        bad(()->bind(m,mapping(rev.profile().world().seed(),1,"reference",PROFILE).revision(),g,s.layout()));
        bad(()->bind(m,mapping(rev.profile().world().seed(),0,"reference","other-profile").revision(),g,s.layout()));
        bad(()->bind(m,m.revision(),new Grid(g.x0()+1,g.z0(),32,32,1),s.layout()));
        bad(()->bind(m,m.revision(),new Grid(g.x0(),g.z0(),16,32,1),s.layout()));
        // Real, other independently acquired world-rule and epoch handles;
        // equal numerical height would still not authorize a mixed source.
        for(var badM:List.of(mapping(rev.profile().world().seed(),1,"reference",PROFILE),mapping(rev.profile().world().seed(),0,"foreign-rule-test",PROFILE))){
            var x=bind(badM,badM.revision(),g,s.layout()).issue(same);
            var mixed=new ArrayList<>(t);mixed.set(0,x);bad(()->s.join(mixed));
        }
        // H6 accepts no caller-boundary data at all. Additionally inspect
        // original boundary rejection in a controlled direct analyze call.
        var beds=r.nodes().stream().map(Node::bed).toList();var faces=new ArrayList<>(r.boundaries());faces.set(1,faces.get(0));
        bad(()->SurfaceDrainage.analyze(rev,g,beds,faces));
        var old=r.boundaries().getFirst();var stale=mapping(rev.profile().world().seed(),1,"reference",PROFILE).revision();
        var wrongFaces=new ArrayList<>(r.boundaries());wrongFaces.set(0,new Boundary(stale,old.column(),old.pitch(),old.face(),old.kind(),old.outsideBarrierY()));
        bad(()->SurfaceDrainage.analyze(rev,g,beds,wrongFaces));
    }
    public static void main(String[] args)throws Exception{
        if(args.length!=2||!List.of("forward","reverse").contains(args[0]))throw new IllegalArgumentException("order output");
        boolean reverse=args[0].equals("reverse");var out=new StringBuilder("seed\tlayout\tidentity\tdimension\trules\tprofile\tproducerVersion\tepoch\tfullX0\tfullZ0\ttileX0\ttileZ0\ttileWidth\ttileHeight\tx\tz\tmacroYHex\tmacroMode\tH0Hex\tisolatedRoute\tisolatedReceiver\tisolatedEscapeHex\tjoinedRoute\tjoinedReceiver\tjoinedPlateauRank\tjoinedEscapeHex\tdeclaredEscapeHex\tactualWater\tactualHead\tstatus\n");
        var evals=new ArrayList<Eval>();
        for(long seed:new long[]{GOLD,42}){
            var m=mapping(seed,0,"reference",PROFILE);var full=domain(seed);var cols=columns(full);
            var whole=AirReferenceScope.sample(m,reverse?cols.reversed():cols);
            var direct=H3AssumedRunoff.bind(whole,m.revision(),full).geometry();
            var four=joined(m,full,Layout.FOUR_CHUNKS,reverse);var two=joined(m,full,Layout.TWO_STRIPS,reverse);
            compare(four,direct,whole,out);compare(two,direct,whole,out);
            ck(four.joined().nodes().equals(two.joined().nodes())&&four.joined().boundaries().equals(two.joined().boundaries()),"second partition final original geometry exact");
            negatives(m,four,two);evals.add(four);
        }
        var a=evals.get(0);var b=evals.get(1);
        var cross=new ArrayList<>(a.tiles());cross.set(0,b.tiles().getFirst());bad(()->a.scope().join(cross));
        Files.writeString(Path.of(args[1]),out);
        System.out.println("PASS H6 actualUniqueColumns=2048 layouts=2 joinedRows=4096 checks="+checks+" invalid="+invalid+" FINITE_GEOMETRY_ONLY HOLD_NO_ACTUAL_WATER");
    }
}

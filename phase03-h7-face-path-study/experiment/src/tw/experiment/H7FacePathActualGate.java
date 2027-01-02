package tw.experiment;

import java.util.*;
import java.nio.file.*;
import java.security.MessageDigest;
import tw.core.WorldKey;
import tw.geo.AirReferenceScope;
import tw.hydro.SurfaceDrainage;
import tw.surface.InitialSurfaceH0;
import static tw.surface.SurfaceContract.*;
import static tw.hydro.SurfaceDrainage.*;
import static tw.experiment.H6TileJoin.*;

/** Local research qualification of an ORIGINAL diagonal D8 receiver.
 * Test both cardinal intermediate cells, independently continuous H0 and
 * original whole-solid boundary. No new receiver selection, path search,
 * global solve, hydraulic head, liquid, actual block placement or water. */
public final class H7FacePathActualGate {
    static final long GOLD=6542668978087074185L;
    static final String H6_SHA="1372d5115a48c9c0c6ed9a04775a7608f2a294d6d2d6d339999d14cffc3ec7c4";
    static int checks,rejected;
    enum Quality { STRICT_BOTH, NONINCREASING_WITH_FLAT, INTERMEDIATE_ABOVE_SOURCE,
        INTERMEDIATE_BELOW_RECEIVER, RECEIVER_ABOVE_SOURCE, UNKNOWN_BED, NO_REPRESENTABLE_SOLID, NO_FREE_BOUNDARY }
    record Shape(OptionalDouble continuous,OptionalInt firstFree,Quality unavailableContinuous,Quality unavailableWhole){}
    record Path(Shape source,Shape middle,Shape target,Quality continuous,Quality whole){}
    static final String PROFILE="S1a-test-overworld-v1";
    static void ck(boolean b,String why){if(!b)throw new AssertionError(why);checks++;}
    static void bad(Runnable r){try{r.run();}catch(IllegalArgumentException e){rejected++;return;}throw new AssertionError("expected reject");}
    static InitialSurfaceH0.Mapping mapping(long seed,long epoch,String rules){
        return new InitialSurfaceH0.Mapping(new VerticalProfile(new WorldKey("09-public-macro-map",seed,"overworld",rules),PROFILE,-64,320,63),epoch,160,64,304);
    }
    static Grid domain(long seed){return seed==GOLD?new Grid(20848,-9616,32,32,1):new Grid(-9312,-6128,32,32,1);}
    static String key(long seed,Column c,String layout){return seed+"/"+c.x()+"/"+c.z()+"/"+layout;}
    static String y(OptionalDouble x){return x.isPresent()?Double.toHexString(x.getAsDouble()):"NA";}
    static String n(OptionalInt x){return x.isPresent()?Integer.toString(x.getAsInt()):"NA";}
    static String cc(Column c){return c.x()+","+c.z();}
    static boolean weak(Quality q){return q==Quality.STRICT_BOTH||q==Quality.NONINCREASING_WITH_FLAT;}
    static boolean strict(Quality q){return q==Quality.STRICT_BOTH;}
    /** Explicit local predicate, no epsilon or monotonic-path modification.
     * S,T are fixed original endpoints; controlled tests also reject a
     * reversed endpoint. Numeric zero is not used as UNKNOWN. */
    private static Quality relation(double s,double m,double t){
        if(s<t)return Quality.RECEIVER_ABOVE_SOURCE;
        if(m>s)return Quality.INTERMEDIATE_ABOVE_SOURCE;
        if(m<t)return Quality.INTERMEDIATE_BELOW_RECEIVER;
        return s>m&&m>t?Quality.STRICT_BOTH:Quality.NONINCREASING_WITH_FLAT;
    }
    /** Original I2 conversion only. The top of an empty solid column is
     * not a traversable ground; the max-exclusive solid boundary has no
     * actual in-datum free block, even though continuous top is known. */
    private static Shape shape(CandidateRevision expected,Column c,BedCandidate b,WaterCandidate w){
        var result=discretize(expected,c,b,w); // validates revision and absolute column even if bed absent
        if(w.state()!=WaterState.UNKNOWN||w.waterHeadY().isPresent())throw new IllegalArgumentException("H7 requires unresolved actual water; no hydraulic assumption");
        if(result.isEmpty())return new Shape(OptionalDouble.empty(),OptionalInt.empty(),Quality.UNKNOWN_BED,Quality.UNKNOWN_BED);
        var x=result.orElseThrow();
        var y=b.solidTopY().orElseThrow();
        if(x.highestSolidBlockY().isEmpty())return new Shape(OptionalDouble.of(y),OptionalInt.of(x.firstAirAboveSolidY()),Quality.NO_REPRESENTABLE_SOLID,Quality.NO_REPRESENTABLE_SOLID);
        if(x.firstAirAboveSolidY()==expected.profile().maxBlockYExclusive())
            return new Shape(OptionalDouble.of(y),OptionalInt.of(x.firstAirAboveSolidY()),null,Quality.NO_FREE_BOUNDARY);
        return new Shape(OptionalDouble.of(y),OptionalInt.of(x.firstAirAboveSolidY()),null,null);
    }
    private static Quality firstUnavailable(Quality a,Quality b,Quality c){
        // No representable solid/free block is not the same as missing bed;
        // always surface missing data first if mixed with known sentinels.
        if(a==Quality.UNKNOWN_BED||b==Quality.UNKNOWN_BED||c==Quality.UNKNOWN_BED)return Quality.UNKNOWN_BED;
        if(a==Quality.NO_REPRESENTABLE_SOLID||b==Quality.NO_REPRESENTABLE_SOLID||c==Quality.NO_REPRESENTABLE_SOLID)return Quality.NO_REPRESENTABLE_SOLID;
        if(a==Quality.NO_FREE_BOUNDARY||b==Quality.NO_FREE_BOUNDARY||c==Quality.NO_FREE_BOUNDARY)return Quality.NO_FREE_BOUNDARY;
        return null;
    }
    private static Path path(Shape s,Shape m,Shape t){
        var cq=firstUnavailable(s.unavailableContinuous(),m.unavailableContinuous(),t.unavailableContinuous());
        var wq=firstUnavailable(s.unavailableWhole(),m.unavailableWhole(),t.unavailableWhole());
        if(cq==null)cq=relation(s.continuous().orElseThrow(),m.continuous().orElseThrow(),t.continuous().orElseThrow());
        if(wq==null)wq=relation(s.firstFree().orElseThrow(),m.firstFree().orElseThrow(),t.firstFree().orElseThrow());
        return new Path(s,m,t,cq,wq);
    }
    static Map<String,Map<String,String>> fixture(java.nio.file.Path p)throws Exception{
        ck(HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(Files.readAllBytes(p))).equals(H6_SHA),"fixed complete H6 evidence SHA");
        var lines=Files.readAllLines(p);var fields=lines.getFirst().split("\t",-1);var out=new HashMap<String,Map<String,String>>();
        for(var l:lines.subList(1,lines.size())){
            var v=l.split("\t",-1);ck(v.length==fields.length,"frozen H6 row shape");
            var row=new HashMap<String,String>();for(int i=0;i<fields.length;i++)row.put(fields[i],v[i]);
            var c=new Column(Integer.parseInt(row.get("x")),Integer.parseInt(row.get("z")));
            ck(out.put(key(Long.parseLong(row.get("seed")),c,row.get("layout")),Map.copyOf(row))==null,"unique H6 row");
        }
        ck(out.size()==4096,"two original layouts all columns");
        return out;
    }
    static void frozen(long seed,SurfaceDrainage.Result r,InitialSurfaceH0.Sample h,Node node,Map<String,Map<String,String>> f){
        var rev=r.revision();var w=rev.profile().world();var c=h.bed().column();
        for(String layout:List.of("FOUR_CHUNKS","TWO_STRIPS")){
            var row=f.get(key(seed,c,layout));
            ck(row!=null&&row.get("identity").equals(w.identity())&&row.get("dimension").equals(w.dimension())&&row.get("rules").equals(w.rules())
                    &&row.get("profile").equals(rev.profile().version())&&row.get("producerVersion").equals(rev.producerVersion())&&row.get("epoch").equals(Long.toString(rev.epoch())),
                    "original both H6 layout exact identity");
            ck(row.get("macroYHex").equals(y(h.prior().macroY()))&&row.get("macroMode").equals(h.prior().source().mode().name())&&row.get("H0Hex").equals(y(node.bed().solidTopY()))
                    &&row.get("joinedRoute").equals(node.route().name())&&row.get("joinedReceiver").equals(node.receiver().map(H7FacePathActualGate::cc).orElse("NA"))
                    &&row.get("joinedPlateauRank").equals(n(node.plateauRank()))&&row.get("joinedEscapeHex").equals(y(node.hypotheticalEscapeY()))&&row.get("declaredEscapeHex").equals(y(node.declaredEscapeY()))
                    &&row.get("actualWater").equals("UNKNOWN"),"both frozen H6 geometry layouts exact");
        }
    }
    private static Shape genuine(SurfaceDrainage.Result r,Map<Column,Tile> tiles,Column c){
        var t=tiles.get(c);if(t==null)throw new IllegalArgumentException("H7 off-grid cell, no interpolated/zero bed");
        var h=t.sampleAt(c);var n=r.node(c);
        ck(h.bed()==n.bed()&&h.water().revision().equals(r.revision())&&h.prior().profile().equals(r.revision().profile())&&h.bed().column().equals(c),"same issued H6 source bed, no imported result/geometry");
        ck(h.water().state()==WaterState.UNKNOWN&&h.water().waterHeadY().isEmpty(),"actual water remains unknown");
        return shape(r.revision(),c,h.bed(),h.water());
    }
    static String pathRow(long seed,Column s,Column t,Column m,String option,Path p,boolean crosses){
        return String.join("\t",Long.toString(seed),Integer.toString(s.x()),Integer.toString(s.z()),Integer.toString(t.x()),Integer.toString(t.z()),option,Integer.toString(m.x()),Integer.toString(m.z()),
                y(p.source().continuous()),y(p.middle().continuous()),y(p.target().continuous()),n(p.source().firstFree()),n(p.middle().firstFree()),n(p.target().firstFree()),
                p.continuous().name(),p.whole().name(),Boolean.toString(crosses),"UNKNOWN","NA","LOCAL_GEOMETRY_ONLY");
    }
    static void runSeed(long seed,boolean reverse,Map<String,Map<String,String>> f,StringBuilder paths,StringBuilder edges){
        var m=mapping(seed,0,"reference");var g=domain(seed);var s=H6TileJoin.bind(m,m.revision(),g,Layout.FOUR_CHUNKS);
        var list=new ArrayList<Tile>();for(var tile:reverse?s.tiles().reversed():s.tiles())list.add(s.issue(tile));
        var r=s.join(reverse?list:list.reversed());
        var tiles=new HashMap<Column,Tile>();
        for(var tile:list)for(int i=0;i<tile.grid().size();i++)ck(tiles.put(tile.grid().column(i),tile)==null,"actual tile coverage");
        ck(tiles.size()==1024&&r.nodes().size()==1024&&r.boundaries().size()==128&&r.boundaries().stream().allMatch(b->b.kind()==BoundaryKind.OPEN_UNKNOWN&&b.outsideBarrierY().isEmpty()),"complete finite domain, only true exterior unknown");
        int diag=0,card=0,term=0,anyCW=0,anyCS=0,anyWW=0,anyWS=0,hidden=0,flatWhole=0,bothCont=0,bothWhole=0,edgeCross=0;
        for(var node:r.nodes()){
            var a=node.bed().column();var tile=tiles.get(a);var h=tile.sampleAt(a);
            frozen(seed,r,h,node,f);
            ck(node.declaredEscapeY().isEmpty()&&h.water().state()==WaterState.UNKNOWN&&h.water().waterHeadY().isEmpty(),"no declared path or actual water");
            if(node.receiver().isEmpty()){term++;continue;}
            var b=node.receiver().orElseThrow();ck(node.route()==Route.DOWNHILL||node.route()==Route.PLATEAU_RANK,"original directional route");
            ck(Math.abs(a.x()-b.x())<=1&&Math.abs(a.z()-b.z())<=1&&!a.equals(b),"original bounded neighbor");
            if(a.x()==b.x()||a.z()==b.z()){card++;continue;}
            diag++;
            var mx=new Column(b.x(),a.z());var mz=new Column(a.x(),b.z());
            ck(tiles.containsKey(mx)&&tiles.containsKey(mz),"both real cardinal intermediates registered in complete original domain");
            var start=genuine(r,tiles,a);var end=genuine(r,tiles,b);
            var px=path(start,genuine(r,tiles,mx),end);var pz=path(start,genuine(r,tiles,mz),end);
            boolean cx=weak(px.continuous()),cz=weak(pz.continuous()),wx=weak(px.whole()),wz=weak(pz.whole());
            boolean cs=strict(px.continuous())||strict(pz.continuous()),ws=strict(px.whole())||strict(pz.whole());
            boolean cw=cx||cz,ww=wx||wz;
            // Ceil is nondecreasing, so strict/weak continuous eligibility
            // cannot be lost by quantization, but its strictness can.
            ck(!cx||wx,"continuous weak path remains weak in rounded geometry");
            ck(!cz||wz,"continuous weak path remains weak in rounded geometry");
            ck(!ws||cs,"rounded strict path cannot invent continuous strict descent");
            if(cw)anyCW++;if(cs)anyCS++;if(ww)anyWW++;if(ws)anyWS++;
            if(cx&&cz)bothCont++;if(wx&&wz)bothWhole++;if(ww&&!ws)flatWhole++;if(!cw&&ww)hidden++;
            boolean cross=tiles.get(a)!=tiles.get(b);if(cross)edgeCross++;
            paths.append(pathRow(seed,a,b,mx,"Mx_Tx_Sz",px,tiles.get(a)!=tiles.get(mx)||tiles.get(mx)!=tiles.get(b))).append('\n');
            paths.append(pathRow(seed,a,b,mz,"Mz_Sx_Tz",pz,tiles.get(a)!=tiles.get(mz)||tiles.get(mz)!=tiles.get(b))).append('\n');
            edges.append(String.join("\t",Long.toString(seed),cc(a),cc(b),node.route().name(),Boolean.toString(cw),Boolean.toString(cs),
                    Boolean.toString(ww),Boolean.toString(ws),Boolean.toString(!cw&&ww),Boolean.toString(ww&&!ws),Boolean.toString(cross),"UNKNOWN","LOCAL_GEOMETRY_ONLY")).append('\n');
        }
        // Fixed real preceding H6 readback witnesses, not selected by
        // current author result. Counts are independently derived from H6.
        if(seed==GOLD)ck(diag==900&&anyCW==900&&anyCS==900&&anyWW==900&&anyWS==409&&hidden==0,"frozen Gold diagonal counts");
        else ck(diag==454&&anyCW==452&&anyCS==452&&anyWW==454&&anyWS==158&&hidden==2,"frozen 42 diagonal counts and two hidden uphill barriers");
        bad(()->genuine(r,tiles,new Column(g.x0()-1,g.z0())));
        System.out.printf(Locale.ROOT,"SEED %d actualCells=%d diagonal=%d cardinal=%d terminalWithoutReceiver=%d contWeak=%d contStrict=%d bothContWeak=%d wholeWeak=%d wholeStrict=%d bothWholeWeak=%d wholeHasFlatNoStrict=%d wholeHidesContinuousBarrier=%d diagonalAcrossTile=%d actualWater=UNKNOWN%n",seed,g.size(),diag,card,term,anyCW,anyCS,bothCont,anyWW,anyWS,bothWhole,flatWhole,hidden,edgeCross);
    }
    private static Shape controlled(CandidateRevision r,Column c,OptionalDouble y){
        // Explicit synthetic arithmetic only. No claimed actual H0 receipt.
        return shape(r,c,new BedCandidate(r,c,y),new WaterCandidate(r,c,WaterState.UNKNOWN,OptionalDouble.empty()));
    }
    private static void controlledTests(StringBuilder out){
        var m=mapping(GOLD,0,"reference");var r=m.revision();var a=new Column(0,0);var b=new Column(1,0);var c=new Column(1,1);
        record Trial(String label,OptionalDouble s,OptionalDouble mid,OptionalDouble t,Quality cq,Quality wq){}
        var cases=List.of(
            new Trial("strict_both",OptionalDouble.of(10.9),OptionalDouble.of(9.5),OptionalDouble.of(8.1),Quality.STRICT_BOTH,Quality.STRICT_BOTH),
            new Trial("rounded_hides_uphill",OptionalDouble.of(10.2),OptionalDouble.of(10.6),OptionalDouble.of(9.3),Quality.INTERMEDIATE_ABOVE_SOURCE,Quality.NONINCREASING_WITH_FLAT),
            new Trial("both_uphill",OptionalDouble.of(10.2),OptionalDouble.of(11.2),OptionalDouble.of(9.3),Quality.INTERMEDIATE_ABOVE_SOURCE,Quality.INTERMEDIATE_ABOVE_SOURCE),
            new Trial("below_receiver",OptionalDouble.of(10.2),OptionalDouble.of(8.1),OptionalDouble.of(9.3),Quality.INTERMEDIATE_BELOW_RECEIVER,Quality.INTERMEDIATE_BELOW_RECEIVER),
            new Trial("equal_plateau",OptionalDouble.of(10.2),OptionalDouble.of(10.2),OptionalDouble.of(10.2),Quality.NONINCREASING_WITH_FLAT,Quality.NONINCREASING_WITH_FLAT),
            new Trial("strict_cont_equal_whole",OptionalDouble.of(10.9),OptionalDouble.of(10.5),OptionalDouble.of(10.1),Quality.STRICT_BOTH,Quality.NONINCREASING_WITH_FLAT),
            new Trial("receiver_uphill",OptionalDouble.of(9.1),OptionalDouble.of(9.5),OptionalDouble.of(10.1),Quality.RECEIVER_ABOVE_SOURCE,Quality.RECEIVER_ABOVE_SOURCE),
            new Trial("missing_middle",OptionalDouble.of(10.9),OptionalDouble.empty(),OptionalDouble.of(8.1),Quality.UNKNOWN_BED,Quality.UNKNOWN_BED),
            new Trial("empty_solid_min",OptionalDouble.of(0),OptionalDouble.of(-64),OptionalDouble.of(-10),Quality.NO_REPRESENTABLE_SOLID,Quality.NO_REPRESENTABLE_SOLID),
            new Trial("max_free_sentinel",OptionalDouble.of(319.75),OptionalDouble.of(318.1),OptionalDouble.of(317.1),Quality.STRICT_BOTH,Quality.NO_FREE_BOUNDARY));
        for(var t:cases){
            var p=path(controlled(r,a,t.s),controlled(r,b,t.mid),controlled(r,c,t.t));
            ck(p.continuous()==t.cq&&p.whole()==t.wq,"controlled exact geometry status "+t.label);
            out.append(String.join("\t",t.label,y(t.s),y(t.mid),y(t.t),n(p.source().firstFree()),n(p.middle().firstFree()),n(p.target().firstFree()),p.continuous().name(),p.whole().name(),"CONTROLLED_ONLY_NO_ACTUAL_H0")).append('\n');
        }
        var wrong=mapping(GOLD,1,"reference").revision();
        bad(()->shape(r,a,new BedCandidate(wrong,a,OptionalDouble.of(10)),new WaterCandidate(r,a,WaterState.UNKNOWN,OptionalDouble.empty())));
        bad(()->shape(r,a,new BedCandidate(r,b,OptionalDouble.of(10)),new WaterCandidate(r,a,WaterState.UNKNOWN,OptionalDouble.empty())));
        bad(()->shape(r,a,new BedCandidate(r,a,OptionalDouble.of(10)),new WaterCandidate(r,a,WaterState.DRY,OptionalDouble.empty())));
        bad(()->shape(r,a,new BedCandidate(r,a,OptionalDouble.of(Math.nextDown(-64.0))),new WaterCandidate(r,a,WaterState.UNKNOWN,OptionalDouble.empty())));
        bad(()->shape(r,a,new BedCandidate(r,a,OptionalDouble.of(Math.nextUp(320.0))),new WaterCandidate(r,a,WaterState.UNKNOWN,OptionalDouble.empty())));
        System.out.println("CONTROLLED pathCases="+cases.size()+" no actual ground/water for missing/empty/max sentinel");
    }
    public static void main(String[] args)throws Exception{
        if(args.length!=3||!List.of("forward","reverse").contains(args[0]))throw new IllegalArgumentException("order exact-H6-tsv output-directory");
        boolean reverse=args[0].equals("reverse");var f=fixture(java.nio.file.Path.of(args[1]));var dir=java.nio.file.Path.of(args[2]);Files.createDirectory(dir);
        var paths=new StringBuilder("seed\tSx\tSz\tTx\tTz\toption\tMx\tMz\tS_H0Hex\tM_H0Hex\tT_H0Hex\tS_firstFree\tM_firstFree\tT_firstFree\tcontinuousStatus\twholeStatus\tcrossesTile\tactualWater\tactualHead\tpublication\n");
        var edges=new StringBuilder("seed\tsource\treceiver\toriginalRoute\tanyContinuousWeak\tanyContinuousStrict\tanyWholeWeak\tanyWholeStrict\twholeHidesContinuousBarrier\twholeFlatNoStrict\tcrossesTile\tactualWater\tpublication\n");
        var controlled=new StringBuilder("case\tsourceHex\tmidHex\ttargetHex\tsourceFirstFree\tmidFirstFree\ttargetFirstFree\tcontinuousStatus\twholeStatus\tpublication\n");
        runSeed(GOLD,reverse,f,paths,edges);runSeed(42,reverse,f,paths,edges);controlledTests(controlled);
        Files.writeString(dir.resolve("paths.tsv"),paths);Files.writeString(dir.resolve("edges.tsv"),edges);Files.writeString(dir.resolve("controlled.tsv"),controlled);
        System.out.println("PASS H7 actualColumns=2048 diagonalEdges=1354 pathOptions=2708 H6BothLayoutsExact checks="+checks+" invalid="+rejected+" LOCAL_GEOMETRY_ONLY NO_ACTUAL_WATER");
    }
}

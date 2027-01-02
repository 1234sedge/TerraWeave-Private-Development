package tw.experiment;

import java.util.*;
import java.nio.file.*;
import tw.core.WorldKey;
import tw.core.HillResearchRule;
import tw.geo.AirReferenceScope;
import tw.hydro.SurfaceDrainage;
import tw.land.LandResidual;
import tw.surface.InitialSurfaceH0;
import static tw.surface.SurfaceContract.*;
import static tw.hydro.SurfaceDrainage.Grid;

/** Only an integrated research read/test entry. No production API, new
 * geology, transfer, water authority, or conversion beyond WholeBlocks. */
public final class I1UnifiedActualGate {
    static final long GOLD=6542668978087074185L;
    static int checks,invalid;
    static void ck(boolean b,String why){if(!b)throw new AssertionError(why);checks++;}
    static void bad(Runnable r){try{r.run();}catch(IllegalArgumentException e){invalid++;return;}throw new AssertionError("expected rejection");}
    static InitialSurfaceH0.Mapping mapping(long seed,boolean style,long epoch,String profile){
        var k=new WorldKey("09-public-macro-map",seed,"overworld","reference");
        if(style)k=HillResearchRule.candidateWorld(k);
        return new InitialSurfaceH0.Mapping(new VerticalProfile(k,profile,-64,320,63),epoch,160,64,304);
    }
    static final String PROFILE="S1a-test-overworld-v1";
    static AirReferenceScope actual(InitialSurfaceH0.Mapping m,Grid g,boolean reverse){
        var c=new ArrayList<Column>();for(int i=0;i<g.size();i++)c.add(g.column(i));
        return AirReferenceScope.sample(m,reverse?c.reversed():c);
    }
    record Shot(AirReferenceScope h0,H3AssumedRunoff.Scope hydro,E1AssumedSlopeTransport.Scope erosion,
                H3AssumedRunoff.Trial runoff,E1AssumedSlopeTransport.Study transport){}
    static List<H3AssumedRunoff.Supply> supplies(CandidateRevision r,Grid g){
        var rows=new ArrayList<H3AssumedRunoff.Supply>();for(int i=0;i<g.size();i++)
            rows.add(new H3AssumedRunoff.Supply(r,g.column(i),OptionalLong.of(4),OptionalLong.of(1)));
        return rows;
    }
    static H3AssumedRunoff.Scenario hs(CandidateRevision r,Grid g){return new H3AssumedRunoff.Scenario("i1-conditional",r,g,0,1);}
    static E1AssumedSlopeTransport.Scenario es(CandidateRevision r,Grid g){return new E1AssumedSlopeTransport.Scenario("i1-conditional",r,g,OptionalDouble.of(1),1,.125,LandResidual.BoundaryPolicy.SEALED_NO_FLUX);}
    static Shot shot(AirReferenceScope h,Grid g,boolean reverse){
        var r=h.revision();
        var hydro=H3AssumedRunoff.bind(h,r,g);
        var erosion=E1AssumedSlopeTransport.bind(h,r,g);
        var input=supplies(r,g);
        var t=hydro.route(hs(r,g),reverse?input.reversed():input);
        var e=erosion.run(es(r,g));
        ck(t.status()==H3AssumedRunoff.Status.MODEL_ASSUMED_ROUTED,"separate assumed H3");
        ck(e.status()==E1AssumedSlopeTransport.StudyStatus.MODEL_ASSUMED_PROVISIONAL,"separate assumed E1");
        ck(t.ledger().orElseThrow().totals().heldQuanta()==3L*g.size(),"H3 exact closing conditional");
        var er=e.diagnostic().orElseThrow();
        var post=er.residual().next();
        ck(er.publicationCheck().next()==null&&er.publicationCheck().status()==LandResidual.Status.PROVISIONAL_NO_PUBLISH&&er.publicationCheck().transfers().isEmpty(),"E1 actual publish refusal");
        ck(post.cells().stream().map(LandResidual.Cell::exactMobileVolume).reduce(java.math.BigDecimal.ZERO,java.math.BigDecimal::add).compareTo(java.math.BigDecimal.valueOf(g.size()))==0,"E1 exact closing conditional");
        ck(hydro.route(hs(r,g),input.reversed()).ledger().orElseThrow().equals(t.ledger().orElseThrow())&&erosion.run(es(r,g)).diagnostic().orElseThrow().equals(er),"same-source replay no cumulative sediment/water");
        return new Shot(h,hydro,erosion,t,e);
    }
    static long bits(double x){return Double.doubleToRawLongBits(x);}
    static int rows(Shot shot,Grid g,String kind,StringBuilder out){
        var h=shot.h0();var r=h.revision();var hgeo=shot.hydro().geometry();
        var ledger=shot.runoff().ledger().orElseThrow();
        var ed=shot.transport().diagnostic().orElseThrow();
        var opening=new TreeMap<LandResidual.CellKey,LandResidual.Cell>();
        var after=new TreeMap<LandResidual.CellKey,LandResidual.Cell>();
        for(var c:ed.opening().cells())opening.put(c.key(),c);
        for(var c:ed.residual().next().cells())after.put(c.key(),c);
        ck(hgeo.revision().equals(r)&&shot.erosion().revision().equals(r)&&ledger.scenario().revision().equals(r),"full revision shared");
        int changed=0;
        for(int i=0;i<g.size();i++){
            var c=g.column(i);var s=h.sampleAt(c);var node=hgeo.node(c);var src=shot.erosion().source().get(i);
            ck(s==src&&node.bed()==s.bed(),"actual source reference identical not merely numeric");
            ck(s.bed().revision().equals(r)&&s.prior().profile().equals(r.profile())&&s.prior().source().world().equals(r.profile().world())&&s.bed().column().equals(c),"exact identity");
            ck(s.water().state()==WaterState.UNKNOWN&&s.water().waterHeadY().isEmpty(),"actual water unknown");
            var b=discretize(r,c,s.bed(),s.water()).orElseThrow();
            ck(b.bed()==s.bed()&&b.water()==s.water()&&b.highestWaterBlockY().isEmpty()&&b.waterBlockCount().isEmpty()&&b.continuousWaterDepth().isEmpty(),"official block boundary, no water placement");
            var n=ledger.nodes().get(i);
            ck(n.column().equals(c)&&n.actualWater()==WaterState.UNKNOWN&&n.actualWaterHeadY().isEmpty()&&n.route()==node.route()&&n.receiver().equals(node.receiver()),"original D8 unchanged and separate H3");
            var key=new LandResidual.CellKey(c.x(),c.z(),(long)c.x()+1,(long)c.z()+1);
            var e=opening.get(key);var a=after.get(key);
            double y=s.bed().solidTopY().orElseThrow();
            ck(bits(y)==bits(e.worldZ())&&e.stock()==LandResidual.Stock.MODEL_ASSUMED&&a.stock()==LandResidual.Stock.MODEL_ASSUMED,"E1 opening H0 not prior E1 result");
            ck(bits(y)==bits(h.sampleAt(c).bed().solidTopY().orElseThrow()),"H0 immutable after both experiments");
            if(bits(y)!=bits(a.worldZ()))changed++;
            out.append(kind).append('\t').append(r.profile().world().seed()).append('\t').append(r.profile().world().rules()).append('\t').append(c.x()).append('\t').append(c.z()).append('\t').append(Double.toHexString(s.prior().macroY().orElseThrow())).append('\t').append(Double.toHexString(y)).append('\t').append(b.firstAirAboveSolidY()).append("\tUNKNOWN\tUNKNOWN\t").append(node.route()).append('\t').append(node.receiver().map(x->x.x()+","+x.z()).orElse("-")).append('\t').append(n.throughputQuanta()).append('\t').append(n.terminalHeldQuanta()).append('\t').append(Double.toHexString(a.worldZ())).append("\tMODEL_ASSUMED\tHOLD\n");
        }
        return changed;
    }
    static void ownerReject(Shot old,Shot candidate,Grid g){
        var a=old.h0().revision();var b=candidate.h0().revision();var c=g.column(0);
        ck(a.profile().world().seed()==b.profile().world().seed()&&!a.equals(b),"same seed distinct rule/revision");
        bad(()->H3AssumedRunoff.bind(old.h0(),b,g));bad(()->E1AssumedSlopeTransport.bind(old.h0(),b,g));
        bad(()->H3AssumedRunoff.bind(candidate.h0(),a,g));bad(()->E1AssumedSlopeTransport.bind(candidate.h0(),a,g));
        bad(()->old.hydro().route(hs(b,g),supplies(b,g)));
        bad(()->old.hydro().route(hs(a,g),supplies(b,g)));
        bad(()->candidate.erosion().run(es(a,g)));
        bad(()->candidate.hydro().route(hs(a,g),supplies(a,g)));
        bad(()->old.erosion().run(es(b,g)));
        bad(()->discretize(b,c,old.h0().sampleAt(c).bed(),candidate.h0().sampleAt(c).water()));
        bad(()->InitialSurfaceH0.generate(mapping(a.profile().world().seed(),true,0,PROFILE),b,c,old.h0().sampleAt(c).prior()));
        var epoch=mapping(a.profile().world().seed(),false,1,PROFILE).revision();
        var profile=mapping(a.profile().world().seed(),false,0,PROFILE+"-other").revision();
        for(var x:List.of(epoch,profile)){
            bad(()->H3AssumedRunoff.bind(old.h0(),x,g));bad(()->E1AssumedSlopeTransport.bind(old.h0(),x,g));
        }
        bad(()->old.hydro().route(hs(a,new Grid(0,0,1,1,1)),supplies(a,g)));
        bad(()->old.erosion().run(es(a,new Grid(0,0,1,1,1))));
        bad(()->old.h0().sampleAt(new Column(0,0)));
        // Missing forcing and missing stock stay unavailable; no false 0.
        var mixed=new ArrayList<>(supplies(b,g));mixed.set(0,new H3AssumedRunoff.Supply(b,c,OptionalLong.empty(),OptionalLong.of(0)));
        ck(candidate.hydro().route(hs(b,g),mixed).status()==H3AssumedRunoff.Status.UNKNOWN_INPUT&&candidate.hydro().route(hs(b,g),mixed).ledger().isEmpty(),"unknown water scenario no ledger");
        var u=new E1AssumedSlopeTransport.Scenario("unknown",b,g,OptionalDouble.empty(),1,.125,LandResidual.BoundaryPolicy.SEALED_NO_FLUX);
        ck(candidate.erosion().run(u).status()==E1AssumedSlopeTransport.StudyStatus.UNKNOWN_STOCK,"unknown material not zero");
    }
    static void window(long seed,Grid g,boolean reverse,StringBuilder out){
        var m=mapping(seed,false,0,PROFILE);var n=mapping(seed,true,0,PROFILE);
        // Each rule owns its own actual prior sample. No old/new prior reuse.
        var a=actual(m,g,reverse);var b=actual(n,g,reverse);
        var old=shot(a,g,reverse);var candidate=shot(b,g,reverse);
        int ac=rows(old,g,"reference",out),bc=rows(candidate,g,"style",out),delta=0,routeChange=0,wholeChange=0;
        for(int i=0;i<g.size();i++){
            var c=g.column(i);var sa=a.sampleAt(c);var sb=b.sampleAt(c);
            double ay=sa.bed().solidTopY().orElseThrow(),by=sb.bed().solidTopY().orElseThrow();
            if(bits(ay)!=bits(by))delta++;
            if(discretize(a.revision(),c,sa.bed(),sa.water()).orElseThrow().firstAirAboveSolidY()!=discretize(b.revision(),c,sb.bed(),sb.water()).orElseThrow().firstAirAboveSolidY())wholeChange++;
            var u=old.hydro().geometry().node(c);var v=candidate.hydro().geometry().node(c);
            if(u.route()!=v.route()||!u.receiver().equals(v.receiver()))routeChange++;
        }
        ownerReject(old,candidate,g);
        if(delta==0){
            // Existing B2b positive hill anchor: no search by result.
            var extra=seed==GOLD?new Grid(8192,-11264,1,1,1):new Grid(-23040,-10752,1,1,1);
            var e0=actual(m,extra,reverse);var e1=actual(n,extra,reverse);
            var c=extra.column(0);
            double y0=e0.sampleAt(c).bed().solidTopY().orElseThrow(),y1=e1.sampleAt(c).bed().solidTopY().orElseThrow();
            ck(bits(y0)!=bits(y1),"fixed B2b positive auxiliary anchor");
            rows(shot(e0,extra,reverse),extra,"reference-aux",out);rows(shot(e1,extra,reverse),extra,"style-aux",out);
            System.out.printf(Locale.ROOT,"AUX seed=%d x=%d z=%d H0=%a->%a%n",seed,c.x(),c.z(),y0,y1);
        }
        System.out.printf(Locale.ROOT,"WINDOW seed=%d columns=%d H0Delta=%d wholeBoundaryDelta=%d routeDelta=%d independentE1Projection=%d/%d actualWater=UNKNOWN material=UNKNOWN noPlacement=true%n",seed,g.size(),delta,wholeChange,routeChange,ac,bc);
    }
    public static void main(String[] args)throws Exception{
        boolean reverse=Boolean.parseBoolean(args[0]);
        var out=new StringBuilder("kind\tseed\trules\tx\tz\tmacroYhex\tactualH0hex\tH0FirstAirBoundary\tactualWater\tactualMaterial\tobservedRoute\tobservedReceiver\tH3AssumedThroughputQ\tH3AssumedHoldQ\tE1AssumedProjectionHex\tE1StockStatus\tPublication\n");
        window(GOLD,new Grid(20860,-9604,9,9,1),reverse,out);
        window(42,new Grid(-9308,-6128,25,25,1),reverse,out);
        bad(()->new WorldKey("09-public-macro-map",GOLD,"overworld",HillResearchRule.PREFIX+"wrong"));
        Files.writeString(Path.of(args[1]),out);
        System.out.println("PASS I1 two seeds two isolated ownership rules checks="+checks+" invalid="+invalid+" HOLD");
    }
}

package tw.experiment;

import java.math.BigDecimal;
import java.util.*;
import java.util.concurrent.*;
import tw.climate.LocalThermalPilot;
import tw.core.WorldKey;
import tw.geo.AirReferenceScope;
import tw.hydro.SurfaceDrainage;
import tw.surface.InitialSurfaceH0;
import static tw.surface.SurfaceContract.*;
import static tw.experiment.H2SurfaceEscrow.*;

public final class H2SurfaceEscrowGate {
    private static final long GOLD=6542668978087074185L;
    private int checks,rejected,committed,unknown,noops,replays;
    private static OptionalDouble o(double x){return OptionalDouble.of(x);}
    private static OptionalDouble empty(){return OptionalDouble.empty();}
    private static BigDecimal exact(double x){return new BigDecimal(x);}
    private void ck(boolean b,String msg){if(!b)throw new AssertionError(msg);checks++;}
    private void eq(BigDecimal a,BigDecimal b,String msg){ck(a.compareTo(b)==0,msg+" "+a+" != "+b);}
    private void bad(Runnable f,String part){try{f.run();}catch(IllegalArgumentException e){
        ck(e.getMessage()!=null&&e.getMessage().contains(part),"expected "+part+" got "+e);rejected++;return;}
        throw new AssertionError("accepted invalid "+part);}
    private static InitialSurfaceH0.Mapping mapping(long seed,long epoch){
        return new InitialSurfaceH0.Mapping(new VerticalProfile(new WorldKey("09-public-macro-map",seed,"overworld","reference"),
                "S1a-test-overworld-v1",-64,320,63),epoch,160,64,304);
    }
    private static SurfaceDrainage.Grid grid(Column c,int n){return new SurfaceDrainage.Grid(c.x()-n/2,c.z()-n/2,n,n,1);}
    private static List<Column> cols(SurfaceDrainage.Grid g){var a=new ArrayList<Column>();for(int i=0;i<g.size();i++)a.add(g.column(i));return a;}
    private static H1DepositView.Scenario scenario(OptionalDouble q,OptionalDouble r){return new H1DepositView.Scenario(Optional.empty(),q,r);}
    private static H1DepositView.Scenario canonical(double r){return scenario(o(10e6),o(r));}
    private static H1DepositView.Scenario boundary(double r){return new H1DepositView.Scenario(Optional.of(
            new OpenBoundaryExperiment.Request(o(40),o(.02),o(305),o(20))),o(10e6),o(r));}
    private Trial ready(AirReferenceScope h,SurfaceDrainage.Grid g,Column c,H1DepositView.Scenario s){
        var p=H2SurfaceEscrow.prepare(h,h.revision(),g,c,s);
        ck(p.status()==PreparationStatus.READY&&p.trial().isPresent(),"ready: "+c+" "+s);
        var t=p.trial().orElseThrow();
        stock(t,h,c,s);
        return t;
    }
    private void stock(Trial t,AirReferenceScope h,Column c,H1DepositView.Scenario s){
        var raw=t.sourceReceipt();var ob3=raw.input().deposition();var canonical=ob3.input().condensation().input().canonical();
        var profile=canonical.profile();var state=raw.state().orElseThrow();var orig=ob3.ledger().orElseThrow();
        var st=t.sourceStock();var initial=t.initial();
        ck(t.column().equals(c)&&t.revision().equals(h.revision())&&t.scenario().equals(s)
                &&canonical.source()==h.sampleAt(c)&&profile==LocalThermalPilot.profile(),"authentic trial owner, source and explicit scenario");
        ck(canonical.status()==LocalThermalPilot.Status.MODEL_SOLVED_PILOT&&canonical.subdivisions()==16,"canonical actual ancestor");
        ck(h.sampleAt(c).water().state()==WaterState.UNKNOWN&&h.sampleAt(c).water().waterHeadY().isEmpty(),"real H0 unknown remains");
        eq(st.canonicalMassKg(),exact(canonical.state().orElseThrow().waterKgM2()),"exact original water");
        eq(st.donorMassKg(),exact(state.receivingLiquidKgM2()),"exact post-OB4 donor");
        eq(st.nominalDepositKg(),exact(orig.transferredLiquidKgM2()),"nominal OB3 deposit only");
        eq(st.representedIncrementKg(),st.donorMassKg().subtract(st.canonicalMassKg()),"actual realized increment");
        eq(st.eligibleMassKg(),st.nominalDepositKg().min(st.representedIncrementKg()),"conservative source cap");
        eq(st.donorReferenceEnthalpyJ(),exact(state.receivingEnthalpyJm2()),"stored mixed heat");
        eq(st.mixedSkinK(),exact(state.receivingSkinK()),"frozen mixed skin temperature");
        eq(st.referenceK(),exact(273.15),"binary reference zero point");
        eq(st.liquidCpJkgK(),exact(profile.liquidCp()),"actual cp");
        eq(st.substrateCapacityJK(),exact(profile.substrateCapacityJm2K()),"actual substrate capacity");
        eq(st.areaM2(),exact(profile.areaM2()),"actual area");eq(st.metresPerBlock(),exact(profile.metresPerBlock()),"actual scale");
        eq(st.waterDensityKgM3(),exact(profile.waterDensity()),"actual density");
        eq(st.sourceThermalResidualJ(),st.donorReferenceEnthalpyJ().subtract(st.substrateCapacityJK().add(st.donorMassKg().multiply(st.liquidCpJkgK()))
                .multiply(st.mixedSkinK().subtract(st.referenceK()))),"retained original residual");
        eq(initial.donorMassKg(),st.donorMassKg(),"initial ledger donor");
        eq(initial.donorReferenceEnthalpyJ(),st.donorReferenceEnthalpyJ(),"initial stored heat");
        eq(initial.eligibleRemainingKg(),st.eligibleMassKg(),"initial eligibility");
        ck(initial==t.snapshot()&&!initial.spent()&&initial.escrowMassKg().signum()==0
                &&initial.escrowReferenceEnthalpyJ().signum()==0&&initial.escrowVolumeM3().signum()==0
                &&initial.escrowVolumeWorld3().signum()==0&&initial.destination().isEmpty()&&initial.pendingTerminal().isEmpty(),"unspent exact zero-credit state");
        ck(t.path().steps().getFirst().column().equals(c)&&t.path().steps().size()<=16384,"actual bounded source path");
    }
    private void noSpend(Trial t,Outcome outcome,Status expected,Snapshot before){
        ck(outcome.status()==expected&&outcome.receipt().isEmpty()&&t.snapshot()==before,"noncommit exact invariant "+expected+" got "+outcome.status());
        if(expected==Status.REPLAY_REJECTED)replays++;
        else if(expected==Status.NO_TRANSFER)noops++;
        else if(expected==Status.REJECTED_OVERDRAW)rejected++;
        else unknown++;
    }
    private Receipt accepted(Trial t,double amount,Destination dest,Outcome o){
        ck(o.status()==Status.CONDITIONAL_ESCROW_COMMITTED&&o.receipt().isPresent(),"positive commit");
        var r=o.receipt().orElseThrow();var old=t.initial();var now=t.snapshot();var s=t.sourceStock();var original=t.sourceReceipt().state().orElseThrow();
        BigDecimal m=exact(amount),energy=m.multiply(exact(LocalThermalPilot.profile().liquidCp())).multiply(exact(original.receivingSkinK()).subtract(exact(273.15)));
        ck(r.before()==old&&r.after()==now&&now.spent()&&r.source().equals(t.column())&&r.revision().equals(t.revision())
                &&r.scenario().equals(t.scenario())&&r.destination()==dest&&now.destination().orElseThrow()==dest,"single immutable published receipt");
        eq(now.escrowMassKg(),m,"receiver exact mass");eq(now.escrowReferenceEnthalpyJ(),energy,"receiver exact mixed sensible energy");
        eq(old.donorMassKg().subtract(now.donorMassKg()),m,"debit one mass");
        eq(old.donorReferenceEnthalpyJ().subtract(now.donorReferenceEnthalpyJ()),energy,"debit one heat");
        eq(old.eligibleRemainingKg().subtract(now.eligibleRemainingKg()),m,"debit eligibility");
        ck(now.donorMassKg().compareTo(s.canonicalMassKg())>=0,"never debit canonical stock");
        eq(now.escrowVolumeM3().multiply(s.waterDensityKgM3()),m,"known volume conversion");
        eq(now.escrowVolumeWorld3().multiply(s.metresPerBlock().pow(3)),now.escrowVolumeM3(),"known world volume conversion");
        eq(now.donorThermalResidualJ(),old.donorThermalResidualJ(),"unchanged source closure residual");
        eq(now.donorReferenceEnthalpyJ().subtract(s.substrateCapacityJK().add(now.donorMassKg().multiply(s.liquidCpJkgK()))
                .multiply(s.mixedSkinK().subtract(s.referenceK()))),now.donorThermalResidualJ(),"exact retained thermal state");
        eq(r.massResidualKg(),BigDecimal.ZERO,"zero internal mass bookkeeping residual");
        eq(r.enthalpyResidualJ(),BigDecimal.ZERO,"zero internal heat bookkeeping residual");
        // The parent remain an immutable air+skin witness, not a second
        // mutated inventory. New authoritative stock for THIS trial only is now.
        eq(exact(t.sourceReceipt().state().orElseThrow().receivingLiquidKgM2()),old.donorMassKg(),"frozen OB4 original witness");
        eq(exact(t.sourceReceipt().state().orElseThrow().receivingEnthalpyJm2()),old.donorReferenceEnthalpyJ(),"original heat witness unchanged");
        if(dest==Destination.OPEN_BOUNDARY_PENDING){
            var last=t.path().steps().getLast();
            ck(t.path().end()==H1DepositView.PathEnd.OPEN_GEOMETRY&&last.route()==SurfaceDrainage.Route.OPEN_BOUNDARY
                    &&last.receiver().isEmpty()&&now.pendingTerminal().orElseThrow().equals(last.column()),"source escrow only; real pending boundary annotation");
        }else ck(now.pendingTerminal().isEmpty(),"source-only escrow");
        committed++;return r;
    }
    private void failFresh(Trial t){
        var s=t.snapshot();
        noSpend(t,t.commit(t.permit(),empty(),Destination.SOURCE_SURFACE_ESCROW),Status.UNKNOWN_INPUT,s);
        noSpend(t,t.commit(t.permit(),o(0),Destination.SOURCE_SURFACE_ESCROW),Status.NO_TRANSFER,s);
        noSpend(t,t.commit(t.permit(),o(-0.0),Destination.OPEN_BOUNDARY_PENDING),Status.NO_TRANSFER,s);
        noSpend(t,t.commit(t.permit(),o(Double.MIN_VALUE),Destination.SOURCE_SURFACE_ESCROW),Status.UNKNOWN_MODEL_LIMIT,s);
        noSpend(t,t.commit(t.permit(),o(Math.nextUp(s.eligibleRemainingKg().doubleValue())),Destination.SOURCE_SURFACE_ESCROW),Status.REJECTED_OVERDRAW,s);
        for(double x:new double[]{-1,Double.NaN,Double.POSITIVE_INFINITY,Double.NEGATIVE_INFINITY})
            bad(()->t.commit(t.permit(),o(x),Destination.SOURCE_SURFACE_ESCROW),"invalid H2 export");
        bad(()->t.commit(t.permit(),null,Destination.SOURCE_SURFACE_ESCROW),"missing H2 request");
        bad(()->t.commit(t.permit(),o(.01),null),"missing H2 request");
        bad(()->t.commit(null,o(.01),Destination.SOURCE_SURFACE_ESCROW),"foreign H2 permit");
        ck(t.snapshot()==s,"all invalid unchanged");
    }
    private void replay(Trial t){
        Snapshot s=t.snapshot();ck(s.spent(),"spent");
        noSpend(t,t.commit(t.permit(),o(.0625),Destination.SOURCE_SURFACE_ESCROW),Status.REPLAY_REJECTED,s);
        noSpend(t,t.commit(t.permit(),o(0),Destination.OPEN_BOUNDARY_PENDING),Status.REPLAY_REJECTED,s);
        noSpend(t,t.commit(t.permit(),null,null),Status.REPLAY_REJECTED,s);
    }
    private void unknown(AirReferenceScope h,SurfaceDrainage.Grid g,Column c,H1DepositView.Scenario s,PreparationStatus expected){
        var p=H2SurfaceEscrow.prepare(h,h.revision(),g,c,s);
        ck(p.status()==expected&&p.trial().isEmpty(),"unknown no spend token "+expected+" got "+p.status());unknown++;
    }
    private void run(boolean reverse)throws Exception{
        var hi=LocalThermalPilot.HIGH;var lo=LocalThermalPilot.LOW;var hg=grid(hi,5);var lg=grid(lo,5);
        var m=mapping(GOLD,0);var all=new ArrayList<Column>();all.addAll(cols(hg));all.addAll(cols(lg));
        if(reverse)Collections.reverse(all);var h=AirReferenceScope.sample(m,all);
        for(Column c:List.of(hi,lo)){
            var g=c.equals(hi)?hg:lg;
            var t=ready(h,g,c,canonical(.125));var before=t.initial();
            failFresh(t);
            var other=ready(h,g,c,canonical(.125));
            bad(()->t.commit(other.permit(),o(.0625),Destination.SOURCE_SURFACE_ESCROW),"foreign H2 permit");
            bad(()->other.commit(t.permit(),o(.0625),Destination.SOURCE_SURFACE_ESCROW),"foreign H2 permit");
            ck(t.snapshot()==before&&other.snapshot()==other.initial(),"separate same-scenario trials nonmergeable");
            Destination dest=c.equals(hi)?Destination.SOURCE_SURFACE_ESCROW:Destination.OPEN_BOUNDARY_PENDING;
            var receipt=accepted(t,.0625,dest,t.commit(t.permit(),o(.0625),dest));replay(t);
            ck(other.snapshot()==other.initial(),"spent in one hypothesis doesn't mutate another");
            System.out.println("CANONICAL "+c+" pathEnd="+t.path().end()+" steps="+t.path().steps().size()+" terminal="+t.path().steps().getLast().column()
                    +" beforeKg="+before.donorMassKg().toPlainString()+" availableKg="+t.sourceStock().eligibleMassKg().toPlainString()
                    +" debitKg="+receipt.after().escrowMassKg().toPlainString()+" mixedReferenceJ="+receipt.after().escrowReferenceEnthalpyJ().toPlainString()
                    +" afterKg="+receipt.after().donorMassKg().toPlainString()+" actualWater=UNKNOWN");
            var open=ready(h,g,c,boundary(.25));accepted(open,.125,Destination.SOURCE_SURFACE_ESCROW,open.commit(open.permit(),o(.125),Destination.SOURCE_SURFACE_ESCROW));
            var zero=ready(h,g,c,canonical(0));ck(zero.sourceStock().eligibleMassKg().signum()==0,"zero deposit cannot credit");
            noSpend(zero,zero.commit(zero.permit(),o(.001),Destination.SOURCE_SURFACE_ESCROW),Status.REJECTED_OVERDRAW,zero.initial());
            noSpend(zero,zero.commit(zero.permit(),o(0),Destination.SOURCE_SURFACE_ESCROW),Status.NO_TRANSFER,zero.initial());
            unknown(h,g,c,scenario(empty(),o(.125)),PreparationStatus.UNKNOWN_INPUT);
            unknown(h,g,c,scenario(o(10e6),empty()),PreparationStatus.UNKNOWN_INPUT);
            unknown(h,g,c,scenario(o(15e6),o(.125)),PreparationStatus.UNKNOWN_MODEL_LIMIT);
            unknown(h,g,c,scenario(o(10e6),o(100)),PreparationStatus.UNKNOWN_MODEL_LIMIT);
            unknown(h,g,c,scenario(o(10e6),o(Double.MIN_VALUE)),PreparationStatus.UNKNOWN_MODEL_LIMIT);
            var one=new SurfaceDrainage.Grid(c.x(),c.z(),1,1,1);
            var pending=ready(h,one,c,canonical(.125));var pendingReceipt=accepted(pending,.0625,Destination.OPEN_BOUNDARY_PENDING,
                    pending.commit(pending.permit(),o(.0625),Destination.OPEN_BOUNDARY_PENDING));
            ck(pending.path().steps().size()==1&&pendingReceipt.after().pendingTerminal().orElseThrow().equals(c),"1x1 real open geometry remains pending");
        }
        // Actual wet parent rounding: nominal .3 > represented increment,
        // nominal .1 < represented. Neither nominal-only nor raw-difference-
        // only authorization is allowed.
        var smaller=ready(h,lg,lo,canonical(.3));var sc=smaller.sourceStock();
        ck(sc.representedIncrementKg().compareTo(sc.nominalDepositKg())<0,"wet parent rounded down witness");
        noSpend(smaller,smaller.commit(smaller.permit(),o(.3),Destination.SOURCE_SURFACE_ESCROW),Status.REJECTED_OVERDRAW,smaller.initial());
        double cap=sc.eligibleMassKg().doubleValue();eq(exact(cap),sc.eligibleMassKg(),"exact realized limit re-encoded");
        accepted(smaller,cap,Destination.SOURCE_SURFACE_ESCROW,smaller.commit(smaller.permit(),o(cap),Destination.SOURCE_SURFACE_ESCROW));
        eq(smaller.snapshot().donorMassKg(),sc.canonicalMassKg(),"exact available max stops at preexisting tank");
        var larger=ready(h,lg,lo,canonical(.1));var lc=larger.sourceStock();
        ck(lc.representedIncrementKg().compareTo(lc.nominalDepositKg())>0,"wet parent rounded up witness");
        noSpend(larger,larger.commit(larger.permit(),o(Math.nextUp(.1)),Destination.SOURCE_SURFACE_ESCROW),Status.REJECTED_OVERDRAW,larger.initial());
        accepted(larger,.1,Destination.SOURCE_SURFACE_ESCROW,larger.commit(larger.permit(),o(.1),Destination.SOURCE_SURFACE_ESCROW));
        ck(larger.snapshot().donorMassKg().compareTo(lc.canonicalMassKg())>0,"rounded excess not exported");
        var tiny=ready(h,lg,lo,canonical(1e-5));var tc=tiny.sourceStock();
        ck(tc.representedIncrementKg().compareTo(tc.nominalDepositKg())<0,"small actual represented parent cap");
        noSpend(tiny,tiny.commit(tiny.permit(),o(1e-5),Destination.SOURCE_SURFACE_ESCROW),Status.REJECTED_OVERDRAW,tiny.initial());
        double tinyCap=tc.eligibleMassKg().doubleValue();eq(exact(tinyCap),tc.eligibleMassKg(),"tiny parent exact representable cap");
        accepted(tiny,tinyCap,Destination.SOURCE_SURFACE_ESCROW,tiny.commit(tiny.permit(),o(tinyCap),Destination.SOURCE_SURFACE_ESCROW));
        var minNormal=ready(h,hg,hi,canonical(.125));
        accepted(minNormal,Double.MIN_NORMAL,Destination.SOURCE_SURFACE_ESCROW,minNormal.commit(minNormal.permit(),o(Double.MIN_NORMAL),Destination.SOURCE_SURFACE_ESCROW));
        // Exact decimal ledger can express tiny NORMAL request. This is
        // conditional numeric accounting, not physical precision/reliability.
        ck(minNormal.snapshot().escrowMassKg().signum()>0&&minNormal.snapshot().donorMassKg().compareTo(minNormal.initial().donorMassKg())<0,"no rounded-away positive exact debit");
        // Concurrent public snapshot test with deterministic assertion count:
        // one check per snapshot, regardless of which state is visible.
        var parallel=ready(h,hg,hi,canonical(.125));var pool=Executors.newFixedThreadPool(8);
        try{
            var start=new CountDownLatch(1);var futures=new ArrayList<Future<Outcome>>();
            for(int i=0;i<8;i++)futures.add(pool.submit(()->{start.await();return parallel.commit(parallel.permit(),o(.0625),Destination.SOURCE_SURFACE_ESCROW);}));
            start.countDown();
            for(int i=0;i<128;i++){
                var s=parallel.snapshot();ck(!s.spent()?s==parallel.initial():
                    s.escrowMassKg().compareTo(exact(.0625))==0&&s.donorMassKg().compareTo(parallel.initial().donorMassKg().subtract(s.escrowMassKg()))==0
                    &&s.donorReferenceEnthalpyJ().add(s.escrowReferenceEnthalpyJ()).compareTo(parallel.initial().donorReferenceEnthalpyJ())==0,
                    "atomic reader snapshot");
            }
            int winners=0,losers=0;Outcome winner=null;
            for(var f:futures){var result=f.get();if(result.status()==Status.CONDITIONAL_ESCROW_COMMITTED){winners++;winner=result;}else{
                    ck(result.status()==Status.REPLAY_REJECTED&&result.receipt().isEmpty(),"replay after concurrency");losers++;}}
            ck(winners==1&&losers==7,"one commit independent of concurrency");replays+=losers;
            accepted(parallel,.0625,Destination.SOURCE_SURFACE_ESCROW,winner);
        }finally{pool.shutdownNow();}
        bad(()->prepare(h,mapping(GOLD,1).revision(),hg,hi,canonical(.125)),"foreign or missing H2 source");
        bad(()->prepare(h,mapping(42,0).revision(),hg,hi,canonical(.125)),"foreign or missing H2 source");
        bad(()->prepare(h,m.revision(),hg,hg.column(0),canonical(.125)),"unapproved H2 pilot site");
        bad(()->prepare(h,m.revision(),new SurfaceDrainage.Grid(hi.x(),hi.z(),2,2,2),hi,canonical(.125)),"unit pitch");
        bad(()->prepare(h,m.revision(),new SurfaceDrainage.Grid(hi.x()+99,hi.z(),1,1,1),hi,canonical(.125)),"unregistered absolute column");
        bad(()->prepare(h,m.revision(),hg,hi,null),"foreign or missing H2 source");
        var sm=mapping(42,0);var sg=grid(hi,3);var second=AirReferenceScope.sample(sm,cols(sg));
        var geom=H1DepositView.bind(second,sm.revision(),sg);
        ck(!geom.describePath(hi).steps().isEmpty()&&second.sampleAt(hi).water().state()==WaterState.UNKNOWN,"second real geometric witness, no thermal credit");
        bad(()->prepare(second,sm.revision(),sg,hi,canonical(.125)),"foreign/missing pilot H0 revision");
        System.out.printf(Locale.ROOT,"H2_ESCROW_PASS checks=%d committed=%d unknown=%d noTransfer=%d refused=%d replay=%d; NO_ACTUAL_WATER_NO_TRANSPORT_NO_DURABLE_CROSS_SCOPE_LEDGER%n",
                checks,committed,unknown,noops,rejected,replays);
    }
    public static void main(String[] a)throws Exception{
        if(a.length!=1||!Set.of("forward","reverse").contains(a[0]))throw new IllegalArgumentException("mode");
        new H2SurfaceEscrowGate().run(a[0].equals("reverse"));
    }
}

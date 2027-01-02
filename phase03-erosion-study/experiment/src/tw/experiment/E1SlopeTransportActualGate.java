package tw.experiment;
import java.math.BigDecimal;
import java.util.*;
import java.nio.file.*;
import tw.core.WorldKey;
import tw.geo.AirReferenceScope;
import tw.land.LandResidual;
import tw.land.EpochSettlement;
import tw.surface.InitialSurfaceH0;
import tw.hydro.SurfaceDrainage.Grid;
import static tw.surface.SurfaceContract.*;
import static tw.land.LandResidual.*;
import static tw.experiment.E1AssumedSlopeTransport.*;

public final class E1SlopeTransportActualGate {
    static final long GOLD=6542668978087074185L;
    static int checks, rejects;
    static void ck(boolean b,String m){if(!b)throw new AssertionError(m);checks++;}
    static void bad(Runnable f){try{f.run();}catch(IllegalArgumentException e){rejects++;return;}throw new AssertionError("expected reject");}
    static BigDecimal exact(double x){return new BigDecimal(x);}
    static boolean eq(BigDecimal a,BigDecimal b){return a.compareTo(b)==0;}
    static InitialSurfaceH0.Mapping mapping(long seed,long epoch){return new InitialSurfaceH0.Mapping(
        new VerticalProfile(new WorldKey("09-public-macro-map",seed,"overworld","reference"),"S1a-test-overworld-v1",-64,320,63),epoch,160,64,304);}
    static Scope bindWindow(long seed,Grid g,boolean reverse){
        var m=mapping(seed,0);var cols=new ArrayList<Column>();for(int i=0;i<g.size();i++)cols.add(g.column(i));
        return bind(AirReferenceScope.sample(m,reverse?cols.reversed():cols),m.revision(),g);
    }
    static Scenario s(Scope q,String id,double h,double mobility,double a,BoundaryPolicy b){return new Scenario(id,q.revision(),q.grid(),OptionalDouble.of(h),mobility,a,b);}
    static void noPublish(EpochSettlement.Settlement x){
        ck(x.status()!=Status.VALIDATED_CLOSED&&x.next()==null&&x.regions().isEmpty()&&x.transfers().isEmpty()&&x.evidence()==null,"epoch publication denied");
    }
    static double p95(List<Double> v){v.sort(Double::compare);return v.get((int)Math.ceil(v.size()*.95)-1);}
    static void audit(Scope q,double h,boolean standard,boolean reverse,StringBuilder rows){
        var scenario=s(q,standard?"standard":"thin",h,1,.125,BoundaryPolicy.SEALED_NO_FLUX);
        var study=q.run(scenario);ck(study.status()==StudyStatus.MODEL_ASSUMED_PROVISIONAL,"closed provisional");
        var d=study.diagnostic().orElseThrow();var r=d.residual();var old=d.opening();
        ck(r.status()==Status.PROVISIONAL_NO_PUBLISH&&r.next().declaredClosed(),"conditional closed next");
        ck(d.publicationCheck().status()==Status.PROVISIONAL_NO_PUBLISH,"exact refusal status");noPublish(d.publicationCheck());
        var g=q.grid();int n=g.size(),faces=(g.width()-1)*g.height()+(g.height()-1)*g.width(),boundaries=2*(g.width()+g.height());
        ck(d.topology().faces().size()==faces&&d.topology().boundaries().size()==boundaries,"complete faces");
        ck(r.topology().interiorLength()==faces&&r.topology().sealedLength()==boundaries&&r.topology().missingLength()==0&&r.topology().unknownLength()==0&&r.topology().openLength()==0,"original topology proof");
        var om=new TreeMap<CellKey,Cell>();var nm=new TreeMap<CellKey,Cell>();var net=new TreeMap<CellKey,BigDecimal>();var debit=new TreeMap<CellKey,BigDecimal>();
        for(var c:old.cells()){om.put(c.key(),c);net.put(c.key(),BigDecimal.ZERO);debit.put(c.key(),BigDecimal.ZERO);}
        for(var c:r.next().cells())nm.put(c.key(),c);
        var faceSet=new HashSet<Face>();var crossed=new HashSet<Transfer>();
        BigDecimal moved=BigDecimal.ZERO, sum=BigDecimal.ZERO,tot0=BigDecimal.ZERO,tot1=BigDecimal.ZERO;
        for(var t:r.transfers()){
            ck(faceSet.add(t.face())&&d.topology().faces().contains(t.face()),"one original face transfer");
            var a=om.get(t.donor());var b=om.get(t.receiver());var v=exact(t.acceptedVolume());
            ck(a.surfaceVolumeNumerator().compareTo(b.surfaceVolumeNumerator())>0&&v.signum()>0,"frozen downhill");
            net.put(a.key(),net.get(a.key()).subtract(v));net.put(b.key(),net.get(b.key()).add(v));debit.put(a.key(),debit.get(a.key()).add(v));moved=moved.add(v);
            if(a.ownerX()!=b.ownerX()||a.ownerZ()!=b.ownerZ())crossed.add(t);
        }
        for(var x:r.receipts()){
            var t=x.transfer();var a=om.get(t.donor());var b=om.get(t.receiver());
            ck(crossed.remove(t)&&x.fromX()==a.ownerX()&&x.fromZ()==a.ownerZ()&&x.toX()==b.ownerX()&&x.toZ()==b.ownerZ(),"cross-owner report exactly once");
        }
        ck(crossed.isEmpty(),"all crossed posted");
        var out=new TreeMap<CellKey,Output>();for(var o:r.outputs())ck(out.put(o.next().key(),o)==null,"single output");
        int changed=0,floor=0,ceil=0,limited=0,inc=0,steep0=0,steep1=0;double max=0;
        List<Double> slopes0=new ArrayList<>(),slopes1=new ArrayList<>();
        for(int i=0;i<n;i++){
            var col=g.column(i);var src=q.source().get(i);var k=new CellKey(col.x(),col.z(),(long)col.x()+1,(long)col.z()+1);var a=om.get(k);var b=nm.get(k);var delta=net.get(k);
            ck(src.water().state()==WaterState.UNKNOWN&&src.water().waterHeadY().isEmpty(),"actual water unknown");
            ck(Double.doubleToRawLongBits(a.worldZ())==Double.doubleToRawLongBits(src.bed().solidTopY().orElseThrow()),"authentic H0 bed");
            ck(a.area()==1&&a.ownerX()==Math.floorDiv(col.x(),16)&&a.ownerZ()==Math.floorDiv(col.z(),16)&&a.domain()==Domain.LAND&&a.stock()==Stock.MODEL_ASSUMED,"explicit unit assumption");
            ck(eq(a.exactMobileVolume(),exact(h))&&eq(a.exactBedrockVolume(),exact(a.worldZ()).subtract(exact(h))),"exact opening");
            ck(debit.get(k).compareTo(a.exactMobileVolume())<=0&&b.exactMobileVolume().signum()>=0,"never overdraw");
            ck(eq(a.exactBedrockVolume(),b.exactBedrockVolume())&&b.stock()==Stock.MODEL_ASSUMED,"fixed datum, assumed remains");
            ck(eq(a.exactMobileVolume().add(delta),b.exactMobileVolume())&&eq(out.get(k).exactSignedVolume(),delta)&&eq(b.surfaceVolumeNumerator().subtract(a.surfaceVolumeNumerator()),delta),"exact per-cell conservation");
            ck(eq(b.surfaceVolumeNumerator(),b.exactBedrockVolume().add(b.exactMobileVolume())),"surface numerator");
            tot0=tot0.add(a.exactMobileVolume());tot1=tot1.add(b.exactMobileVolume());sum=sum.add(delta);
            if(eq(debit.get(k),a.exactMobileVolume()))limited++;
            if(a.worldZ()!=b.worldZ())changed++;if(Math.floor(a.worldZ())!=Math.floor(b.worldZ()))floor++;if(Math.ceil(a.worldZ())!=Math.ceil(b.worldZ()))ceil++;
            max=Math.max(max,Math.abs(b.worldZ()-a.worldZ()));
            if(standard)rows.append(q.revision().profile().world().seed()).append('\t').append(col.x()).append('\t').append(col.z()).append('\t').append(Double.toHexString(a.worldZ())).append('\t').append(Double.toHexString(b.worldZ())).append('\t').append(delta.toPlainString()).append('\t').append(b.exactMobileVolume().toPlainString()).append('\t').append(a.ownerX()).append('\t').append(a.ownerZ()).append("\tMODEL_ASSUMED\tUNKNOWN\n");
        }
        for(var f:d.topology().faces()){
            double a=Math.toDegrees(Math.atan(Math.abs(om.get(f.a()).worldZ()-om.get(f.b()).worldZ())));
            double b=Math.toDegrees(Math.atan(Math.abs(nm.get(f.a()).worldZ()-nm.get(f.b()).worldZ())));
            slopes0.add(a);slopes1.add(b);if(b>a)inc++;if(a>40)steep0++;if(b>40)steep1++;
        }
        ck(sum.signum()==0&&eq(tot0,tot1)&&r.evidence().maxCfl()<=.5&&Math.abs(r.evidence().netVolume())<=1e-12,"closed exact stock and CFL "+sum+" "+tot0+" "+tot1+" "+r.evidence());
        if(standard)ck(Math.abs(moved.doubleValue()-(n==81?10.75683945764:123.6757464388))<1e-8&&r.receipts().size()==(n==81?18:50),"fixed actual mass and crossowner");
        else ck(Math.abs(moved.doubleValue()-(n==81?2.5:18.83996052))<1e-7,"fixed thin actual mass");
        ck(q.run(scenario).diagnostic().orElseThrow().equals(d),"pure replay");
        var reversedOld=new Snapshot(old.world(),old.sourceStage(),old.sourceVersion(),old.iteration(),true,old.cells().reversed());
        var reversedTopo=new TopologyInput(old.world(),old.sourceStage(),old.sourceVersion(),d.topology().faces().reversed(),d.topology().boundaries().reversed());
        ck(LandResidual.step(reversedOld,reversedTopo,.125,1).equals(r),"reverse original kernel deterministic");
        noPublish(EpochSettlement.prepare(old,d.manifest(),d.packets().reversed()));
        noPublish(EpochSettlement.prepare(r.next(),d.manifest(),d.packets()));
        if(standard){
            noPublish(EpochSettlement.prepare(old,d.manifest(),d.packets().subList(1,d.packets().size())));
            var dup=new ArrayList<>(d.packets());dup.add(d.packets().getFirst());noPublish(EpochSettlement.prepare(old,d.manifest(),dup));
            var missing=new TopologyInput(old.world(),old.sourceStage(),old.sourceVersion(),d.topology().faces().subList(1,faces),d.topology().boundaries());
            ck(LandResidual.step(old,missing,.125,1).status()==Status.FAILED_NO_PUBLISH,"missing shared face");
            var flat=old.cells().stream().map(c->c.withOwner(0,0)).toList();
            var one=new Snapshot(old.world(),old.sourceStage(),old.sourceVersion(),0,true,flat);
            var single=LandResidual.step(one,d.topology(),.125,1);
            ck(single.receipts().isEmpty()&&single.transfers().equals(r.transfers()),"partition no physical effect");
            for(var c:single.next().cells())ck(eq(c.exactMobileVolume(),nm.get(c.key()).exactMobileVolume()),"partition exact stocks");
        }
        System.out.printf(Locale.ROOT,"SCENARIO %d %s cells=%d faces=%d boundaries=%d receipts=%d moved=%.12f stock=%.6f cfl=%.3f changed=%d floor=%d ceil=%d maxDelta=%.12f p95=%.9f->%.9f steep40=%d->%d increased=%d fullyDebited=%d NO_PUBLISH%n",n,scenario.id(),n,faces,boundaries,r.receipts().size(),moved.doubleValue(),tot0.doubleValue(),r.evidence().maxCfl(),changed,floor,ceil,max,p95(slopes0),p95(slopes1),steep0,steep1,inc,limited);
    }
    static void negatives(Scope q){
        for(var x:List.of(s(q,"zero-alpha",1,1,0,BoundaryPolicy.SEALED_NO_FLUX),s(q,"zero-mobility",1,0,.125,BoundaryPolicy.SEALED_NO_FLUX),s(q,"zero-stock",0,1,.125,BoundaryPolicy.SEALED_NO_FLUX))){
            var st=q.run(x);ck(st.status()==StudyStatus.MODEL_ASSUMED_PROVISIONAL,"zero explicit");var d=st.diagnostic().orElseThrow();ck(d.residual().transfers().isEmpty(),"zero movement");noPublish(d.publicationCheck());
        }
        for(var b:List.of(BoundaryPolicy.OPEN,BoundaryPolicy.UNKNOWN)){
            var st=q.run(s(q,"boundary-"+b,1,1,.125,b));ck(st.status()==StudyStatus.HOLD_INCOMPLETE_BOUNDARY,"explicit incomplete boundary");
            var d=st.diagnostic().orElseThrow();ck(!d.residual().next().declaredClosed(),"never promote open/unknown");noPublish(d.publicationCheck());
        }
        var st=q.run(new Scenario("unknown",q.revision(),q.grid(),OptionalDouble.empty(),1,.125,BoundaryPolicy.SEALED_NO_FLUX));
        ck(st.status()==StudyStatus.UNKNOWN_STOCK,"missing stock not zero");var d=st.diagnostic().orElseThrow();
        ck(d.residual().transfers().isEmpty()&&d.opening().cells().stream().allMatch(c->c.exactMobileVolume()==null&&Double.isNaN(c.thickness())),"unknown no numeric stock");
        noPublish(d.publicationCheck());
        var high=q.run(s(q,"CFL-reject",1,1,1,BoundaryPolicy.SEALED_NO_FLUX));ck(high.status()==StudyStatus.FAILED_NO_PUBLISH,"stability reject");noPublish(high.diagnostic().orElseThrow().publicationCheck());
        bad(()->q.run(s(q,"negative",-1,1,.125,BoundaryPolicy.SEALED_NO_FLUX)));
        bad(()->q.run(s(q,"nan",1,Double.NaN,.125,BoundaryPolicy.SEALED_NO_FLUX)));
        bad(()->q.run(s(q,"id|collision",1,1,.125,BoundaryPolicy.SEALED_NO_FLUX)));
        bad(()->q.run(new Scenario("foreign",mapping(9,0).revision(),q.grid(),OptionalDouble.of(1),1,.125,BoundaryPolicy.SEALED_NO_FLUX)));
        bad(()->q.run(new Scenario("grid",q.revision(),new Grid(0,0,1,1,1),OptionalDouble.of(1),1,.125,BoundaryPolicy.SEALED_NO_FLUX)));
    }
    public static void main(String[] args)throws Exception{
        boolean reverse=Boolean.parseBoolean(args[0]);var rows=new StringBuilder("seed\tx\tz\tH0hex\tnexthex\tdeltaExact\tstockExact\townerX\townerZ\tstockStatus\tactualWater\n");
        var q=bindWindow(GOLD,new Grid(20860,-9604,9,9,1),reverse);audit(q,1,true,reverse,rows);audit(q,1.0/32,false,reverse,rows);negatives(q);
        var q2=bindWindow(42,new Grid(-9308,-6128,25,25,1),reverse);audit(q2,1,true,reverse,rows);audit(q2,1.0/32,false,reverse,rows);negatives(q2);
        var edge=bindWindow(GOLD,new Grid(20466,9200,1,1,1),reverse);
        double h=edge.source().getFirst().bed().solidTopY().orElseThrow()-edge.revision().profile().minBlockY();
        ck(edge.run(s(edge,"rounded-bottom",h,1,.125,BoundaryPolicy.SEALED_NO_FLUX)).status()==StudyStatus.FAILED_NO_PUBLISH,"real rounded bottom outside");
        ck(edge.run(s(edge,"nextDown-bottom",Math.nextDown(h),1,.125,BoundaryPolicy.SEALED_NO_FLUX)).status()==StudyStatus.MODEL_ASSUMED_PROVISIONAL,"real nextDown bottom inside");
        Files.writeString(Path.of(args[1]),rows);
        System.out.println("PASS actualColumns=706 scenarios=4 checks="+checks+" invalid="+rejects+" originalWater=UNKNOWN noPublication=true");
    }
}

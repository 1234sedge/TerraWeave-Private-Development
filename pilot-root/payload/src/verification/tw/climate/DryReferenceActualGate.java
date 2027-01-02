package tw.climate;

import java.util.*;
import java.util.concurrent.*;
import tw.core.WorldKey;
import tw.geo.AirReferenceScope;
import tw.surface.InitialSurfaceH0;
import static tw.surface.SurfaceContract.*;
import static tw.geo.MarinePotential.*;
import static tw.geo.AirReferenceScope.*;
import static tw.climate.ConditionalDryReferenceAtmosphere.evaluate;

public final class DryReferenceActualGate {
    private static final long GOLD=6542668978087074185L;
    private static final WorldKey W=new WorldKey("09-public-macro-map",GOLD,"overworld","reference"), F=new WorldKey(W.identity(),42L,W.dimension(),W.rules());
    private static final RootKey ROOT=new RootKey(W,42,-19), OTHER=new RootKey(F,-18,-13);
    private static final String PROFILE="S1a-test-overworld-v1", SCENE="research-2m-reference-v1";
    private static final Comparator<Column> ORDER=Comparator.comparingInt(Column::z).thenComparingInt(Column::x);
    private int checks,rejects,conditions,unresolved;
    private void ck(boolean b,String why){if(!b)throw new AssertionError(why);checks++;}
    private void bad(String label,Runnable r){
        try{r.run();}catch(IllegalArgumentException e){
            ck(e.getMessage().contains("owner/revision/column/scene"),"unexpected rejection "+label+":"+e);
            rejects++;System.out.println("REJECT\t"+label);return;
        }throw new AssertionError("accepted "+label);
    }
    private static InitialSurfaceH0.Mapping mapping(WorldKey w,int shift,long epoch){
        return new InitialSurfaceH0.Mapping(new VerticalProfile(w,PROFILE,-64+shift,320+shift,63+shift),epoch,160,64,304+shift);
    }
    private static List<Column> ordered(Collection<Column> a,boolean reverse){
        var c=new ArrayList<>(a);c.sort(ORDER);if(reverse)Collections.reverse(c);return c;
    }
    private static Set<Column> allRoot(RootKey k){
        var a=new HashSet<>(patchColumns(k));a.addAll(wideColumns(k));return a;
    }
    private static Set<Column> parents(){
        var a=new HashSet<Column>();for(int x=81;x<=85;x++)a.add(new Column(x*256+128,-38*256+128));
        for(int x=80;x<=83;x++)for(int z=-45;z<=-39;z++)a.add(new Column(x*256+128,z*256+128));return a;
    }
    private static String h(double v){return Double.toHexString(v);}
    private static String h(OptionalDouble v){return v.isPresent()?h(v.orElseThrow()):"NA";}
    private static ConditionalDryReferenceAtmosphere.Result result(AirReferenceScope scope,Reference r){
        return evaluate(scope,scope.revision(),r.column(),r.scenario(),r);
    }
    private void checkResult(AirReferenceScope owner,Reference r,ConditionalDryReferenceAtmosphere.Result a){
        ck(a.reference()==r&&a.reference().source()==owner.sampleAt(r.column())
                &&a.modelVersion().equals(ConditionalDryReferenceAtmosphere.VERSION),"one source and explicit model identity");
        ck(r.actualWaterState()==WaterState.UNKNOWN&&r.actualWaterHeadY().isEmpty()&&r.actualAirSurfaceY().isEmpty()&&r.actualAirSampleY().isEmpty(),"no actual water/air promotion");
        var s=a.status();
        boolean ok=s==ConditionalDryReferenceAtmosphere.Status.CONDITIONAL_DRY_REFERENCE;
        ck(a.referenceTemperatureK().isPresent()==ok&&a.referencePressurePa().isPresent()==ok,"paired temperature and pressure availability");
        if(r.status()==AirReferenceScope.Status.UNRESOLVED_SURFACE){
            ck(s==ConditionalDryReferenceAtmosphere.Status.UNRESOLVED_SURFACE&&a.representedHeightM().isEmpty(),"no surface no air column");
        }else if(ok){
            ck(a.representedHeightM().orElseThrow()>0&&a.representedHeightM().orElseThrow()<=11000
                    &&a.referenceTemperatureK().orElseThrow()<288.15&&a.referenceTemperatureK().orElseThrow()>0
                    &&a.referencePressurePa().orElseThrow()<101325&&a.referencePressurePa().orElseThrow()>0,"supported reference bounds");
        }
    }
    private void emit(String kind,String label,String role,Reference r,ConditionalDryReferenceAtmosphere.Result a){
        var rev=r.revision();var p=rev.profile();var w=p.world();
        System.out.printf("%s\t%s\t%s\t%d\t%s\t%s\t%s\t%s\t%d\t%d\t%d\t%d\t%d\t%d\t%s\t%s\t%s\t%s\t%s\t%s\t%s\t%s\t%s\t%s\t%s\t%s\t%s\tUNKNOWN\tUNKNOWN\tUNKNOWN\tUNKNOWN\tUNKNOWN\tUNKNOWN\tUNKNOWN%n",
            kind,label,w.identity(),w.seed(),w.dimension(),w.rules(),p.version(),rev.producerVersion(),rev.epoch(),
            p.minBlockY(),p.maxBlockYExclusive(),p.seaSurfaceY(),r.column().x(),r.column().z(),role,r.scenario().version(),h(r.scenario().metersPerWorldBlock()),h(r.scenario().offsetMeters()),
            r.conditionalRoot().map(k->k.ix()+":"+k.iz()).orElse("NA"),h(r.conditionalSurfaceY()),h(r.conditionalAirSampleY()),r.status(),a.modelVersion(),a.status(),
            h(a.representedHeightM()),h(a.referenceTemperatureK()),h(a.referencePressurePa()));
    }
    private void fixed(String label,AirReferenceScope owner,Set<Column> fine,Set<Column> wide,Set<Column> par,Optional<MarineEvidence> proof){
        for(var c:ordered(owner.columns(),false)){
            String role=fine.contains(c)?"FINE":wide.contains(c)?"WIDE":par.contains(c)?"WIND_PARENT":"MARGIN";
            for(double s:new double[]{1,12,16,22}){
                var r=owner.reference(owner.revision(),c,proof,new Scenario(SCENE,s,2));
                var a=result(owner,r);checkResult(owner,r,a);
                ck(r.source()==owner.sampleAt(c)&&r.revision().equals(owner.revision()),"immutable true H0 reference");
                if(fine.contains(c)){ck(a.status()==ConditionalDryReferenceAtmosphere.Status.CONDITIONAL_DRY_REFERENCE,"real conditional");conditions++;}
                else{ck(a.status()==ConditionalDryReferenceAtmosphere.Status.UNRESOLVED_SURFACE,"real no evidence");unresolved++;}
                emit("FIXED",label,role,r,a);
            }
        }
    }
    private ConditionalDryReferenceAtmosphere.Result control(String label,AirReferenceScope owner,Optional<MarineEvidence> proof,double scale,double request,
                    ConditionalDryReferenceAtmosphere.Status expected){
        var r=owner.reference(owner.revision(),ROOT.column(),proof,new Scenario("dry-column-boundary-v1",scale,request));
        var a=result(owner,r);checkResult(owner,r,a);ck(a.status()==expected,"status "+label+" got "+a.status()+" requested "+request);
        emit("CONTROL",label,"AUTHENTIC_ROOT_CENTER",r,a);
        return a;
    }
    private static boolean eq(ConditionalDryReferenceAtmosphere.Result a,ConditionalDryReferenceAtmosphere.Result b){
        return a.reference()==b.reference()&&a.status()==b.status()&&a.referenceTemperatureK().equals(b.referenceTemperatureK())
                &&a.referencePressurePa().equals(b.referencePressurePa())&&a.representedHeightM().equals(b.representedHeightM());
    }
    private void run(boolean reverse)throws Exception{
        var fine=patchColumns(ROOT);var wide=wideColumns(ROOT);var all=allRoot(ROOT);var par=parents();
        ck(all.size()==337&&Collections.disjoint(all,par)&&par.size()==33,"fixed actual scope");all.addAll(par);
        var gold=AirReferenceScope.sample(mapping(W,0,0),ordered(all,reverse));
        var proof=gold.marine(ROOT,289);ck(proof.orElseThrow().complete(),"actual marine proof once");
        fixed("GOLD",gold,fine,wide,par,proof);
        var near=List.of(new Column(-9280,-6175),new Column(-9280,-6174),new Column(-9280,-6173));
        var margin=AirReferenceScope.sample(mapping(F,0,0),ordered(near,reverse));
        fixed("SEED42",margin,Set.of(),Set.of(),Set.of(),Optional.empty());
        ck(conditions==1156&&unresolved==336,"original1492 reference scenario cardinality");
        // Complete real low non-root, no promotion based on altitude.
        var other=AirReferenceScope.sample(mapping(F,0,0),ordered(allRoot(OTHER),reverse));
        var none=other.marine(OTHER,289);ck(none.isEmpty()&&other.columns().size()==337,"true nonroot geology");
        int lowUnresolved=0;
        for(var c:ordered(other.columns(),false))for(double s:new double[]{1,12,16,22}){
            var r=other.reference(other.revision(),c,none,new Scenario(SCENE,s,2));
            var a=result(other,r);checkResult(other,r,a);ck(a.status()==ConditionalDryReferenceAtmosphere.Status.UNRESOLVED_SURFACE,"actual low nonroot");
            lowUnresolved++;
        }
        System.out.println("NONROOT\t337\t"+lowUnresolved+"\tALL_UNKNOWN");
        // Prior partial/unissued proof controls, not new queries during evaluation.
        for(int budget:new int[]{1,128,288,290}){
            var pp=gold.marine(ROOT,budget);ck(pp.orElseThrow().complete()==(budget>=289),"proof budget");
            var r=gold.reference(gold.revision(),ROOT.column(),pp,new Scenario(SCENE,1,2));var a=result(gold,r);
            ck(a.status()==(budget>=289?ConditionalDryReferenceAtmosphere.Status.CONDITIONAL_DRY_REFERENCE:ConditionalDryReferenceAtmosphere.Status.UNRESOLVED_SURFACE),"budget air condition");
            emit("CONTROL","budget-"+budget,"AUTHENTIC_ROOT_CENTER",r,a);
        }
        var scene=new Scenario(SCENE,12,2);var ref=gold.reference(gold.revision(),ROOT.column(),proof,scene);
        var noProof=gold.reference(gold.revision(),ROOT.column(),Optional.empty(),scene);
        var noProofResult=result(gold,noProof);checkResult(gold,noProof,noProofResult);
        ck(noProofResult.status()==ConditionalDryReferenceAtmosphere.Status.UNRESOLVED_SURFACE,"actual root location without proof");
        emit("CONTROL","gold-no-proof","AUTHENTIC_ROOT_CENTER",noProof,noProofResult);
        var rev=gold.revision();var p=rev.profile();
        var another=AirReferenceScope.sample(mapping(W,0,0),List.of(ROOT.column()));
        ck(another.revision().equals(rev)&&another.sampleAt(ROOT.column()).bed().equals(ref.source().bed())&&another.sampleAt(ROOT.column())!=ref.source(),"same values different actual owner");
        bad("same-revision-foreign-scope",()->evaluate(another,rev,ROOT.column(),scene,ref));
        bad("foreign-seed-scope",()->evaluate(margin,margin.revision(),ROOT.column(),scene,ref));
        for(var wrong:List.of(new WorldKey("wrong-identity",W.seed(),W.dimension(),W.rules()),new WorldKey(W.identity(),W.seed(),"wrong-dim",W.rules()),new WorldKey(W.identity(),W.seed(),W.dimension(),"wrong-rules"))){
            var q=new CandidateRevision(new VerticalProfile(wrong,p.version(),p.minBlockY(),p.maxBlockYExclusive(),p.seaSurfaceY()),rev.producerVersion(),rev.epoch());
            bad("world-"+wrong.identity()+"-"+wrong.dimension()+"-"+wrong.rules(),()->evaluate(gold,q,ROOT.column(),scene,ref));
        }
        bad("epoch",()->evaluate(gold,new CandidateRevision(p,rev.producerVersion(),1),ROOT.column(),scene,ref));
        bad("producer",()->evaluate(gold,new CandidateRevision(p,"wrong-producer",0),ROOT.column(),scene,ref));
        bad("mapper",()->evaluate(gold,new InitialSurfaceH0.Mapping(p,0,161,64,304).revision(),ROOT.column(),scene,ref));
        bad("column",()->evaluate(gold,rev,new Column(ROOT.column().x()+1,ROOT.column().z()),scene,ref));
        bad("scene-id",()->evaluate(gold,rev,ROOT.column(),new Scenario("other",12,2),ref));
        bad("scene-scale",()->evaluate(gold,rev,ROOT.column(),new Scenario(SCENE,16,2),ref));
        bad("scene-offset",()->evaluate(gold,rev,ROOT.column(),new Scenario(SCENE,12,3),ref));
        bad("null-owner",()->evaluate(null,rev,ROOT.column(),scene,ref));
        bad("null-revision",()->evaluate(gold,null,ROOT.column(),scene,ref));
        bad("null-column",()->evaluate(gold,rev,null,scene,ref));
        bad("null-scene",()->evaluate(gold,rev,ROOT.column(),null,ref));
        bad("null-reference",()->evaluate(gold,rev,ROOT.column(),scene,null));

        var ok=ConditionalDryReferenceAtmosphere.Status.CONDITIONAL_DRY_REFERENCE;
        var out=ConditionalDryReferenceAtmosphere.Status.OUTSIDE_SUPPORTED_HEIGHT;
        var lost=ConditionalDryReferenceAtmosphere.Status.NUMERIC_UNREPRESENTABLE;
        var zero=AirReferenceScope.sample(mapping(W,-63,0),ordered(allRoot(ROOT),reverse));
        var zeroProof=zero.marine(ROOT,289);ck(zeroProof.orElseThrow().complete(),"genuine root under zero datum");
        var shifted=AirReferenceScope.sample(mapping(W,-104,0),ordered(allRoot(ROOT),reverse));
        var shiftedProof=shifted.marine(ROOT,289);ck(shiftedProof.orElseThrow().complete(),"genuine root under negative datum");
        for(double s:new double[]{1,12,16,22}){
            control("datum-zero-"+(int)s,zero,zeroProof,s,2,ok);
            control("datum-negative-"+(int)s,shifted,shiftedProof,s,2,ok);
        }
        // The real counterexample with rounded height 11000, exact height greater.
        double defectScale=Double.longBitsToDouble(0x40458382fa1ae3b2L);
        var over=control("exact-over-rounded-limit",gold,proof,defectScale,11000,out);
        ck(Double.doubleToLongBits(over.reference().conditionalAirSampleY().orElseThrow())==0x4073ea69dc1d1032L
                &&over.representedHeightM().orElseThrow()==11000,"pre-registered counterexample exact bits");
        control("below-limit",gold,proof,64,Math.nextDown(11000.0),ok);
        control("at-limit",gold,proof,64,11000,ok);
        control("above-limit",gold,proof,64,Math.nextUp(11000.0),out);
        control("far-above-limit",gold,proof,64,12000,out);
        control("min-normal-gradient-lost",zero,zeroProof,Double.MIN_NORMAL,Double.MIN_NORMAL,lost);
        control("tiny-gradient-lost",zero,zeroProof,1,1e-12,lost);
        control("first-supported-example",zero,zeroProof,1,1e-10,ok);
        for(double z:new double[]{2,80,1000,1760,2400,3300,5000,11000})control("level-"+(int)z,zero,zeroProof,64,z,ok);
        // Adjacent requested heights can have equal represented world positions;
        // do not require ties to manufacture a gradient, but never reverse it.
        for(double z:new double[]{2,1000,10999}){
            var da=control("adjacent-down-"+(int)z,zero,zeroProof,64,Math.nextDown(z),ok);
            var db=control("adjacent-exact-"+(int)z,zero,zeroProof,64,z,ok);
            var dc=control("adjacent-up-"+(int)z,zero,zeroProof,64,Math.nextUp(z),ok);
            ck(da.referenceTemperatureK().orElseThrow()>=db.referenceTemperatureK().orElseThrow()
                 &&db.referenceTemperatureK().orElseThrow()>=dc.referenceTemperatureK().orElseThrow()
                 &&da.referencePressurePa().orElseThrow()>=db.referencePressurePa().orElseThrow()
                 &&db.referencePressurePa().orElseThrow()>=dc.referencePressurePa().orElseThrow(),"adjacent nonincreasing with ties");
        }
        // Non-power-of-two scales and shifted crossing-zero geometry exercise
        // representable height arithmetic separately from the dyadic sweep.
        for(double scale:new double[]{43.1,47.3,64.01,127.9})
            for(int i=1;i<=128;i++)
                control("non-dyadic-"+Double.toHexString(scale)+"-"+i,shifted,shiftedProof,scale,10999.0*i/128,ok);
        // Fixed dense exact input schedule, one existing immutable geography/proof.
        List<Reference> sweep=new ArrayList<>();
        for(int i=1;i<=4096;i++)sweep.add(zero.reference(zero.revision(),ROOT.column(),zeroProof,new Scenario("dry-column-sweep-v1",64,11000.0*i/4096)));
        List<ConditionalDryReferenceAtmosphere.Result> serial=new ArrayList<>(Collections.nCopies(4096,null));
        for(int k=0;k<4096;k++){
            int i=reverse?4095-k:k;serial.set(i,result(zero,sweep.get(i)));
        }
        double priorT=288.15,priorP=101325;
        for(int i=0;i<4096;i++){
            var a=serial.get(i);checkResult(zero,sweep.get(i),a);
            ck(a.status()==ok&&a.referenceTemperatureK().orElseThrow()<=priorT&&a.referencePressurePa().orElseThrow()<=priorP,"monotone dense sweep");
            priorT=a.referenceTemperatureK().orElseThrow();priorP=a.referencePressurePa().orElseThrow();
            emit("SWEEP",Integer.toString(i+1),"AUTHENTIC_ROOT_CENTER",sweep.get(i),a);
        }
        // Two worker threads only read the same immutable owner/references.
        try(var pool=Executors.newFixedThreadPool(2)){
            var a=pool.submit(()->{var r=new ArrayList<ConditionalDryReferenceAtmosphere.Result>();for(var x:sweep)r.add(result(zero,x));return r;});
            var b=pool.submit(()->{var r=new ArrayList<ConditionalDryReferenceAtmosphere.Result>();for(int i=sweep.size()-1;i>=0;i--)r.add(result(zero,sweep.get(i)));return r;});
            var first=a.get();var second=b.get();
            for(int i=0;i<4096;i++)ck(eq(serial.get(i),first.get(i))&&eq(serial.get(i),second.get(4095-i)),"same-owner read-only concurrent exactness");
        }
        System.out.printf("PASS_S2B3C2_DRY_REFERENCE_ONLY\tchecks=%d\trejections=%d\t1492_FIXED_1156_CONDITIONAL_336_UNRESOLVED\t1348_NONROOT_UNRESOLVED\t4096_SWEEP_AND_TWO_ORDERS\tALL_ACTUAL_UNKNOWN%n",checks,rejects);
    }
    public static void main(String[] args)throws Exception{
        if(args.length!=1||!Set.of("forward","reverse").contains(args[0]))throw new IllegalArgumentException("forward|reverse");
        new DryReferenceActualGate().run(args[0].equals("reverse"));
    }
}

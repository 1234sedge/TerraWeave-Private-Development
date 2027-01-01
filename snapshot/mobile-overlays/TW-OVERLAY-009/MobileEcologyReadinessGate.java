package tw.geo;

import java.util.*;
import tw.core.WorldKey;
import tw.core.ZonalForcing;
import tw.core.WarmSaturationCapacity;
import tw.surface.InitialSurfaceH0;
import static tw.surface.SurfaceContract.*;
import static tw.geo.MarinePotential.*;
import static tw.geo.AirReferenceScope.*;

/** Mobile test overlay only: joins real researched surface/air sources with
 * independent diagnostic scenarios; never promotes them to actual ecology. */
public final class MobileEcologyReadinessGate {
    private static final long GOLD=6542668978087074185L;
    private static final Comparator<Column> ORDER=Comparator.comparingInt(Column::z).thenComparingInt(Column::x);
    private int checks, rejects, actualColumns, conditional, unknown, assumedCases, backgroundCases;
    private final Scenario scene=new Scenario("mobile-readiness-explicit-offset",12,2);

    private static WorldKey world(long seed){return new WorldKey("09-public-macro-map",seed,"overworld","reference");}
    private static InitialSurfaceH0.Mapping map(WorldKey w,long epoch){
        return new InitialSurfaceH0.Mapping(new VerticalProfile(w,"S1a-test-overworld-v1",-64,320,63),epoch,160,64,304);
    }
    private static OptionalDouble d(double v){return OptionalDouble.of(v);}
    private static OptionalDouble u(){return OptionalDouble.empty();}
    private void ck(boolean ok,String msg){if(!ok)throw new AssertionError(msg);checks++;}
    private void bad(String label,Runnable call,String message){
        try{call.run();}catch(IllegalArgumentException e){
            ck(e.getMessage()!=null&&e.getMessage().contains(message),"wrong rejection: "+label+" "+e);
            rejects++;return;
        }
        throw new AssertionError("accepted disallowed "+label);
    }
    private void near(double value,double want,String label){
        ck(Double.isFinite(value)&&Math.abs(value-want)<=Math.max(1e-13,Math.abs(want)*1e-12),label);
    }
    private void actualUnknown(Reference r){
        ck(r.actualWaterState()==WaterState.UNKNOWN,"actual water is UNKNOWN");
        ck(r.actualWaterHeadY().isEmpty(),"no actual water head");
        ck(r.actualAirSurfaceY().isEmpty()&&r.actualAirSampleY().isEmpty(),"no actual air location");
    }
    private void scopeResult(AirReferenceScope s,Column c,Reference ref,boolean eligible,RootKey key){
        var h=s.sampleAt(c);var rev=s.revision();
        ck(ref.source()==h&&ref.column().equals(c)&&ref.revision().equals(rev),"owned reference and absolute column");
        ck(ref.scenario().equals(scene),"exact requested scenario");
        actualUnknown(ref);
        if(eligible){
            ck(ref.status()==Status.CONDITIONAL_MARINE_HEAD&&ref.conditionalRoot().filter(key::equals).isPresent(),"conditional exact owner proof");
            ck(ref.conditionalSurfaceY().orElseThrow()==rev.profile().seaSurfaceY(),"conditional datum, not water observation");
            near((ref.conditionalAirSampleY().orElseThrow()-ref.conditionalSurfaceY().orElseThrow())*12,2,"offset metres, not temperature");
            conditional++;
        }else{
            ck(ref.status()==Status.UNRESOLVED_SURFACE&&ref.conditionalRoot().isEmpty()&&ref.conditionalSurfaceY().isEmpty()&&ref.conditionalAirSampleY().isEmpty(),"no conditional scope outside footprint or without complete proof");
            unknown++;
        }
    }
    private void actualH0(AirReferenceScope s,AirReferenceScope reverse,Column c){
        var r=s.revision();var h=s.sampleAt(c);var other=reverse.sampleAt(c);
        ck(h.prior().source().world().equals(r.profile().world())&&h.prior().column().equals(c)&&h.bed().column().equals(c)&&h.water().column().equals(c),"full world and coordinate source");
        ck(h.bed().revision().equals(r)&&h.water().revision().equals(r)&&h.prior().profile().equals(r.profile()),"full revision and datum");
        ck(h.stage().equals(InitialSurfaceH0.STAGE)&&r.stage().equals("RESEARCH_SURFACE_CANDIDATE"),"not final terrain");
        ck(h.prior().equals(other.prior())&&h.status()==other.status()&&h.bed().equals(other.bed())&&h.water().equals(other.water()),"sample order stable, same snapshot values");
        ck(h!=other,"separate owner instances");
        ck(h.water().state()==WaterState.UNKNOWN&&h.water().waterHeadY().isEmpty(),"real H0 never allocates water");
        var b=discretize(r,c,h.bed(),h.water());
        ck(b.isPresent()==h.bed().solidTopY().isPresent(),"unknown bed has no block result");
        if(b.isPresent()){
            var q=b.orElseThrow();
            ck(q.firstAirAboveSolidY()==(int)Math.ceil(h.bed().solidTopY().orElseThrow()),"literal candidate rounding only");
            ck(q.water().state()==WaterState.UNKNOWN&&q.waterBlockCount().isEmpty()&&q.continuousWaterDepth().isEmpty()&&q.quantizedWaterBoundaryY().isEmpty()&&q.highestWaterBlockY().isEmpty(),"candidate geometry cannot assert zero water or visible block");
        }
        actualColumns++;
    }
    private void zonal(AirReferenceScope s,Column a,Column b){
        ck(a.z()==b.z()&&a.x()!=b.x(),"two absolute x at same z");
        var w=s.revision().profile().world();
        double zm=TectonicContext.modelCoordinate(a.z());
        ck(zm==2.0*a.z(),"current horizontal world/model conversion");
        var z=ZonalForcing.backgroundAtModelZ(w.seed(),zm);
        ck(z.seed()==w.seed()&&z.zModel()==zm,"only seed/latitude tags");
        ck(z.equals(ZonalForcing.backgroundAtModelZ(w.seed(),TectonicContext.modelCoordinate(b.z()))),"X is not a terrain-aware air field");
        ck(Double.isFinite(z.meanZonalTemperatureC())&&z.precipitationIndex()>=0&&z.precipitationIndex()<=1,"finite zonal background");
        near(z.precipitationIndex(),ZonalForcing.latitudePrecipAt(w.seed(),zm),"same dimensionless index, not rainfall volume");
        for(Column p:List.of(a,b))actualUnknown(s.reference(s.revision(),p,Optional.empty(),scene));
        backgroundCases++;
    }
    private void actualScope(long seed){
        var m=map(world(seed),0);var rev=m.revision();
        // Independently sampled negative grid and off-registered-root probe.
        var negative=new ArrayList<Column>();
        for(int z=-6176;z<=-6172;z++)for(int x=-9281;x<=-9279;x++)negative.add(new Column(x,z));
        var key=new RootKey(world(seed),42,-19);
        var fine=patchColumns(key);
        var all=new TreeSet<Column>(ORDER);all.addAll(negative);
        if(seed==GOLD){all.addAll(wideColumns(key));all.addAll(fine);}
        var order=List.copyOf(all);var backwards=new ArrayList<>(order);Collections.reverse(backwards);
        var s=AirReferenceScope.sample(m,order);var reversed=AirReferenceScope.sample(m,backwards);
        ck(s.columns().equals(all)&&reversed.columns().equals(all)&&s.revision().equals(rev),"complete prescribed absolute set");
        ck(rev.profile().evidenceStatus().equals("TEST_PROFILE_UNVERIFIED_RUNTIME"),"profile not registry");
        Optional<MarineEvidence> proof=Optional.empty(),partial=Optional.empty();
        if(seed==GOLD){
            proof=s.marine(key,289);partial=s.marine(key,31);
            ck(proof.isPresent()&&proof.orElseThrow().complete()&&proof.orElseThrow().result().visited()==289,"real complete root graph");
            ck(partial.isPresent()&&!partial.orElseThrow().complete()&&partial.orElseThrow().result().visited()==31,"bounded partial graph");
            ck(proof.orElseThrow().root().boundaryModel().equals("FIXED_HEAD_UNLIMITED_MODEL_RESERVOIR_NOT_ACTUAL_WATER"),"root explicitly conditional");
            // Independent face counts derived from original full patch; no new terrain logic.
            ck(fine.size()==289&&order.size()==352&&wideColumns(key).size()==49,"finite footprint, no ecology extrapolation");
        }else{
            bad("unregistered-root-for-seed42",()->s.marine(key,289),"missing complete actual marine footprint");
        }
        for(var c:order){
            actualH0(s,reversed,c);
            scopeResult(s,c,s.reference(rev,c,proof,scene),seed==GOLD&&fine.contains(c),key);
            if(seed==GOLD&&fine.contains(c)){
                scopeResult(s,c,s.reference(rev,c,partial,scene),false,key);
                scopeResult(s,c,s.reference(rev,c,Optional.empty(),scene),false,key);
            }
            // Holding a conditional marine reference never supplies any thermodynamic parcel inputs.
            var h=WarmSaturationCapacity.assess(new WarmSaturationCapacity.AssumedParcel(
                    WarmSaturationCapacity.Phase.UNKNOWN,u(),u(),u(),u(),u()));
            ck(h.status()==WarmSaturationCapacity.Status.UNKNOWN_INPUT&&h.capacity().isEmpty()&&h.explicitTotal().isEmpty(),"actual T,P,dry/vapor inputs absent; no conversion to actual weather");
        }
        for(int z=-6176;z<=-6172;z++)zonal(s,new Column(-9281,z),new Column(-9279,z));
        var probe=negative.get(0);
        var foreignWorld=world(seed==GOLD?42:GOLD);
        var foreign=AirReferenceScope.sample(map(foreignWorld,0),List.of(probe));
        ck(!foreign.revision().equals(rev),"seed/world scope identity matters");
        var stale=map(world(seed),1).revision();
        var changedRule=map(new WorldKey(rev.profile().world().identity(),seed,"overworld","not-reference"),0).revision();
        var changedDimension=map(new WorldKey(rev.profile().world().identity(),seed,"different-dimension","reference"),0).revision();
        for(var wrong:List.of(foreign.revision(),stale,changedRule,changedDimension)){
            bad("foreign-or-stale-reference",()->s.reference(wrong,probe,Optional.empty(),scene),"wrong/missing air scope revision");
            bad("foreign-or-stale-discretize",()->discretize(wrong,probe,s.sampleAt(probe).bed(),s.sampleAt(probe).water()),"different candidate revision/datum");
        }
        bad("cross-world-prior",()->InitialSurfaceH0.generate(m,rev,probe,foreign.sampleAt(probe).prior()),"H0 prior datum/WorldKey mismatch");
        bad("cross-world-root",()->s.marine(new RootKey(foreignWorld,42,-19),289),"foreign marine root WorldKey");
        bad("unregistered-world-column",()->s.reference(rev,new Column(-1,-1),Optional.empty(),scene),"unregistered absolute column");
        bad("wrong-water-column",()->discretize(rev,probe,s.sampleAt(probe).bed(),s.sampleAt(negative.get(1)).water()),"different absolute candidate column");
        if(seed==GOLD){
            var p=proof;var c=key.column();
            bad("same-revision-different-scope",()->reversed.reference(rev,c,p,scene),"foreign marine evidence owner/revision");
            bad("other-world-scope",()->foreign.reference(foreign.revision(),probe,p,scene),"foreign marine evidence owner/revision");
            var epoch=AirReferenceScope.sample(map(world(seed),1),List.of(c));
            bad("stale-evidence-in-new-epoch",()->epoch.reference(epoch.revision(),c,p,scene),"foreign marine evidence owner/revision");
            var r=s.reference(rev,c,p,scene);
            ck(r.source().bed().solidTopY().orElseThrow()<r.conditionalSurfaceY().orElseThrow(),"real bed below conditional plane");
            // Deliberately controlled mathematical contrast on the real bed; the fixture is NOT an actual water state.
            var bed=r.source().bed();
            var assumedDry=discretize(rev,c,bed,new WaterCandidate(rev,c,WaterState.DRY,u())).orElseThrow();
            var assumedWet=discretize(rev,c,bed,new WaterCandidate(rev,c,WaterState.WET,d(rev.profile().seaSurfaceY()))).orElseThrow();
            ck(assumedDry.waterBlockCount().orElseThrow()==0&&assumedDry.continuousWaterDepth().orElseThrow()==0,"explicit synthetic dry is known zero");
            ck(assumedWet.waterBlockCount().orElseThrow()>0&&assumedWet.continuousWaterDepth().orElseThrow()>0,"explicit synthetic wet numeric depth");
            actualUnknown(s.reference(rev,c,p,scene));
            ck(s.sampleAt(c).water().state()==WaterState.UNKNOWN,"candidate fixture does not mutate actual snapshot");
        }
        System.out.printf(Locale.ROOT,"ACTUAL_SCOPE seed=%d columns=%d proof=%s actualWater=UNKNOWN actualAir=UNKNOWN%n",seed,all.size(),proof.isPresent()?"CONDITIONAL_289":"NONE");
    }
    private void assumedThermodynamics(){
        // External literal hypotheticals only: no local T/P input to these scalars.
        for(double t:new double[]{5,20,32})for(double p:new double[]{70000,100000}){
            var parcel=new WarmSaturationCapacity.AssumedParcel(WarmSaturationCapacity.Phase.LIQUID_WATER_REFERENCE,d(t),d(p),d(1),d(0),u());
            var c=WarmSaturationCapacity.assess(parcel);
            ck(c.status()==WarmSaturationCapacity.Status.CAPACITY_ONLY_ASSUMED&&c.capacity().isPresent()&&c.explicitTotal().isEmpty(),"capacity not actual RH");
            var mass=c.capacity().orElseThrow().saturationVaporKg();
            for(double q:new double[]{0,mass*.5,mass*1.5}){
                var v=WarmSaturationCapacity.assess(new WarmSaturationCapacity.AssumedParcel(
                        WarmSaturationCapacity.Phase.LIQUID_WATER_REFERENCE,d(t),d(p),d(1),d(0),d(q)));
                ck(v.status()==WarmSaturationCapacity.Status.EXPLICIT_TOTAL_DIAGNOSTIC_ASSUMED&&v.explicitTotal().isPresent(),"explicit total remains assumed");
                var diag=v.explicitTotal().orElseThrow();
                near(diag.mixingRatioKgPerKgDry(),q,"literal dry mass 1 kg");
                near(diag.specificHumidityKgPerKgMoist(),q/(1+q),"external ratio conservation");
                ck(diag.relativeToCapacity()==(q<mass?WarmSaturationCapacity.RelativeToCapacity.BELOW_MODEL_CAPACITY:WarmSaturationCapacity.RelativeToCapacity.ABOVE_MODEL_CAPACITY),"far from numeric boundary");
                if(q==0)ck(diag.modelRelativeHumidityFraction()==0,"assumed zero only");
                assumedCases++;
            }
        }
        var missing=WarmSaturationCapacity.assess(new WarmSaturationCapacity.AssumedParcel(
                WarmSaturationCapacity.Phase.LIQUID_WATER_REFERENCE,d(20),u(),d(1),u(),u()));
        ck(missing.status()==WarmSaturationCapacity.Status.UNKNOWN_INPUT&&missing.capacity().isEmpty(),"no pressure inferred");
        var ice=WarmSaturationCapacity.assess(new WarmSaturationCapacity.AssumedParcel(
                WarmSaturationCapacity.Phase.ICE,d(10),d(100000),d(1),u(),u()));
        ck(ice.status()==WarmSaturationCapacity.Status.UNSUPPORTED_RANGE_OR_PHASE&&ice.capacity().isEmpty()&&ice.explicitTotal().isEmpty(),"no ice phase model");
        bad("explicit-vapor-below-tag",()->new WarmSaturationCapacity.AssumedParcel(
                WarmSaturationCapacity.Phase.LIQUID_WATER_REFERENCE,d(20),d(100000),d(1),d(.02),d(.01)),"explicit total must include the known tag");
    }
    private void run(){
        actualScope(GOLD);actualScope(42);assumedThermodynamics();
        ck(actualColumns==367&&conditional==289&&backgroundCases==10&&assumedCases==18,"exact coverage of declared cases");
        System.out.printf(Locale.ROOT,"PASS_MOBILE_ECOLOGY_READINESS checks=%d rejects=%d actualColumns=%d conditional=%d unresolved=%d zonalBackgroundPairs=%d assumedDiagnostics=%d%n",
                checks,rejects,actualColumns,conditional,unknown,backgroundCases,assumedCases);
        System.out.println("NOT_MODELED Hn/actual water/actual local temperature-pressure-humidity/rain/soil/vegetation/registry-visible-block/tint/transparent-fluid/LOD");
        System.out.println("FUTURE_GATE require same world/revision holder and actual final FULL column; canonical registry ID+tint+visible layers; explicit unknown or transparent layered composition; absolute disjoint footprint weights+integer histogram until final rendering; never derive visible blocks from H0 or conditional proof; no MC run");
    }
    public static void main(String[] args){
        if(args.length!=0)throw new IllegalArgumentException("no arguments");
        new MobileEcologyReadinessGate().run();
    }
}

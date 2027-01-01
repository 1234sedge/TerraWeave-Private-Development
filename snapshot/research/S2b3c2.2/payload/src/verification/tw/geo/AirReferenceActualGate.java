package tw.geo;

import java.util.*;
import java.io.PrintStream;
import tw.core.WorldKey;
import tw.surface.InitialSurfaceH0;
import static tw.surface.SurfaceContract.*;
import static tw.geo.MarinePotential.*;
import static tw.geo.AirReferenceScope.*;

/** S2b3c.1 actual finite source replay. Fixed coordinates from the prior
 * registered root and wind corridor, not values from an oracle table.
 * Independent Python compares every emitted row to frozen actual evidence. */
public final class AirReferenceActualGate {
    private static final long GOLD=6542668978087074185L;
    private static final WorldKey WORLD=new WorldKey("09-public-macro-map",GOLD,"overworld","reference");
    private static final WorldKey OTHER=new WorldKey("09-public-macro-map",42L,"overworld","reference");
    private static final String ID="S1a-test-overworld-v1";
    private static final String SCENE="research-2m-reference-v1";
    private static final Comparator<Column> ORDER=Comparator.comparingInt(Column::z).thenComparingInt(Column::x);
    private static final Column MARGIN_POS=new Column(-9280,-6175),MARGIN_THIN=new Column(-9280,-6174),MARGIN_HIGH=new Column(-9280,-6173);
    private int checks,rejects;
    private final PrintStream out;
    private AirReferenceActualGate(PrintStream out){this.out=out;}
    private void ck(boolean b,String why){if(!b)throw new AssertionError(why);++checks;}
    private void bad(String label,Runnable f,String why){
        try{f.run();}catch(IllegalArgumentException e){
            ck(e.getMessage()!=null&&e.getMessage().contains(why),"wrong reject "+label+" : "+e);
            out.printf("REJECT\t%s\t%s%n",label,why);
            ++rejects;return;
        }
        throw new AssertionError("accepted invalid "+label);
    }
    private static String h(double x){return Double.toHexString(x);}
    private static String h(OptionalDouble x){return x.isPresent()?h(x.orElseThrow()):"NA";}
    private static InitialSurfaceH0.Mapping mapping(WorldKey w,long epoch,int shift){
        return new InitialSurfaceH0.Mapping(new VerticalProfile(w,ID,-64+shift,320+shift,63+shift),epoch,160,64,304+shift);
    }
    private static List<Column> order(Collection<Column> c,boolean reverse){
        var list=new ArrayList<>(c);list.sort(ORDER);if(reverse)Collections.reverse(list);return List.copyOf(list);
    }
    /** Coordinate schedule of the exact pre-existing 5-parent +28 extension,
     * not a new wind producer. Centers use the same absolute 256-block lattice. */
    private static Set<Column> windCenters(){
        var set=new HashSet<Column>();
        for(int x=81;x<=85;x++)set.add(new Column(x*256+128,-38*256+128));
        for(int x=80;x<=83;x++)for(int z=-45;z<=-39;z++)set.add(new Column(x*256+128,z*256+128));
        return Set.copyOf(set);
    }
    private void emitIdentity(String label,CandidateRevision r){
        var p=r.profile();var w=p.world();
        out.printf("REVISION\t%s\t%s\t%d\t%s\t%s\t%s\t%s\t%d\t%d\t%d\t%d%n",label,w.identity(),w.seed(),w.dimension(),w.rules(),p.version(),r.producerVersion(),r.epoch(),p.minBlockY(),p.maxBlockYExclusive(),p.seaSurfaceY());
    }
    private void emitProof(String label,AirReferenceScope.MarineEvidence evidence){
        var r=evidence.root();var q=evidence.result();var g=q.grid();
        out.printf("MARINE\t%s\t%d\t%d\t%d\t%d\t%d\t%d\t%d\t%d\t%d\t%d\t%s\t%s\t%s\t%d\t%s\t%s%n",label,r.key().ix(),r.key().iz(),r.headY(),g.x0(),g.z0(),g.width(),g.height(),g.pitch(),q.visited(),g.boundaryFaces(),evidence.complete(),
            h(r.minWideDepth()),h(r.minFaceDepth()),r.minWholeFaceDepth(),r.policy(),r.boundaryModel());
        for(var cell:q.cells()){
            out.printf("CELL\t%s\t%d\t%d\t%s\t%s\t%s\t%s\t%s\t%s%n",label,cell.column().x(),cell.column().z(),cell.state(),cell.extent(),
                cell.root().map(a->a.ix()+":"+a.iz()).orElse("NA"),cell.towardRoot().map(a->a.x()+":"+a.z()).orElse("NA"),
                h(cell.predecessorFaceContinuousDepth()),cell.predecessorFaceWholeDepth().isPresent()?Integer.toString(cell.predecessorFaceWholeDepth().orElseThrow()):"NA");
        }
    }
    private void unknown(Reference r){
        ck(r.actualWaterState()==WaterState.UNKNOWN&&r.actualWaterHeadY().isEmpty()&&r.actualAirSurfaceY().isEmpty()
                &&r.actualAirSampleY().isEmpty(),"no actual water or air reference from H0/virtual root");
    }
    private void unresolved(Reference r){
        unknown(r);
        ck(r.status()==Status.UNRESOLVED_SURFACE&&r.conditionalRoot().isEmpty()&&r.conditionalSurfaceY().isEmpty()
                &&r.conditionalAirSampleY().isEmpty(),"no conditional head/air without exact proof");
    }
    private void conditional(Reference r,AirReferenceScope scope,RootKey key){
        unknown(r);
        var p=scope.revision().profile();
        ck(r.status()==Status.CONDITIONAL_MARINE_HEAD&&r.conditionalRoot().filter(key::equals).isPresent()
                &&r.conditionalSurfaceY().orElseThrow()==p.seaSurfaceY(),"conditional root only from same actual unit graph");
        double y=r.conditionalAirSampleY().orElseThrow(),offset=r.scenario().offsetMeters(),s=r.scenario().metersPerWorldBlock();
        ck(Double.doubleToRawLongBits(y)==Double.doubleToRawLongBits(p.seaSurfaceY()+offset/s)
                &&Math.abs((y-p.seaSurfaceY())*s-offset)<1e-10,"absolute world Y and explicit metres, no X/Z factor");
    }
    private void rows(String label,AirReferenceScope scope,Set<Column> fine,Set<Column> wide,Set<Column> parent,
                      Optional<MarineEvidence> proof,Optional<RootKey> key){
        int marine=0,unresolved=0;
        for(Column c:order(scope.columns(),false)){
            var sample=scope.sampleAt(c);var rev=scope.revision();
            ck(sample.status()==InitialSurfaceH0.Status.RESOLVED_H0&&sample.water().state()==WaterState.UNKNOWN
                    &&sample.water().waterHeadY().isEmpty()&&sample.bed().revision().equals(rev)
                    &&sample.prior().column().equals(c)&&sample.bed().column().equals(c)
                    &&sample.prior().source().world().equals(rev.profile().world()),"real immutable same-world H0 source");
            String role=fine.contains(c)?"FINE":wide.contains(c)?"WIDE":parent.contains(c)?"WIND_PARENT":"MARGIN";
            out.printf("AIR_BED\t%s\t%d\t%d\t%s\t%s\t%s\t%s\t%s%n",label,c.x(),c.z(),role,sample.prior().source().mode(),
                    h(sample.prior().macroY()),h(sample.bed().solidTopY()),sample.water().state());
            for(int s:new int[]{1,12,16,22}){
                var scene=new Scenario(SCENE,s,2);
                var r=scope.reference(rev,c,proof,scene);
                ck(r.source()==sample&&r.column().equals(c)&&r.revision().equals(rev)&&r.scenario().equals(scene),"one owned source identity/coordinates/scene");
                if(fine.contains(c)){conditional(r,scope,key.orElseThrow());marine++;}
                else{unresolved(r);unresolved++;}
                out.printf("AIR_SCENE\t%s\t%d\t%d\t%s\t%s\t%s\t%s\t%s\t%s\t%s\t%s\t%s\t%s\t%s\t%s\t%s\t%s\tUNKNOWN\tUNKNOWN\tUNKNOWN\tUNKNOWN%n",
                    label,c.x(),c.z(),role,scene.version(),h(scene.metersPerWorldBlock()),h(scene.offsetMeters()),r.status(),
                    r.conditionalRoot().map(k->k.ix()+":"+k.iz()).orElse("NA"),h(r.conditionalSurfaceY()),h(r.conditionalAirSampleY()),
                    r.actualWaterState(),h(r.actualWaterHeadY()),h(r.actualAirSurfaceY()),h(r.actualAirSampleY()),"ACTUAL_AIR_STATE_UNKNOWN","NO_ACTUAL_THERMODYNAMICS");
            }
        }
        out.printf("AIR_COUNT\t%s\t%d\t%d\t%d%n",label,scope.columns().size(),marine,unresolved);
    }

    private void run(boolean reverse){
        var m=mapping(WORLD,0,0);var rev=m.revision();var key=new RootKey(WORLD,42,-19);
        var fine=patchColumns(key);var wide=wideColumns(key);var parent=windCenters();
        var all=new HashSet<>(fine);all.addAll(wide);
        ck(fine.size()==289&&wide.size()==49&&all.size()==337&&parent.size()==33,"frozen fine/wide/center points");
        ck(Collections.disjoint(all,parent),"no root air head expanded to parent centers");all.addAll(parent);
        var scope=AirReferenceScope.sample(m,order(all,reverse));
        ck(all.size()==370&&scope.columns().equals(all),"exact joined actual domain, no added geometry");
        var proof=scope.marine(key,289).orElseThrow();
        ck(proof.complete()&&proof.root().key().equals(key)&&proof.result().visited()==289&&proof.result().grid().boundaryFaces()==68,"authentic complete model proof");
        emitIdentity("GOLD",rev);emitProof("GOLD",proof);
        // Independent 544 original unit-face count, no flow or water claim.
        int faces=0,source=0;
        for(Column c:order(fine,false)){
            for(var n:List.of(new Column(c.x()+1,c.z()),new Column(c.x(),c.z()+1)))if(fine.contains(n)){
                var f=positiveFace(rev,scope.sampleAt(c),scope.sampleAt(n)).orElseThrow();
                ck(f.continuousDepth()>0&&f.wholeDepth()>0&&f.widthWorldBlocks()==1,"actual positive shared unit face");faces++;
            }
            if(Math.floorDiv(c.x(),256)==85&&Math.floorDiv(c.z(),256)==-38){source++;
                out.printf("FORMER_LABEL_SOURCE\t%d\t%d\tCONDITIONAL_HEAD_ONLY\tACTUAL_WATER_UNKNOWN%n",c.x(),c.z());
            }
        }
        ck(faces==544&&source==72,"original72 label source/544 face geometry");
        out.printf("ROOT_FACES\t%d\t%d\tOPEN_UNKNOWN%n",faces,source);
        rows("GOLD",scope,fine,wide,parent,Optional.of(proof),Optional.of(key));

        var o=AirReferenceScope.sample(mapping(OTHER,0,0),order(Set.of(MARGIN_POS,MARGIN_THIN,MARGIN_HIGH),reverse));
        emitIdentity("SEED42",o.revision());
        rows("SEED42",o,Set.of(),Set.of(),Set.of(),Optional.empty(),Optional.empty());
        var a=o.sampleAt(MARGIN_POS);var b=o.sampleAt(MARGIN_THIN);var c=o.sampleAt(MARGIN_HIGH);
        ck(a.bed().solidTopY().orElseThrow()<62&&b.bed().solidTopY().orElseThrow()>62
                &&b.bed().solidTopY().orElseThrow()<63&&c.bed().solidTopY().orElseThrow()>63
                &&positiveFace(o.revision(),a,b).isEmpty()&&positiveFace(o.revision(),b,c).isEmpty(),
                "true thin/above datum cannot fake atmospheric surface");
        var sc=new Scenario(SCENE,12,2);var dock=key.column();
        var partial=scope.marine(key,128).orElseThrow();
        ck(!partial.complete()&&partial.result().visited()==128&&partial.result().cells().stream().anyMatch(r->r.state()==State.SEA_CONNECTED_POTENTIAL
                &&r.extent()==Extent.OPEN_UNKNOWN_BUDGET),"bounded genuine result remains incomplete");
        emitProof("BUDGET128",partial);
        for(Column k:fine){unresolved(scope.reference(rev,k,Optional.of(partial),sc));unresolved(scope.reference(rev,k,Optional.empty(),sc));}
        out.println("PARTIAL_PROOF\t128\t289_ALL_UNRESOLVED\tNO_PROOF_289_ALL_UNRESOLVED");

        bad("foreign-root",()->scope.marine(new RootKey(OTHER,42,-19),289),"foreign marine root WorldKey");
        bad("wrong-root-location",()->scope.marine(new RootKey(WORLD,43,-19),289),"missing complete actual marine footprint");
        bad("missing-root-footprint",()->o.marine(new RootKey(OTHER,42,-19),289),"missing complete actual marine footprint");
        bad("zero-budget",()->scope.marine(key,0),"invalid marine proof budget");
        bad("over-budget",()->scope.marine(key,16385),"invalid marine proof budget");
        bad("unregistered-column",()->scope.reference(rev,new Column(dock.x()+123,dock.z()),Optional.of(proof),sc),"unregistered absolute column");
        bad("wrong-seed",()->scope.reference(o.revision(),dock,Optional.of(proof),sc),"wrong/missing air scope revision");
        var p=rev.profile();var w=p.world();
        for(var wrongWorld:List.of(new WorldKey("other-id",w.seed(),w.dimension(),w.rules()),
                new WorldKey(w.identity(),w.seed(),"other-dim",w.rules()),new WorldKey(w.identity(),w.seed(),w.dimension(),"other-rules"))){
            var wrong=new CandidateRevision(new VerticalProfile(wrongWorld,p.version(),p.minBlockY(),p.maxBlockYExclusive(),p.seaSurfaceY()),rev.producerVersion(),rev.epoch());
            bad("world-fields-"+wrongWorld.identity()+"-"+wrongWorld.dimension()+"-"+wrongWorld.rules(),()->scope.reference(wrong,dock,Optional.of(proof),sc),"wrong/missing air scope revision");
        }
        var altered=new CandidateRevision(new VerticalProfile(w,"other-profile",p.minBlockY(),p.maxBlockYExclusive(),p.seaSurfaceY()),rev.producerVersion(),0);
        bad("profile-version",()->scope.reference(altered,dock,Optional.of(proof),sc),"wrong/missing air scope revision");
        bad("producer-version",()->scope.reference(new CandidateRevision(p,"other-producer",0),dock,Optional.of(proof),sc),"wrong/missing air scope revision");
        bad("epoch",()->scope.reference(new CandidateRevision(p,rev.producerVersion(),1),dock,Optional.of(proof),sc),"wrong/missing air scope revision");
        bad("other-evidence-owner",()->o.reference(o.revision(),MARGIN_POS,Optional.of(proof),sc),"foreign marine evidence owner/revision");
        var another=AirReferenceScope.sample(m,List.of(dock));
        ck(another.revision().equals(rev)&&another.sampleAt(dock)!=scope.sampleAt(dock)
                &&another.sampleAt(dock).bed().equals(scope.sampleAt(dock).bed()),"same value different actual snapshot");
        bad("same-revision-other-snapshot",()->another.reference(rev,dock,Optional.of(proof),sc),"foreign marine evidence owner/revision");
        bad("duplicate-column",()->AirReferenceScope.sample(m,List.of(dock,dock)),"duplicate or over-budget");
        bad("empty-scope",()->AirReferenceScope.sample(m,List.of()),"missing or over-budget");
        bad("missing-column",()->AirReferenceScope.sample(m,Arrays.asList(dock,null)),"missing registered column");
        bad("missing-scene",()->scope.reference(rev,dock,Optional.of(proof),null),"wrong/missing air scope revision or scene");
        bad("missing-revision",()->scope.reference(null,dock,Optional.of(proof),sc),"wrong/missing air scope revision or scene");
        bad("missing-evidence-optional",()->scope.reference(rev,dock,null,sc),"wrong/missing air scope revision or scene");
        bad("scene-version",()->new Scenario("",12,2),"missing air reference scenario version");
        double[] invalid={0,-1,Double.NaN,Double.POSITIVE_INFINITY,Double.MIN_VALUE};
        for(int i=0;i<invalid.length;i++){
            double t=invalid[i];bad("bad-scale-"+i,()->new Scenario(SCENE,t,2),"scale/offset must be positive finite normal");
            bad("bad-offset-"+i,()->new Scenario(SCENE,12,t),"scale/offset must be positive finite normal");
        }
        bad("offset-over-datum",()->scope.reference(rev,dock,Optional.of(proof),new Scenario(SCENE,1,1000000)),"air offset outside representable vertical datum");
        bad("offset-at-exclusive-top",()->scope.reference(rev,dock,Optional.of(proof),new Scenario(SCENE,1,p.maxBlockYExclusive()-p.seaSurfaceY())),"air offset outside representable vertical datum");
        bad("offset-rounded-away",()->scope.reference(rev,dock,Optional.of(proof),new Scenario(SCENE,1e300,2)),"air offset outside representable vertical datum");
        bad("offset-precision-lost",()->scope.reference(rev,dock,Optional.of(proof),new Scenario(SCENE,1,1e-10)),"air offset loses numerical resolution");

        // Same actual geography under the previously accepted shifted datum.
        // No new region sampled; this is a scoped conditional-coordinate control.
        var shifted=mapping(WORLD,0,-104);
        var marineOnly=new HashSet<>(fine);marineOnly.addAll(wide);
        var shiftedScope=AirReferenceScope.sample(shifted,order(marineOnly,reverse));
        var shiftedProof=shiftedScope.marine(key,289).orElseThrow();
        ck(shiftedProof.complete()&&shiftedProof.root().headY()==-41,"actual shifted datum root");
        emitIdentity("SHIFTED_CONTROL",shiftedScope.revision());emitProof("SHIFTED_CONTROL",shiftedProof);
        for(int s:new int[]{1,12,16,22}){
            var scene=new Scenario(SCENE,s,2);
            var r=shiftedScope.reference(shiftedScope.revision(),dock,Optional.of(shiftedProof),scene);conditional(r,shiftedScope,key);
            out.printf("DATUM_SHIFT_CONTROL\t%d\t%s\t%s\t%s\t%s\tACTUAL_UNKNOWN%n",s,h(r.source().bed().solidTopY()),h(r.conditionalSurfaceY()),h(r.conditionalAirSampleY()),h((r.conditionalAirSampleY().orElseThrow()-r.conditionalSurfaceY().orElseThrow())*s));
        }
        bad("old-proof-new-datum",()->shiftedScope.reference(shiftedScope.revision(),dock,Optional.of(proof),sc),"foreign marine evidence owner/revision");

        // A true prior whose mapped bed is outside a deliberately narrow
        // vertical domain remains unresolved, not an invented zero/air.
        var cutMap=new InitialSurfaceH0.Mapping(new VerticalProfile(OTHER,"narrow-control-v1",63,320,63),0,160,64,304);
        var cut=AirReferenceScope.sample(cutMap,List.of(MARGIN_THIN));
        ck(cut.sampleAt(MARGIN_THIN).status()==InitialSurfaceH0.Status.UNREPRESENTABLE_DATUM
                &&cut.sampleAt(MARGIN_THIN).bed().solidTopY().isEmpty(),"actual prior invalid target bed datum");
        unresolved(cut.reference(cut.revision(),MARGIN_THIN,Optional.empty(),sc));
        // Existing synthetic no-solid contract only. Public BedCandidate is
        // not an actual H0 Sample nor an input to AirReferenceScope.
        var noSolid=new BedCandidate(rev,dock,OptionalDouble.of(p.minBlockY()));
        var noWater=new WaterCandidate(rev,dock,WaterState.UNKNOWN,OptionalDouble.empty());
        var wb=discretize(rev,dock,noSolid,noWater).orElseThrow();
        ck(wb.highestSolidBlockY().isEmpty()&&wb.waterBlockCount().isEmpty(),"synthetic no solid, unknown water is not dry");
        out.println("EMPTY_BED_CONTROL\tTRUE_PRIOR_UNREPRESENTABLE_UNKNOWN\tSYNTHETIC_NO_SOLID_ONLY\tNOT_ACTUAL_WATER_OR_AIR");
        out.printf("PASS_S2B3C1_AIR_REFERENCE_ONLY\tchecks=%d\trejections=%d\t373_REAL_POSITION_ROWS\t1156_CONDITIONAL_SCENES\t336_UNRESOLVED_SCENES\tACTUAL_ALL_UNKNOWN%n",checks,rejects);
    }
    public static void main(String[] args){
        if(args.length!=1||!Set.of("forward","reverse").contains(args[0]))throw new IllegalArgumentException("forward|reverse required");
        new AirReferenceActualGate(System.out).run(args[0].equals("reverse"));
    }
}

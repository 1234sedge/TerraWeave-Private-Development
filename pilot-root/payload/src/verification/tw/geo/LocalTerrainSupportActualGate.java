package tw.geo;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import tw.core.WorldKey;
import tw.surface.InitialSurfaceH0;
import static tw.geo.ChunkSupportBudget.*;
import static tw.geo.MarinePotential.*;
import static tw.surface.SurfaceContract.*;

/**
 * S2b3d.1b, finite GOLD geometric thermal support only. All root, wind and
 * local roles refer to samples of one immutable AirReferenceScope; existing
 * consumers retain their own lattice roles. No second geographical source,
 * new production cache, actual surface water or resolved thermal boundary.
 */
public final class LocalTerrainSupportActualGate {
    private static final WorldKey WORLD=new WorldKey("09-public-macro-map",6542668978087074185L,"overworld","reference");
    private static final VerticalProfile PROFILE=new VerticalProfile(WORLD,"S1a-test-overworld-v1",-64,320,63);
    private static final InitialSurfaceH0.Mapping MAP=new InitialSurfaceH0.Mapping(PROFILE,0,160,64,304);
    private static final RootKey ROOT=new RootKey(WORLD,42,-19);
    private static final List<K> TARGETS=List.of(new K(81,-38),new K(85,-38));
    private static final Comparator<K> KEY_ORDER=Comparator.comparingInt(K::z).thenComparingInt(K::x);
    private static final Comparator<Column> COLUMN_ORDER=Comparator.comparingInt(Column::z).thenComparingInt(Column::x);
    private static final Set<Column> REUSED=Set.of(new Column(21696,-9536),new Column(21824,-9536),new Column(21824,-9408));
    private int checks,rejects;
    private void ck(boolean b,String why){if(!b)throw new AssertionError(why);checks++;}
    private static void require(boolean b,String why){if(!b)throw new IllegalArgumentException(why);}
    private void bad(Runnable f,String label,String expected){
        try{f.run();}catch(IllegalArgumentException e){
            ck(e.getMessage()!=null&&e.getMessage().contains(expected),"wrong rejection "+label+": "+e);
            rejects++;System.out.printf("REJECT_LOCAL\t%s\t%s%n",label,expected);return;
        }
        throw new AssertionError("accepted invalid "+label);
    }
    private static String hex(double v){return Double.toHexString(v);}
    private static String hex(OptionalDouble v){return v.isPresent()?hex(v.getAsDouble()):"NA";}
    private void bit(double a,double b,String why){ck(Double.doubleToRawLongBits(a)==Double.doubleToRawLongBits(b),why+": "+hex(a)+" vs "+hex(b));}
    private static Column col(String[] q,int ix){return new Column(Integer.parseInt(q[ix]),Integer.parseInt(q[ix+1]));}
    private static List<K> parents(K t){
        return List.of(t,new K(t.x()+1,t.z()),new K(t.x()-1,t.z()),new K(t.x(),t.z()+1),new K(t.x(),t.z()-1));
    }
    private static Set<K> localKeys(K t){
        var set=new HashSet<K>();for(K p:parents(t))set.addAll(land(p));return Set.copyOf(set);
    }
    private static Column localColumn(K k){return new Column(Math.addExact(Math.multiplyExact(k.x(),128),64),Math.addExact(Math.multiplyExact(k.z(),128),64));}
    private static Column parentColumn(K k){return new Column(Math.addExact(Math.multiplyExact(k.x(),256),128),Math.addExact(Math.multiplyExact(k.z(),256),128));}
    private static List<K> ordered(Collection<K> ks){return ks.stream().sorted(KEY_ORDER).toList();}
    private static <T> Set<T> union(Collection<T> a,Collection<T> b){
        var s=new HashSet<>(a);s.addAll(b);return Set.copyOf(s);
    }
    private static <T> Set<T> intersect(Collection<T> a,Collection<T> b){
        var s=new HashSet<>(a);s.retainAll(b);return Set.copyOf(s);
    }
    private static void identity(AirReferenceScope owner,CandidateRevision rev,K role,InitialSurfaceH0.Sample s){
        Column c=localColumn(role);
        require(s!=null&&c.equals(s.prior().column())&&c.equals(s.bed().column())&&c.equals(s.water().column()),
                "wrong local absolute coordinate");
        require(rev.equals(s.bed().revision())&&rev.equals(s.water().revision())&&rev.profile().equals(s.prior().profile())
                &&rev.profile().world().equals(s.prior().source().world())&&InitialSurfaceH0.STAGE.equals(s.stage()),"wrong local revision/world/stage");
        require(s.prior().source().mode()==MacroGrid4.Mode.ALIGNED_EXACT,"wrong local pitch/source");
        require(s.water().state()==WaterState.UNKNOWN&&s.water().waterHeadY().isEmpty(),"not an UNKNOWN-water H0");
        require(owner.columns().contains(c)&&owner.sampleAt(c)==s,"foreign local sample owner");
    }

    /** The numeric consumer has no identity fields: seal the exact local roles
     * against the already sampled immutable owner before exposing its reader.
     * Admitted but missing receipts are empty, other lattice roles illegal. */
    private static BudgetA2Consumer localReader(AirReferenceScope owner,CandidateRevision expected,K target,
                                                Map<K,InitialSurfaceH0.Sample> values){
        require(owner!=null&&expected!=null&&expected.equals(MAP.revision())&&expected.equals(owner.revision())
                &&expected.profile().seaSurfaceY()==BudgetA2Consumer.RESEARCH_SEA_REFERENCE_Y,"wrong local scope revision/world");
        require(TARGETS.contains(target),"unregistered local target");
        var keys=localKeys(target);
        require(values!=null&&keys.containsAll(values.keySet()),"wrong local role/footprint");
        values.forEach((k,s)->identity(owner,expected,k,s));
        var fixed=Map.copyOf(values);
        return new BudgetA2Consumer((x,z)->{
            K k=new K(x,z);require(keys.contains(k),"unregistered local 256 role");
            var s=fixed.get(k);
            if(s==null||s.status()!=InitialSurfaceH0.Status.RESOLVED_H0)return OptionalDouble.empty();
            var y=s.bed().solidTopY();
            return y.isPresent()&&Double.isFinite(y.getAsDouble())&&y.getAsDouble()>expected.profile().minBlockY()?y:OptionalDouble.empty();
        });
    }
    private record LocalGeometry(Map<K,Double> localLand,double smoothed,H0ClimateSupportProbe.CoastGeometry coast){}
    private static Optional<LocalGeometry> geometry(K t,BudgetA2Consumer reader,GoldMarineWindFunnelProbe.Replay wind){
        var ls=new HashMap<K,Double>();
        for(K p:parents(t)){
            var l=reader.landFrac512(p.x(),p.z());
            if(l.isEmpty())return Optional.empty();
            ls.put(p,l.orElseThrow());
        }
        var sm=reader.smoothedHeight(t.x()*512.0+256,t.z()*512.0+256);
        if(sm.isEmpty())return Optional.empty();
        return Optional.of(new LocalGeometry(Map.copyOf(ls),sm.orElseThrow(),
                H0ClimateSupportProbe.coastGeometry(t,ls,p->Objects.requireNonNull(wind.planets().get(p),"missing existing planetary role"))));
    }

    private void verifyRoot(AirReferenceScope owner,Path fixture) throws Exception {
        var proof=owner.marine(ROOT,289).orElseThrow();
        var result=proof.result();var root=proof.root();
        ck(proof.complete()&&result.visited()==289&&result.grid().pitch()==1&&result.grid().boundaryFaces()==68,
                "original complete conditional root unit scope");
        var cells=new HashMap<Column,Cell>();
        for(var c:result.cells())ck(cells.put(c.column(),c)==null,"unique marine proof cells");
        ck(cells.keySet().equals(patchColumns(ROOT)),"original complete patch cells");
        var wideSeen=new HashSet<Column>();var patchSeen=new HashSet<Column>();var cellSeen=new HashSet<Column>();
        var faceSeen=new HashSet<List<Column>>();var expectedFaces=new HashSet<List<Column>>();
        for(Column c:patchColumns(ROOT))for(Column n:List.of(new Column(c.x()+1,c.z()),new Column(c.x(),c.z()+1)))
            if(patchColumns(ROOT).contains(n))expectedFaces.add(List.of(c,n));
        ck(expectedFaces.size()==544,"exact canonical registered unit-face footprint");
        int models=0;
        for(String line:Files.readAllLines(fixture,StandardCharsets.UTF_8)){
            var q=line.split("\t",-1);
            switch(q[0]){
                case "WIDE_H0" -> {
                    ck(q.length==6,"old wide row schema");
                    var c=col(q,1);var s=owner.sampleAt(c);
                    ck(wideColumns(ROOT).contains(c)&&wideSeen.add(c)&&s.prior().source().mode()==MacroGrid4.Mode.ALIGNED_EXACT,"old wide role");
                    bit(s.prior().macroY().orElseThrow(),Double.valueOf(q[3]),"old wide raw");
                    bit(s.bed().solidTopY().orElseThrow(),Double.valueOf(q[4]),"old wide H0");
                    ck(s.water().state()==WaterState.UNKNOWN&&q[5].equals("UNKNOWN_WATER"),"old wide water unknown");
                    System.out.println(line);
                }
                case "PATCH_H0" -> {
                    ck(q.length==8,"old patch row schema");
                    var c=col(q,1);var s=owner.sampleAt(c);
                    ck(patchColumns(ROOT).contains(c)&&patchSeen.add(c)&&s.prior().source().mode().name().equals(q[3]),"old patch coordinate/mode");
                    bit(s.prior().macroY().orElseThrow(),Double.valueOf(q[4]),"old patch raw");
                    bit(s.bed().solidTopY().orElseThrow(),Double.valueOf(q[6]),"old patch H0");
                    ck(s.status().name().equals(q[5])&&s.water().state().name().equals(q[7]),"old patch status/unknown water");
                    System.out.println(line);
                }
                case "PATCH_FACE" -> {
                    ck(q.length==8,"old face row schema");
                    var a=col(q,1);var b=col(q,3);
                    ck(expectedFaces.contains(List.of(a,b))&&faceSeen.add(List.of(a,b)),"old canonical face role");
                    var f=positiveFace(owner.revision(),owner.sampleAt(a),owner.sampleAt(b)).orElseThrow();
                    bit(f.continuousDepth(),Double.valueOf(q[5]),"old positive face depth");
                    ck(f.wholeDepth()==Integer.parseInt(q[6])&&f.widthWorldBlocks()==1&&q[7].equals("UNIT_GEOMETRY_ONLY"),"old unit geometry only");
                    System.out.println(line);
                }
                case "MODEL_ROOT" -> {
                    ck(q.length==16,"old model root row schema");
                    models++;
                    var r=root.revision();var w=r.profile().world();
                    var body=String.join("\t","MODEL_ROOT",w.identity(),Long.toString(w.seed()),w.dimension(),w.rules(),
                            Integer.toString(root.key().ix()),Integer.toString(root.key().iz()),r.producerVersion(),Long.toString(r.epoch()),
                            Integer.toString(root.headY()),hex(root.minWideDepth()),hex(root.minFaceDepth()),Integer.toString(root.minWholeFaceDepth()),
                            root.policy(),root.boundaryModel(),root.key().geologyVersion());
                    ck(body.equals(line),"old conditional root full identity");System.out.println(body);
                }
                case "POTENTIAL" -> {
                    ck(q.length==11,"old potential row schema");
                    if(!q[1].equals("actual-root-open"))break;
                    var c=col(q,2);var v=cells.get(c);
                    ck(v!=null&&cellSeen.add(c),"historical actual-open potential role");
                    var body=String.join("\t","POTENTIAL","actual-root-open",Integer.toString(c.x()),Integer.toString(c.z()),
                        v.state().name(),v.extent().name(),v.root().map(k->k.ix()+":"+k.iz()).orElse("NA"),
                        v.towardRoot().map(k->k.x()+":"+k.z()).orElse("NA"),hex(v.predecessorFaceContinuousDepth()),
                        v.predecessorFaceWholeDepth().isPresent()?Integer.toString(v.predecessorFaceWholeDepth().getAsInt()):"NA","NO_WATER");
                    ck(body.equals(line),"old open potential full geometry");System.out.println(body);
                }
                default -> {} // Other cases retain their separate historical gate.
            }
        }
        ck(wideSeen.equals(wideColumns(ROOT))&&patchSeen.equals(patchColumns(ROOT))
                &&cellSeen.equals(patchSeen)&&faceSeen.equals(expectedFaces)&&models==1,"exact original root fixture coverage");
        System.out.printf("ROOT_REPLAY\t%d\t%d\t%d\t%d\t%d\tOPEN_UNKNOWN\tNO_ACTUAL_WATER%n",wideSeen.size(),patchSeen.size(),
                union(wideSeen,patchSeen).size(),faceSeen.size(),cellSeen.size());
    }
    private GoldMarineWindFunnelProbe.Replay verifyWind(AirReferenceScope owner,Path fixture,Path overlap) throws Exception {
        var bytes=new ByteArrayOutputStream();
        GoldMarineWindFunnelProbe.Replay replay;
        try(var out=new PrintStream(bytes,true,StandardCharsets.UTF_8)){
            replay=GoldMarineWindFunnelProbe.replayOwned(owner,overlap,out);
        }
        var actual=bytes.toString(StandardCharsets.UTF_8).lines().toList();
        var expected=Files.readAllLines(fixture,StandardCharsets.UTF_8);
        // Check count differs because this path uses the shared owner instead
        // of Gold's independent fresh producer; every emitted datum is exact.
        ck(actual.size()==expected.size()&&actual.getLast().startsWith("PASS_RESEARCH_DIRECTIONS_ONLY\tchecks=")
                &&expected.getLast().startsWith("PASS_RESEARCH_DIRECTIONS_ONLY\tchecks="),"old wind fixture exact row count/status");
        ck(actual.subList(0,actual.size()-1).equals(expected.subList(0,expected.size()-1)),"old complete wind H0/PLANET/ROSSBY/receipts/66 directions bit replay");
        ck(replay.planets().size()==381&&replay.rossby().size()==59&&replay.winds().size()==66,"old wind result exact role counts");
        for(String line:actual)System.out.println(line);
        System.out.printf("WIND_REPLAY\t%d\t381\t59\t66\tFULL_FROZEN_DATA_ROWS%n",actual.size()-1);
        return replay;
    }
    private Map<K,InitialSurfaceH0.Sample> local(AirReferenceScope owner,K t){
        var samples=new HashMap<K,InitialSurfaceH0.Sample>();
        for(K k:localKeys(t))samples.put(k,owner.sampleAt(localColumn(k)));
        return Map.copyOf(samples);
    }
    private void site(AirReferenceScope owner,K t,GoldMarineWindFunnelProbe.Replay wind){
        var values=local(owner,t);
        var reader=localReader(owner,MAP.revision(),t,values);
        for(K k:ordered(values.keySet())){
            Column c=localColumn(k);var s=values.get(k);double raw=s.prior().macroY().orElseThrow();
            double h=reader.cell256(k.x(),k.z()).orElseThrow();
            bit(TectonicContext.modelCoordinate(c.x()),k.x()*256.0+128,"local model x");
            bit(TectonicContext.modelCoordinate(c.z()),k.z()*256.0+128,"local model z");
            bit(BudgetA2Consumer.land(raw),BudgetA2Consumer.land(h),"same local geometric land law");
            ck(s.status()==InitialSurfaceH0.Status.RESOLVED_H0&&s.water().state()==WaterState.UNKNOWN,"real local H0 only");
            if(REUSED.contains(c))ck(wideColumns(ROOT).contains(c)&&s==owner.sampleAt(c)&&BudgetA2Consumer.land(h)==0,
                    "same previously registered wide H0 object, not water");
            System.out.printf("LOCAL_H0_256\t%d\t%d\t%d\t%d\t%d\t%d\t%s\t%s\t%s\t%s\t%s%n",
                    t.x(),t.z(),k.x(),k.z(),c.x(),c.z(),s.prior().source().mode(),hex(raw),hex(h),s.water().state(),REUSED.contains(c)?"REUSED_WIDE":"NEW");
        }
        var g=geometry(t,reader,wind).orElseThrow();var co=g.coast();
        for(K p:ordered(g.localLand().keySet()))System.out.printf("LOCAL_LAND_FRAC512\t%d\t%d\t%d\t%d\t%s%n",
                t.x(),t.z(),p.x(),p.z(),hex(g.localLand().get(p)));
        var center=owner.sampleAt(parentColumn(t));
        ck(center.water().state()==WaterState.UNKNOWN,"center is initial geometry, not actual air/water surface");
        double h=center.bed().solidTopY().orElseThrow();
        double lo=t.x()==81?.27912611439056517:.04490075636399846,
               hi=t.x()==81?.5813767222399643:.17638153064514328;
        ck(co.cont()>=lo-1e-14&&co.cont()<=hi+1e-14,"actual continentality within preregistered bounded interval");
        ck(co.landHere()>=0&&co.landHere()<=1&&co.near()>=0&&co.near()<=1&&Math.abs(co.mxg())<=.5&&Math.abs(co.mzg())<=.5
                &&Math.abs(co.wCoast())<=1&&Double.isFinite(g.smoothed()),"finite geometry-only proxies");
        ck(wind.winds().containsKey(t.x()+":"+t.z()+":1")&&wind.winds().containsKey(t.x()+":"+t.z()+":-1"),"both old normalized seasonal directions present");
        System.out.printf("LOCAL_GEOMETRY\t%d\t%d\t%s\t%s\t%s\t%s\t%s\t%s\t%s\t%s\t%s\t%s\tUNKNOWN_COAST_DT\tUNKNOWN_FOEHN\tUNKNOWN_SURFACE\tUNKNOWN_AIR_T\tUNKNOWN_AIR_P\tUNKNOWN_HUMIDITY\tUNKNOWN_RAIN\tUNKNOWN_WATER%n",
                t.x(),t.z(),hex(h),hex(g.smoothed()),hex(co.landHere()),hex(co.near()),hex(co.landSmooth()),hex(co.cont()),hex(co.mxg()),hex(co.mzg()),hex(co.wCoast()),hex(wind.rossby().get(t)));
        for(K missing:ordered(values.keySet())){
            var sparse=new HashMap<>(values);var lost=sparse.remove(missing);
            ck(lost!=null,"actual missing-leaf negative control");
            var badReader=localReader(owner,MAP.revision(),t,sparse);
            K p=new K(Math.floorDiv(missing.x(),2),Math.floorDiv(missing.z(),2));
            ck(badReader.cell256(missing.x(),missing.z()).isEmpty()&&badReader.landFrac512(p.x(),p.z()).isEmpty()
                &&geometry(t,badReader,wind).isEmpty(),"missing leaf not normalized/coarse-filled");
            if(p.equals(t))ck(badReader.smoothedHeight(t.x()*512.0+256,t.z()*512.0+256).isEmpty(),"central missing leaf propagates to smooth height");
            System.out.printf("MISSING_LOCAL\t%d\t%d\t%d\t%d\tUNKNOWN_GEOMETRY%n",t.x(),t.z(),missing.x(),missing.z());
        }
        var keys=ordered(values.keySet());K first=keys.getFirst(),second=keys.get(1);
        bad(()->localReader(owner,MAP.revision(),t,Map.of(first,values.get(second))),"wrong-local-coordinate","wrong local absolute coordinate");
        bad(()->localReader(owner,MAP.revision(),t,Map.of(first,center)),"coarse-parent-substitution","wrong local absolute coordinate");
        bad(()->localReader(owner,MAP.revision(),t,Map.of(new K(12345,12345),values.get(first))),"wrong-role","wrong local role/footprint");
        bad(()->reader.cell256(12345,12345),"wrong-256-query","unregistered local 256 role");
        bad(()->localReader(owner,MAP.revision(),new K(123,123),values),"wrong-target","unregistered local target");
        var r=MAP.revision();
        var later=new CandidateRevision(PROFILE,r.producerVersion(),1);
        var producer=new CandidateRevision(PROFILE,"different-producer",r.epoch());
        var foreign=new CandidateRevision(new VerticalProfile(new WorldKey("foreign",WORLD.seed(),WORLD.dimension(),WORLD.rules()),
                PROFILE.version(),-64,320,63),r.producerVersion(),r.epoch());
        var otherSeed=new CandidateRevision(new VerticalProfile(new WorldKey(WORLD.identity(),42L,WORLD.dimension(),WORLD.rules()),
                PROFILE.version(),-64,320,63),r.producerVersion(),r.epoch());
        for(var pair:List.of(Map.entry("wrong-epoch",later),Map.entry("wrong-producer",producer),
                Map.entry("wrong-world",foreign),Map.entry("wrong-seed",otherSeed)))
            bad(()->localReader(owner,pair.getValue(),t,values),pair.getKey(),"wrong local scope revision/world");
    }
    private void run(Path references,Path overlap,boolean reverse) throws Exception {
        var rootColumns=union(wideColumns(ROOT),patchColumns(ROOT));
        var windColumns=GoldMarineWindFunnelProbe.plannedColumns();
        var priorColumns=union(rootColumns,windColumns);
        var localColumns=new HashSet<Column>();
        for(K t:TARGETS)for(K k:localKeys(t))ck(localColumns.add(localColumn(k)),"unique local role");
        var all=union(priorColumns,localColumns);
        ck(rootColumns.size()==337&&windColumns.size()==321&&intersect(rootColumns,windColumns).equals(Set.of(ROOT.column()))
                &&priorColumns.size()==657&&localColumns.size()==40&&intersect(priorColumns,localColumns).equals(REUSED)
                &&wideColumns(ROOT).containsAll(REUSED)&&all.size()==694,"exact fixed coverage, only 37 new spatial source positions");
        var ordered=new ArrayList<>(all);ordered.sort(COLUMN_ORDER);if(reverse)Collections.reverse(ordered);
        var owner=AirReferenceScope.sample(MAP,ordered);
        ck(owner.revision().equals(MAP.revision())&&owner.columns().equals(all),"single actual complete source owner");
        for(Column c:all){
            var s=owner.sampleAt(c);
            ck(s==owner.sampleAt(c)&&s.bed().revision().equals(owner.revision())&&s.prior().source().world().equals(WORLD)
                    &&s.water().state()==WaterState.UNKNOWN&&s.water().waterHeadY().isEmpty(),"one correctly owned stable H0 sample");
        }
        System.out.println("LOCAL_SOURCE_COUNTS\t337\t321\t1\t657\t40\t3\t37\t694\tH0_ONLY");
        verifyRoot(owner,references.resolve("root.tsv"));
        var wind=verifyWind(owner,references.resolve("wind.tsv"),overlap);
        for(K t:TARGETS)site(owner,t,wind);
        K target=TARGETS.getFirst(),first=ordered(localKeys(target)).getFirst();Column c=localColumn(first);
        // A separate actual sampling of the same existing coordinate is an
        // explicit fault-injection control, not a new spatial support point.
        var foreign=AirReferenceScope.sample(MAP,List.of(c));
        bad(()->localReader(owner,MAP.revision(),target,Map.of(first,foreign.sampleAt(c))),"same-revision-foreign-owner","foreign local sample owner");
        bad(()->AirReferenceScope.sample(MAP,List.of(c,c)),"duplicate-scope-column","duplicate");
        bad(()->AirReferenceScope.sample(MAP,Collections.nCopies(TectonicContext.MAX_BATCH+1,c)),"over-budget-scope","over-budget");
        System.out.printf("PASS_LOCAL_TERRAIN_SUPPORT_ONLY\tchecks=%d\trejected=%d\tmissing=40\tnewSpatial=37\towned=694\tACTUAL_T_P_WATER_UNKNOWN%n",checks,rejects);
    }
    public static void main(String[] args) throws Exception {
        if(args.length!=3||!(args[2].equals("forward")||args[2].equals("reverse")))
            throw new IllegalArgumentException("reference-directory overlap.tsv forward|reverse");
        new LocalTerrainSupportActualGate().run(Path.of(args[0]),Path.of(args[1]),args[2].equals("reverse"));
    }
}

package tw.hydro;

import java.io.*;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.MessageDigest;
import java.lang.management.ManagementFactory;
import java.util.*;
import tw.core.WorldKey;
import tw.surface.InitialSurfaceH0;
import static tw.surface.SurfaceContract.*;
import static tw.hydro.SurfaceDrainage.*;
import static tw.hydro.BasinStorage.*;

/** Independent single-basin counterexamples and one fixed genuine H0
 * fine grid. Trials are explicitly assumed, not actual climate/water. */
public final class BasinStorageGate {
    private static final CandidateRevision CONTROL=new CandidateRevision(new VerticalProfile(new WorldKey("S2b1-controlled-fixtures",0,"synthetic","unit-volume-assumption"),"controlled-datum",-64,320,63),"controlled-bed-v1",0);
    private static final String OLD_H0="ef5d8c9840eb1bdf06a0b8fb821153eb4be58afae17cfd4d6061c2cf28dbe650", FINE="0a6e7a94c51c1a9910f5e0749d16321cae760349b30f4a7ce24be63461bc77d4";
    private static int rejected,geometryCases,trialCases;private static long checks;
    private static void ck(boolean ok,String reason){if(!ok)throw new AssertionError(reason);checks++;}
    private static void reject(Runnable r,String reason){try{r.run();throw new AssertionError("accepted "+reason);}catch(IllegalArgumentException e){rejected++;checks++;}}
    private static void bit(double a,double b,String why){ck(Double.doubleToRawLongBits(a)==Double.doubleToRawLongBits(b),why);}
    private static BigDecimal ex(double x){return x==0?BigDecimal.ZERO:new BigDecimal(x);}
    private static void decimal(BigDecimal a,BigDecimal b,String why){ck(a.compareTo(b)==0,why+" "+a+" != "+b);}
    private static String d(BigDecimal x){return x.signum()==0?"0":x.stripTrailingZeros().toEngineeringString();}
    private static String d(Optional<BigDecimal> x){return x.isPresent()?d(x.orElseThrow()):"NA";}
    private static String h(double x){return Double.toHexString(x);}
    private static String h(OptionalDouble x){return x.isPresent()?h(x.orElseThrow()):"NA";}
    private static String sha(Path p)throws Exception{return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(Files.readAllBytes(p)));}
    private static void line(BufferedWriter out,String... fields)throws IOException{out.write(String.join("\t",fields));out.newLine();}
    private static BufferedWriter file(Path out,String n,String header)throws IOException{var w=Files.newBufferedWriter(out.resolve(n),StandardCharsets.UTF_8,StandardOpenOption.CREATE_NEW);w.write(header);w.newLine();return w;}
    private record FaceKey(Column c,Face f){}
    private record Condition(BoundaryKind kind,OptionalDouble y){}
    private static Condition closed(){return new Condition(BoundaryKind.DECLARED_CLOSED,OptionalDouble.empty());}
    private static Condition open(){return new Condition(BoundaryKind.OPEN_UNKNOWN,OptionalDouble.empty());}
    private static Condition outlet(double y){return new Condition(BoundaryKind.DECLARED_OUTLET,OptionalDouble.of(y));}
    private static List<Boundary> faces(CandidateRevision r,Grid g,Condition fallback,Map<FaceKey,Condition> overrides){
        var v=new ArrayList<Boundary>();int x1=g.x0()+(g.width()-1)*g.pitch(),z1=g.z0()+(g.height()-1)*g.pitch();for(int i=0;i<g.size();i++){var c=g.column(i);for(Face face:Face.values()){
            boolean edge=switch(face){case NORTH->c.z()==g.z0();case EAST->c.x()==x1;case SOUTH->c.z()==z1;case WEST->c.x()==g.x0();};if(edge){var a=overrides.getOrDefault(new FaceKey(c,face),fallback);v.add(new Boundary(r,c,g.pitch(),face,a.kind(),a.y()));}
        }}ck(v.size()==g.boundaryFaces(),"all explicit cardinal faces");return v;
    }
    private static List<BedCandidate> beds(CandidateRevision r,Grid g,double[] heights){ck(heights.length==g.size(),"controlled extent");var b=new ArrayList<BedCandidate>();for(int i=0;i<g.size();i++)b.add(new BedCandidate(r,g.column(i),Double.isNaN(heights[i])?OptionalDouble.empty():OptionalDouble.of(heights[i])));return b;}
    private static List<Area> areas(CandidateRevision r,Grid g,double[] values){ck(values.length==g.size(),"controlled areas extent");var a=new ArrayList<Area>();for(int i=0;i<g.size();i++)a.add(new Area(r,g.column(i),values[i]));return a;}
    private static double[] units(Grid g){double[] a=new double[g.size()];Arrays.fill(a,1);return a;}
    private static Optional<DeclaredSpill> spill(Grid g,int i,Face f,double u){return Optional.of(new DeclaredSpill(CONTROL,g.column(i),g.pitch(),f,u));}
    private record Fixture(Result surface,List<Area> areas,Assessment basin){}
    private static Fixture assumed(Grid g,double[] h,double[] a,double u,int sink,Map<FaceKey,Condition> exterior,Optional<DeclaredSpill> s){
        var bed=beds(CONTROL,g,h);var boundary=faces(CONTROL,g,closed(),exterior);var result=SurfaceDrainage.analyze(CONTROL,g,bed,boundary);var areas=areas(CONTROL,g,a);var b=BasinStorage.assume(result,g.column(sink),u,areas,s);
        var reversed=new ArrayList<>(areas);Collections.reverse(reversed);var revBeds=new ArrayList<>(bed);Collections.reverse(revBeds);var revFaces=new ArrayList<>(boundary);Collections.reverse(revFaces);
        var check=BasinStorage.assume(SurfaceDrainage.analyze(CONTROL,g,revBeds,revFaces),g.column(sink),u,reversed,s);ck(b.status()==check.status()&&b.diagnostic().equals(check.diagnostic())&&b.conditionalCapacityWorld3().equals(check.conditionalCapacityWorld3()),"geometry independent of bed, face and area order");
        return new Fixture(result,areas,b);
    }
    private static Fixture observed(Grid g,double[] h,double u,int anchor){var r=SurfaceDrainage.analyze(CONTROL,g,beds(CONTROL,g,h),faces(CONTROL,g,open(),Map.of()));return new Fixture(r,areas(CONTROL,g,units(g)),BasinStorage.observe(r,g.column(anchor),u));}
    private static BigDecimal independentVolume(Fixture f,BigDecimal head){BigDecimal result=BigDecimal.ZERO;for(int i=0;i<f.surface().grid().size();i++){var b=f.surface().nodes().get(i).bed().solidTopY();if(b.isPresent()&&head.compareTo(ex(b.orElseThrow()))>0)result=result.add(ex(f.areas().get(i).worldBlockArea()).multiply(head.subtract(ex(b.orElseThrow()))));}return result;}
    private static void diagnosticRow(BufferedWriter out,String evidence,String label,Assessment a,String water)throws IOException{
        var dd=a.diagnostic().orElse(null);var sink=dd==null?null:dd.sampledMinimum();
        line(out,evidence,label,a.scope().name(),a.status().name(),a.revision().profile().world().identity(),Long.toString(a.revision().profile().world().seed()),a.revision().profile().world().dimension(),a.revision().profile().world().rules(),a.revision().profile().version(),a.revision().producerVersion(),Long.toString(a.revision().epoch()),BasinStorage.VERSION,Integer.toString(a.grid().pitch()),Integer.toString(a.grid().x0()),Integer.toString(a.grid().z0()),Integer.toString(a.grid().width()),Integer.toString(a.grid().height()),Integer.toString(a.anchor().x()),Integer.toString(a.anchor().z()),h(a.testCeilingY()),sink==null?"NA":Integer.toString(sink.x()),sink==null?"NA":Integer.toString(sink.z()),dd==null?"NA":h(dd.minimumBedY()),dd==null?"NA":Integer.toString(dd.allBelow()),dd==null?"NA":Integer.toString(dd.componentBelow4()),dd==null?"NA":Integer.toString(dd.componentBelow8()),dd==null?"NA":Integer.toString(dd.outsideLow()),dd==null?"NA":Integer.toString(dd.otherLowAtLevel()),dd==null?"NA":Integer.toString(dd.weakDescentReach()),dd==null?"NA":Integer.toString(dd.openFacesAtOrBelow()),dd==null?"NA":h(dd.ringMinimumY()),dd==null?"NA":Boolean.toString(dd.componentTouchesSampleEdge()),d(a.conditionalCapacityWorld3()),a.declaredTrialSpill().isPresent()?"DECLARED_TEST_ONLY":"NONE",water);
    }
    private static void checkGeometry(BufferedWriter out,String label,Fixture f,GeometryStatus expected,Double capacity)throws IOException{
        geometryCases++;var a=f.basin();ck(a.status()==expected,"geometry case "+label+" "+a.status());if(capacity==null)ck(a.conditionalCapacityWorld3().isEmpty(),"unsupported geometry no capacity");else{decimal(ex(capacity),a.conditionalCapacityWorld3().orElseThrow(),"independent capacity "+label);if(a.scope()==Scope.ASSUMED_TEST)decimal(independentVolume(f,ex(a.testCeilingY())),a.conditionalCapacityWorld3().orElseThrow(),"full declared simple geometry volume");}
        diagnosticRow(out,"CONTROLLED_GEOMETRY_ONLY",label,a,"NO_ACTUAL_WATER");
    }
    private static IntegratedVolumes v(String id,Double initial,Double in,Double loss){return new IntegratedVolumes(id,CONTROL,0,1,initial==null?OptionalDouble.empty():OptionalDouble.of(initial),in==null?OptionalDouble.empty():OptionalDouble.of(in),loss==null?OptionalDouble.empty():OptionalDouble.of(loss));}
    private static Trial trial(BufferedWriter out,Fixture f,IntegratedVolumes in,TrialStatus status,BigDecimal stored,BigDecimal overflow)throws IOException{
        trialCases++;var a=solveAssumed(f.basin(),in);ck(a.basin()==f.basin()&&a.input()==in&&a.status()==status,"trial status/lineage "+in.scenarioId()+" actual="+a.status());
        if(stored==null)ck(a.storedWorld3().isEmpty()&&a.overflowWorld3().isEmpty()&&a.conditionalHead().isEmpty(),"unsettled trial cannot state retained volume/overflow/head");else{
            decimal(a.storedWorld3().orElseThrow(),stored,"stored exact");decimal(a.overflowWorld3().orElseThrow(),overflow,"overflow exact");
            decimal(ex(in.initialStorageWorld3().orElseThrow()).add(ex(in.incomingWorld3().orElseThrow())),ex(in.lossWorld3().orElseThrow()).add(stored).add(overflow),"independent exact balance");
            if(stored.signum()==0)ck(a.conditionalHead().isEmpty(),"zero stored volume is empty without wet head");else{
                var head=a.conditionalHead().orElseThrow();var recalc=independentVolume(f,head.approximateY());decimal(recalc,head.volumeAtApproximationWorld3(),"independent candidate head volume reconstruction");
                decimal(recalc.subtract(stored).abs(),head.absoluteResidualWorld3(),"reported bound residual");ck(head.roundingBoundWorld3().signum()>=0&&head.absoluteResidualWorld3().compareTo(head.roundingBoundWorld3())<=0,"volume inversion error bounded");
                ck(head.approximateY().compareTo(ex(f.basin().diagnostic().orElseThrow().minimumBedY()))>=0&&head.approximateY().compareTo(ex(f.basin().testCeilingY()))<=0,"approximate head within geometry only");
                if(head.quality()==HeadQuality.EXACT_VOLUME_MATCH)decimal(BigDecimal.ZERO,head.absoluteResidualWorld3(),"exact head volume status");
            }
        }
        var head=a.conditionalHead().orElse(null);var s=f.basin().declaredTrialSpill().orElse(null);line(out,"ASSUMED_TEST_ONLY",in.scenarioId(),in.revision().profile().world().identity(),Long.toString(in.revision().epoch()),Long.toString(in.startStep()),Long.toString(in.endStep()),h(in.initialStorageWorld3()),h(in.incomingWorld3()),h(in.lossWorld3()),f.basin().status().name(),d(f.basin().conditionalCapacityWorld3()),a.status().name(),d(a.availableWorld3()),d(a.storedWorld3()),d(a.overflowWorld3()),head==null?"NA":d(head.approximateY()),head==null?"NA":d(head.volumeAtApproximationWorld3()),head==null?"NA":d(head.absoluteResidualWorld3()),head==null?"NA":d(head.roundingBoundWorld3()),head==null?"NA":head.quality().name(),s==null?"NA":Integer.toString(s.column().x()),s==null?"NA":Integer.toString(s.column().z()),s==null?"NA":s.face().name(),s==null?"NA":h(s.sillY()),"NO_ACTUAL_WATER");return a;
    }
    private static void controls(BufferedWriter geo,BufferedWriter trials)throws Exception{
        // U=3 is explicitly the rim/unique assumed spill cell, distinct
        // from the three active storage cells. No S2a minimax becomes a sill.
        var g=new Grid(0,0,4,1,1);var h=new double[]{0,1,2,3};var exit=spill(g,3,Face.EAST,3);
        var f=assumed(g,h,units(g),3,0,Map.of(new FaceKey(g.column(3),Face.EAST),outlet(2)),exit);checkGeometry(geo,"single-rim-spill",f,GeometryStatus.ASSUMED_SPILL_CAPACITY,6.0);
        trial(trials,f,v("empty",0.0,0.0,0.0),TrialStatus.EMPTY_ASSUMED,BigDecimal.ZERO,BigDecimal.ZERO);
        var a=trial(trials,f,v("partial-2",0.0,2.0,0.0),TrialStatus.PARTIAL_ASSUMED,ex(2),BigDecimal.ZERO);decimal(ex(1.5),a.conditionalHead().orElseThrow().approximateY(),"simple known volume inverse expected 1.5");
        a=trial(trials,f,v("full-6",0.0,6.0,0.0),TrialStatus.FULL_ASSUMED,ex(6),BigDecimal.ZERO);decimal(ex(3),a.conditionalHead().orElseThrow().approximateY(),"full head exactly assumed rim");
        trial(trials,f,v("spill-7",0.0,7.0,0.0),TrialStatus.SPILLED_ASSUMED,ex(6),ex(1));
        trial(trials,f,v("integrated-1-plus-7-minus-1",1.0,7.0,1.0),TrialStatus.SPILLED_ASSUMED,ex(6),ex(1));
        trial(trials,f,v("unknown-initial",null,1.0,0.0),TrialStatus.UNKNOWN_INPUT,null,null);trial(trials,f,v("unknown-incoming",0.0,null,0.0),TrialStatus.UNKNOWN_INPUT,null,null);trial(trials,f,v("unknown-loss",0.0,1.0,null),TrialStatus.UNKNOWN_INPUT,null,null);
        trial(trials,f,v("bad-initial-capacity",7.0,0.0,2.0),TrialStatus.INITIAL_STORAGE_OUTSIDE_CAPACITY,null,null);
        var fc=assumed(g,h,units(g),3,0,Map.of(),Optional.empty());checkGeometry(geo,"same-closed-no-spill",fc,GeometryStatus.ASSUMED_CLOSED_CAPACITY,6.0);a=trial(trials,fc,v("closed-over-cap",0.0,7.0,0.0),TrialStatus.ABOVE_CLOSED_TEST_LEVEL,null,null);decimal(ex(7),a.availableWorld3().orElseThrow(),"closed excess unallocated, no fake spill");trial(trials,fc,v("closed-at-cap",0.0,6.0,0.0),TrialStatus.FULL_ASSUMED,ex(6),BigDecimal.ZERO);
        var varied=assumed(g,h,new double[]{1,2,4,1},3,0,Map.of(new FaceKey(g.column(3),Face.EAST),outlet(3)),exit);checkGeometry(geo,"unequal-assumed-areas",varied,GeometryStatus.ASSUMED_SPILL_CAPACITY,11.0);a=trial(trials,varied,v("varying-area-2",0.0,2.0,0.0),TrialStatus.PARTIAL_ASSUMED,ex(2),BigDecimal.ZERO);ck(a.conditionalHead().orElseThrow().quality()==HeadQuality.BOUNDED_APPROXIMATION,"nonterminating 4/3 inverse reports bound");
        var plateau=assumed(g,new double[]{0,0,1,3},units(g),3,0,Map.of(),Optional.empty());checkGeometry(geo,"connected-minimum-plateau",plateau,GeometryStatus.ASSUMED_CLOSED_CAPACITY,8.0);trial(trials,plateau,v("flat-low-1",0.0,1.0,0.0),TrialStatus.PARTIAL_ASSUMED,ex(1),BigDecimal.ZERO);
        var one=new Grid(0,0,2,1,1);var f1=assumed(one,new double[]{0,1},units(one),1,0,Map.of(new FaceKey(one.column(1),Face.EAST),outlet(1)),spill(one,1,Face.EAST,1));checkGeometry(geo,"one-volume-rim",f1,GeometryStatus.ASSUMED_SPILL_CAPACITY,1.0);
        trial(trials,f1,v("capacity-plus-smallest-binary64",1.0,Double.MIN_VALUE,0.0),TrialStatus.SPILLED_ASSUMED,ex(1),ex(Double.MIN_VALUE));
        a=trial(trials,f1,v("capacity-minus-smallest-binary64",1.0,0.0,Double.MIN_VALUE),TrialStatus.PARTIAL_ASSUMED,ex(1).subtract(ex(Double.MIN_VALUE)),BigDecimal.ZERO);ck(a.conditionalHead().orElseThrow().quality()==HeadQuality.SEGMENT_ENDPOINT_ROUNDED,"near full exact volume below C despite approximate head rounds to rim");
        var huge=assumed(one,new double[]{0,2},new double[]{Double.MAX_VALUE,1},2,0,Map.of(new FaceKey(one.column(1),Face.EAST),outlet(2)),spill(one,1,Face.EAST,2));geometryCases++;ck(huge.basin().status()==GeometryStatus.ASSUMED_SPILL_CAPACITY,"finite binary64 huge area accepted without decimal explosion");decimal(ex(Double.MAX_VALUE).multiply(ex(2)),huge.basin().conditionalCapacityWorld3().orElseThrow(),"capacity may exceed binary64 without overflow");diagnosticRow(geo,"CONTROLLED_GEOMETRY_ONLY","huge-area",huge.basin(),"NO_ACTUAL_WATER");trial(trials,huge,v("huge-exact-2max",Double.MAX_VALUE,Double.MAX_VALUE,0.0),TrialStatus.FULL_ASSUMED,ex(Double.MAX_VALUE).multiply(ex(2)),BigDecimal.ZERO);
        var endpoint=assumed(one,new double[]{1,2},new double[]{Double.MAX_VALUE,1},2,0,Map.of(),Optional.empty());checkGeometry(geo,"endpoint-rounding-area",endpoint,GeometryStatus.ASSUMED_CLOSED_CAPACITY,Double.MAX_VALUE);
        a=trial(trials,endpoint,v("positive-volume-head-rounds-to-bed",0.0,Double.MIN_VALUE,0.0),TrialStatus.PARTIAL_ASSUMED,ex(Double.MIN_VALUE),BigDecimal.ZERO);ck(a.conditionalHead().orElseThrow().quality()==HeadQuality.SEGMENT_ENDPOINT_ROUNDED&&a.conditionalHead().orElseThrow().approximateY().compareTo(ex(1))==0,"tiny positive stock cannot become actual wet head");
        var tiny=assumed(one,new double[]{0,1},new double[]{Double.MIN_VALUE,1},1,0,Map.of(new FaceKey(one.column(1),Face.EAST),outlet(1)),spill(one,1,Face.EAST,1));checkGeometry(geo,"minimum-positive-area",tiny,GeometryStatus.ASSUMED_SPILL_CAPACITY,Double.MIN_VALUE);trial(trials,tiny,v("smallest-area-full",0.0,Double.MIN_VALUE,0.0),TrialStatus.FULL_ASSUMED,ex(Double.MIN_VALUE),BigDecimal.ZERO);
        // Disconnected and nested pits: no pooling based only on height.
        var nested=assumed(g,new double[]{0,2,1,3},units(g),3,0,Map.of(new FaceKey(g.column(3),Face.EAST),outlet(3)),exit);checkGeometry(geo,"nested-two-pits",nested,GeometryStatus.SECOND_SINK_OR_NESTED,null);trial(trials,nested,v("nested-unknown-capacity",0.0,1.0,0.0),TrialStatus.UNSUPPORTED_GEOMETRY,null,null);
        checkGeometry(geo,"disconnected-low-island",assumed(g,new double[]{0,4,1,3},units(g),3,0,Map.of(),Optional.empty()),GeometryStatus.DISCONNECTED_LOW_CELLS,null);
        checkGeometry(geo,"declared-sink-not-lowest",assumed(g,h,units(g),3,1,Map.of(),Optional.empty()),GeometryStatus.ASSUMED_SINK_NOT_MINIMUM,null);
        checkGeometry(geo,"anchor-not-below-ceiling",assumed(g,h,units(g),0,0,Map.of(),Optional.empty()),GeometryStatus.ANCHOR_NOT_BELOW_LEVEL,null);
        var shortG=new Grid(0,0,3,1,1);checkGeometry(geo,"spill-carrier-lower-than-sill",assumed(shortG,new double[]{0,1,2},units(shortG),3,0,Map.of(new FaceKey(shortG.column(2),Face.EAST),outlet(3)),spill(shortG,2,Face.EAST,3)),GeometryStatus.UNSUPPORTED_SPILL_DECLARATION,null);
        checkGeometry(geo,"spill-carrier-higher-than-sill",assumed(g,new double[]{0,1,2,4},units(g),3,0,Map.of(new FaceKey(g.column(3),Face.EAST),outlet(3)),exit),GeometryStatus.UNSUPPORTED_SPILL_DECLARATION,null);
        checkGeometry(geo,"outside-barrier-above-sill",assumed(g,h,units(g),3,0,Map.of(new FaceKey(g.column(3),Face.EAST),outlet(4)),exit),GeometryStatus.UNSUPPORTED_SPILL_DECLARATION,null);
        checkGeometry(geo,"outside-path-not-a-spill",assumed(g,h,units(g),3,0,Map.of(new FaceKey(g.column(3),Face.EAST),outlet(3)),Optional.empty()),GeometryStatus.UNSUPPORTED_SPILL_DECLARATION,null);
        checkGeometry(geo,"two-declared-outlet-faces-same-cell",assumed(g,h,units(g),3,0,Map.of(new FaceKey(g.column(3),Face.EAST),outlet(3),new FaceKey(g.column(3),Face.NORTH),outlet(3)),exit),GeometryStatus.UNSUPPORTED_SPILL_DECLARATION,null);
        var square=new Grid(0,0,2,2,1);var corner=assumed(square,new double[]{0,4,4,3},units(square),3,0,Map.of(new FaceKey(square.column(3),Face.EAST),outlet(3)),spill(square,3,Face.EAST,3));ck(corner.surface().nodes().getFirst().declaredEscapeY().orElseThrow()==3,"old S2a D8 can reach conditional rim at3");checkGeometry(geo,"diagonal-only-sill-D4-blocked",corner,GeometryStatus.UNSUPPORTED_SPILL_DECLARATION,null);
        var op=assumed(g,h,units(g),3,0,Map.of(new FaceKey(g.column(0),Face.WEST),open()),Optional.empty());checkGeometry(geo,"unknown-open-basin-boundary",op,GeometryStatus.OPEN_SURFACE_BOUNDARY,null);trial(trials,op,v("open-no-storage",0.0,1.0,0.0),TrialStatus.UNSUPPORTED_GEOMETRY,null,null);
        checkGeometry(geo,"unknown-bed-column",assumed(g,new double[]{0,1,Double.NaN,3},units(g),3,0,Map.of(),Optional.empty()),GeometryStatus.UNAVAILABLE_BED,null);
        checkGeometry(geo,"known-empty-column",assumed(g,new double[]{0,1,-64,3},units(g),3,0,Map.of(),Optional.empty()),GeometryStatus.UNAVAILABLE_BED,null);
        var ring=new Grid(-2,-1,5,3,1);var rh=new double[]{4,4,4,4,4,4,0,4,0,4,4,4,4,4,4};var observed=observed(ring,rh,2,6);checkGeometry(geo,"observed-enclosed-component-not-whole-domain",observed,GeometryStatus.CONDITIONAL_COMPONENT_CAPACITY,2.0);ck(observed.basin().diagnostic().orElseThrow().outsideLow()==1&&observed.basin().diagnostic().orElseThrow().componentBelow4()==1,"separated outside low area excluded from local observation");reject(()->solveAssumed(observed.basin(),v("no-actual-water",0.0,2.0,0.0)),"observed geometry not a water scenario");
        checkGeometry(geo,"observed-edge-open",observed(one,new double[]{0,1},2,0),GeometryStatus.OPEN_SURFACE_BOUNDARY,null);
        checkGeometry(geo,"observed-corner-low-merge",observed(square,new double[]{0,4,4,1},2,0),GeometryStatus.CORNER_OR_LEVEL_MERGE,null);
        // Invalid caller facts, not failure masking. Optional unknown stays separate.
        reject(()->solveAssumed(f.basin(),v("impossible-loss",0.0,1.0,2.0)),"loss exceeds known stock");reject(()->v("negative",-1.0,0.0,0.0),"negative exact input");reject(()->v("infinite",Double.POSITIVE_INFINITY,0.0,0.0),"nonfinite input");reject(()->v("",0.0,0.0,0.0),"explicit scenario identity required");reject(()->new IntegratedVolumes("bad-time",CONTROL,5,5,OptionalDouble.of(0),OptionalDouble.of(0),OptionalDouble.of(0)),"explicit nonempty interval");
        var foreign=new CandidateRevision(new VerticalProfile(new WorldKey("elsewhere",0,"synthetic","unit-volume-assumption"),"controlled-datum",-64,320,63),CONTROL.producerVersion(),0);var stale=new CandidateRevision(CONTROL.profile(),CONTROL.producerVersion(),1);
        reject(()->solveAssumed(f.basin(),new IntegratedVolumes("foreign",foreign,0,1,OptionalDouble.of(0),OptionalDouble.of(0),OptionalDouble.of(0))),"foreign volume revision");reject(()->solveAssumed(f.basin(),new IntegratedVolumes("stale",stale,0,1,OptionalDouble.of(0),OptionalDouble.of(0),OptionalDouble.of(0))),"stale volume revision");
        reject(()->BasinStorage.assume(f.surface(),g.column(0),3,areas(foreign,g,units(g)),exit),"foreign area scope");reject(()->BasinStorage.assume(f.surface(),g.column(0),3,areas(stale,g,units(g)),exit),"stale area scope");
        var dup=new ArrayList<>(f.areas());dup.set(0,dup.get(1));reject(()->BasinStorage.assume(f.surface(),g.column(0),3,dup,exit),"duplicate area");reject(()->BasinStorage.assume(f.surface(),g.column(0),3,dup.subList(1,dup.size()),exit),"missing area");
        var off=new ArrayList<>(f.areas());off.set(0,new Area(CONTROL,new Column(99,99),1));reject(()->BasinStorage.assume(f.surface(),g.column(0),3,off,exit),"area outside absolute grid");reject(()->new Area(CONTROL,g.column(0),0),"zero area");reject(()->new Area(CONTROL,g.column(0),Double.NaN),"nonfinite area");
        reject(()->BasinStorage.assume(f.surface(),g.column(0),3,f.areas(),Optional.of(new DeclaredSpill(stale,g.column(3),1,Face.EAST,3))),"stale spill revision");reject(()->BasinStorage.assume(f.surface(),g.column(0),3,f.areas(),Optional.of(new DeclaredSpill(CONTROL,g.column(3),1,Face.NORTH,3))),"different actual exterior declaration face");reject(()->BasinStorage.assume(f.surface(),g.column(0),3,f.areas(),Optional.of(new DeclaredSpill(CONTROL,g.column(3),1,Face.EAST,2))),"different explicit spill sill");
        reject(()->BasinStorage.observe(f.surface(),g.column(0),3),"observed geometry cannot use externally declared conditional walls/spill");reject(()->BasinStorage.observe(f.surface(),new Column(10,10),3),"off-grid anchor");reject(()->BasinStorage.observe(f.surface(),g.column(0),Double.NaN),"nonfinite test level");
        var coarse=new Grid(0,0,2,1,4);var coarseSurface=SurfaceDrainage.analyze(CONTROL,coarse,beds(CONTROL,coarse,new double[]{0,1}),faces(CONTROL,coarse,open(),Map.of()));reject(()->BasinStorage.observe(coarseSurface,coarse.column(0),2),"no coarse pitch-squared actual area");
        System.out.println("CONTROLLED_BASIN_PASS geometryCases="+geometryCases+" trials="+trialCases+" rejects="+rejected+"; all water volumes explicitly assumed, no actual head or flow");
    }
    private static void actual(Path oldPath,Path output,BufferedWriter diagnostic,BufferedWriter metrics)throws Exception{
        ck(sha(oldPath).equals(OLD_H0),"frozen original actual H0 input");var overlap=new HashMap<Column,String[]>();int priorRows=0;
        try(var in=Files.newBufferedReader(oldPath,StandardCharsets.UTF_8)){in.readLine();String s;while((s=in.readLine())!=null){priorRows++;var r=s.split("\t",-1);if(!r[3].equals("42"))continue;int x=Integer.parseInt(r[12]),z=Integer.parseInt(r[13]);if(x>=-9308&&x<=-9284&&z>=-6128&&z<=-6104){ck(overlap.put(new Column(x,z),r)==null,"fixed old overlap distinct");}}}
        ck(priorRows==22915&&overlap.size()==49,"old exact fixed physical overlap");
        var grid=new Grid(-9308,-6128,25,25,1);var m=new InitialSurfaceH0.Mapping(new VerticalProfile(new WorldKey("09-public-macro-map",42,"overworld","reference"),"S1a-test-overworld-v1",-64,320,63),0,160,64,304);var p=m.revision().profile();var cols=new ArrayList<Column>();for(int i=0;i<grid.size();i++)cols.add(grid.column(i));var mx=ManagementFactory.getThreadMXBean();long wall=System.nanoTime(),cpu=mx.getCurrentThreadCpuTime(),before=ManagementFactory.getMemoryMXBean().getHeapMemoryUsage().getUsed();
        var priors=samplePriors(p,cols);var all=new ArrayList<BedCandidate>();int matched=0;
        try(var out=Files.newBufferedWriter(output.resolve("actual-fine-h0.tsv"),StandardCharsets.UTF_8,StandardOpenOption.CREATE_NEW)){
            out.write("evidence\tidentity\tseed\tdimension\trules\tprofileVersion\tminBlockY\tmaxBlockYExclusive\tseaSurfacePlaneY\tproducerVersion\tepoch\tx\tz\tpitch\tmacroMode\tmacroY\th0Status\th0Y\twholeTopBlock\twater\n");
            for(int i=0;i<cols.size();i++){var c=cols.get(i);var prior=priors.get(i);var s=InitialSurfaceH0.generate(m,m.revision(),c,prior);var b=discretize(m.revision(),c,s.bed(),s.water());ck(s.status()==InitialSurfaceH0.Status.RESOLVED_H0&&s.water().state()==WaterState.UNKNOWN&&s.water().waterHeadY().isEmpty()&&b.isPresent()&&b.orElseThrow().waterBlockCount().isEmpty(),"actual fine original bed and unresolved water");
                if(overlap.containsKey(c)){var f=overlap.get(c);ck(f[2].equals(p.world().identity())&&f[4].equals(p.world().dimension())&&f[5].equals(p.world().rules())&&f[6].equals(p.version())&&f[10].equals(m.revision().producerVersion())&&f[11].equals("0")&&f[17].equals(prior.source().mode().name()),"old overlap complete scope and mode");bit(Double.parseDouble(f[19]),prior.macroY().orElseThrow(),"old coarse public sample prior exact");bit(Double.parseDouble(f[22]),s.bed().solidTopY().orElseThrow(),"old coarse actual H0 overlap exact");ck(Integer.parseInt(f[24])==b.orElseThrow().highestSolidBlockY().orElseThrow(),"old overlap integer");matched++;}
                all.add(s.bed());line(out,"ACTUAL_FINE_H0_RESEARCH_ONLY",p.world().identity(),Long.toString(p.world().seed()),p.world().dimension(),p.world().rules(),p.version(),"-64","320","63",m.revision().producerVersion(),"0",Integer.toString(c.x()),Integer.toString(c.z()),"1",prior.source().mode().name(),h(prior.macroY()),s.status().name(),h(s.bed().solidTopY()),b.isPresent()&&b.orElseThrow().highestSolidBlockY().isPresent()?Integer.toString(b.orElseThrow().highestSolidBlockY().orElseThrow()):"NA",s.water().state().name());
            }
        }
        ck(matched==49&&all.size()-matched==576&&sha(output.resolve("actual-fine-h0.tsv")).equals(FINE),"precommitted genuine fine input and unchanged old points");var surface=SurfaceDrainage.analyze(m.revision(),grid,all,faces(m.revision(),grid,open(),Map.of()));
        double[] fixed={133.10839161263326,134.56350930589343,136.01862699915364,137.18272115376178};int[] total={20,41,84,143},count={16,28,47,70},weak={16,28,46,69};Column anchor=new Column(-9296,-6116);
        for(int i=0;i<fixed.length;i++){var r=BasinStorage.observe(surface,anchor,fixed[i]);var dd=r.diagnostic().orElseThrow();ck(dd.allBelow()==total[i]&&dd.componentBelow4()==count[i]&&dd.componentBelow8()==count[i]&&dd.weakDescentReach()==weak[i]&&dd.outsideLow()==total[i]-count[i]&&dd.otherLowAtLevel()==0&&dd.openFacesAtOrBelow()==0&&dd.ringMinimumY().orElseThrow()>fixed[i]&&!dd.componentTouchesSampleEdge(),"actual fine observed closure and true single-component weak descent evidence");
            ck(dd.sampledMinimum().equals(new Column(-9297,-6114)),"finer local minimum not pinned to old coarse center");bit(130.6054207019047,dd.minimumBedY(),"actual fine minimum");
            if(i<2){ck(r.status()==GeometryStatus.CONDITIONAL_COMPONENT_CAPACITY&&r.conditionalCapacityWorld3().isPresent(),"only locally sampled supported component geometry");double expected=i==0?20.433717076475432:53.044540652341624;ck(Math.abs(r.conditionalCapacityWorld3().orElseThrow().doubleValue()-expected)<1e-11,"independent fine unit-area conditional capacity");}
            else ck(r.status()==GeometryStatus.SECOND_SINK_OR_NESTED&&r.conditionalCapacityWorld3().isEmpty(),"emergent second sink forbids simple basin capacity");
            ck(r.declaredTrialSpill().isEmpty()&&r.scope()==Scope.OBSERVED_RESEARCH_COMPONENT,"real geometry only; no assumed spill");diagnosticRow(diagnostic,"ACTUAL_FINE_H0_DIAGNOSTIC_ONLY","fixed-old-coarse-head-"+i,r,"UNKNOWN");
            System.out.println("REAL_DIAGNOSTIC level="+h(fixed[i])+" below="+dd.allBelow()+" target="+dd.componentBelow4()+" weak="+dd.weakDescentReach()+" outside="+dd.outsideLow()+" status="+r.status()+" capacity="+d(r.conditionalCapacityWorld3())+" actualWater=UNKNOWN");
        }
        line(metrics,"actual-fixed-25x25",Integer.toString(cols.size()),Long.toString(System.nanoTime()-wall),Long.toString(mx.getCurrentThreadCpuTime()-cpu),Long.toString(before),Long.toString(ManagementFactory.getMemoryMXBean().getHeapMemoryUsage().getUsed()));
    }
    public static void main(String[] args)throws Exception{
        if(args.length!=2)throw new IllegalArgumentException("usage: frozen-S1b1-actual.tsv new-output-directory");var output=Path.of(args[1]);Files.createDirectory(output);
        String dh="evidence\tcase\tscope\tstatus\tidentity\tseed\tdimension\trules\tprofileVersion\tbedProducerVersion\tbedEpoch\tstorageVersion\tpitch\tx0\tz0\twidth\theight\tanchorX\tanchorZ\tconditionalTestCeilingY\tsampledMinimumX\tsampledMinimumZ\tsampledMinimumY\tallBelow\tcomponentBelow4\tcomponentBelow8\toutsideLow\totherLowAtLevel\tweakDescentReach\topenFacesAtOrBelow\tringMinimumY\tcomponentTouchesSampleEdge\tconditionalCapacityWorld3\ttrialSpill\twater";
        try(var geo=file(output,"controlled-geometry.tsv",dh);var volume=file(output,"assumed-volume-trials.tsv","evidence\tscenario\tidentity\tbedEpoch\tstartStep\tendStep\tinitialWorld3Hex\tincomingWorld3Hex\tlossWorld3Hex\tgeometryStatus\tcapacityWorld3\ttrialStatus\tavailableWorld3\tstoredWorld3\toverflowWorld3\tapproximateConditionalHeadY\tvolumeAtApproximationWorld3\tabsoluteResidualWorld3\troundingBoundWorld3\theadQuality\tdeclaredSpillX\tdeclaredSpillZ\tdeclaredSpillFace\tdeclaredSillY\twater");var actual=file(output,"actual-conditional-geometry.tsv",dh);var metrics=file(output,"resource-observations.tsv","stage\tactualPriorCalls\twallNs\tcurrentThreadCpuNs\theapUsedBeforeBytes\theapUsedAfterBytes")){
            controls(geo,volume);actual(Path.of(args[0]),output,actual,metrics);
        }
        System.out.println("S2B1_BASIN_PASS actual=625 overlapped=49 new=576 geometryCases="+geometryCases+" assumedTrials="+trialCases+" checks="+checks+" rejected="+rejected+" realCapacityDiagnostics=2 unsupportedNested=2 actualWater=UNKNOWN; no actual spill or modified bed");
        for(String n:List.of("actual-fine-h0.tsv","actual-conditional-geometry.tsv","controlled-geometry.tsv","assumed-volume-trials.tsv"))System.out.println("EVIDENCE "+n+" "+sha(output.resolve(n)));
    }
}

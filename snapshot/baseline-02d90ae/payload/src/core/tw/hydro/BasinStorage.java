package tw.hydro;

import java.math.BigDecimal;
import java.math.MathContext;
import java.util.*;
import static tw.surface.SurfaceContract.*;
import static tw.hydro.SurfaceDrainage.*;

/** S2b1 bounded single-basin research geometry and assumed integrated
 * volume balance. Uses the original S2a continuous bed unchanged. Does not
 * infer rainfall, seepage, ocean connection, physical spill, final water
 * head, erosion or actual WaterCandidate. Only unit-pitch grids supported. */
public final class BasinStorage {
    public static final String VERSION="s2b1-single-basin-conditional-volume-v1";
    private static final int[][] CARDINAL={{-1,0},{1,0},{0,-1},{0,1}}, EIGHT={{-1,-1},{0,-1},{1,-1},{-1,0},{1,0},{-1,1},{0,1},{1,1}};
    private static final BigDecimal ZERO=BigDecimal.ZERO;
    private BasinStorage(){}
    private static void require(boolean ok,String why){if(!ok)throw new IllegalArgumentException(why);}
    private static BigDecimal exact(double v){return v==0.0?ZERO:new BigDecimal(v);}
    public enum Scope { OBSERVED_RESEARCH_COMPONENT, ASSUMED_TEST }
    public enum GeometryStatus {
        CONDITIONAL_COMPONENT_CAPACITY, ASSUMED_CLOSED_CAPACITY, ASSUMED_SPILL_CAPACITY,
        UNAVAILABLE_BED, ANCHOR_NOT_BELOW_LEVEL, ASSUMED_SINK_NOT_MINIMUM,
        DISCONNECTED_LOW_CELLS, CORNER_OR_LEVEL_MERGE, OPEN_SURFACE_BOUNDARY,
        INCOMPLETE_HIGH_RING, SECOND_SINK_OR_NESTED, UNSUPPORTED_SPILL_DECLARATION
    }
    /** Synthetic effective plan area in world-block^2. Actual observations
     * always use unit area on p=1, never an inferred coarse pitch^2. */
    public record Area(CandidateRevision revision,Column column,double worldBlockArea){
        public Area {require(revision!=null&&column!=null&&Double.isFinite(worldBlockArea)&&worldBlockArea>0,"invalid assumed area/scope");}
    }
    /** Separate caller assumption of the basin sill level on a unique
     * actual exterior lattice face. The S2a outside path threshold alone
     * is not a sill; the supplied exterior-path condition must separately
     * permit the assumed spill. This is not real external certification. */
    public record DeclaredSpill(CandidateRevision revision,Column column,int pitch,Face face,double sillY){
        public DeclaredSpill {
            require(revision!=null&&column!=null&&pitch==1&&face!=null&&Double.isFinite(sillY),"invalid declared single-basin spill scope");
            var p=revision.profile();require(sillY>=p.minBlockY()&&sillY<=p.maxBlockYExclusive(),"sill outside same datum");
        }
    }
    /** All counts describe the actual finite sampled geometry only. Outside
     * low cells are explicitly excluded; an observed component is NOT an
     * assertion of an entire real basin, even with a complete sampled ring. */
    public record Diagnostic(Column sampledMinimum,double minimumBedY,int allBelow,int componentBelow4,int componentBelow8,
                             int outsideLow,int otherLowAtLevel,int weakDescentReach,int openFacesAtOrBelow,
                             OptionalDouble ringMinimumY,boolean componentTouchesSampleEdge){}
    private record Shelf(BigDecimal bed,BigDecimal area){}
    public static final class Assessment {
        private final Scope scope;private final GeometryStatus status;private final CandidateRevision revision;private final Grid grid;
        private final Column anchor;private final double level;private final Optional<Diagnostic> diagnostic;private final Optional<BigDecimal> capacity;
        private final List<Shelf> shelves;private final Optional<DeclaredSpill> spill;
        private Assessment(Scope scope,GeometryStatus status,CandidateRevision revision,Grid grid,Column anchor,double level,
                           Diagnostic diagnostic,BigDecimal capacity,List<Shelf> shelves,Optional<DeclaredSpill> spill){
            this.scope=scope;this.status=status;this.revision=revision;this.grid=grid;this.anchor=anchor;this.level=level;
            this.diagnostic=Optional.ofNullable(diagnostic);this.capacity=Optional.ofNullable(capacity);this.shelves=List.copyOf(shelves);this.spill=spill;
        }
        public Scope scope(){return scope;}public GeometryStatus status(){return status;}public CandidateRevision revision(){return revision;}
        public Grid grid(){return grid;}public Column anchor(){return anchor;}public double testCeilingY(){return level;}
        public Optional<Diagnostic> diagnostic(){return diagnostic;}public Optional<BigDecimal> conditionalCapacityWorld3(){return capacity;}
        public Optional<DeclaredSpill> declaredTrialSpill(){return spill;}public String sourceVersion(){return VERSION;}
    }
    /** Observe ONLY a target lower-than-level component in a p=1 research
     * surface with every exterior face unknown. No assumed wall, no spill
     * and no actual volume inputs. Other separated low components stay out. */
    public static Assessment observe(Result surface,Column anchor,double testLevelY){
        validate(surface,anchor,testLevelY);require(surface.boundaries().stream().allMatch(b->b.kind()==BoundaryKind.OPEN_UNKNOWN),"observed geometry requires explicit unknown exterior, no assumed walls or outlets");
        BigDecimal[] areas=new BigDecimal[surface.grid().size()];Arrays.fill(areas,BigDecimal.ONE);
        return prepare(Scope.OBSERVED_RESEARCH_COMPONENT,surface,anchor,testLevelY,areas,Optional.empty());
    }
    /** Entire controlled trial domain must be one simple basin below the
     * ceiling. Declared closed faces assume a containing wall through that
     * ceiling, and a separate explicit spill may be supplied. Not valid
     * evidence that actual geology contains water or no subterranean loss. */
    public static Assessment assume(Result surface,Column declaredSink,double testLevelY,List<Area> inputAreas,Optional<DeclaredSpill> spill){
        validate(surface,declaredSink,testLevelY);require(inputAreas!=null&&inputAreas.size()==surface.grid().size()&&spill!=null,"complete assumed areas and explicit optional spill required");
        if(spill.isPresent()){var s=spill.orElseThrow();require(s.revision().equals(surface.revision())&&s.pitch()==surface.grid().pitch()&&s.sillY()==testLevelY,"different spill revision/pitch/ceiling");}
        BigDecimal[] areas=new BigDecimal[surface.grid().size()];
        for(var a:inputAreas){require(a!=null&&a.revision().equals(surface.revision()),"different area revision");int i=index(surface.grid(),a.column());require(i>=0&&areas[i]==null,"off-grid or duplicate area");areas[i]=exact(a.worldBlockArea());}
        for(var a:areas)require(a!=null,"missing area");
        return prepare(Scope.ASSUMED_TEST,surface,declaredSink,testLevelY,areas,spill);
    }
    private static void validate(Result surface,Column anchor,double level){
        require(surface!=null&&anchor!=null&&surface.grid().pitch()==1&&index(surface.grid(),anchor)>=0,"single basin requires absolute p=1 grid and contained anchor");var p=surface.revision().profile();
        require(Double.isFinite(level)&&level>=p.minBlockY()&&level<=p.maxBlockYExclusive(),"conditional ceiling outside vertical datum");
    }
    private static int index(Grid g,Column c){long x=(long)c.x()-g.x0(),z=(long)c.z()-g.z0();return x<0||z<0||x>=g.width()||z>=g.height()?-1:(int)z*g.width()+(int)x;}
    private static int neighbor(Grid g,int i,int dx,int dz){int x=i%g.width()+dx,z=i/g.width()+dz;return x<0||z<0||x>=g.width()||z>=g.height()?-1:z*g.width()+x;}
    private static boolean atEdge(Grid g,int i){int x=i%g.width(),z=i/g.width();return x==0||z==0||x==g.width()-1||z==g.height()-1;}
    private static boolean[] component(Grid g,double[] h,int anchor,double u,boolean inclusive,int[][] offsets){
        boolean[] seen=new boolean[h.length];var todo=new ArrayDeque<Integer>();seen[anchor]=true;todo.add(anchor);
        while(!todo.isEmpty()){int i=todo.remove();for(var d:offsets){int j=neighbor(g,i,d[0],d[1]);if(j>=0&&!seen[j]&&(inclusive?h[j]<=u:h[j]<u)){seen[j]=true;todo.add(j);}}}
        return seen;
    }
    private static int weakReach(Grid g,double[] h,boolean[] comp,int sink){boolean[] seen=new boolean[h.length];var todo=new ArrayDeque<Integer>();seen[sink]=true;todo.add(sink);int count=0;
        while(!todo.isEmpty()){int i=todo.remove();count++;for(var d:CARDINAL){int j=neighbor(g,i,d[0],d[1]);if(j>=0&&comp[j]&&!seen[j]&&h[j]>=h[i]){seen[j]=true;todo.add(j);}}}return count;
    }
    private static Assessment unavailable(Scope s,GeometryStatus status,Result r,Column a,double u,Diagnostic d,Optional<DeclaredSpill> spill){return new Assessment(s,status,r.revision(),r.grid(),a,u,d,null,List.of(),spill);}
    private static Assessment prepare(Scope scope,Result r,Column anchor,double u,BigDecimal[] areas,Optional<DeclaredSpill> spill){
        var g=r.grid();double[] h=new double[g.size()];
        for(int i=0;i<g.size();i++){
            var bed=r.nodes().get(i).bed();if(bed.solidTopY().isEmpty()||bed.solidTopY().orElseThrow()==r.revision().profile().minBlockY())return unavailable(scope,GeometryStatus.UNAVAILABLE_BED,r,anchor,u,null,spill);
            h[i]=bed.solidTopY().orElseThrow();
        }
        int anchorIndex=index(g,anchor);if(!(h[anchorIndex]<u))return unavailable(scope,GeometryStatus.ANCHOR_NOT_BELOW_LEVEL,r,anchor,u,null,spill);
        var c4=component(g,h,anchorIndex,u,false,CARDINAL);var c8=component(g,h,anchorIndex,u,false,EIGHT);var le=component(g,h,anchorIndex,u,true,EIGHT);
        int total=0,count=0,count8=0,otherLowAtLevel=0,min=anchorIndex,open=0;boolean touches=false;double ring=Double.POSITIVE_INFINITY;
        for(int i=0;i<h.length;i++){
            if(h[i]<u)total++;if(c8[i])count8++;if(le[i]&&h[i]<u&&!c4[i])otherLowAtLevel++;
            if(!c4[i])continue;count++;if(h[i]<h[min]||h[i]==h[min]&&i<min)min=i;if(atEdge(g,i))touches=true;
            for(var d:EIGHT){int j=neighbor(g,i,d[0],d[1]);if(j>=0&&!c4[j])ring=Math.min(ring,h[j]);}
        }
        for(var b:r.boundaries()){int i=index(g,b.column());if(le[i]&&b.kind()==BoundaryKind.OPEN_UNKNOWN)open++;}
        int weak=weakReach(g,h,c4,min);
        var diagnostic=new Diagnostic(g.column(min),h[min],total,count,count8,total-count,otherLowAtLevel,weak,open,Double.isFinite(ring)?OptionalDouble.of(ring):OptionalDouble.empty(),touches);
        if(scope==Scope.ASSUMED_TEST&&h[anchorIndex]!=h[min])return unavailable(scope,GeometryStatus.ASSUMED_SINK_NOT_MINIMUM,r,anchor,u,diagnostic,spill);
        if(scope==Scope.ASSUMED_TEST&&count!=total)return unavailable(scope,GeometryStatus.DISCONNECTED_LOW_CELLS,r,anchor,u,diagnostic,spill);
        if(count8!=count||otherLowAtLevel!=0)return unavailable(scope,GeometryStatus.CORNER_OR_LEVEL_MERGE,r,anchor,u,diagnostic,spill);
        if(open>0)return unavailable(scope,GeometryStatus.OPEN_SURFACE_BOUNDARY,r,anchor,u,diagnostic,spill);
        if(scope==Scope.OBSERVED_RESEARCH_COMPONENT&&(touches||!(ring>u)))return unavailable(scope,GeometryStatus.INCOMPLETE_HIGH_RING,r,anchor,u,diagnostic,spill);
        if(weak!=count)return unavailable(scope,GeometryStatus.SECOND_SINK_OR_NESTED,r,anchor,u,diagnostic,spill);
        // S2a outside barriers remain declared path assumptions, never a
        // basin sill. Exactly one separately declared sill must match the
        // same exterior face on a cell exactly at U, reachable by a
        // true cardinal-face path at <=U. Lower cells could expose more
        // storage outside the cut; higher cells cannot spill at U. The
        // outside path assumption must not require a higher level.
        var outlets=r.boundaries().stream().filter(b->b.kind()==BoundaryKind.DECLARED_OUTLET).toList();
        if(spill.isEmpty()&&!outlets.isEmpty()||spill.isPresent()&&outlets.size()!=1)return unavailable(scope,GeometryStatus.UNSUPPORTED_SPILL_DECLARATION,r,anchor,u,diagnostic,spill);
        if(spill.isPresent()){
            var s=spill.orElseThrow();var b=outlets.getFirst();require(b.column().equals(s.column())&&b.face()==s.face()&&b.revision().equals(s.revision())&&b.pitch()==s.pitch(),"spill does not identify the declared actual exterior face");
            int i=index(g,s.column());var le4=component(g,h,anchorIndex,u,true,CARDINAL);
            if(h[i]!=u||!le4[i]||b.outsideBarrierY().orElseThrow()>u)return unavailable(scope,GeometryStatus.UNSUPPORTED_SPILL_DECLARATION,r,anchor,u,diagnostic,spill);
        }
        var shelves=new ArrayList<Shelf>(count);BigDecimal cap=ZERO,level=exact(u);
        for(int i=0;i<h.length;i++)if(c4[i]){var bed=exact(h[i]);var a=areas[i];shelves.add(new Shelf(bed,a));cap=cap.add(a.multiply(level.subtract(bed)));}
        shelves.sort(Comparator.comparing(Shelf::bed));
        GeometryStatus status=scope==Scope.OBSERVED_RESEARCH_COMPONENT?GeometryStatus.CONDITIONAL_COMPONENT_CAPACITY:spill.isEmpty()?GeometryStatus.ASSUMED_CLOSED_CAPACITY:GeometryStatus.ASSUMED_SPILL_CAPACITY;
        return new Assessment(scope,status,r.revision(),g,anchor,u,diagnostic,cap,shelves,spill);
    }

    /** Integrated world-block^3 quantities over an explicit abstract
     * research step interval, not a rain rate, measured time or hydrograph.
     * Values are finite binary64 inputs; exact decimal representations of
     * those values are used for accounting. Loss is an assumed integrated
     * actual loss, not a potential demand to be silently capped. */
    public record IntegratedVolumes(String scenarioId,CandidateRevision revision,long startStep,long endStep,OptionalDouble initialStorageWorld3,
                                    OptionalDouble incomingWorld3,OptionalDouble lossWorld3){
        public IntegratedVolumes {
            require(scenarioId!=null&&!scenarioId.isBlank()&&scenarioId.length()<=128&&revision!=null&&startStep>=0&&endStep>startStep,"invalid scenario/volume interval/revision");
            for(var v:Arrays.asList(initialStorageWorld3,incomingWorld3,lossWorld3))require(v!=null&&(!v.isPresent()||Double.isFinite(v.getAsDouble())&&v.getAsDouble()>=0),"missing optional or invalid nonnegative integrated volume");
        }
    }
    public enum TrialStatus { UNKNOWN_INPUT, UNSUPPORTED_GEOMETRY, INITIAL_STORAGE_OUTSIDE_CAPACITY, ABOVE_CLOSED_TEST_LEVEL,
                              EMPTY_ASSUMED, PARTIAL_ASSUMED, FULL_ASSUMED, SPILLED_ASSUMED }
    /** A conditional numerical head approximation and an exact bound on
     * its volume reconstruction error. Never used to update stored volume. */
    public enum HeadQuality { EXACT_VOLUME_MATCH, BOUNDED_APPROXIMATION, SEGMENT_ENDPOINT_ROUNDED }
    public record HeadApproximation(BigDecimal approximateY,BigDecimal volumeAtApproximationWorld3,
                                    BigDecimal absoluteResidualWorld3,BigDecimal roundingBoundWorld3,HeadQuality quality){}
    /** Exact integrated accounting authority is stored+overflow+loss, not
     * approximate head. Empty storage has no wet head. Unsupported trials
     * retain known available volume unassigned, not lost and not overflow. */
    public record Trial(Assessment basin,IntegratedVolumes input,TrialStatus status,Optional<BigDecimal> availableWorld3,
                        Optional<BigDecimal> storedWorld3,Optional<BigDecimal> overflowWorld3,
                        Optional<HeadApproximation> conditionalHead){}
    private static Trial unsettled(Assessment basin,IntegratedVolumes v,TrialStatus s,BigDecimal available){return new Trial(basin,v,s,Optional.ofNullable(available),Optional.empty(),Optional.empty(),Optional.empty());}
    /** One end-of-interval assumed storage settlement; does not claim
     * intra-interval overflow ordering, real head, actual supply or losses. */
    public static Trial solveAssumed(Assessment basin,IntegratedVolumes volumes){
        require(basin!=null&&volumes!=null&&basin.scope()==Scope.ASSUMED_TEST&&basin.revision().equals(volumes.revision()),"assumed trial requires matching assumed geometry/revision, not actual observation");
        if(volumes.initialStorageWorld3().isEmpty()||volumes.incomingWorld3().isEmpty()||volumes.lossWorld3().isEmpty())return unsettled(basin,volumes,TrialStatus.UNKNOWN_INPUT,null);
        BigDecimal initial=exact(volumes.initialStorageWorld3().orElseThrow()),in=exact(volumes.incomingWorld3().orElseThrow()),loss=exact(volumes.lossWorld3().orElseThrow());
        BigDecimal available=initial.add(in).subtract(loss);require(available.signum()>=0,"assumed integrated loss exceeds available stock");
        if(basin.capacity.isEmpty())return unsettled(basin,volumes,TrialStatus.UNSUPPORTED_GEOMETRY,available);var cap=basin.capacity.orElseThrow();
        if(initial.compareTo(cap)>0)return unsettled(basin,volumes,TrialStatus.INITIAL_STORAGE_OUTSIDE_CAPACITY,available);
        if(available.compareTo(cap)>0&&basin.spill.isEmpty())return unsettled(basin,volumes,TrialStatus.ABOVE_CLOSED_TEST_LEVEL,available);
        BigDecimal stored=available.min(cap),overflow=available.subtract(stored);
        if(initial.add(in).compareTo(loss.add(stored).add(overflow))!=0)throw new IllegalStateException("exact volume conservation failed");
        TrialStatus status=stored.signum()==0?TrialStatus.EMPTY_ASSUMED:overflow.signum()>0?TrialStatus.SPILLED_ASSUMED:stored.compareTo(cap)==0?TrialStatus.FULL_ASSUMED:TrialStatus.PARTIAL_ASSUMED;
        Optional<HeadApproximation> head=stored.signum()==0?Optional.empty():Optional.of(stored.compareTo(cap)==0?exactHead(basin.shelves,exact(basin.level),stored):invert(basin,stored));
        return new Trial(basin,volumes,status,Optional.of(available),Optional.of(stored),Optional.of(overflow),head);
    }
    private static BigDecimal volumeAt(List<Shelf> shelves,BigDecimal head){BigDecimal v=ZERO;for(var cell:shelves)if(head.compareTo(cell.bed())>0)v=v.add(cell.area().multiply(head.subtract(cell.bed())));return v;}
    private static HeadApproximation exactHead(List<Shelf> shelves,BigDecimal level,BigDecimal target){
        BigDecimal v=volumeAt(shelves,level);if(v.compareTo(target)!=0)throw new IllegalStateException("exact head capacity inverse differs");
        return new HeadApproximation(level,v,ZERO,ZERO,HeadQuality.EXACT_VOLUME_MATCH);
    }
    private static HeadApproximation invert(Assessment basin,BigDecimal target){
        var shelves=basin.shelves;BigDecimal level=shelves.getFirst().bed(),run=ZERO,area=ZERO;int i=0;
        while(i<shelves.size()){
            while(i<shelves.size()&&shelves.get(i).bed().compareTo(level)==0){area=area.add(shelves.get(i).area());i++;}
            BigDecimal next=i<shelves.size()?shelves.get(i).bed():exact(basin.level);BigDecimal end=run.add(area.multiply(next.subtract(level)));
            if(target.compareTo(end)<=0){
                if(target.compareTo(end)==0)return exactHead(shelves,next,target);
                // The exact linear numerator is retained internally. A
                // decimal approximation is expressed with a proven volume
                // error bound; clamping only the REPORTING approximation to
                // this exact level interval cannot increase its error.
                BigDecimal numerator=level.multiply(area).add(target.subtract(run));BigDecimal raw=numerator.divide(area,MathContext.DECIMAL128),head=raw.max(level).min(next);
                BigDecimal v=volumeAt(shelves,head),residual=v.subtract(target).abs(),bound=area.multiply(raw.ulp());
                if(v.subtract(target).compareTo(head.multiply(area).subtract(numerator))!=0||residual.compareTo(bound)>0)throw new IllegalStateException("head approximation outside proved volume error bound");
                HeadQuality quality=residual.signum()==0?HeadQuality.EXACT_VOLUME_MATCH:head.compareTo(level)==0||head.compareTo(next)==0?HeadQuality.SEGMENT_ENDPOINT_ROUNDED:HeadQuality.BOUNDED_APPROXIMATION;
                return new HeadApproximation(head,v,residual,bound,quality);
            }
            run=end;level=next;
        }
        throw new IllegalStateException("stored volume exceeds proved capacity curve");
    }
}

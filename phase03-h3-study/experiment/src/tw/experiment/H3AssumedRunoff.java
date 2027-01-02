package tw.experiment;

import java.util.*;
import tw.geo.AirReferenceScope;
import tw.hydro.BasinStorage;
import tw.hydro.SurfaceDrainage;
import static tw.surface.SurfaceContract.*;
import static tw.hydro.SurfaceDrainage.*;

/** Finite conditional surface-volume accumulation, NOT rain, actual water
 * storage, water head, channel incision, travel time or discharge. One
 * immutable actual H0/SurfaceDrainage authority; no alternate routing
 * algorithm. Explicit model-assumed integrated inputs are integer quanta
 * of 1/256 world-block^3 over an abstract step, not a physical rate.
 * Every terminal remains an unassigned holding diagnostic. */
public final class H3AssumedRunoff {
    private H3AssumedRunoff(){}
    public static final String VERSION="h3-assumed-finite-d8-accumulation-v1";
    public static final int QUANTA_PER_WORLD_BLOCK3=256;
    public enum Status { MODEL_ASSUMED_ROUTED, UNKNOWN_INPUT, UNKNOWN_MODEL_LIMIT }
    public enum Disposition { ROUTED_VIEW_ONLY, OPEN_PENDING_UNASSIGNED, LOCAL_MINIMUM_PENDING_POTENTIAL, UNRESOLVED_PENDING_UNASSIGNED }
    public record Scenario(String id,CandidateRevision revision,Grid grid,long startStep,long endStep){
        public Scenario{
            require(id!=null&&!id.isBlank()&&id.length()<=128&&revision!=null&&grid!=null&&startStep>=0&&endStep>startStep,
                    "invalid H3 scenario/revision/grid/abstract interval");
        }
    }
    /** Explicit local supplied volume and prescribed local loss. Loss never
     * borrows upstream supply; a missing component remains unknown. */
    public record Supply(CandidateRevision revision,Column column,OptionalLong suppliedQuanta,OptionalLong localLossQuanta){
        public Supply{
            require(revision!=null&&column!=null&&suppliedQuanta!=null&&localLossQuanta!=null,
                    "missing H3 supply identity/optional");
            require(suppliedQuanta.isEmpty()||suppliedQuanta.getAsLong()>=0,"negative H3 supply");
            require(localLossQuanta.isEmpty()||localLossQuanta.getAsLong()>=0,"negative H3 local loss");
            require(suppliedQuanta.isEmpty()||localLossQuanta.isEmpty()||localLossQuanta.getAsLong()<=suppliedQuanta.getAsLong(),
                    "local loss exceeds local supply");
        }
    }
    /** Incoming/throughput counts are conditional route diagnostics, not
     * spendable inventories. Only terminalHeldQuanta enters closing totals. */
    public record NodeBalance(Column column,SurfaceDrainage.Route route,Optional<Column> receiver,
                              long localSuppliedQuanta,long localLossQuanta,long incomingQuanta,
                              long throughputQuanta,long terminalHeldQuanta,Disposition disposition,
                              WaterState actualWater,OptionalDouble actualWaterHeadY){}
    public record Totals(long suppliedQuanta,long localLossQuanta,long heldQuanta,long openPendingQuanta,
                         long localMinimumPendingQuanta,long unresolvedPendingQuanta,long residualQuanta,
                         int visitedColumns,int routedEdges){}
    public record Ledger(Scenario scenario,List<NodeBalance> nodes,Totals totals){
        public Ledger{nodes=List.copyOf(nodes);}
    }
    public static final class Trial {
        private final Scenario scenario;private final Status status;private final Optional<Ledger> ledger;
        private Trial(Scenario scenario,Status status,Optional<Ledger> ledger){this.scenario=scenario;this.status=status;this.ledger=ledger;}
        public Scenario scenario(){return scenario;}public Status status(){return status;}public Optional<Ledger> ledger(){return ledger;}
    }
    private static void require(boolean b,String m){if(!b)throw new IllegalArgumentException(m);}
    private static Trial unassigned(Scenario s,Status status){return new Trial(s,status,Optional.empty());}
    private static int index(Grid g,Column c){
        long x=(long)c.x()-g.x0(),z=(long)c.z()-g.z0();
        require(x>=0&&z>=0&&x<g.width()&&z<g.height(),"H3 column outside unit grid");
        return (int)z*g.width()+(int)x;
    }

    /** Real registered H0 beds only; all exterior cardinal faces are
     * OPEN_UNKNOWN. No caller-supplied result, bed, boundary or outlet. */
    public static Scope bind(AirReferenceScope h0,CandidateRevision revision,Grid grid){
        require(h0!=null&&revision!=null&&grid!=null&&revision.equals(h0.revision()),"foreign or missing H3 actual H0 revision");
        require(grid.pitch()==1,"H3 only actual unit pitch");
        var beds=new ArrayList<BedCandidate>(grid.size());
        var boundaries=new ArrayList<Boundary>(grid.boundaryFaces());
        for(int i=0;i<grid.size();i++){
            Column c=grid.column(i);var s=h0.sampleAt(c);
            require(s.bed().column().equals(c)&&s.bed().revision().equals(revision)
                    &&s.water().column().equals(c)&&s.water().revision().equals(revision)
                    &&s.water().state()==WaterState.UNKNOWN&&s.water().waterHeadY().isEmpty(),"foreign or incorrectly resolved H3 H0 source");
            beds.add(s.bed());
            int x=i%grid.width(),z=i/grid.width();
            if(z==0)boundaries.add(new Boundary(revision,c,1,Face.NORTH,BoundaryKind.OPEN_UNKNOWN,OptionalDouble.empty()));
            if(x==grid.width()-1)boundaries.add(new Boundary(revision,c,1,Face.EAST,BoundaryKind.OPEN_UNKNOWN,OptionalDouble.empty()));
            if(z==grid.height()-1)boundaries.add(new Boundary(revision,c,1,Face.SOUTH,BoundaryKind.OPEN_UNKNOWN,OptionalDouble.empty()));
            if(x==0)boundaries.add(new Boundary(revision,c,1,Face.WEST,BoundaryKind.OPEN_UNKNOWN,OptionalDouble.empty()));
        }
        var geom=SurfaceDrainage.analyze(revision,grid,beds,boundaries);
        return new Scope(h0,geom);
    }

    public static final class Scope {
        private final AirReferenceScope h0;
        private final SurfaceDrainage.Result geometry;
        private Scope(AirReferenceScope h0,SurfaceDrainage.Result geometry){this.h0=h0;this.geometry=geometry;}
        public SurfaceDrainage.Result geometry(){return geometry;}
        /** Separate conditional observed capacity, never used as an actual
         * water head/closed storage or fed into the assumed-volume ledger. */
        public BasinStorage.Assessment observeCapacity(Column anchor,double ceilingY){return BasinStorage.observe(geometry,anchor,ceilingY);}

        /** Pure replay of a complete scenario; no persistent state, time
         * evolution, water supply authority or cross-scenario aggregation. */
        public Trial route(Scenario scenario,List<Supply> input){
            var grid=geometry.grid();var revision=geometry.revision();
            require(scenario!=null&&scenario.revision().equals(revision)&&scenario.grid().equals(grid),
                    "foreign or missing H3 scenario/revision/grid");
            require(input!=null&&input.size()==grid.size(),"complete explicit H3 supply list required");
            // Freeze and validate the entire input shape before treating any
            // absent optional as UNKNOWN. A malformed row cannot be hidden
            // by an earlier unknown row or by the enumeration order.
            final List<Supply> fixed;
            try{fixed=List.copyOf(input);}catch(NullPointerException missing){throw new IllegalArgumentException("missing H3 supply row",missing);}
            require(fixed.size()==grid.size(),"complete explicit H3 supply list required");
            var byIndex=new Supply[grid.size()];boolean unknown=false;
            for(var row:fixed){
                require(row.revision().equals(revision),"foreign H3 supply revision");
                int i=index(grid,row.column());require(byIndex[i]==null,"duplicate H3 supply column");byIndex[i]=row;
                unknown|=row.suppliedQuanta().isEmpty()||row.localLossQuanta().isEmpty();
            }
            for(var s:byIndex)require(s!=null,"missing H3 supply column");
            if(unknown)return unassigned(scenario,Status.UNKNOWN_INPUT);
            try{return accumulate(scenario,byIndex);}
            catch(ArithmeticException overflow){return unassigned(scenario,Status.UNKNOWN_MODEL_LIMIT);}
        }

        private Trial accumulate(Scenario scenario,Supply[] supply){
            Grid g=geometry.grid();int n=g.size();
            int[] destination=new int[n],indegree=new int[n];
            Arrays.fill(destination,-1);
            long[] incoming=new long[n];long totalSupplied=0,totalLoss=0;
            for(int i=0;i<n;i++){
                var row=supply[i];totalSupplied=Math.addExact(totalSupplied,row.suppliedQuanta().orElseThrow());
                totalLoss=Math.addExact(totalLoss,row.localLossQuanta().orElseThrow());
                var node=geometry.nodes().get(i);var c=g.column(i);
                if(node.bed()!=h0.sampleAt(c).bed())throw new IllegalStateException("foreign issued H3 bed");
                var route=node.route();
                if(route==Route.DOWNHILL||route==Route.PLATEAU_RANK){
                    int j=index(g,node.receiver().orElseThrow());
                    if(j==i)throw new IllegalStateException("self receiver");
                    // Validate the existing edge; never search for another
                    // descent or resolve a tie independently.
                    var target=geometry.nodes().get(j);
                    int dx=Math.abs(c.x()-target.bed().column().x()),dz=Math.abs(c.z()-target.bed().column().z());
                    if(dx>1||dz>1||dx+dz==0)throw new IllegalStateException("non-neighbor issued D8 receiver");
                    double a=node.bed().solidTopY().orElseThrow(),b=target.bed().solidTopY().orElseThrow();
                    if(route==Route.DOWNHILL?!(b<a):!(a==b&&node.plateauRank().orElseThrow()==target.plateauRank().orElseThrow()+1))
                        throw new IllegalStateException("issued D8 order invariant");
                    destination[i]=j;indegree[j]=Math.addExact(indegree[j],1);
                }else if(node.receiver().isPresent()||route==Route.DECLARED_OUTLET_AVAILABLE)
                    throw new IllegalStateException("unexpected receiver/outlet in observed open geometry");
            }
            var ready=new ArrayDeque<Integer>();for(int i=0;i<n;i++)if(indegree[i]==0)ready.add(i);
            var results=new NodeBalance[n];int visited=0,edges=0;
            long held=0,open=0,min=0,unresolved=0;
            // One bounded topological accumulation over the original edges.
            // Each edge contributes upstream+local once only. No expensive
            // per-source path walk or secondary hydrology mechanism.
            while(!ready.isEmpty()){
                int i=ready.removeFirst();if(results[i]!=null)throw new IllegalStateException("duplicate processed column");
                visited++;var node=geometry.nodes().get(i);var row=supply[i];
                long p=row.suppliedQuanta().orElseThrow(),loss=row.localLossQuanta().orElseThrow();
                long throughput=Math.addExact(Math.subtractExact(p,loss),incoming[i]);long retained=0;
                var disp=Disposition.ROUTED_VIEW_ONLY;
                int j=destination[i];
                if(j>=0){
                    incoming[j]=Math.addExact(incoming[j],throughput);edges++;
                    if(--indegree[j]==0)ready.addLast(j);
                }else{
                    retained=throughput;held=Math.addExact(held,retained);
                    switch(node.route()){
                        case OPEN_BOUNDARY,OPEN_NEIGHBOR -> {disp=Disposition.OPEN_PENDING_UNASSIGNED;open=Math.addExact(open,retained);}
                        case LOCAL_NO_DESCENT -> {disp=Disposition.LOCAL_MINIMUM_PENDING_POTENTIAL;min=Math.addExact(min,retained);}
                        case UNKNOWN_BED,NO_SOLID_BED,AMBIGUOUS_DESCENT,UNRESOLVED_FLAT -> {
                            disp=Disposition.UNRESOLVED_PENDING_UNASSIGNED;unresolved=Math.addExact(unresolved,retained);}
                        default -> throw new IllegalStateException("invalid terminal route");
                    }
                }
                results[i]=new NodeBalance(row.column(),node.route(),node.receiver(),p,loss,incoming[i],throughput,retained,disp,
                        WaterState.UNKNOWN,OptionalDouble.empty());
            }
            if(visited!=n||edges>n-1)throw new IllegalStateException("issued D8 graph cycle/coverage invariant");
            long res=Math.subtractExact(Math.subtractExact(totalSupplied,totalLoss),held);
            if(res!=0||held!=Math.addExact(Math.addExact(open,min),unresolved))
                throw new IllegalStateException("exact H3 terminal ledger invariant");
            var totals=new Totals(totalSupplied,totalLoss,held,open,min,unresolved,res,visited,edges);
            return new Trial(scenario,Status.MODEL_ASSUMED_ROUTED,Optional.of(new Ledger(scenario,List.of(results),totals)));
        }
    }
}

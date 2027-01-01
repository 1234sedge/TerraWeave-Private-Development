package tw.land;
import tw.core.WorldKey;

import java.math.BigDecimal;
import java.util.*;
import static tw.land.LandResidual.*;

/** Bounded, immutable regional input barrier. The single finite solve is
 * intentional: donor inventory and receiver CFL see every neighbor. */
public final class EpochSettlement {
    private EpochSettlement() {}
    public record Owner(long x,long z) implements Comparable<Owner> {
        public int compareTo(Owner o){int c=Long.compare(x,o.x);return c!=0?c:Long.compare(z,o.z);}
        static Owner of(Cell c){return new Owner(c.ownerX(),c.ownerZ());}
    }
    /** Expected old complete authority, explicit reparenting of ALL cells,
     * and one trusted graph for this epoch. No mutable global registry. */
    public record Manifest(Snapshot expected,Map<CellKey,Owner> owners,TopologyInput topology,
                           double alpha,double referenceLength) {
        public Manifest {
            Objects.requireNonNull(expected);Objects.requireNonNull(topology);
            if(owners.size()>MAX_CELLS)throw new IllegalArgumentException("ownership budget");
            owners=Map.copyOf(owners);
        }
    }
    /** Packet independently provided by one owner; every incident shared
     * face (including both ends of cross-owner edges) must match manifest. */
    public record RegionPacket(Owner owner,WorldKey world,String sourceStage,String sourceVersion,long iteration,
                               List<Cell> cells,List<Face> incidentFaces,List<Boundary> boundaries) {
        public RegionPacket {
            Objects.requireNonNull(owner);Objects.requireNonNull(world);Objects.requireNonNull(sourceStage);Objects.requireNonNull(sourceVersion);
            if(cells.size()>MAX_CELLS||incidentFaces.size()>MAX_FACES||boundaries.size()>MAX_BOUNDARIES)
                throw new IllegalArgumentException("packet budget");
            cells=List.copyOf(cells);incidentFaces=List.copyOf(incidentFaces);boundaries=List.copyOf(boundaries);
        }
    }
    /** Structured immutable audit identity: no hash equality shortcut.
     * One physical Transfer is reported as +/- two views, never re-applied. */
    public record Receipt(WorldKey world,String sourceStage,String sourceVersion,long iteration,
                          Face face,CellKey donor,CellKey receiver,Owner counterparty,BigDecimal signedVolume) {}
    public record RegionOutput(Owner owner,List<Output> cells,List<Receipt> receipts) {
        public RegionOutput {cells=List.copyOf(cells);receipts=List.copyOf(receipts);}
    }
    public record Settlement(Status status,Snapshot next,List<RegionOutput> regions,
                             List<Transfer> transfers,Evidence evidence,String failure) {
        public Settlement {regions=List.copyOf(regions);transfers=List.copyOf(transfers);}
        static Settlement noPublish(Status status,String reason) {
            return new Settlement(status,null,List.of(),List.of(),null,reason);
        }
    }
    private record Claims(Map<CellKey,Cell> cells,Set<Face> faces,Set<Boundary> boundaries) {
        Claims(){this(new TreeMap<>(),new HashSet<>(),new HashSet<>());}
    }
    /** No caller-supplied clocks or projections; exact current authority
     * is checked against expected before this pure proposed transaction. */
    public static Settlement prepare(Snapshot current,Manifest manifest,List<RegionPacket> packets) {
        Objects.requireNonNull(current);Objects.requireNonNull(manifest);Objects.requireNonNull(packets);
        if(packets.size()>MAX_CELLS)return Settlement.noPublish(Status.FAILED_NO_PUBLISH,"region budget");
        try {
            if(!canonical(current).equals(canonical(manifest.expected)))throw new IllegalArgumentException("stale or foreign expected authority");
            if(current.cells().isEmpty())throw new IllegalArgumentException("empty epoch");
            TreeMap<Owner,Claims> needs=new TreeMap<>();
            TreeMap<CellKey,Cell> cells=new TreeMap<>();
            for(Cell c:current.cells()){
                Owner owner=manifest.owners.get(c.key());
                if(owner==null||!current.world().equals(c.world())||cells.putIfAbsent(c.key(),c.withOwner(owner.x,owner.z))!=null)
                    throw new IllegalArgumentException("missing ownership or duplicate/foreign cell");
            }
            if(manifest.owners.size()!=cells.size())throw new IllegalArgumentException("extra ownership keys");
            for(Cell c:cells.values())needs.computeIfAbsent(Owner.of(c),unused->new Claims()).cells.put(c.key(),c);
            for(Face f:manifest.topology.faces()){
                Cell a=cells.get(f.a()),b=cells.get(f.b());
                if(a==null||b==null)throw new IllegalArgumentException("manifest missing face cell");
                Owner oa=Owner.of(a),ob=Owner.of(b);
                if(!needs.get(oa).faces.add(f)||!oa.equals(ob)&&!needs.get(ob).faces.add(f))
                    throw new IllegalArgumentException("duplicate manifest face");
            }
            for(Boundary b:manifest.topology.boundaries()){
                Cell c=cells.get(b.cell());
                if(c==null||!needs.get(Owner.of(c)).boundaries.add(b))throw new IllegalArgumentException("duplicate or missing manifest boundary");
            }
            Set<Owner> seen=new HashSet<>();
            long submittedCells=0,submittedFaces=0,submittedBoundary=0;
            for(RegionPacket p:packets){
                submittedCells+=p.cells.size();submittedFaces+=p.incidentFaces.size();submittedBoundary+=p.boundaries.size();
                if(submittedCells>MAX_CELLS||submittedFaces>2L*MAX_FACES||submittedBoundary>MAX_BOUNDARIES)
                    throw new IllegalArgumentException("combined packet budget");
                Claims claim=needs.get(p.owner);
                if(claim==null||!seen.add(p.owner)||!current.world().equals(p.world)||!current.sourceStage().equals(p.sourceStage)
                        ||!current.sourceVersion().equals(p.sourceVersion)||current.iteration()!=p.iteration)
                    throw new IllegalArgumentException("unexpected, duplicate or stale region");
                TreeMap<CellKey,Cell> provided=new TreeMap<>();
                for(Cell c:p.cells)if(provided.putIfAbsent(c.key(),c)!=null)throw new IllegalArgumentException("duplicate packet cell");
                if(!provided.equals(claim.cells)||!sameSet(p.incidentFaces,claim.faces)||!sameSet(p.boundaries,claim.boundaries))
                    throw new IllegalArgumentException("region inventory, authority or shared-face claim mismatch");
            }
            if(!seen.equals(needs.keySet()))throw new IllegalArgumentException("missing region");
            Snapshot frozen=new Snapshot(current.world(),current.sourceStage(),current.sourceVersion(),current.iteration(),current.declaredClosed(),List.copyOf(cells.values()));
            Result result=LandResidual.step(frozen,manifest.topology,manifest.alpha,manifest.referenceLength);
            if(result.status()!=Status.VALIDATED_CLOSED)return Settlement.noPublish(result.status(),result.failure()==null?"unsettled or open domain":result.failure());
            TreeMap<Owner,List<Output>> output=new TreeMap<>();
            TreeMap<Owner,List<Receipt>> receipts=new TreeMap<>();
            for(Output o:result.outputs())output.computeIfAbsent(Owner.of(o.next()),unused->new ArrayList<>()).add(o);
            for(BoundaryReceipt r:result.receipts()){
                Owner a=new Owner(r.fromX(),r.fromZ()),b=new Owner(r.toX(),r.toZ());Transfer t=r.transfer();
                BigDecimal v=new BigDecimal(t.acceptedVolume());
                receipts.computeIfAbsent(a,unused->new ArrayList<>()).add(receipt(frozen,t,b,v.negate()));
                receipts.computeIfAbsent(b,unused->new ArrayList<>()).add(receipt(frozen,t,a,v));
            }
            ArrayList<RegionOutput> regions=new ArrayList<>();
            for(var e:output.entrySet()){
                List<Receipt> rs=receipts.getOrDefault(e.getKey(),List.of());
                BigDecimal delta=e.getValue().stream().map(Output::exactSignedVolume).reduce(BigDecimal.ZERO,BigDecimal::add);
                BigDecimal paired=rs.stream().map(Receipt::signedVolume).reduce(BigDecimal.ZERO,BigDecimal::add);
                if(delta.compareTo(paired)!=0)throw new ArithmeticException("regional exact receipt mismatch");
                regions.add(new RegionOutput(e.getKey(),e.getValue(),rs));
            }
            return new Settlement(result.status(),result.next(),regions,result.transfers(),result.evidence(),null);
        }catch(IllegalArgumentException|ArithmeticException e){return Settlement.noPublish(Status.FAILED_NO_PUBLISH,e.getMessage());}
    }
    private static <T> boolean sameSet(List<T> supplied,Set<T> expected) {
        return supplied.size()==expected.size()&&new HashSet<>(supplied).equals(expected);
    }
    private static Receipt receipt(Snapshot s,Transfer t,Owner other,BigDecimal v){
        return new Receipt(s.world(),s.sourceStage(),s.sourceVersion(),s.iteration(),t.face(),t.donor(),t.receiver(),other,v);
    }
    static Snapshot canonical(Snapshot s){
        TreeMap<CellKey,Cell> by=new TreeMap<>();
        for(Cell c:s.cells())if(!c.world().equals(s.world())||by.putIfAbsent(c.key(),c)!=null)
            throw new IllegalArgumentException("invalid snapshot inventory");
        FaceTopology.rejectOverlappingCells(by.keySet());
        return new Snapshot(s.world(),s.sourceStage(),s.sourceVersion(),s.iteration(),s.declaredClosed(),List.copyOf(by.values()));
    }
}

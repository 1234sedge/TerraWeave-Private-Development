package tw.experiment;

import java.util.*;
import java.math.BigDecimal;
import tw.geo.AirReferenceScope;
import tw.hydro.SurfaceDrainage.Grid;
import tw.land.LandResidual;
import tw.land.EpochSettlement;
import tw.surface.InitialSurfaceH0;
import static tw.surface.SurfaceContract.*;
import static tw.land.LandResidual.*;

/** Research-only one-step adapter from actual H0 to the original closed
 * active-layer residual. All dry-LAND/material stock, mobility, layer base
 * and exterior assumptions are declared here, NOT actual geology/soil or
 * water/erosion time. No new transfer law, source publication, checkpoint,
 * real water or previous-trial feedback. */
public final class E1AssumedSlopeTransport {
    private E1AssumedSlopeTransport(){}
    public static final String VERSION="e1-model-assumed-unit-slope-transport-v1";
    public static final double REFERENCE_LENGTH=1.0;
    public enum StudyStatus { MODEL_ASSUMED_PROVISIONAL, HOLD_INCOMPLETE_BOUNDARY, UNKNOWN_SOURCE, UNKNOWN_STOCK, FAILED_NO_PUBLISH }
    public record Scenario(String id,CandidateRevision revision,Grid grid,OptionalDouble assumedThicknessWorldBlocks,
                           double mobility,double alpha,BoundaryPolicy exterior){
        public Scenario{
            require(id!=null&&id.matches("[A-Za-z0-9._/-]{1,128}")&&revision!=null&&grid!=null&&assumedThicknessWorldBlocks!=null&&exterior!=null,
                    "missing or invalid E1 scenario");
            require(assumedThicknessWorldBlocks.isEmpty()||Double.isFinite(assumedThicknessWorldBlocks.getAsDouble())&&assumedThicknessWorldBlocks.getAsDouble()>=0,
                    "invalid E1 assumed thickness");
            require(Double.isFinite(mobility)&&mobility>=0&&mobility<=1&&Double.isFinite(alpha)&&alpha>=0,
                    "invalid E1 mobility/intensity");
        }
    }
    /** Only raw original-kernel output for research; no publishable
     * Snapshot and no API accepting an earlier output as new H0 authority.
     * EpochSettlement has separately refused the provisional transaction. */
    public record Diagnostic(Snapshot opening,TopologyInput topology,LandResidual.Result residual,
                             EpochSettlement.Manifest manifest,List<EpochSettlement.RegionPacket> packets,
                             EpochSettlement.Settlement publicationCheck){
        public Diagnostic{packets=List.copyOf(packets);}
    }
    public static final class Study {
        private final Scenario scenario;private final StudyStatus status;private final Optional<Diagnostic> diagnostic;
        private Study(Scenario scenario,StudyStatus status,Optional<Diagnostic> diagnostic){
            this.scenario=scenario;this.status=status;this.diagnostic=diagnostic;
        }
        public Scenario scenario(){return scenario;}
        public StudyStatus status(){return status;}
        public Optional<Diagnostic> diagnostic(){return diagnostic;}
    }
    private static void require(boolean ok,String m){if(!ok)throw new IllegalArgumentException(m);}
    private static CellKey key(Column c){return new CellKey(c.x(),c.z(),(long)c.x()+1,(long)c.z()+1);}
    private static EpochSettlement.Owner owner(Column c){return new EpochSettlement.Owner(Math.floorDiv(c.x(),16),Math.floorDiv(c.z(),16));}
    public static Scope bind(AirReferenceScope h0,CandidateRevision expected,Grid grid){
        require(h0!=null&&expected!=null&&grid!=null&&expected.equals(h0.revision()),"foreign or missing E1 H0 revision");
        require(grid.pitch()==1&&grid.size()<=MAX_CELLS,"E1 only bounded actual unit cells");
        var source=new ArrayList<InitialSurfaceH0.Sample>(grid.size());
        for(int i=0;i<grid.size();i++){
            var c=grid.column(i);var s=h0.sampleAt(c);
            require(s.bed().revision().equals(expected)&&s.bed().column().equals(c)&&s.water().revision().equals(expected)
                    &&s.water().column().equals(c)&&s.water().state()==WaterState.UNKNOWN&&s.water().waterHeadY().isEmpty(),
                    "foreign or incorrectly resolved E1 H0 source");
            source.add(s);
        }
        return new Scope(expected,grid,List.copyOf(source));
    }
    public static final class Scope{
        private final CandidateRevision revision;private final Grid grid;private final List<InitialSurfaceH0.Sample> source;
        private Scope(CandidateRevision revision,Grid grid,List<InitialSurfaceH0.Sample> source){
            this.revision=revision;this.grid=grid;this.source=source;
        }
        public CandidateRevision revision(){return revision;} public Grid grid(){return grid;}
        public List<InitialSurfaceH0.Sample> source(){return source;}
        /** Construct each conditional scenario from the same original actual
         * H0, never from rounded projected output or apparent water state. */
        public Study run(Scenario scenario){
            require(scenario!=null&&scenario.revision().equals(revision)&&scenario.grid().equals(grid),"foreign E1 scenario/revision/grid");
            var profile=revision.profile();var world=profile.world();
            boolean assumed=scenario.assumedThicknessWorldBlocks().isPresent();
            double thickness=scenario.assumedThicknessWorldBlocks().orElse(Double.NaN);
            var cells=new ArrayList<Cell>(grid.size());
            var owners=new TreeMap<CellKey,EpochSettlement.Owner>();
            for(int i=0;i<grid.size();i++){
                var s=source.get(i);var c=grid.column(i);
                if(s.status()!=InitialSurfaceH0.Status.RESOLVED_H0||s.bed().solidTopY().isEmpty()
                        ||s.bed().solidTopY().orElseThrow()<=profile.minBlockY())
                    return new Study(scenario,StudyStatus.UNKNOWN_SOURCE,Optional.empty());
                double top=s.bed().solidTopY().orElseThrow();
                // There is no numeric base for an empty solid column. Even
                // the assumed layer must stay inside the named H0 datum.
                if(assumed&&new BigDecimal(top).subtract(new BigDecimal(thickness)).compareTo(BigDecimal.valueOf(profile.minBlockY()))<0)
                    return new Study(scenario,StudyStatus.FAILED_NO_PUBLISH,Optional.empty());
                var k=key(c);var o=owner(c);
                // LAND is an explicit counterfactual domain choice in this
                // experiment. It is NOT derived from above/below sea, H3 or
                // vegetation. Unknown stock sets no numerical thickness.
                var cell=new Cell(world,k,o.x(),o.z(),top,1.0,assumed?Domain.LAND:Domain.UNKNOWN_DOMAIN,
                        assumed?Stock.MODEL_ASSUMED:Stock.UNKNOWN_STOCK,thickness);
                cells.add(cell);owners.put(k,o);
            }
            // SourceStage/Version carry complete H0 identity together with
            // Snapshot's WorldKey and separate abstract iteration=0. The
            // assumption is not a new source producer or actual soil.
            String stage=InitialSurfaceH0.STAGE;
            String version=revision.producerVersion().length()+":"+revision.producerVersion()+"|profile="+profile.version().length()+":"+profile.version()+"|datum="+profile.minBlockY()+":"
                    +profile.maxBlockYExclusive()+":"+profile.seaSurfaceY()+"|H0epoch="+revision.epoch()+"|"+VERSION
                    +"|scenario="+scenario.id()+"|H="+(assumed?Double.toHexString(thickness):"UNKNOWN")
                    +"|mobility="+Double.toHexString(scenario.mobility())+"|alpha="+Double.toHexString(scenario.alpha())
                    +"|exterior="+scenario.exterior();
            boolean closed=scenario.exterior()==BoundaryPolicy.SEALED_NO_FLUX;
            var opening=new Snapshot(world,stage,version,0,closed,cells);
            var faces=new ArrayList<Face>();var boundaries=new ArrayList<Boundary>();
            // Exactly one physical edge per E/S neighbor with unit length;
            // verified denotes actual rectangular contact geometry, not
            // measured substrate mobility. Exterior policy is assumption.
            for(int i=0;i<grid.size();i++){
                int ix=i%grid.width(),iz=i/grid.width();var c=grid.column(i);var a=key(c);
                long x=c.x(),z=c.z();
                if(ix+1<grid.width())faces.add(new Face(world,a,key(grid.column(i+1)),Axis.X,x+1,z,z+1,scenario.mobility(),true));
                else boundaries.add(new Boundary(world,a,Axis.X,x+1,z,z+1,scenario.exterior()));
                if(iz+1<grid.height())faces.add(new Face(world,a,key(grid.column(i+grid.width())),Axis.Z,z+1,x,x+1,scenario.mobility(),true));
                else boundaries.add(new Boundary(world,a,Axis.Z,z+1,x,x+1,scenario.exterior()));
                if(ix==0)boundaries.add(new Boundary(world,a,Axis.X,x,z,z+1,scenario.exterior()));
                if(iz==0)boundaries.add(new Boundary(world,a,Axis.Z,z,x,x+1,scenario.exterior()));
            }
            var topology=new TopologyInput(world,stage,version,faces,boundaries);
            var result=LandResidual.step(opening,topology,scenario.alpha(),REFERENCE_LENGTH);
            var manifest=new EpochSettlement.Manifest(opening,owners,topology,scenario.alpha(),REFERENCE_LENGTH);
            var packets=packets(manifest);
            // Exercise the actual publication barrier, never upgrade
            // MODEL_ASSUMED to KNOWN to manufacture a successful epoch.
            var publication=EpochSettlement.prepare(opening,manifest,packets);
            if(publication.status()==Status.VALIDATED_CLOSED||publication.next()!=null
                    ||!publication.regions().isEmpty()||!publication.transfers().isEmpty()||publication.evidence()!=null)
                throw new IllegalStateException("provisional E1 publication unexpectedly allowed");
            var diag=new Diagnostic(opening,topology,result,manifest,packets,publication);
            if(result.status()==Status.FAILED_NO_PUBLISH)return new Study(scenario,StudyStatus.FAILED_NO_PUBLISH,Optional.of(diag));
            if(!assumed)return new Study(scenario,StudyStatus.UNKNOWN_STOCK,Optional.of(diag));
            // Unit-cell numerators are continuous world heights exactly;
            // never let a rounded boundary test conceal an out-of-datum result.
            if(result.next()!=null)for(var c:result.next().cells()){
                var y=c.surfaceVolumeNumerator();
                if(y==null||y.compareTo(BigDecimal.valueOf(profile.minBlockY()))<0
                        ||y.compareTo(BigDecimal.valueOf(profile.maxBlockYExclusive()))>0)
                    return new Study(scenario,StudyStatus.FAILED_NO_PUBLISH,Optional.empty());
            }
            var proof=result.topology();
            if(proof==null||!closed||proof.openLength()!=0||proof.unknownLength()!=0||proof.missingLength()!=0
                    ||result.next()==null||!result.next().declaredClosed())
                return new Study(scenario,StudyStatus.HOLD_INCOMPLETE_BOUNDARY,Optional.of(diag));
            if(result.status()!=Status.PROVISIONAL_NO_PUBLISH)
                throw new IllegalStateException("assumed E1 stock unexpectedly promoted");
            return new Study(scenario,StudyStatus.MODEL_ASSUMED_PROVISIONAL,Optional.of(diag));
        }
    }
    private static final class PacketBuilder{
        final List<Cell> cells=new ArrayList<>();final List<Face> faces=new ArrayList<>();final List<Boundary> boundaries=new ArrayList<>();
    }
    /** Only groups complete original graph claims for the existing epoch
     * barrier. It does not re-evaluate or apply any transfers. */
    private static List<EpochSettlement.RegionPacket> packets(EpochSettlement.Manifest manifest){
        var s=manifest.expected();var owners=manifest.owners();var map=new TreeMap<EpochSettlement.Owner,PacketBuilder>();
        for(var c:s.cells())map.computeIfAbsent(owners.get(c.key()),unused->new PacketBuilder()).cells.add(c);
        for(var f:manifest.topology().faces()){
            var a=owners.get(f.a());var b=owners.get(f.b());map.get(a).faces.add(f);
            if(!a.equals(b))map.get(b).faces.add(f);
        }
        for(var b:manifest.topology().boundaries())map.get(owners.get(b.cell())).boundaries.add(b);
        var out=new ArrayList<EpochSettlement.RegionPacket>();
        for(var e:map.entrySet()){
            var q=e.getValue();out.add(new EpochSettlement.RegionPacket(e.getKey(),s.world(),s.sourceStage(),s.sourceVersion(),s.iteration(),
                    q.cells,q.faces,q.boundaries));
        }
        return List.copyOf(out);
    }
}

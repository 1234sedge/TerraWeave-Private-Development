package tw.geo;

import java.util.*;
import tw.surface.InitialSurfaceH0;
import tw.hydro.SurfaceDrainage.Grid;
import tw.hydro.SurfaceDrainage.Boundary;
import tw.hydro.SurfaceDrainage.Face;
import tw.hydro.SurfaceDrainage.BoundaryKind;
import static tw.surface.SurfaceContract.*;
import static tw.geo.MarinePotential.*;

/**
 * One finite research snapshot binding an absolute column to genuine H0 and,
 * only where proved by its own root unit graph, a conditional marine head.
 * Neither the bed nor a model reservoir declares actual water/air/weather.
 * No global cache, second geography, pressure, humidity, or phase mechanism.
 */
public final class AirReferenceScope {
    public static final String VERSION="s2b3c1-air-reference-conditional-v1";
    // A minimum numerical resolution for an explicitly chosen offset, not
    // physical accuracy or a world-scale policy. Far tighter than a model metre.
    private static final double MAX_OFFSET_RELATIVE_ERROR=1e-9;
    private static final int[] DX={0,1,0,-1},DZ={-1,0,1,0};
    private final CandidateRevision revision;
    private final Map<Column,InitialSurfaceH0.Sample> samples;
    private AirReferenceScope(CandidateRevision revision,Map<Column,InitialSurfaceH0.Sample> owned){
        this.revision=revision; samples=Map.copyOf(owned);
    }
    private static void require(boolean ok,String msg){if(!ok)throw new IllegalArgumentException(msg);}

    /** Explicit research scenario, not a calibrated physical block scale or
     * observation. Y already is a world-block boundary coordinate. */
    public record Scenario(String version,double metersPerWorldBlock,double offsetMeters) {
        public Scenario {
            require(version!=null&&!version.isBlank(),"missing air reference scenario version");
            require(Double.isFinite(metersPerWorldBlock)&&metersPerWorldBlock>=Double.MIN_NORMAL
                    &&Double.isFinite(offsetMeters)&&offsetMeters>=Double.MIN_NORMAL,
                    "scale/offset must be positive finite normal metres");
        }
    }
    public enum Status { CONDITIONAL_MARINE_HEAD, UNRESOLVED_SURFACE }

    /** Real immutable source and optional conditional location, not an
     * atmospheric state. The actual interface remains absent until a later
     * independently authoritative water/land contract exists. */
    public static final class Reference {
        private final InitialSurfaceH0.Sample source;
        private final Scenario scenario;
        private final Optional<RootKey> conditionalRoot;
        private final OptionalDouble conditionalHead,location;
        private Reference(InitialSurfaceH0.Sample source,Scenario scenario,MarineEvidence marine,OptionalDouble location){
            this.source=source;this.scenario=scenario;this.location=location;
            // Do not retain the complete proof/snapshot graph through a
            // single derived reference. The private owner-bound evidence is
            // needed for issuance, not a transferable grant for other cells.
            conditionalRoot=marine==null?Optional.empty():Optional.of(marine.root.key());
            conditionalHead=marine==null?OptionalDouble.empty():OptionalDouble.of(marine.root.headY());
        }
        public CandidateRevision revision(){return source.bed().revision();}
        public Column column(){return source.bed().column();}
        public InitialSurfaceH0.Sample source(){return source;}
        public Scenario scenario(){return scenario;}
        public Status status(){return conditionalRoot.isEmpty()?Status.UNRESOLVED_SURFACE:Status.CONDITIONAL_MARINE_HEAD;}
        public Optional<RootKey> conditionalRoot(){return conditionalRoot;}
        public OptionalDouble conditionalSurfaceY(){return conditionalHead;}
        public OptionalDouble conditionalAirSampleY(){return location;}
        public WaterState actualWaterState(){return source.water().state();}
        public OptionalDouble actualWaterHeadY(){return source.water().waterHeadY();}
        public OptionalDouble actualAirSurfaceY(){return OptionalDouble.empty();}
        public OptionalDouble actualAirSampleY(){return OptionalDouble.empty();}
    }

    /** Genuine root and result formed together inside this exact Snapshot.
     * A public Cell/RootKey/Result supplied separately never grants this
     * authority. Even an independently sampled identical revision does not
     * own this proof. Partial-budget results retain their geometry but cannot
     * authorize an atmospheric reference for this complete-registration test. */
    public static final class MarineEvidence {
        private final AirReferenceScope owner;
        private final ModelRoot root;
        private final Result result;
        private final Set<Column> eligible;
        private MarineEvidence(AirReferenceScope owner,ModelRoot root,Result result,Set<Column> eligible){
            this.owner=owner;this.root=root;this.result=result;this.eligible=Set.copyOf(eligible);
        }
        public ModelRoot root(){return root;}
        public Result result(){return result;}
        public boolean complete(){return !eligible.isEmpty();}
    }
    public CandidateRevision revision(){return revision;}
    public Set<Column> columns(){return samples.keySet();}
    public InitialSurfaceH0.Sample sampleAt(Column c){
        require(c!=null&&samples.containsKey(c),"unregistered absolute column");
        return samples.get(c);
    }

    /** The actual prior producer and H0 generator are called once for the
     * explicitly admitted finite set; no fallback to a raster, raw caller
     * height, different world, or an existing but unrelated snapshot. */
    public static AirReferenceScope sample(InitialSurfaceH0.Mapping mapping,List<Column> columns){
        require(mapping!=null&&columns!=null&&columns.size()>0
                &&columns.size()<=TectonicContext.MAX_BATCH,"missing or over-budget air reference scope");
        List<Column> fixed;
        try{fixed=List.copyOf(columns);}catch(NullPointerException e){throw new IllegalArgumentException("missing registered column",e);}
        require(fixed.size()<=TectonicContext.MAX_BATCH&&!fixed.isEmpty()&&new HashSet<>(fixed).size()==fixed.size(),
                "duplicate or over-budget registered column");
        var rev=mapping.revision();
        var priors=samplePriors(rev.profile(),fixed);
        var map=new HashMap<Column,InitialSurfaceH0.Sample>();
        for(int i=0;i<fixed.size();i++){
            var c=fixed.get(i);
            var h=InitialSurfaceH0.generate(mapping,rev,c,priors.get(i));
            require(c.equals(h.prior().column())&&c.equals(h.bed().column())&&c.equals(h.water().column())
                    &&rev.equals(h.bed().revision())&&rev.equals(h.water().revision())
                    &&rev.profile().equals(h.prior().profile())&&rev.profile().world().equals(h.prior().source().world())
                    &&InitialSurfaceH0.STAGE.equals(h.stage())&&h.water().state()==WaterState.UNKNOWN
                    &&h.water().waterHeadY().isEmpty(),"foreign H0 snapshot source");
            map.put(c,h);
        }
        return new AirReferenceScope(rev,map);
    }
    private List<InitialSurfaceH0.Sample> subset(Collection<Column> c){
        return c.stream().map(this::sampleAt).toList();
    }
    private static List<Boundary> openExterior(CandidateRevision rev,Grid g){
        var out=new ArrayList<Boundary>();
        for(int i=0;i<g.size();i++){
            int x=i%g.width(),z=i/g.width();
            for(int j=0;j<4;j++){
                int nx=x+DX[j],nz=z+DZ[j];
                if(nx<0||nx>=g.width()||nz<0||nz>=g.height())
                    out.add(new Boundary(rev,g.column(i),1,Face.values()[j],BoundaryKind.OPEN_UNKNOWN,OptionalDouble.empty()));
            }
        }
        require(out.size()==g.boundaryFaces(),"incomplete finite exterior");
        return List.copyOf(out);
    }

    /** Produces an owner-bound root evidence only by calling the existing real
     * geologic policy and finite graph with the owned H0 samples. The caller
     * cannot supply a prepared ModelRoot, arbitrary Result, Grid or face. */
    public Optional<MarineEvidence> marine(RootKey key,int budget){
        require(key!=null&&key.world().equals(revision.profile().world()),"foreign marine root WorldKey");
        require(budget>0&&budget<=tw.hydro.SurfaceDrainage.MAX_COLUMNS,"invalid marine proof budget");
        var wide=wideColumns(key);var fine=patchColumns(key);
        require(samples.keySet().containsAll(wide)&&samples.keySet().containsAll(fine),"missing complete actual marine footprint");
        var raw=new ArrayList<MacroHeight.Sample>();
        try(var session=new TectonicContext(revision.profile().world()).openSession()){
            for(Column c:geologyColumns(key).stream().sorted(Comparator.comparingInt(Column::z).thenComparingInt(Column::x)).toList())
                raw.add(session.rawMacro(c.point()));
        }
        var assessment=qualifyRoot(key,revision,subset(wide),subset(fine),raw);
        if(assessment.root().isEmpty())return Optional.empty();
        var root=assessment.root().orElseThrow();
        int minX=fine.stream().mapToInt(Column::x).min().orElseThrow(),maxX=fine.stream().mapToInt(Column::x).max().orElseThrow();
        int minZ=fine.stream().mapToInt(Column::z).min().orElseThrow(),maxZ=fine.stream().mapToInt(Column::z).max().orElseThrow();
        var g=new Grid(minX,minZ,Math.addExact(Math.subtractExact(maxX,minX),1),
                Math.addExact(Math.subtractExact(maxZ,minZ),1),1);
        require(g.width()==17&&g.height()==17&&fine.size()==g.size(),"outside registered unit patch");
        var result=analyze(revision,g,subset(fine),openExterior(revision,g),Optional.of(root),budget);
        require(root.revision().equals(revision)&&root.key().equals(key)&&root.headY()==revision.profile().seaSurfaceY()
                &&result.revision().equals(revision)&&result.grid().equals(g)&&root.policy().equals(result.policy())
                &&root.policy().equals(POLICY)&&result.cells().size()==g.size(),"inconsistent issued marine proof");
        var covered=new HashSet<Column>();
        var positive=new HashSet<Column>();
        for(var cell:result.cells()){
            require(fine.contains(cell.column())&&covered.add(cell.column()),"foreign or duplicate proof column");
            if(cell.state()==State.SEA_CONNECTED_POTENTIAL&&cell.extent()==Extent.OPEN_UNKNOWN
                    &&cell.root().filter(key::equals).isPresent())positive.add(cell.column());
        }
        require(covered.equals(fine),"omitted proof column");
        return Optional.of(new MarineEvidence(this,root,result,
                result.visited()==g.size()&&positive.size()==g.size()?positive:Set.of()));
    }

    private static OptionalDouble conditionalLocation(int head,VerticalProfile p,Scenario s){
        double delta=s.offsetMeters()/s.metersPerWorldBlock();
        double y=head+delta;
        require(Double.isFinite(delta)&&delta>=Double.MIN_NORMAL&&Double.isFinite(y)&&y>head
                &&y>=p.minBlockY()&&y<p.maxBlockYExclusive(),"air offset outside representable vertical datum");
        double represented=(y-head)*s.metersPerWorldBlock();
        require(Math.ulp(y)/delta<=MAX_OFFSET_RELATIVE_ERROR&&Double.isFinite(represented)&&represented>0
                &&Math.abs(represented-s.offsetMeters())/s.offsetMeters()<=MAX_OFFSET_RELATIVE_ERROR,
                "air offset loses numerical resolution");
        return OptionalDouble.of(y);
    }

    /** No evidence -> unresolved, not dry. A witness from another instance,
     * revision or WorldKey is rejected even if values happen to agree. A
     * complete proof does not authorize a coarse neighbouring point. */
    public Reference reference(CandidateRevision expected,Column c,Optional<MarineEvidence> evidence,Scenario scene){
        require(expected!=null&&expected.equals(revision)&&evidence!=null&&scene!=null,"wrong/missing air scope revision or scene");
        var h=sampleAt(c);
        var m=evidence.orElse(null);
        if(m!=null)require(m.owner==this&&m.root.revision().equals(revision)&&m.result.revision().equals(revision)
                &&m.root.key().world().equals(revision.profile().world()),"foreign marine evidence owner/revision");
        if(m==null||!m.eligible.contains(c)||h.status()!=InitialSurfaceH0.Status.RESOLVED_H0
                ||h.bed().solidTopY().isEmpty()||h.bed().solidTopY().orElseThrow()<=revision.profile().minBlockY())
            return new Reference(h,scene,null,OptionalDouble.empty());
        var head=m.root.headY();var top=h.bed().solidTopY().orElseThrow();
        require(top<head&&Math.ceil(top)<head,"inconsistent conditional head/solid bed");
        return new Reference(h,scene,m,conditionalLocation(head,revision.profile(),scene));
    }
}

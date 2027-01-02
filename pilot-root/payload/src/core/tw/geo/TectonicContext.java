package tw.geo;

import java.util.*;
import tw.core.WorldKey;

/**
 * First upstream geological authority, from the verified FluxDetail plate
 * geometry only. No climate/hydrology/material/height/soil solver; motion uses selected plate, not mixed field.
 * WorldKey is the neutral immutable common identity in tw.core.
 * All authoritative outputs are explicit and immutable.
 */
public final class TectonicContext {
    public static final String STAGE="TECTONIC_GEOMETRY";
    public static final String SOURCE_VERSION="fluxdetail-plate-geometry-v1";
    public static final String MOTION_STAGE="TECTONIC_KINEMATICS";
    public static final String MOTION_SOURCE_VERSION="fluxdetail-hard-plate-motion-v1";
    public static final String CONTINENTAL_STAGE="STATIC_CONTINENTAL_BACKGROUND";
    public static final String CONTINENTAL_SOURCE_VERSION="fluxdetail-static-continent-v1";
    public static final int MAX_CONTACT_BATCH=2048;
    /** Legacy horizontal world blocks per model unit. No physical km claim. */
    public static final double WORLD_BLOCKS_PER_MODEL_UNIT=0.5;
    public static final double MAX_ABSOLUTE_WORLD_COORDINATE=30_000_000;
    public static final int MAX_BATCH=16_384;
    private final WorldKey world;
    public TectonicContext(WorldKey world){this.world=Objects.requireNonNull(world);}
    public WorldKey world(){return world;}
    public String sourceStage(){return STAGE;}
    public String sourceVersion(){return SOURCE_VERSION;}
    /** Exact legacy absolute-coordinate mapping, including near-quarter snap. */
    private static void checkCoordinate(double worldCoordinate){
        if(!Double.isFinite(worldCoordinate)||Math.abs(worldCoordinate)>MAX_ABSOLUTE_WORLD_COORDINATE)
            throw new IllegalArgumentException("world coordinate outside bounded research domain");
    }
    public static double modelCoordinate(double worldCoordinate){
        checkCoordinate(worldCoordinate);
        double value=worldCoordinate*2.0;
        double quarter=Math.rint(value*4.0)*0.25;
        return Math.abs(value-quarter)<=2.0*Math.ulp(value)?quarter:value;
    }
    public record Point(double worldX,double worldZ){
        public Point {checkCoordinate(worldX);checkCoordinate(worldZ);}
    }
    /** MACRO/MICRO are weighted station families, NOT continental/oceanic rock. */
    public enum PlateFamily { MACRO, MICRO }
    public enum BoundaryStatus { NEARBY_PAIR, NO_NEARBY_PAIR }
    /** Soft distance alone never classifies motion or crust type. UNKNOWN
     * is never a passive/intraplate classification or an uplift input. */
    public enum BoundaryType { UNKNOWN_UNMODELED, NO_NEARBY_PAIR }
    /** F2-F1-style smoothed distance proxy, NOT Euclidean fault distance.
     * Absence means none in the finite candidate support, not no world fault. */
    public record Boundary(BoundaryStatus status,OptionalDouble modelDistanceProxy,
                           OptionalDouble worldDistanceProxy,BoundaryType type){
        public Boundary {
            Objects.requireNonNull(status);Objects.requireNonNull(modelDistanceProxy);
            Objects.requireNonNull(worldDistanceProxy);Objects.requireNonNull(type);
            if(status==BoundaryStatus.NO_NEARBY_PAIR){
                if(modelDistanceProxy.isPresent()||worldDistanceProxy.isPresent()||type!=BoundaryType.NO_NEARBY_PAIR)
                    throw new IllegalArgumentException("absent pair has no numeric distance or tectonic type");
            }else{
                if(modelDistanceProxy.isEmpty()||worldDistanceProxy.isEmpty()||type!=BoundaryType.UNKNOWN_UNMODELED)
                    throw new IllegalArgumentException("nearby pair requires distance and unmodeled type");
                double d=modelDistanceProxy.getAsDouble(),w=worldDistanceProxy.getAsDouble();
                if(!Double.isFinite(d)||d<0||d>PlateGeometry.MAX_E1||Double.doubleToLongBits(d*WORLD_BLOCKS_PER_MODEL_UNIT)!=Double.doubleToLongBits(w))
                    throw new IllegalArgumentException("inconsistent boundary proxy units");
            }
        }
    }
    /** Authority records are constructed only by this context; consumers
     * cannot substitute a guessed family/id while retaining provenance.
     * No serialization or cross-process authentication in this slice. */
    public static final class Sample {
        private final WorldKey world;
        private final Point position;
        private final long plateId;
        private final PlateFamily plateFamily;
        private final Boundary boundary;
        private Sample(WorldKey world,Point position,long plateId,PlateFamily plateFamily,Boundary boundary){
            this.world=world;this.position=position;this.plateId=plateId;this.plateFamily=plateFamily;this.boundary=boundary;
        }
        public WorldKey world(){return world;}public Point position(){return position;}public long plateId(){return plateId;}
        public PlateFamily plateFamily(){return plateFamily;}public Boundary boundary(){return boundary;}
        public String sourceStage(){return STAGE;}public String sourceVersion(){return SOURCE_VERSION;}
        @Override public boolean equals(Object other){return other instanceof Sample s&&world.equals(s.world)&&position.equals(s.position)
                &&plateId==s.plateId&&plateFamily==s.plateFamily&&boundary.equals(s.boundary);}
        @Override public int hashCode(){return Objects.hash(world,position,plateId,plateFamily,boundary);}
        @Override public String toString(){return "Sample["+world+","+position+","+plateId+","+plateFamily+","+boundary+"]";}
    }
    /** Plate station attributes are in model geometry units. Weight is the
     * legacy regular-station weight; micro selection cost includes the old
     * separate fixed penalty, not continental lithology. */
    public record Station(long plateId,PlateFamily family,double centerXModel,double centerZModel,double recordWeightModel){}
    public enum Payload { CARRIES_CONTINENTAL_PROXY, OTHER_PLATE_PROXY, UNKNOWN_THRESHOLD }
    /** Pole in warped model plane, omega in legacy proxy per model coordinate;
     * velocities are legacy dimensionless motion proxies, not cm/year. */
    public record Pole(double xModel,double zModel,double omegaProxyPerModel){}
    public record Vector(double x,double z){}
    public record MotionData(Station station,Payload payload,Optional<Pole> pole,Optional<Vector> velocityProxy){}
    public static final class MotionSample {
        private final Sample geometry;private final MotionData motion;
        private MotionSample(Sample geometry,MotionData motion){this.geometry=geometry;this.motion=motion;}
        public Sample geometry(){return geometry;}public MotionData motion(){return motion;}
        public WorldKey world(){return geometry.world;}public String sourceStage(){return MOTION_STAGE;}
        public String sourceVersion(){return MOTION_SOURCE_VERSION;}
        @Override public boolean equals(Object o){return o instanceof MotionSample s&&geometry.equals(s.geometry)&&motion.equals(s.motion);}
        @Override public int hashCode(){return Objects.hash(geometry,motion);}
    }
    /** One exact integer world-grid adjacency. Same endpoints' plate IDs do
     * not establish absence of intermediate discontinuities. */
    public record Edge(Point a,Point b){
        public Edge{
            Objects.requireNonNull(a);Objects.requireNonNull(b);
            if(a.worldX!=Math.rint(a.worldX)||a.worldZ!=Math.rint(a.worldZ)||b.worldX!=Math.rint(b.worldX)||b.worldZ!=Math.rint(b.worldZ)
                    ||Math.abs(a.worldX-b.worldX)+Math.abs(a.worldZ-b.worldZ)!=1)
                throw new IllegalArgumentException("contact evidence requires adjacent integer world points");
        }
    }
    public record Bracket(Point a,Point b){}
    public enum ContactStatus { NO_OBSERVED_CONTACT, THIRD_PLATE_OBSERVED, UNPROVEN_LOCAL_PAIR, CERTIFIED_LOCAL_MODEL_PAIR }
    public enum RelativeKind { OPENING, CLOSING, SHEAR, MIXED, AMBIGUOUS }
    /** Decomposition in the legacy warped-model Voronoi bisector frame;
     * not a true world physical fault strike or subduction class. */
    public record ModelPairEvidence(Vector fineStationAModel,Vector fineStationBModel,Vector representativeWarpedModel,
                                    Vector modelNormalAToB,double thirdStationMarginModel,double requiredMarginModel){}
    public record Projection(ModelPairEvidence pair,double openingProxy,double shearProxy,RelativeKind kind){
        public Vector modelNormalAToB(){return pair.modelNormalAToB;}
        public double thirdStationMarginModel(){return pair.thirdStationMarginModel;}
    }
    public static final class Contact {
        private final WorldKey world;private final Edge edge;private final Bracket bracket;private final long plateA,plateB;
        private final ContactStatus status;private final Optional<Point> representative;
        private final Optional<Vector> relative;private final Optional<Projection> projection;
        private final OptionalLong observedThird;private final Optional<ModelPairEvidence> modelPair;
        private Contact(WorldKey world,Edge edge,Bracket bracket,long plateA,long plateB,ContactStatus status,Optional<Point> representative,
                        Optional<Vector> relative,Optional<Projection> projection,OptionalLong observedThird,Optional<ModelPairEvidence> modelPair){
            this.world=world;this.edge=edge;this.bracket=bracket;this.plateA=plateA;this.plateB=plateB;this.status=status;
            this.representative=representative;this.relative=relative;this.projection=projection;this.observedThird=observedThird;this.modelPair=modelPair;
        }
        public WorldKey world(){return world;}public Edge edge(){return edge;}public long plateA(){return plateA;}public long plateB(){return plateB;}
        public ContactStatus status(){return status;}public Optional<Bracket> bracket(){return Optional.ofNullable(bracket);}public Optional<Point> representative(){return representative;}
        /** In uncertified cases relative compares candidate endpoint plates,
         * not an established physical shared boundary. */
        public Optional<Vector> relativeMotionProxy(){return relative;}public Optional<Projection> projection(){return projection;}
        public OptionalLong observedThirdPlateId(){return observedThird;}public Optional<ModelPairEvidence> modelPairEvidence(){return modelPair;}
        public String sourceStage(){return MOTION_STAGE;}public String sourceVersion(){return MOTION_SOURCE_VERSION;}
        @Override public boolean equals(Object o){return o instanceof Contact c&&world.equals(c.world)&&edge.equals(c.edge)&&Objects.equals(bracket,c.bracket)
                &&plateA==c.plateA&&plateB==c.plateB&&status==c.status&&representative.equals(c.representative)&&relative.equals(c.relative)&&projection.equals(c.projection)&&observedThird.equals(c.observedThird)&&modelPair.equals(c.modelPair);}
        @Override public int hashCode(){return Objects.hash(world,edge,bracket,plateA,plateB,status,representative,relative,projection,observedThird,modelPair);}
    }
    /** Absolute seed-specific mother-grid identity; grid is 11500 model
     * units (5750 world blocks), not a plate id or continental crust type. */
    public record ContinentalSource(long gridX,long gridZ){}
    /** Independent hard core assignment, unwarped/unshifted model plane.
     * Center belongs to the mother primary lobe, not necessarily its
     * strongest contributing lobe. Value is a legacy dimensionless proxy. */
    public record ContinentalCore(ContinentalSource source,double rawCoreProxy,double primaryXModel,double primaryZModel){}
    /** The immutable result of a full static background evaluation.
     * Legacy gap and secondary are raw ordered/pruned auxiliary values,
     * not physical distances nor proof of a globally second continent.
     * Negative gap or values below nominal floor are legal. These legacy
     * auxiliary diagnostics can jump at old candidate subcell boundaries
     * even while the raw field is locally continuous. They must NOT be
     * interpolated, differentiated or used directly as a continuous
     * elevation, material, uplift, mixing or physical-distance driver.
     * An explicit future authority would be needed for such a use.
     * Sea subtraction and submerged micro proxy are separate diagnostics. */
    public static final class ContinentalSample {
        private final WorldKey world;private final Point point;
        private final double raw,secondary,gap,sea,micro;
        private final Optional<ContinentalSource> dominant,secondarySource;private final Optional<ContinentalCore> core;
        private ContinentalSample(WorldKey world,Point point,ContinentalField.Field field,PlateGeometry.Core hard){
            this.world=world;this.point=point;raw=field.scalar();secondary=field.secondary();gap=field.gap();
            sea=field.sea();micro=field.micro();dominant=field.dominantSource().map(s->new ContinentalSource(s.gx(),s.gz()));
            secondarySource=field.secondarySource().map(s->new ContinentalSource(s.gx(),s.gz()));
            core=hard==null?Optional.empty():Optional.of(new ContinentalCore(new ContinentalSource(hard.sourceGx(),hard.sourceGz()),hard.val(),hard.x(),hard.z()));
        }
        public WorldKey world(){return world;}public Point position(){return point;}
        public String sourceStage(){return CONTINENTAL_STAGE;}public String sourceVersion(){return CONTINENTAL_SOURCE_VERSION;}
        public double rawBackgroundProxy(){return raw;}
        /** Visited legacy secondary diagnostic. No continuity contract. */
        public double legacySecondaryProxy(){return secondary;}
        /** Visited legacy gap diagnostic. No continuity or physical-distance contract. */
        public double legacyGapProxy(){return gap;}public double innerSeaSubtractionProxy(){return sea;}
        public double submergedMicroProxy(){return micro;}
        public Optional<ContinentalSource> dominantSource(){return dominant;}
        /** Only the visited legacy distinct source associated with secondary;
         * empty represents default floor (not proven no second source). */
        public Optional<ContinentalSource> legacySecondarySource(){return secondarySource;}
        public Optional<ContinentalCore> hardCore(){return core;}
        @Override public boolean equals(Object o){return o instanceof ContinentalSample c&&world.equals(c.world)&&point.equals(c.point)
          &&Double.doubleToLongBits(raw)==Double.doubleToLongBits(c.raw)&&Double.doubleToLongBits(secondary)==Double.doubleToLongBits(c.secondary)
          &&Double.doubleToLongBits(gap)==Double.doubleToLongBits(c.gap)&&Double.doubleToLongBits(sea)==Double.doubleToLongBits(c.sea)
          &&Double.doubleToLongBits(micro)==Double.doubleToLongBits(c.micro)&&dominant.equals(c.dominant)&&secondarySource.equals(c.secondarySource)&&core.equals(c.core);}
        @Override public int hashCode(){return Objects.hash(world,point,raw,secondary,gap,sea,micro,dominant,secondarySource,core);}
    }
    private ContinentalSample continental(Point p,PlateGeometry.Scratch w){
        Objects.requireNonNull(p);double x=modelCoordinate(p.worldX),z=modelCoordinate(p.worldZ);
        return new ContinentalSample(world,p,ContinentalField.evaluate(w,x,z,true),PlateGeometry.pangaeaCore(w,x,z));
    }
    /** Static shape only: no warp, coast shape noise, drift, crust mix,
     * uplift, or hydrology. */
    public ContinentalSample continental(Point p){return continental(p,new PlateGeometry.Scratch(world.seed()));}
    public List<ContinentalSample> continentalAll(List<Point> points){
        List<Point> frozen=freeze(points,MAX_BATCH);PlateGeometry.Scratch w=new PlateGeometry.Scratch(world.seed());
        var result=new ArrayList<ContinentalSample>(frozen.size());
        for(Point p:frozen)result.add(continental(p,w));return List.copyOf(result);
    }
    /** Drifted background before pair tectonics; no final crust or
     * land/sea, no physical velocity/time. Positive unresolved source
     * means no normalized aggregate. */
    private CrustBackground.Sample prepair(Point p,PlateGeometry.Scratch w){
        Objects.requireNonNull(p);
        return CrustBackground.sample(world,p,modelCoordinate(p.worldX),modelCoordinate(p.worldZ),w);
    }
    public CrustBackground.Sample prepair(Point p){return prepair(p,new PlateGeometry.Scratch(world.seed()));}
    public List<CrustBackground.Sample> prepairAll(List<Point> points){
        List<Point> frozen=freeze(points,MAX_BATCH);PlateGeometry.Scratch w=new PlateGeometry.Scratch(world.seed());
        var result=new ArrayList<CrustBackground.Sample>(frozen.size());for(Point p:frozen)result.add(prepair(p,w));
        return List.copyOf(result);
    }
    /** Pair-adjusted crust proxy, separate from prepair and all later relief. */
    private PairCrust.Sample pairCrust(Point p,PlateGeometry.Scratch w){
        Objects.requireNonNull(p);
        return PairCrust.sample(world,p,modelCoordinate(p.worldX),modelCoordinate(p.worldZ),w);
    }
    public PairCrust.Sample pairCrust(Point p){return pairCrust(p,new PlateGeometry.Scratch(world.seed()));}
    public List<PairCrust.Sample> pairCrustAll(List<Point> points){
        List<Point> frozen=freeze(points,MAX_BATCH);PlateGeometry.Scratch w=new PlateGeometry.Scratch(world.seed());
        var result=new ArrayList<PairCrust.Sample>(frozen.size());for(Point p:frozen)result.add(pairCrust(p,w));
        return List.copyOf(result);
    }
    /** Post-pair ocean crust modification; neither elevation nor land/sea. */
    private LateCrust.Sample lateCrust(Point p,PlateGeometry.Scratch w){
        Objects.requireNonNull(p);
        return LateCrust.sample(world,p,modelCoordinate(p.worldX),modelCoordinate(p.worldZ),w);
    }
    public LateCrust.Sample lateCrust(Point p){return lateCrust(p,new PlateGeometry.Scratch(world.seed()));}
    public List<LateCrust.Sample> lateCrustAll(List<Point> points){
        List<Point> frozen=freeze(points,MAX_BATCH);PlateGeometry.Scratch w=new PlateGeometry.Scratch(world.seed());
        var result=new ArrayList<LateCrust.Sample>(frozen.size());for(Point p:frozen)result.add(lateCrust(p,w));
        return List.copyOf(result);
    }
    /** Real original macro height (not final game surface), public grid4 contract. */
    private MacroGrid4.Sample macroHeight(Point p,PlateGeometry.Scratch w){
        Objects.requireNonNull(p);return MacroGrid4.sample(world,p,modelCoordinate(p.worldX),modelCoordinate(p.worldZ),w);
    }
    public MacroGrid4.Sample macroHeight(Point p){return macroHeight(p,new PlateGeometry.Scratch(world.seed()));}
    public List<MacroGrid4.Sample> macroHeightAll(List<Point> points){
        List<Point> frozen=freeze(points,MAX_BATCH);var w=new PlateGeometry.Scratch(world.seed());
        var out=new ArrayList<MacroGrid4.Sample>(frozen.size());for(Point p:frozen)out.add(macroHeight(p,w));return List.copyOf(out);
    }
    /** Exact raw macro diagnostic, deliberately not the interpolated API. */
    private MacroHeight.Sample rawMacro(Point p,PlateGeometry.Scratch w){
        Objects.requireNonNull(p);return MacroHeight.sample(world,p,modelCoordinate(p.worldX),modelCoordinate(p.worldZ),w);
    }
    public MacroHeight.Sample rawMacro(Point p){return rawMacro(p,new PlateGeometry.Scratch(world.seed()));}
    /** Optional caller-owned sequential sampling scope, e.g. streaming a
     * local terrain region when batch materialization is undesirable.
     * Never use across threads; close discards all ephemeral memo entries.
     * The stateless and batch APIs remain the default. */
    public Session openSession(){return new Session();}
    public final class Session implements AutoCloseable{
        private final Thread owner=Thread.currentThread();
        private PlateGeometry.Scratch scratch=new PlateGeometry.Scratch(world.seed());
        private Session(){}
        private void owner(){if(Thread.currentThread()!=owner)throw new IllegalStateException("sampling session belongs to another thread");}
        private PlateGeometry.Scratch active(){
            owner();if(scratch==null)throw new IllegalStateException("sampling session closed");return scratch;
        }
        public Sample sample(Point p){return TectonicContext.this.sample(p,active());}
        public MotionSample motion(Point p){return TectonicContext.this.motion(p,active());}
        public Contact contact(Edge e){return TectonicContext.this.contact(e,active());}
        public ContinentalSample continental(Point p){return TectonicContext.this.continental(p,active());}
        public CrustBackground.Sample prepair(Point p){return TectonicContext.this.prepair(p,active());}
        public PairCrust.Sample pairCrust(Point p){return TectonicContext.this.pairCrust(p,active());}
        public LateCrust.Sample lateCrust(Point p){return TectonicContext.this.lateCrust(p,active());}
        public MacroGrid4.Sample macroHeight(Point p){return TectonicContext.this.macroHeight(p,active());}
        public MacroHeight.Sample rawMacro(Point p){return TectonicContext.this.rawMacro(p,active());}
        @Override public void close(){owner();scratch=null;}
    }
    public Sample sample(Point position){return sample(position,new PlateGeometry.Scratch(world.seed()));}
    /** Batch-local bounded pure memo only; no shared mutable geography, no
     * cross-world cache, no generation-order effect on selected authority. */
    public List<Sample> sampleAll(List<Point> points){
        List<Point> frozen=freeze(points,MAX_BATCH);
        PlateGeometry.Scratch scratch=new PlateGeometry.Scratch(world.seed());
        ArrayList<Sample> out=new ArrayList<>(frozen.size());
        for(Point p:frozen)out.add(sample(p,scratch));return List.copyOf(out);
    }
    public MotionSample motion(Point p){return motion(p,new PlateGeometry.Scratch(world.seed()));}
    public List<MotionSample> motionAll(List<Point> points){
        List<Point> frozen=freeze(points,MAX_BATCH);PlateGeometry.Scratch scratch=new PlateGeometry.Scratch(world.seed());
        ArrayList<MotionSample> out=new ArrayList<>(frozen.size());for(Point p:frozen)out.add(motion(p,scratch));return List.copyOf(out);
    }
    public Contact contact(Edge edge){return contact(edge,new PlateGeometry.Scratch(world.seed()));}
    public List<Contact> contacts(List<Edge> edges){
        List<Edge> frozen=freeze(edges,MAX_CONTACT_BATCH);PlateGeometry.Scratch scratch=new PlateGeometry.Scratch(world.seed());
        ArrayList<Contact> out=new ArrayList<>(frozen.size());for(Edge e:frozen)out.add(contact(e,scratch));return List.copyOf(out);
    }
    private static <T> List<T> freeze(List<T> points,int budget){
        Objects.requireNonNull(points);if(points.size()>budget)throw new IllegalArgumentException("sample budget");
        ArrayList<T> frozen=new ArrayList<>();
        for(T p:points){if(frozen.size()>=budget)throw new IllegalArgumentException("sample budget");frozen.add(Objects.requireNonNull(p));}
        return frozen;
    }
    private PlateGeometry.Hard hard(Point p,PlateGeometry.Scratch scratch){
        Objects.requireNonNull(p);return PlateGeometry.hardAt(scratch,modelCoordinate(p.worldX),modelCoordinate(p.worldZ));
    }
    private PlateGeometry.Geometry geometry(Point p,PlateGeometry.Scratch scratch){
        Objects.requireNonNull(p);return PlateGeometry.at(scratch,modelCoordinate(p.worldX),modelCoordinate(p.worldZ));
    }
    private Sample sample(Point p,PlateGeometry.Scratch scratch){return sample(p,geometry(p,scratch));}
    private Sample sample(Point p,PlateGeometry.Geometry g){
        Boundary b=g.rawE1()==Double.MAX_VALUE
                ?new Boundary(BoundaryStatus.NO_NEARBY_PAIR,OptionalDouble.empty(),OptionalDouble.empty(),BoundaryType.NO_NEARBY_PAIR)
                :new Boundary(BoundaryStatus.NEARBY_PAIR,OptionalDouble.of(g.rawE1()),
                 OptionalDouble.of(g.rawE1()*WORLD_BLOCKS_PER_MODEL_UNIT),BoundaryType.UNKNOWN_UNMODELED);
        return new Sample(world,p,g.plateId(),g.micro()?PlateFamily.MICRO:PlateFamily.MACRO,b);
    }
    private MotionSample motion(Point p,PlateGeometry.Scratch scratch){
        PlateGeometry.Geometry g=geometry(p,scratch);var r=PlateMotion.at(scratch,g.winner().plate());
        return new MotionSample(sample(p,g),motionData(r,g.wx(),g.wz()));
    }
    private static Station station(PlateGeometry.Plate p){return new Station(p.id(),p.micro()?PlateFamily.MICRO:PlateFamily.MACRO,p.cx(),p.cz(),p.weight());}
    private static MotionData motionData(PlateMotion.Record r,double wx,double wz){
        if(!r.known())return new MotionData(station(r.plate()),Payload.UNKNOWN_THRESHOLD,Optional.empty(),Optional.empty());
        PlateMotion.Vector v=PlateMotion.velocity(r,wx,wz);
        return new MotionData(station(r.plate()),r.carriesContinentalProxy()?Payload.CARRIES_CONTINENTAL_PROXY:Payload.OTHER_PLATE_PROXY,
                Optional.of(new Pole(r.poleX(),r.poleZ(),r.omega())),Optional.of(new Vector(v.x(),v.z())));
    }
    private static Point mid(Point a,Point b){return new Point(a.worldX+(b.worldX-a.worldX)*.5,a.worldZ+(b.worldZ-a.worldZ)*.5);}
    private Contact contact(Edge edge,PlateGeometry.Scratch w){
        // Canonicalize orientation for fixed bracket/roundoff; invert only
        // oriented vectors when callers swap A/B. Scalar decomposition invariant.
        boolean reverse=edge.a.worldX>edge.b.worldX||edge.a.worldX==edge.b.worldX&&edge.a.worldZ>edge.b.worldZ;
        Edge canon=reverse?new Edge(edge.b,edge.a):edge;
        Contact c=solveContact(canon,w);
        if(!reverse)return c;
        Optional<Vector> rel=c.relative.map(v->new Vector(-v.x,-v.z));
        Optional<ModelPairEvidence> pair=c.modelPair.map(p->new ModelPairEvidence(p.fineStationBModel,p.fineStationAModel,p.representativeWarpedModel,
                new Vector(-p.modelNormalAToB.x,-p.modelNormalAToB.z),p.thirdStationMarginModel,p.requiredMarginModel));
        Optional<Projection> proj=c.projection.map(p->new Projection(pair.orElseThrow(),p.openingProxy,p.shearProxy,p.kind));
        Bracket b=c.bracket==null?null:new Bracket(c.bracket.b,c.bracket.a);
        return new Contact(world,edge,b,c.plateB,c.plateA,c.status,c.representative,rel,proj,c.observedThird,pair);
    }
    private Contact solveContact(Edge edge,PlateGeometry.Scratch w){
        Point a=edge.a,b=edge.b;PlateGeometry.Hard ga=hard(a,w),gb=hard(b,w);
        long aid=ga.plateId(),bid=gb.plateId();
        if(aid==bid)return new Contact(world,edge,null,aid,bid,ContactStatus.NO_OBSERVED_CONTACT,Optional.empty(),Optional.empty(),Optional.empty(),OptionalLong.empty(),Optional.empty());
        for(int i=0;i<12;i++){
            Point m=mid(a,b);PlateGeometry.Hard gm=hard(m,w);
            if(gm.plateId()==aid){a=m;ga=gm;}
            else if(gm.plateId()==bid){b=m;gb=gm;}
            else return new Contact(world,edge,new Bracket(a,b),aid,bid,ContactStatus.THIRD_PLATE_OBSERVED,
                    Optional.of(m),relative(w,ga,gb,gm.wx(),gm.wz()),Optional.empty(),OptionalLong.of(gm.plateId()),Optional.empty());
        }
        Point p=mid(a,b);PlateGeometry.Warped center=PlateGeometry.warp(w.seed,modelCoordinate(p.worldX),modelCoordinate(p.worldZ));
        Optional<Vector> rel=relative(w,ga,gb,center.x(),center.z());
        double dx=gb.winner().x()-ga.winner().x(),dz=gb.winner().z()-ga.winner().z(),len=Math.hypot(dx,dz);
        double da=Math.hypot(center.x()-ga.winner().x(),center.z()-ga.winner().z()),db=Math.hypot(center.x()-gb.winner().x(),center.z()-gb.winner().z());
        double margin=PlateGeometry.nearestOther(w,center,ga.winner(),gb.winner())-Math.max(da,db);
        // Old smooth value noise derivative <=3.75/wavelength per axis;
        // sum warp derivatives <2.66, including identity and world x2 the
        // axis-segment warped distance bound <10 model/world. Use 20 plus
        // 1e-4 model to cover coordinate snap/roundoff at +/-30M. Each
        // station distance is 1-Lipschitz in warped space. This proves both
        // adjacent winning cells outrank every third station locally, not
        // a unique world fault along the whole original edge.
        double span=Math.abs(a.worldX-b.worldX)+Math.abs(a.worldZ-b.worldZ);
        double bound=20*span*.5+1e-4;
        boolean pair=len>0&&margin>2*bound;
        Optional<ModelPairEvidence> pairEvidence=pair?Optional.of(new ModelPairEvidence(
            new Vector(ga.winner().x(),ga.winner().z()),new Vector(gb.winner().x(),gb.winner().z()),
            new Vector(center.x(),center.z()),new Vector(dx/len,dz/len),margin,2*bound)):Optional.empty();
        Optional<Projection> proj=Optional.empty();
        if(pair&&rel.isPresent()){
            Vector n=pairEvidence.orElseThrow().modelNormalAToB,v=rel.get();
            double opening=v.x*n.x+v.z*n.z,shear=-v.x*n.z+v.z*n.x;
            // Roundoff-only tolerance, not an empirical active boundary rule.
            double tol=16*Math.ulp(Math.max(1,Math.max(Math.abs(v.x),Math.abs(v.z))));
            boolean noN=Math.abs(opening)<=tol,noT=Math.abs(shear)<=tol;
            RelativeKind kind=noN?(noT?RelativeKind.AMBIGUOUS:RelativeKind.SHEAR):noT?(opening>0?RelativeKind.OPENING:RelativeKind.CLOSING):RelativeKind.MIXED;
            proj=Optional.of(new Projection(pairEvidence.orElseThrow(),opening,shear,kind));
        }
        return new Contact(world,edge,new Bracket(a,b),aid,bid,pair?ContactStatus.CERTIFIED_LOCAL_MODEL_PAIR:ContactStatus.UNPROVEN_LOCAL_PAIR,Optional.of(p),rel,proj,OptionalLong.empty(),pairEvidence);
    }
    private static Optional<Vector> relative(PlateGeometry.Scratch w,PlateGeometry.Hard a,PlateGeometry.Hard b,double wx,double wz){
        var ra=PlateMotion.at(w,a.winner().plate());var rb=PlateMotion.at(w,b.winner().plate());
        if(!ra.known()||!rb.known())return Optional.empty();
        var va=PlateMotion.velocity(ra,wx,wz);var vb=PlateMotion.velocity(rb,wx,wz);
        return Optional.of(new Vector(vb.x()-va.x(),vb.z()-va.z()));
    }
}

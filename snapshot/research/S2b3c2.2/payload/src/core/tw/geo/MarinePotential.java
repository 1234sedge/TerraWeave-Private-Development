package tw.geo;

import java.util.*;
import tw.core.WorldKey;
import tw.hydro.SurfaceDrainage;
import tw.surface.InitialSurfaceH0;
import static tw.surface.SurfaceContract.*;
import static tw.hydro.SurfaceDrainage.*;

/**
 * S2b2d: a conservative virtual-world marine reservoir MODEL policy and
 * finite unit-column positive-face potential. A reservoir root is a
 * deliberate unlimited-head research boundary, not measured sea, a whole
 * marine-domain ID, an actual water allocation or a Minecraft block.
 * No cross-domain receipt consumer, cache, or hydrologic volume here.
 */
public final class MarinePotential {
    public static final String POLICY = "RESEARCH_MARINE_CORE_V1";
    public static final String GEOLOGY = MacroHeight.VERSION+"|"+NonVolcanicMacro.VERSION+"|"+
            SedimentBase.VERSION+"|"+IsostaticBase.VERSION+"|"+PairCrust.VERSION+"|"+
            CrustBackground.SOURCE_VERSION+"|"+LateCrust.VERSION;
    private static final int ROOT_STRIDE=512, ROOT_OFFSET=256, WIDE_RADIUS=96, WIDE_STEP=32, PATCH_RADIUS=8;
    private static final int[] DX={0,1,0,-1}, DZ={-1,0,1,0};
    private MarinePotential(){}
    private static void require(boolean valid,String why){if(!valid)throw new IllegalArgumentException(why);}

    /** Stable absolute geographical identification, not by itself authority.
     * The complete candidate revision and head are on an issued ModelRoot. */
    public record RootKey(WorldKey world,int ix,int iz) {
        public RootKey {require(world!=null,"missing complete world identity");center(ix,iz);}
        private static Column center(int x,int z) {
            long wx=(long)x*ROOT_STRIDE+ROOT_OFFSET,wz=(long)z*ROOT_STRIDE+ROOT_OFFSET;
            require(wx>=Integer.MIN_VALUE&&wx<=Integer.MAX_VALUE&&wz>=Integer.MIN_VALUE&&wz<=Integer.MAX_VALUE,"root coordinate overflow");
            return new Column((int)wx,(int)wz);
        }
        public Column column(){return center(ix,iz);}
        public String policyVersion(){return POLICY;}
        public String geologyVersion(){return GEOLOGY;}
    }
    /** Only qualifyRoot can issue this immutable proof, based on actual typed
     * H0 AND raw geological sources. Repeating a key/revision is not a new
     * water body or an independently spendable volume. */
    public static final class ModelRoot {
        private final RootKey key;
        private final CandidateRevision revision;
        private final BedCandidate centerBed;
        private final double minWideDepth,minFaceDepth;
        private final int minWholeFaceDepth;
        private ModelRoot(RootKey key,CandidateRevision revision,BedCandidate centerBed,
                          double minWideDepth,double minFaceDepth,int minWholeFaceDepth){
            this.key=key;this.revision=revision;this.centerBed=centerBed;
            this.minWideDepth=minWideDepth;this.minFaceDepth=minFaceDepth;this.minWholeFaceDepth=minWholeFaceDepth;
        }
        public RootKey key(){return key;}
        public CandidateRevision revision(){return revision;}
        public int headY(){return revision.profile().seaSurfaceY();}
        public String policy(){return POLICY;}
        public double minWideDepth(){return minWideDepth;}
        public double minFaceDepth(){return minFaceDepth;}
        public int minWholeFaceDepth(){return minWholeFaceDepth;}
        public String boundaryModel(){return "FIXED_HEAD_UNLIMITED_MODEL_RESERVOIR_NOT_ACTUAL_WATER";}
        @Override public boolean equals(Object o){return o instanceof ModelRoot r&&key.equals(r.key)&&revision.equals(r.revision)&&centerBed.equals(r.centerBed);}
        @Override public int hashCode(){return Objects.hash(key,revision,centerBed);}
    }
    public enum RootStatus { QUALIFIED_MODEL_ROOT, CORE_NOT_ESTABLISHED, INSUFFICIENT_POSITIVE_GEOMETRY, UNRESOLVED_GEOMETRY }
    public record Assessment(RootStatus status,Optional<ModelRoot> root) {
        public Assessment {require(status!=null&&root!=null&&(status==RootStatus.QUALIFIED_MODEL_ROOT)==root.isPresent(),"inconsistent assessment");}
    }
    private static Assessment no(RootStatus status){return new Assessment(status,Optional.empty());}
    private static Column offset(Column p,int dx,int dz){
        long x=(long)p.x()+dx,z=(long)p.z()+dz;
        require(x>=Integer.MIN_VALUE&&x<=Integer.MAX_VALUE&&z>=Integer.MIN_VALUE&&z<=Integer.MAX_VALUE,"source coordinate overflow");
        return new Column((int)x,(int)z);
    }
    private static Set<Column> footprint(Column c,int radius,int step){
        var s=new LinkedHashSet<Column>();
        for(int z=-radius;z<=radius;z+=step)for(int x=-radius;x<=radius;x+=step)s.add(offset(c,x,z));
        return Collections.unmodifiableSet(s);
    }
    private static Set<Column> anchors(Column c){
        return Set.of(c,offset(c,-WIDE_RADIUS,-WIDE_RADIUS),offset(c,WIDE_RADIUS,-WIDE_RADIUS),
                offset(c,-WIDE_RADIUS,WIDE_RADIUS),offset(c,WIDE_RADIUS,WIDE_RADIUS));
    }
    /** Coordinates only; no producer or fabricated historical observations. */
    public static Set<Column> wideColumns(RootKey key){return footprint(Objects.requireNonNull(key).column(),WIDE_RADIUS,WIDE_STEP);}
    public static Set<Column> patchColumns(RootKey key){return footprint(Objects.requireNonNull(key).column(),PATCH_RADIUS,1);}
    public static Set<Column> geologyColumns(RootKey key){return anchors(Objects.requireNonNull(key).column());}

    private enum BedKind { UNKNOWN, NO_SOLID, AT_OR_ABOVE, THIN_UNRESOLVED, POSITIVE }
    private record CellGeometry(BedCandidate bed,BedKind kind,double top,int firstAir){}
    private static CellGeometry inspect(CandidateRevision r,InitialSurfaceH0.Sample h){
        require(h!=null&&r.equals(h.bed().revision())&&r.equals(h.water().revision())&&r.profile().equals(h.prior().profile())&&
                r.profile().world().equals(h.prior().source().world())&&h.prior().column().equals(h.bed().column())&&
                h.prior().column().equals(h.water().column())&&h.water().state()==WaterState.UNKNOWN&&
                InitialSurfaceH0.STAGE.equals(h.stage()),"foreign/missing H0 source, coordinate, stage or revision");
        var bed=h.bed();var y=bed.solidTopY();
        if(h.status()!=InitialSurfaceH0.Status.RESOLVED_H0||y.isEmpty())return new CellGeometry(bed,BedKind.UNKNOWN,Double.NaN,0);
        var blocks=discretize(r,bed.column(),bed,h.water()).orElseThrow();
        double top=y.getAsDouble();int air=blocks.firstAirAboveSolidY(),head=r.profile().seaSurfaceY();
        var kind=blocks.highestSolidBlockY().isEmpty()?BedKind.NO_SOLID:top>=head?BedKind.AT_OR_ABOVE:
                air>=head?BedKind.THIN_UNRESOLVED:BedKind.POSITIVE;
        return new CellGeometry(bed,kind,top,air);
    }
    private static Map<Column,InitialSurfaceH0.Sample> exactSamples(CandidateRevision rev,Set<Column> expected,List<InitialSurfaceH0.Sample> input){
        require(input!=null&&input.size()==expected.size(),"omitted/excess H0 source coordinates");
        var map=new HashMap<Column,InitialSurfaceH0.Sample>();
        for(var sample:input){
            var c=inspect(rev,sample).bed().column();
            require(expected.contains(c)&&map.put(c,sample)==null,"off-footprint or duplicate H0 coordinate");
        }
        require(map.keySet().equals(expected),"incomplete H0 source footprint");
        return map;
    }
    private static Map<Column,MacroHeight.Sample> exactGeology(CandidateRevision r,Set<Column> expected,List<MacroHeight.Sample> input){
        require(input!=null&&input.size()==expected.size(),"incomplete raw geology footprint");
        var map=new HashMap<Column,MacroHeight.Sample>();
        for(var q:input){
            require(q!=null&&r.profile().world().equals(q.world())&&MacroHeight.STAGE.equals(q.sourceStage())&&MacroHeight.VERSION.equals(q.sourceVersion()),"foreign/unsupported raw geology");
            double x=q.position().worldX(),z=q.position().worldZ();
            require(x==(int)x&&z==(int)z,"nonintegral raw geometry anchor");
            var c=new Column((int)x,(int)z);
            require(expected.contains(c)&&map.put(c,q)==null,"raw geology coordinate/duplicate mismatch");
        }
        require(map.keySet().equals(expected),"incomplete actual raw geology coordinates");
        return map;
    }

    /** Existing private geological Sample source chain, not an independent
     * geographic recomputation nor caller-supplied boolean qualification.
     * .02 is the old density transition start; >.5 ocean thermal mask is
     * this explicit conservative MODEL policy, not a physical sea threshold.
     * Arc representation is allowed; microcontinental and artificial
     * thinning routes to ocean-like density alone cannot establish this root. */
    private static RootStatus geologicalCore(InitialSurfaceH0.Sample h,MacroHeight.Sample raw){
        var prior=h.prior();
        require(prior.column().point().equals(raw.position())&&prior.profile().world().equals(raw.world())&&
                prior.source().mode()==MacroGrid4.Mode.ALIGNED_EXACT,"root geology requires aligned same-source prior");
        if(prior.macroY().isEmpty()||raw.status()!=MacroHeight.Status.RESOLVED||raw.values().isEmpty())return RootStatus.UNRESOLVED_GEOMETRY;
        require(Double.doubleToRawLongBits(prior.macroY().getAsDouble())==Double.doubleToRawLongBits(raw.values().orElseThrow().macroY()),"aligned prior/raw geology mismatch");
        var geo=raw.geometry();var sediment=geo.sediment();var base=sediment.base();
        if(geo.status()!=NonVolcanicMacro.Status.RESOLVED||sediment.status()!=SedimentBase.Status.RESOLVED||
                base.status()!=IsostaticBase.Status.RESOLVED||base.lateCrust().isEmpty())return RootStatus.UNRESOLVED_GEOMETRY;
        var source=base.baseSource();var supported=source.supportedPair();var pair=supported.pair();
        var bg=pair.background();var late=base.lateCrust().orElseThrow();
        require(source==geo.source().pair().structure().sag().base()&&base.pair()==pair&&late.pair()==pair,
                "root geology source chain mismatch");
        require(raw.world().equals(base.world())&&raw.position().equals(base.position())&&
                raw.world().equals(bg.world())&&raw.position().equals(bg.position()),"root base/background location mismatch");
        if(bg.status()!=CrustBackground.Status.RESOLVED||late.status()!=LateCrust.Status.RESOLVED||
                (pair.status()!=PairCrust.Status.RESOLVED&&pair.status()!=PairCrust.Status.NOT_APPLIED_SINGLE_PLATE)||
                source.baseSupport().isEmpty()||supported.oceanSupport().isEmpty()||source.oceanAge().isEmpty())
            return RootStatus.UNRESOLVED_GEOMETRY;
        var b=base.values().orElseThrow();var p=source.baseSupport().orElseThrow();var o=supported.oceanSupport().orElseThrow();
        var l=late.values().orElseThrow();var s=sediment.values().orElseThrow();
        // Core criterion is a conservative source-branch policy; do not
        // count associated thickness, density and thermal mask as votes.
        // preSedimentBaseY has the native Airy datum; target geometry/head
        // belongs to the candidate profile and is checked separately below.
        boolean qualifies=b.prepairCrustProxy()<=.02&&b.shelfGate()==0.0&&
                s.landSag().isEmpty()&&b.oceanThermalMaskProxy()>.5&&
                IsostaticBase.belowNativeSea(b.preSedimentBaseY())&&
                p.openThinFactor()==0.0&&p.riftThinKm()==0.0&&o.backArcW()==0.0&&
                p.baStraitThinW()==0.0&&b.backArcThinningProxy()==0.0&&
                p.microM1W()==0.0&&l.passiveMicroShelfWeight()==0.0&&
                b.representationWeightSum()==b.arcRepresentationWeight();
        return qualifies?RootStatus.QUALIFIED_MODEL_ROOT:RootStatus.CORE_NOT_ESTABLISHED;
    }

    public static Assessment qualifyRoot(RootKey key,CandidateRevision rev,List<InitialSurfaceH0.Sample> broad,
                                         List<InitialSurfaceH0.Sample> patch,List<MacroHeight.Sample> geology){
        require(key!=null&&rev!=null&&key.world().equals(rev.profile().world()),"root world/revision mismatch");
        var center=key.column();var wide=wideColumns(key);var fine=patchColumns(key);var ga=geologyColumns(key);
        var a=exactSamples(rev,wide,broad);var b=exactSamples(rev,fine,patch);var g=exactGeology(rev,ga,geology);
        require(a.get(center).bed().equals(b.get(center).bed())&&a.get(center).prior().equals(b.get(center).prior()),"root center source disagreement");
        RootStatus core=RootStatus.QUALIFIED_MODEL_ROOT;
        for(var c:ga){
            var s=geologicalCore(a.get(c),g.get(c));
            if(s==RootStatus.UNRESOLVED_GEOMETRY)core=s;
            else if(s==RootStatus.CORE_NOT_ESTABLISHED&&core!=RootStatus.UNRESOLVED_GEOMETRY)core=s;
        }
        if(core!=RootStatus.QUALIFIED_MODEL_ROOT)return no(core);
        double head=rev.profile().seaSurfaceY(),minBroad=Double.POSITIVE_INFINITY;
        for(var c:wide){
            var q=inspect(rev,a.get(c));
            if(q.kind()==BedKind.UNKNOWN||q.kind()==BedKind.NO_SOLID)return no(RootStatus.UNRESOLVED_GEOMETRY);
            if(q.kind()!=BedKind.POSITIVE)return no(RootStatus.INSUFFICIENT_POSITIVE_GEOMETRY);
            minBroad=Math.min(minBroad,head-q.top());
        }
        var cells=new HashMap<Column,CellGeometry>();
        for(var c:fine){
            var q=inspect(rev,b.get(c));
            if(q.kind()==BedKind.UNKNOWN||q.kind()==BedKind.NO_SOLID)return no(RootStatus.UNRESOLVED_GEOMETRY);
            if(q.kind()!=BedKind.POSITIVE)return no(RootStatus.INSUFFICIENT_POSITIVE_GEOMETRY);
            cells.put(c,q);
        }
        int faces=0,minWhole=Integer.MAX_VALUE;double minFace=Double.POSITIVE_INFINITY;
        for(var c:fine)for(int d:new int[]{1,2}){
            var next=offset(c,DX[d],DZ[d]);var y=cells.get(next);
            if(y==null)continue;
            var witness=positive(rev,cells.get(c),y).orElseThrow();
            faces++;minFace=Math.min(minFace,witness.continuousDepth());minWhole=Math.min(minWhole,witness.wholeDepth());
        }
        require(faces==544,"unexpected root unit face scope");
        return new Assessment(RootStatus.QUALIFIED_MODEL_ROOT,Optional.of(new ModelRoot(key,rev,b.get(center).bed(),minBroad,minFace,minWhole)));
    }

    /** Derived only from adjacent unit H0 columns. Positive continuous depth
     * and integer opening both required, using the existing discretizer.
     * Thin unresolved columns are not treated as dry or closed walls.
     * This immutable geometric witness is never taken as an authority input. */
    public record PositiveFace(CandidateRevision revision,Column a,Column b,double continuousDepth,int wholeDepth) {
        public int widthWorldBlocks(){return 1;}
    }
    private static Optional<PositiveFace> positive(CandidateRevision r,CellGeometry a,CellGeometry b){
        var x=a.bed().column();var y=b.bed().column();
        require(Math.abs((long)x.x()-y.x())+Math.abs((long)x.z()-y.z())==1,"not a unit cardinal face");
        if(a.kind()!=BedKind.POSITIVE||b.kind()!=BedKind.POSITIVE)return Optional.empty();
        int head=r.profile().seaSurfaceY();
        return Optional.of(new PositiveFace(r,x,y,head-Math.max(a.top(),b.top()),head-Math.max(a.firstAir(),b.firstAir())));
    }
    public static Optional<PositiveFace> positiveFace(CandidateRevision rev,InitialSurfaceH0.Sample a,InitialSurfaceH0.Sample b){
        require(rev!=null,"missing face revision");
        return positive(rev,inspect(rev,a),inspect(rev,b));
    }

    public enum State { SEA_CONNECTED_POTENTIAL, ENCLOSED_POTENTIAL, ENCLOSED_UNDER_DECLARATIONS,
        OPEN_UNKNOWN, OPEN_UNKNOWN_BUDGET, UNKNOWN_BED, NO_SOLID_BED, NOT_BELOW_DATUM, THIN_UNRESOLVED }
    public enum Extent { OPEN_UNKNOWN, OPEN_UNKNOWN_BUDGET, OBSERVED_WALLS, DECLARED_CLOSED, NOT_APPLICABLE }
    /** For a connected nonroot cell, predecessor fields describe exactly
     * one proven shared face toward its root, not the whole path bottleneck,
     * flow rate, water depth, or a transferable boundary receipt. */
    public record Cell(Column column,State state,Extent extent,Optional<RootKey> root,Optional<Column> towardRoot,
                       OptionalDouble predecessorFaceContinuousDepth,OptionalInt predecessorFaceWholeDepth){}
    public static final class Result {
        private final CandidateRevision revision;private final Grid grid;private final List<Cell> cells;private final int visited;
        private Result(CandidateRevision r,Grid g,Cell[] cells,int visited){
            revision=r;grid=g;this.cells=List.of(cells);this.visited=visited;
        }
        public CandidateRevision revision(){return revision;}
        public Grid grid(){return grid;}
        public List<Cell> cells(){return cells;}
        public int visited(){return visited;}
        public String policy(){return POLICY;}
    }
    /** Complete finite unit grid and exterior face declarations. Previously
     * declared outlets are NOT marine roots; they leave the extent unknown.
     * Declared closure is conditional; only observed interior solid walls can
     * prove a closed geometry. Root must lie inside this scoped graph; no
     * cross-domain receipt import or root creation here. */
    public static Result analyze(CandidateRevision rev,Grid grid,List<InitialSurfaceH0.Sample> samples,
                                 List<Boundary> exterior,Optional<ModelRoot> root,int budget){
        require(rev!=null&&grid!=null&&root!=null&&grid.pitch()==1&&budget>0&&budget<=MAX_COLUMNS,"invalid finite unit marine scope/budget");
        var w=new Work(rev,grid,samples,exterior,root,budget);w.run();
        return new Result(rev,grid,w.out,w.visited);
    }
    private static final class Work {
        final CandidateRevision revision;final Grid g;final int limit;final ModelRoot root;
        final CellGeometry[] cells;final Cell[] out;final Boundary[] boundary;
        final int[] parent;final boolean[] seen;
        final int rootIndex;int visited;
        Work(CandidateRevision r,Grid g,List<InitialSurfaceH0.Sample> h,List<Boundary> b,Optional<ModelRoot> root,int budget){
            revision=r;this.g=g;limit=budget;this.root=root.orElse(null);int n=g.size();
            cells=new CellGeometry[n];out=new Cell[n];boundary=new Boundary[n*4];seen=new boolean[n];parent=new int[n];Arrays.fill(parent,-1);
            require(h!=null&&h.size()==n&&b!=null&&b.size()==g.boundaryFaces(),"omitted/excess unit beds or exterior faces");
            for(var sample:h){
                var c=inspect(r,sample);int i=index(c.bed().column());
                require(i>=0&&cells[i]==null,"duplicate/off-scope unit H0 coordinate");cells[i]=c;
            }
            for(var face:b){
                require(face!=null&&face.revision().equals(r)&&face.pitch()==1,"foreign exterior face revision/pitch");
                int i=index(face.column()),d=face.face().ordinal();
                require(i>=0&&neighbor(i,d)<0&&boundary[i*4+d]==null,"duplicate/not actual exterior cardinal face");
                boundary[i*4+d]=face;
            }
            for(int i=0;i<n;i++){
                require(cells[i]!=null,"omitted unit column");
                for(int d=0;d<4;d++)if(neighbor(i,d)<0)require(boundary[i*4+d]!=null,"omitted exterior face");
            }
            rootIndex=this.root==null?-1:index(this.root.key().column());
            if(this.root!=null)require(this.root.revision().equals(r)&&rootIndex>=0&&
                    cells[rootIndex].bed().equals(this.root.centerBed)&&cells[rootIndex].kind()==BedKind.POSITIVE,
                    "foreign/orphan/stale model root or center bed");
        }
        int index(Column c){
            long dx=(long)c.x()-g.x0(),dz=(long)c.z()-g.z0();
            return dx<0||dz<0||dx>=g.width()||dz>=g.height()?-1:(int)dz*g.width()+(int)dx;
        }
        int neighbor(int i,int d){
            int x=i%g.width()+DX[d],z=i/g.width()+DZ[d];
            return x<0||z<0||x>=g.width()||z>=g.height()?-1:z*g.width()+x;
        }
        void run(){
            for(int i=0;i<cells.length;i++){
                State state=switch(cells[i].kind()){
                    case UNKNOWN->State.UNKNOWN_BED;case NO_SOLID->State.NO_SOLID_BED;case AT_OR_ABOVE->State.NOT_BELOW_DATUM;
                    case THIN_UNRESOLVED->State.THIN_UNRESOLVED;case POSITIVE->null;
                };
                if(state!=null)out[i]=entry(i,state,Extent.NOT_APPLICABLE,false);
            }
            if(rootIndex>=0)component(rootIndex,true);
            for(int i=0;i<cells.length;i++)if(cells[i].kind()==BedKind.POSITIVE&&!seen[i]){
                if(visited<limit)component(i,false);
                else out[i]=entry(i,State.OPEN_UNKNOWN_BUDGET,Extent.OPEN_UNKNOWN_BUDGET,false);
            }
        }
        void component(int start,boolean connected){
            var queue=new ArrayDeque<Integer>();var members=new ArrayList<Integer>();
            seen[start]=true;visited++;queue.add(start);
            boolean open=false,declared=false,truncated=false;
            while(!queue.isEmpty()){
                int i=queue.removeFirst();members.add(i);
                for(int d=0;d<4;d++){
                    int j=neighbor(i,d);
                    if(j<0){
                        if(boundary[i*4+d].kind()==BoundaryKind.DECLARED_CLOSED)declared=true;else open=true;
                    }else if(cells[j].kind()==BedKind.POSITIVE){
                        if(!seen[j]){
                            if(visited>=limit){truncated=true;continue;}
                            // Only a proven positive shared face connects
                            // two eligible unit columns.
                            if(positive(revision,cells[i],cells[j]).isEmpty())throw new IllegalStateException("missing positive face");
                            seen[j]=true;visited++;parent[j]=i;queue.addLast(j);
                        }
                    }else if(cells[j].kind()!=BedKind.AT_OR_ABOVE)open=true;
                }
            }
            Extent extent=truncated?Extent.OPEN_UNKNOWN_BUDGET:open?Extent.OPEN_UNKNOWN:declared?Extent.DECLARED_CLOSED:Extent.OBSERVED_WALLS;
            State state=connected?State.SEA_CONNECTED_POTENTIAL:truncated?State.OPEN_UNKNOWN_BUDGET:open?State.OPEN_UNKNOWN:
                    declared?State.ENCLOSED_UNDER_DECLARATIONS:State.ENCLOSED_POTENTIAL;
            for(int i:members)out[i]=entry(i,state,extent,connected);
        }
        Cell entry(int i,State state,Extent extent,boolean connected){
            Optional<RootKey> k=connected?Optional.of(root.key()):Optional.empty();
            Optional<Column> p=Optional.empty();OptionalDouble dep=OptionalDouble.empty();OptionalInt whole=OptionalInt.empty();
            if(connected&&parent[i]>=0){
                var q=positive(revision,cells[i],cells[parent[i]]).orElseThrow();
                p=Optional.of(cells[parent[i]].bed().column());dep=OptionalDouble.of(q.continuousDepth());whole=OptionalInt.of(q.wholeDepth());
            }
            return new Cell(cells[i].bed().column(),state,extent,k,p,dep,whole);
        }
    }
}

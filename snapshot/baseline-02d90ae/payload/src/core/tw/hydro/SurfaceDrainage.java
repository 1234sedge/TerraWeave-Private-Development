package tw.hydro;

import java.util.*;
import static tw.surface.SurfaceContract.*;

/** S2a: bounded research geometry on one immutable, revision-scoped
 * continuous bed. A sampled D8 edge is not a game water connection. No
 * rainfall, water, filled terrain, erosion or global owner/cache. */
public final class SurfaceDrainage {
    public static final String VERSION="s2a-continuous-d8-and-conditional-escape-v1";
    public static final int MAX_COLUMNS=16_384;
    private static final int[] DX={-1,0,1,-1,1,-1,0,1}, DZ={-1,-1,-1,0,0,1,1,1};
    private static final double SQRT2=Math.sqrt(2.0);
    private SurfaceDrainage(){}
    private static void require(boolean ok,String reason){if(!ok)throw new IllegalArgumentException(reason);}

    /** Absolute regular square sample lattice, with world-block pitch.
     * A coarse lattice is not a set of adjacent Minecraft block faces. */
    public record Grid(int x0,int z0,int width,int height,int pitch){
        public Grid {
            require(width>0&&height>0&&pitch>0&&(long)width*height<=MAX_COLUMNS,"invalid finite grid or work budget");
            long x1=(long)x0+(long)(width-1)*pitch,z1=(long)z0+(long)(height-1)*pitch;
            require(x1<=Integer.MAX_VALUE&&z1<=Integer.MAX_VALUE,"absolute grid coordinate overflow");
            new Column(x0,z0);new Column((int)x1,(int)z1);
        }
        public int size(){return width*height;}
        public int boundaryFaces(){return 2*(width+height);}
        public Column column(int index){
            require(index>=0&&index<size(),"column index outside finite grid");
            return new Column((int)((long)x0+(long)(index%width)*pitch),(int)((long)z0+(long)(index/width)*pitch));
        }
        private int index(Column c){
            long dx=(long)c.x()-x0,dz=(long)c.z()-z0;
            if(dx<0||dz<0||dx%pitch!=0||dz%pitch!=0||dx/pitch>=width||dz/pitch>=height)return -1;
            return (int)(dz/pitch)*width+(int)(dx/pitch);
        }
        private int neighbor(int i,int dx,int dz){
            int x=i%width+dx,z=i/width+dz;
            return x<0||x>=width||z<0||z>=height?-1:z*width+x;
        }
        private boolean exterior(int i,Face f){return neighbor(i,f.dx,f.dz)<0;}
    }
    public enum Face {
        NORTH(0,-1),EAST(1,0),SOUTH(0,1),WEST(-1,0);
        private final int dx,dz;
        Face(int x,int z){dx=x;dz=z;}
    }
    public enum BoundaryKind { OPEN_UNKNOWN, DECLARED_CLOSED, DECLARED_OUTLET }
    /** Caller-supplied external geometric condition, not hydraulic head.
     * A declared outlet's finite threshold is a conditional caller
     * assumption in this stage, not a certified real outlet. Future external
     * path evidence must prove a path outside this cut (under this revision,
     * pitch and graph rule) without re-entry. This stage cannot establish or
     * certify that assumption. Unknown and closed faces never carry a numeric threshold. */
    public record Boundary(CandidateRevision revision,Column column,int pitch,Face face,
                           BoundaryKind kind,OptionalDouble outsideBarrierY){
        public Boundary {
            require(revision!=null&&column!=null&&pitch>0&&face!=null&&kind!=null&&outsideBarrierY!=null,"missing boundary scope");
            require((kind==BoundaryKind.DECLARED_OUTLET)==outsideBarrierY.isPresent(),"boundary kind/threshold mismatch");
            if(outsideBarrierY.isPresent()){
                double y=outsideBarrierY.getAsDouble();var p=revision.profile();
                require(Double.isFinite(y)&&y>=p.minBlockY()&&y<=p.maxBlockYExclusive(),"outside barrier not in same vertical datum");
            }
        }
    }
    public enum Route {
        UNKNOWN_BED, NO_SOLID_BED, OPEN_BOUNDARY, OPEN_NEIGHBOR, DECLARED_OUTLET_AVAILABLE,
        DOWNHILL, AMBIGUOUS_DESCENT, UNRESOLVED_FLAT, LOCAL_NO_DESCENT, PLATEAU_RANK
    }
    /** Both reported escape thresholds are conditional caller-assumption
     * diagnostics; neither certifies a true external outlet. A finite
     * graph escape threshold is a maximum bed/path
     * elevation along a feasible path, minimized over candidate paths.
     * It is never a water level or a new bed. Empty means no resolved
     * path under the stated boundary assumptions, not infinity/zero water.
     * Rank zero is a confirmed *local* descent or an available declared
     * outlet; positive ranks refer only to truly equal, known bed cells. */
    public record Node(BedCandidate bed,Route route,Optional<Column> receiver,
                       OptionalInt plateauRank,OptionalDouble hypotheticalEscapeY,
                       OptionalDouble declaredEscapeY){}
    public static final class Result {
        private final CandidateRevision revision;
        private final Grid grid;
        private final List<Node> nodes;
        private final List<Boundary> boundaries;
        private Result(CandidateRevision r,Grid g,List<Node> n,List<Boundary> b){revision=r;grid=g;nodes=List.copyOf(n);boundaries=List.copyOf(b);}
        public CandidateRevision revision(){return revision;}
        public Grid grid(){return grid;}
        public String sourceVersion(){return VERSION;}
        public List<Node> nodes(){return nodes;}
        public List<Boundary> boundaries(){return boundaries;}
        public Node node(Column c){require(c!=null,"missing result column");int i=grid.index(c);require(i>=0,"column outside result grid");return nodes.get(i);}
    }

    /** Each absolute column and exterior cardinal face must be explicitly
     * supplied exactly once. A present BedCandidate with empty Y is a
     * known missing datum; an omitted coordinate is invalid, not a hole.
     * A known top at the profile minimum is an explicitly empty solid
     * column (SurfaceContract), not a traversable ground node.
     * Input order does not choose geometry or tie-breaking. */
    public static Result analyze(CandidateRevision expected,Grid grid,List<BedCandidate> beds,List<Boundary> boundaries){
        require(expected!=null&&grid!=null&&beds!=null&&boundaries!=null,"missing finite drainage inputs");
        require(beds.size()==grid.size()&&boundaries.size()==grid.boundaryFaces(),"incomplete or excess bed/face declarations");
        var work=new Work(expected,grid,beds,boundaries);
        work.routes();work.ranks();double[] possible=work.escape(true),declared=work.escape(false);
        var nodes=new ArrayList<Node>(grid.size());
        for(int i=0;i<grid.size();i++){
            if(Double.isFinite(declared[i])&&!(possible[i]<=declared[i]))throw new IllegalStateException("hypothetical threshold exceeds declared threshold");
            nodes.add(new Node(work.beds[i],work.route[i],work.receiver[i]<0?Optional.empty():Optional.of(grid.column(work.receiver[i])),
                    work.rank[i]<0?OptionalInt.empty():OptionalInt.of(work.rank[i]),finite(possible[i]),finite(declared[i])));
        }
        return new Result(expected,grid,nodes,work.orderedBoundaries);
    }
    private static OptionalDouble finite(double y){return Double.isFinite(y)?OptionalDouble.of(y):OptionalDouble.empty();}
    private record QueueEntry(int index,double height){}
    private static final class Work {
        final Grid g;
        final BedCandidate[] beds;
        final double[] height,declaredSeed;
        final boolean[] openBoundary,openNeighbor;
        final Route[] route;
        final int[] receiver,rank;
        final List<Boundary> orderedBoundaries;
        Work(CandidateRevision r,Grid g,List<BedCandidate> original,List<Boundary> conditions){
            this.g=g;int n=g.size();beds=new BedCandidate[n];height=new double[n];declaredSeed=new double[n];Arrays.fill(declaredSeed,Double.POSITIVE_INFINITY);
            openBoundary=new boolean[n];openNeighbor=new boolean[n];route=new Route[n];receiver=new int[n];rank=new int[n];Arrays.fill(receiver,-1);Arrays.fill(rank,-1);
            // Copy immutable values into exactly one canonical slot before
            // reading numerical terrain or starting the graph traversal.
            for(var b:original){require(b!=null&&b.revision().equals(r),"different/missing bed revision");int i=g.index(b.column());require(i>=0&&beds[i]==null,"off-grid or duplicate bed");beds[i]=b;}
            for(int i=0;i<n;i++){require(beds[i]!=null,"omitted bed");double y=beds[i].solidTopY().orElse(Double.NaN);height[i]=y==r.profile().minBlockY()?Double.NaN:y;}
            Boundary[] faceSlots=new Boundary[n*4];
            for(var b:conditions){
                require(b!=null&&b.revision().equals(r)&&b.pitch()==g.pitch(),"different/missing boundary revision or pitch");int i=g.index(b.column());
                require(i>=0&&g.exterior(i,b.face()),"boundary is not an actual exterior cardinal face");int slot=i*4+b.face().ordinal();require(faceSlots[slot]==null,"duplicate boundary face");faceSlots[slot]=b;
            }
            var ordered=new ArrayList<Boundary>(conditions.size());
            for(int i=0;i<n;i++)for(Face face:Face.values())if(g.exterior(i,face)){
                var b=faceSlots[i*4+face.ordinal()];require(b!=null,"omitted exterior boundary face");ordered.add(b);
                if(b.kind()==BoundaryKind.OPEN_UNKNOWN)openBoundary[i]=true;
                if(b.kind()==BoundaryKind.DECLARED_OUTLET&&known(i))declaredSeed[i]=Math.min(declaredSeed[i],Math.max(height[i],b.outsideBarrierY().orElseThrow()));
            }
            orderedBoundaries=List.copyOf(ordered);
            for(int i=0;i<n;i++)if(known(i))for(int d=0;d<8;d++){
                int j=g.neighbor(i,DX[d],DZ[d]);if(j>=0&&!known(j))openNeighbor[i]=true;
            }
        }
        boolean known(int i){return i>=0&&!Double.isNaN(height[i]);}
        /** No diagonal pretending to cross missing internal geometry. For
         * complete beds, diagonals are permitted purely in the D8 model
         * even when the two orthogonal intermediary beds are higher. A
         * real block-face passage is a later different acceptance gate. */
        int edge(int i,int d){
            int dx=DX[d],dz=DZ[d],j=g.neighbor(i,dx,dz);if(!known(j))return -1;
            if(dx!=0&&dz!=0&&(!known(g.neighbor(i,dx,0))||!known(g.neighbor(i,0,dz))))return -1;
            return j;
        }
        void routes(){
            for(int i=0;i<g.size();i++){
                if(!known(i)){route[i]=beds[i].solidTopY().isEmpty()?Route.UNKNOWN_BED:Route.NO_SOLID_BED;continue;}
                // A missing neighbor or exterior potential receiver means
                // the data cannot establish the complete local D8 choice.
                if(openBoundary[i]){route[i]=Route.OPEN_BOUNDARY;continue;}
                if(openNeighbor[i]){route[i]=Route.OPEN_NEIGHBOR;continue;}
                // An available declared exterior face is a geometric
                // terminal, not a claim of its hydraulic dominance over
                // all other faces. All supplied conditions stay in Result.
                if(declaredSeed[i]==height[i]){route[i]=Route.DECLARED_OUTLET_AVAILABLE;rank[i]=0;continue;}
                boolean tied=false,equal=false;double best=0.0;int chosen=-1;
                for(int d=0;d<8;d++){
                    int j=edge(i,d);if(j<0)continue;
                    if(height[i]==height[j]){equal=true;continue;}
                    if(height[i]<height[j])continue;
                    double drop=height[i]-height[j];
                    // All pitches are identical; multiply ordinary slope
                    // by the common positive pitch*sqrt(2) to compare.
                    // This avoids dropping a positive subnormal slope to
                    // numerical zero when dividing by a large pitch.
                    double score=DX[d]==0||DZ[d]==0?drop*SQRT2:drop;
                    if(score>best){best=score;chosen=j;tied=false;}else if(score==best)tied=true;
                }
                if(chosen>=0){if(tied)route[i]=Route.AMBIGUOUS_DESCENT;else{route[i]=Route.DOWNHILL;receiver[i]=chosen;rank[i]=0;}}
                else route[i]=equal?Route.UNRESOLVED_FLAT:Route.LOCAL_NO_DESCENT;
            }
        }
        void ranks(){
            var queue=new ArrayDeque<Integer>();for(int i=0;i<g.size();i++)if(rank[i]==0)queue.add(i);
            // Exact equal height, not epsilon or whole-block equality;
            // local known descent/outlet seeds only, never open faces.
            while(!queue.isEmpty()){
                int i=queue.remove();for(int d=0;d<8;d++){
                    int j=edge(i,d);if(j<0||route[j]!=Route.UNRESOLVED_FLAT||rank[j]>=0||height[j]!=height[i])continue;
                    rank[j]=rank[i]+1;queue.add(j);
                }
            }
            for(int i=0;i<g.size();i++)if(route[i]==Route.UNRESOLVED_FLAT&&rank[i]>0){
                int chosen=Integer.MAX_VALUE;
                for(int d=0;d<8;d++){int j=edge(i,d);if(j>=0&&height[i]==height[j]&&rank[j]==rank[i]-1)chosen=Math.min(chosen,j);}
                if(chosen==Integer.MAX_VALUE)throw new IllegalStateException("flat rank has no preceding node");
                // Absolute z-major x coordinate order, independent of
                // original collection enumeration and queue traversal.
                receiver[i]=chosen;route[i]=Route.PLATEAU_RANK;
            }
        }
        double[] escape(boolean hypothetical){
            double[] levels=declaredSeed.clone();
            var queue=new PriorityQueue<QueueEntry>(Comparator.comparingDouble(QueueEntry::height).thenComparingInt(QueueEntry::index));
            for(int i=0;i<g.size();i++)if(known(i)){
                // Hypothetical unknown escape opens at the existing bed
                // as the most optimistic geometry bound, not real outlet.
                if(hypothetical&&(openBoundary[i]||openNeighbor[i]))levels[i]=Math.min(levels[i],height[i]);
                if(Double.isFinite(levels[i]))queue.add(new QueueEntry(i,levels[i]));
            }
            // Nondecreasing minimax relaxation on the resolved sample
            // graph; no bed write, no artificial fill or water allocation.
            while(!queue.isEmpty()){
                var e=queue.remove();int i=e.index();if(e.height()!=levels[i])continue;
                for(int d=0;d<8;d++){int j=edge(i,d);if(j<0)continue;double v=Math.max(e.height(),height[j]);
                    if(v<levels[j]){levels[j]=v;queue.add(new QueueEntry(j,v));}
                }
            }
            return levels;
        }
    }
}

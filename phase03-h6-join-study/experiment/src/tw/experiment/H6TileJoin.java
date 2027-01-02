package tw.experiment;

import java.util.*;
import tw.geo.AirReferenceScope;
import tw.hydro.SurfaceDrainage;
import tw.surface.InitialSurfaceH0;
import static tw.surface.SurfaceContract.*;
import static tw.hydro.SurfaceDrainage.*;

/** Bounded real-H0 tile geometry reassembly study. No tile route, escape,
 * water head, flow or material ledger imports. Final exterior remains
 * OPEN_UNKNOWN; former tile cuts are merely internal bed adjacency, not
 * sealed walls or external outlets. One original finite graph solve only.
 * No durable cross-region ownership, mutable accumulation or world writes. */
public final class H6TileJoin {
    private H6TileJoin(){}
    public static final String VERSION="h6-real-h0-finite-tile-join-v1";
    public enum Layout { FOUR_CHUNKS, TWO_STRIPS }
    private static void require(boolean ok,String why){if(!ok)throw new IllegalArgumentException(why);}
    private static int index(Grid g,Column c){
        long x=(long)c.x()-g.x0(),z=(long)c.z()-g.z0();
        require(x>=0&&z>=0&&x<g.width()&&z<g.height(),"H6 off-grid column");
        return (int)z*g.width()+(int)x;
    }
    private static List<Column> columns(Grid g){
        var c=new ArrayList<Column>(g.size());for(int i=0;i<g.size();i++)c.add(g.column(i));return List.copyOf(c);
    }
    /** No caller-provided samples, precomputed results, forged same-revision
     * BedCandidate, or external face declaration can become an issued tile. */
    public static Scope bind(InitialSurfaceH0.Mapping mapping,CandidateRevision expected,Grid full,Layout layout){
        require(mapping!=null&&expected!=null&&full!=null&&layout!=null&&expected.equals(mapping.revision()),"foreign H6 mapping/revision");
        // This actual finite study intentionally bounds its two layouts.
        // Do not silently expand into arbitrary world reconstruction.
        require(full.pitch()==1&&full.width()==32&&full.height()==32&&Math.floorMod(full.x0(),16)==0&&Math.floorMod(full.z0(),16)==0,
                "H6 bounded aligned 32x32 unit rectangle required");
        var tiles=new ArrayList<Grid>();
        int h=layout==Layout.FOUR_CHUNKS?16:32;
        for(int z=0;z<full.height();z+=h)for(int x=0;x<full.width();x+=16)
            tiles.add(new Grid(Math.addExact(full.x0(),x),Math.addExact(full.z0(),z),16,h,1));
        return new Scope(mapping,full,layout,List.copyOf(tiles));
    }
    public static final class Tile {
        private final Scope owner;private final Grid grid;private final AirReferenceScope source;
        private Tile(Scope owner,Grid grid,AirReferenceScope source){this.owner=owner;this.grid=grid;this.source=source;}
        public Grid grid(){return grid;}
        public CandidateRevision revision(){return source.revision();}
        /** Real immutable sample, not a transferable authorization. */
        public InitialSurfaceH0.Sample sampleAt(Column c){return source.sampleAt(c);}
    }
    public static final class Scope{
        private final InitialSurfaceH0.Mapping mapping;private final Grid full;private final Layout layout;private final List<Grid> plan;
        private Scope(InitialSurfaceH0.Mapping mapping,Grid full,Layout layout,List<Grid> plan){
            this.mapping=mapping;this.full=full;this.layout=layout;this.plan=plan;
        }
        public CandidateRevision revision(){return mapping.revision();}
        public Grid full(){return full;}
        public Layout layout(){return layout;}
        public List<Grid> tiles(){return plan;}
        /** Genuine separate finite child acquisition under this exact parent
         * owner. No complete-domain sample or alternate terrain algorithm. */
        public Tile issue(Grid tile){
            require(tile!=null&&plan.contains(tile),"H6 tile not in explicit layout");
            var cols=columns(tile);var child=AirReferenceScope.sample(mapping,cols);
            require(child.revision().equals(revision())&&child.columns().equals(Set.copyOf(cols)),"H6 incomplete child acquisition");
            return new Tile(this,tile,child);
        }
        /** Reassemble only the complete owned rectangle. Every re-invocation
         * is a pure diagnostic re-solve, not a persistent receipt commit. */
        public SurfaceDrainage.Result join(List<Tile> input){
            require(input!=null&&input.size()==plan.size(),"H6 complete tile count required");
            List<Tile> fixed;
            try{fixed=List.copyOf(input);}catch(NullPointerException e){throw new IllegalArgumentException("missing H6 tile",e);}
            require(fixed.size()==plan.size(),"H6 complete tile list required");
            var seen=new HashSet<Grid>();var beds=new BedCandidate[full.size()];
            var r=revision();
            for(var tile:fixed){
                require(tile.owner==this&&tile.revision().equals(r),"foreign or stale H6 tile owner");
                require(plan.contains(tile.grid())&&seen.add(tile.grid()),"H6 duplicate/overlap or unplanned tile");
                for(var c:columns(tile.grid())){
                    var h=tile.sampleAt(c);
                    require(h.bed().revision().equals(r)&&h.water().revision().equals(r)&&h.prior().profile().equals(r.profile())
                            &&h.prior().source().world().equals(r.profile().world())&&h.prior().column().equals(c)&&h.bed().column().equals(c)&&h.water().column().equals(c)
                            &&h.water().state()==WaterState.UNKNOWN&&h.water().waterHeadY().isEmpty(),"foreign or improperly resolved H6 source");
                    // Missing/empty genuine bed remains as original optional
                    // source; the drainage core treats UNKNOWN/NO_SOLID_BED
                    // explicitly, never manufactures a height or water.
                    int i=index(full,c);require(beds[i]==null,"H6 overlap cell");
                    beds[i]=h.bed();
                }
            }
            require(seen.equals(Set.copyOf(plan)),"H6 incomplete tile coverage");
            for(var b:beds)require(b!=null,"H6 cell gap");
            // No tile's crop boundary is a source of external geometry.
            // Derive actual perimeter only from the finite joined rectangle.
            var exterior=new ArrayList<Boundary>(full.boundaryFaces());
            for(int i=0;i<full.size();i++){
                int x=i%full.width(),z=i/full.width();var c=full.column(i);
                if(z==0)exterior.add(new Boundary(r,c,1,Face.NORTH,BoundaryKind.OPEN_UNKNOWN,OptionalDouble.empty()));
                if(x==full.width()-1)exterior.add(new Boundary(r,c,1,Face.EAST,BoundaryKind.OPEN_UNKNOWN,OptionalDouble.empty()));
                if(z==full.height()-1)exterior.add(new Boundary(r,c,1,Face.SOUTH,BoundaryKind.OPEN_UNKNOWN,OptionalDouble.empty()));
                if(x==0)exterior.add(new Boundary(r,c,1,Face.WEST,BoundaryKind.OPEN_UNKNOWN,OptionalDouble.empty()));
            }
            return SurfaceDrainage.analyze(r,full,List.of(beds),exterior);
        }
    }
}

package tw.geo;

import java.util.*;
import tw.core.WorldKey;
import static tw.geo.PlateGeometry.*;
import static tw.geo.TectonicContext.Point;

/** Original public macro sampling contract: aligned model grid4 (2 world
 * blocks), exact noninteger and volcano AABB points, otherwise linear or
 * bilinear at authoritative raw capped corners. This is not final terrain. */
public final class MacroGrid4{
    private MacroGrid4(){}
    public static final String STAGE="MACRO_HEIGHT_GRID4",VERSION="fluxdetail-macro-grid4-v1";
    public enum Mode{ALIGNED_EXACT,FRACTIONAL_EXACT,VOLCANO_EXACT,LINEAR_X,LINEAR_Z,BILINEAR,UNRESOLVED_BOUNDS}
    public static final class Sample{
        private final WorldKey world;private final Point point;private final Mode mode;private final OptionalDouble height;
        private Sample(WorldKey world,Point p,Mode mode,OptionalDouble height){this.world=world;point=p;this.mode=mode;this.height=height;}
        public WorldKey world(){return world;}public Point position(){return point;}public Mode mode(){return mode;}
        public OptionalDouble heightY(){return height;}
        public String sourceStage(){return STAGE;}public String sourceVersion(){return VERSION;}
        @Override public boolean equals(Object o){return o instanceof Sample s&&world.equals(s.world)&&point.equals(s.point)&&mode==s.mode&&height.equals(s.height);}
        @Override public int hashCode(){return Objects.hash(world,point,mode,height);}
    }
    /** Exact aligned source nodes, bounded direct slots owned by one Scratch.
     * No arbitrary-point cache, no unknown retention. Separate small tile
     * decision memo only preserves original deterministic AABB predicate. */
    static final class Memo{
        static final int NODES=1024,TILES=16;
        final long[] keys=new long[NODES],tileKeys=new long[TILES];
        final double[] heights=new double[NODES];final boolean[] valid=new boolean[NODES];
        final byte[] tiles=new byte[TILES];
        int nodeHits,nodeMisses,tileHits,tileMisses;
    }
    private static long key(int x,int z){return ((long)x<<32)|(z&0xffffffffL);}
    private static int slot(long k,int mask){return (int)(mix(k,0x6A7D41L)&mask);}
    private static Memo memo(WorldKey world,Scratch w){
        if(!w.ownsMacroGrid(world))throw new IllegalArgumentException("macro world owner");
        if(w.macroGrid==null)w.macroGrid=new Memo();
        return w.macroGrid;
    }
    private static OptionalDouble raw(WorldKey world,Point p,double x,double z,Scratch w){
        var v=MacroHeight.sample(world,p,x,z,w).values();return v.isPresent()?OptionalDouble.of(v.orElseThrow().macroY()):OptionalDouble.empty();
    }
    // Non-exported exact derived support permit: cannot be constructed by
    // an arbitrary caller, cannot cross WorldKey or Scratch ownership.
    static final class SupportQuery{
        final double x,z;private final WorldKey world;private final Scratch owner;
        private SupportQuery(WorldKey world,Scratch owner,double x,double z){
            this.world=world;this.owner=owner;this.x=x;this.z=z;
        }
    }
    static void requireSupport(WorldKey world,Scratch w,SupportQuery q){
        if(q==null||!q.world.equals(world)||q.owner!=w||world.seed()!=w.seed||!w.ownsMacroGrid(world))
            throw new IllegalArgumentException("climate support permit wrong owner");
    }
    private static void requireA2Aligned(WorldKey world,Scratch w,double x,double z){
        boolean c256=Double.isFinite(x)&&Double.isFinite(z)&&Math.abs(x)<=60_000_128&&Math.abs(z)<=60_000_128
                &&Math.abs(x%256)==128&&Math.abs(z%256)==128;
        boolean c1024=Double.isFinite(x)&&Double.isFinite(z)&&Math.abs(x)<=60_001_792&&Math.abs(z)<=60_001_792
                &&Math.abs(x%1024)==512&&Math.abs(z%1024)==512;
        if(world.seed()!=w.seed||(!c256&&!c1024))throw new IllegalArgumentException("climate support outside authorized aligned lattice or owner");
    }
    static OptionalDouble climateNode(WorldKey world,int cellX,int cellZ,int stride,Scratch w){
        if(stride!=256&&stride!=1024)throw new IllegalArgumentException("climate support lattice");
        double x=cellX*(double)stride+stride*.5,z=cellZ*(double)stride+stride*.5;
        requireA2Aligned(world,w,x,z);
        w.bindMacroGridOwner(world);
        return node(world,(int)(x/4),(int)(z/4),w,new SupportQuery(world,w,x,z));
    }
    // Only a legitimate 512-model parent can request a planetary corner
    // support point. No generic +2816 coordinate API. The corner and its
    // actual 21-node offset derive the absolute 1024 centre deterministically.
    static OptionalDouble planetaryNode(WorldKey world,int ox,int oz,int corner,int dx,int dz,Scratch w){
        if(world.seed()!=w.seed||Math.abs(ox*512.0+256.0)>60_000_000||Math.abs(oz*512.0+256.0)>60_000_000
                ||corner<0||corner>3||dx< -2||dx>2||dz< -2||dz>2||dx*dx+dz*dz>5)
            throw new IllegalArgumentException("invalid planetary parent/corner/stencil/owner");
        int ix=(int)Math.floor((double)ox*.5-.25)+(corner&1)+dx;
        int iz=(int)Math.floor((double)oz*.5-.25)+(corner>>1)+dz;
        double x=ix*1024.0+512,z=iz*1024.0+512;
        if(Math.abs(x)>60_002_816||Math.abs(z)>60_002_816)
            throw new IllegalStateException("derived planetary halo invariant");
        w.bindMacroGridOwner(world);
        return node(world,(int)(x/4),(int)(z/4),w,new SupportQuery(world,w,x,z));
    }
    private static OptionalDouble node(WorldKey world,int gx,int gz,Scratch w){
        return node(world,gx,gz,w,null);
    }
    private static OptionalDouble node(WorldKey world,int gx,int gz,Scratch w,SupportQuery support){
        if(support!=null){
            requireSupport(world,w,support);
            if(support.x!=gx*4.0||support.z!=gz*4.0)throw new IllegalArgumentException("support node mismatch");
        }
        var m=memo(world,w);long k=key(gx,gz);int s=slot(k,Memo.NODES-1);
        if(m.valid[s]&&m.keys[s]==k){m.nodeHits++;return OptionalDouble.of(m.heights[s]);}
        m.nodeMisses++;double x=gx*4.0,z=gz*4.0;
        var v=support!=null&&(Math.abs(x)>60_000_000||Math.abs(z)>60_000_000)
                ?MacroHeight.climateNodeY(world,support,w):raw(world,new Point(x*.5,z*.5),x,z,w);
        if(v.isPresent()){m.keys[s]=k;m.heights[s]=v.getAsDouble();m.valid[s]=true;}
        return v;
    }
    private static Optional<Boolean> tile(WorldKey world,int tx,int tz,Scratch w){
        var m=memo(world,w);long k=key(tx,tz);int s=slot(k,Memo.TILES-1);
        if(m.tiles[s]!=0&&m.tileKeys[s]==k){m.tileHits++;return Optional.of(m.tiles[s]==2);}
        m.tileMisses++;double x0=tx*64.0,z0=tz*64.0;var v=VolcanoBounds.overlaps(world,w,x0,x0+64,z0,z0+64);
        if(v.isPresent()){m.tileKeys[s]=k;m.tiles[s]=(byte)(v.orElseThrow()?2:1);}return v;
    }
    static Sample sample(WorldKey world,Point p,double x,double z,Scratch w){
        Objects.requireNonNull(p);if(world.seed()!=w.seed)throw new IllegalArgumentException("macro owner");
        if(Double.doubleToRawLongBits(x)!=Double.doubleToRawLongBits(TectonicContext.modelCoordinate(p.worldX()))
                ||Double.doubleToRawLongBits(z)!=Double.doubleToRawLongBits(TectonicContext.modelCoordinate(p.worldZ())))
            throw new IllegalArgumentException("macro point/model coordinate mismatch");
        w.bindMacroGridOwner(world);
        if(x!=Math.floor(x)||z!=Math.floor(z))return new Sample(world,p,Mode.FRACTIONAL_EXACT,raw(world,p,x,z,w));
        double fx=x*.25,fz=z*.25;int gx=(int)Math.floor(fx),gz=(int)Math.floor(fz);
        double tx=fx-gx,tz=fz-gz;
        if(tx==0&&tz==0)return new Sample(world,p,Mode.ALIGNED_EXACT,node(world,gx,gz,w));
        var tile=tile(world,gx>>4,gz>>4,w);
        if(tile.isEmpty())return new Sample(world,p,Mode.UNRESOLVED_BOUNDS,OptionalDouble.empty());
        if(tile.orElseThrow()){
            var v=VolcanoBounds.overlaps(world,w,x,x,z,z);
            if(v.isEmpty())return new Sample(world,p,Mode.UNRESOLVED_BOUNDS,OptionalDouble.empty());
            if(v.orElseThrow())return new Sample(world,p,Mode.VOLCANO_EXACT,raw(world,p,x,z,w));
        }
        var h00=node(world,gx,gz,w);Mode mode=tz==0?Mode.LINEAR_X:tx==0?Mode.LINEAR_Z:Mode.BILINEAR;
        if(h00.isEmpty())return new Sample(world,p,mode,OptionalDouble.empty());
        double h=h00.getAsDouble();
        if(tz==0){
            var h10=node(world,gx+1,gz,w);
            return new Sample(world,p,mode,h10.isPresent()?OptionalDouble.of(h+(h10.getAsDouble()-h)*tx):OptionalDouble.empty());
        }
        if(tx==0){
            var h01=node(world,gx,gz+1,w);
            return new Sample(world,p,mode,h01.isPresent()?OptionalDouble.of(h+(h01.getAsDouble()-h)*tz):OptionalDouble.empty());
        }
        var h10=node(world,gx+1,gz,w);var h01=node(world,gx,gz+1,w);var h11=node(world,gx+1,gz+1,w);
        if(h10.isEmpty()||h01.isEmpty()||h11.isEmpty())return new Sample(world,p,mode,OptionalDouble.empty());
        double h0=h+(h10.getAsDouble()-h)*tx,h1=h01.getAsDouble()+(h11.getAsDouble()-h01.getAsDouble())*tx;
        return new Sample(world,p,mode,OptionalDouble.of(h0+(h1-h0)*tz));
    }
}

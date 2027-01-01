package tw.geo;
import java.util.Optional;
import tw.core.WorldKey;
import static tw.geo.PlateGeometry.*;
import static tw.geo.VolcanicSources.*;

/** The original public macro grid4 volcano AABB decision, not a height
 * estimate. Tile and exact query predicates preserve legacy scope and order. */
final class VolcanoBounds{
    private VolcanoBounds(){}
    static Optional<Boolean> overlaps(WorldKey world,Scratch w,double x0,double x1,double z0,double z1){
        if(world.seed()!=w.seed||!Double.isFinite(x0)||!Double.isFinite(x1)||!Double.isFinite(z0)||!Double.isFinite(z1)||x1<x0||z1<z0||x1-x0>64||z1-z0>64)
            throw new IllegalArgumentException("macro AABB query");
        // A legal boundary query may request its complete original tile:
        // +60M is itself a tile origin. Preserve the exact +64 halo only
        // for a true aligned 64x64 tile, never for arbitrary out-of-domain points.
        boolean inPublic=Math.abs(x0)<=60_000_000&&Math.abs(x1)<=60_000_000&&Math.abs(z0)<=60_000_000&&Math.abs(z1)<=60_000_000;
        boolean edgeTile=Math.abs(x0)<=60_000_000&&Math.abs(z0)<=60_000_000&&x0%64==0&&z0%64==0&&x1-x0==64&&z1-z0==64;
        if(!inPublic&&!edgeTile)throw new IllegalArgumentException("macro AABB outside public or aligned tile halo");
        long seed=w.seed;double cx=.5*(x0+x1),cz=.5*(z0+z1),half=.5*(x1-x0);
        double maxRm=hotspotMaxSupport()+8.0;
        long gx0=(long)Math.floor(cx/HotspotSource.GRID),gz0=(long)Math.floor(cz/HotspotSource.GRID);
        var win=HotspotSource.window(w,gx0,gz0,true);boolean unresolved=false;
        for(var h:win.unknown()){double dx=cx-h.x(),dz=cz-h.z();if(dx*dx+dz*dz<=10364.0*10364.0)unresolved=true;}
        for(var h:win.reachableActive().orElseThrow()){
            double ox=cx-h.x(),oz=cz-h.z(),reach=h.maxChainDistance()+maxRm+half+1.0;
            if(ox*ox+oz*oz>reach*reach)continue;
            long key=hotspotKey(seed,h.gx(),h.gz());
            for(int j=0;j<h.chain().size();j++){
                var c=h.chain().get(j);double vx=c.x(),vz=c.z();
                double dx=vx<x0?x0-vx:(vx>x1?vx-x1:0.0),dz=vz<z0?z0-vz:(vz>z1?vz-z1:0.0);
                double rbMax=hotspotAgeBase(j),maxScaleJ=hotspotMaxScale(j);
                double limUpper=hotspotPrescreen(rbMax,1.19,maxScaleJ)+8.0;if(dx>limUpper||dz>limUpper)continue;
                double sz=volcSize(key,j),limSz=hotspotPrescreen(rbMax,Math.sqrt(sz),maxScaleJ)+8.0;
                if(dx>limSz||dz>limSz)continue;
                var cg=VolcanicMemo.geo(world,w,vx,vz);if(cg.isEmpty()){unresolved=true;continue;}
                boolean ocean=ocean(cg.orElseThrow());double widen=ocean?1.0:HS_LAND_WIDEN;
                boolean isCal=!ocean&&calderaKind(key,cg.orElseThrow())>=0;
                double halfR=hotspotVisibleSupport(hotspotBaseRadius(rbMax,widen,sz),ocean,j,isCal)+8.0;
                if(dx<=halfR&&dz<=halfR)return Optional.of(true);
            }
        }
        long ax0=(long)Math.floor(cx/ARC_GRID),az0=(long)Math.floor(cz/ARC_GRID);
        double cellX=ax0*ARC_GRID,cellZ=az0*ARC_GRID,endX=cellX+ARC_GRID,endZ=cellZ+ARC_GRID;
        for(long gz=az0-1;gz<=az0+1;gz++)for(long gx=ax0-1;gx<=ax0+1;gx++){
            var key=arcKey(seed,gx,gz);if(key.prob()>=.60)continue;
            double sx=key.xModel(),sz=key.zModel();
            if(gx!=ax0||gz!=az0){
                double ddx=Math.max(0.0,Math.max(cellX-sx,sx-endX)),ddz=Math.max(0.0,Math.max(cellZ-sz,sz-endZ));
                if(ddx*ddx+ddz*ddz>=640.0*640.0)continue;
            }
            double dx=sx<x0?x0-sx:(sx>x1?sx-x1:0.0),dz=sz<z0?z0-sz:(sz>z1?sz-z1:0.0);
            if(dx>598.0||dz>598.0)continue;
            var a=VolcanicMemo.arc(world,w,gx,gz);if(a.status()==Status.UNRESOLVED){unresolved=true;continue;}
            if(a.descriptor().isEmpty())continue;
            var v=a.descriptor().orElseThrow();double halfR=(v.ocean()?2.45*v.radiusModel():v.radiusModel())+8.0;
            if(dx<=halfR&&dz<=halfR)return Optional.of(true);
        }
        return unresolved?Optional.empty():Optional.of(false);
    }
}

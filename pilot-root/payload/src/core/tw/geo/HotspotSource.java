package tw.geo;

import java.util.*;
import static tw.geo.PlateGeometry.*;

/** Existing legacy mantle hotspot station, transported chain and finite source-window authority.
 * No relief, thickness, dates, or physical velocities. Internal model
 * coordinates (unwarped) may extend by the finite station query halo. */
final class HotspotSource {
    private HotspotSource(){}
    static final double GRID=11000.0;
    enum Status { ABSENT, RESOLVED, UNRESOLVED_MOTION }
    record Center(double x,double z){}
    record Head(double x,double z,double ca,double sa,double major,double minor,double limit2){}
    record Station(long seed,long gx,long gz,Status status,double x,double z,double amplitude,
                   List<Center> chain,double maxChainDistance,double amplitudeNorm,double headStrength,Head head){
        Station{chain=List.copyOf(chain);}
    }
    /** One immutable finite mother-cell source window. Head and ridge
     * projections are spatial source footprints for the LIP reader, not LIP
     * height/thickness. Full additionally retains all reachable suppliers.
     * The existing Scratch owns the sole slot; unresolved windows never cache. */
    record Window(long seed,long gx,long gz,List<HotspotSource.Station> heads,
                  List<HotspotSource.Station> ice,List<HotspotSource.Station> unknown,Optional<List<HotspotSource.Station>> reachableActive){
        Window{heads=List.copyOf(heads);ice=List.copyOf(ice);unknown=List.copyOf(unknown);reachableActive=reachableActive.map(List::copyOf);}
    }
    private static double boxDistance(double p,double min,double max){return p<min?min-p:p>max?p-max:0.0;}
    static Window window(Scratch w,long gx0,long gz0){return window(w,gx0,gz0,false);}
    static Window window(Scratch w,long gx0,long gz0,boolean needAll){
        Window old=w.hotspotWindow;
        if(old!=null&&old.seed==w.seed&&old.gx==gx0&&old.gz==gz0&&(!needAll||old.reachableActive.isPresent()))return old;
        // Only the current hotspot mother cell's immutable candidate lists
        // survive; clearing it never changes point-wise selection.
        w.hotspotWindow=null;
        var heads=new ArrayList<HotspotSource.Station>();
        var ice=new ArrayList<HotspotSource.Station>();
        var unknown=new ArrayList<HotspotSource.Station>();
        var active=needAll?new ArrayList<HotspotSource.Station>():null;
        double x0=gx0*HotspotSource.GRID,x1=x0+HotspotSource.GRID,z0=gz0*HotspotSource.GRID,z1=z0+HotspotSource.GRID;
        // Every actual consumer uses at most 10364 model units from a
        // source origin (including unknown reach and tile extent). An origin
        // in the old outer ring is >=12100 from this closed mother cell.
        // Omit that entire impossible ring, preserving surviving z/x order.
        for(long gz=gz0-1;gz<=gz0+1;gz++)for(long gx=gx0-1;gx<=gx0+1;gx++){
            // Test the same true seeded origin against the entire closed
            // mother rectangle, never the first query in a reused window.
            // 10400 is an outward rounding of the proven maximum 10364;
            // all potentially contributing or unknown origins are retained.
            var origin=HotspotSource.origin(w.seed,gx,gz);
            if(origin==null)continue;
            double dx=boxDistance(origin.x,x0,x1),dz=boxDistance(origin.z,z0,z1);
            if(dx*dx+dz*dz>10400.0*10400.0)continue;
            var h=HotspotSource.station(w,origin);
            if(h.status()==HotspotSource.Status.ABSENT)continue;
            if(h.status()!=HotspotSource.Status.RESOLVED){unknown.add(h);continue;}
            if(active!=null)active.add(h);
            var head=h.head();
            if(head.limit2()>0.0){
                double bdx=boxDistance(head.x(),x0,x1),bdz=boxDistance(head.z(),z0,z1);
                if(bdx*bdx+bdz*bdz<head.limit2())heads.add(h);
            }
            double rIce=ridgeFootprintRadius(h),iceLim=ridgeSupportRadius(rIce);
            double bdx=boxDistance(h.x(),x0,x1),bdz=boxDistance(h.z(),z0,z1);
            if(bdx*bdx+bdz*bdz<iceLim*iceLim)ice.add(h);
        }
        Window result=new Window(w.seed,gx0,gz0,heads,ice,unknown,Optional.ofNullable(active));
        if(unknown.isEmpty())w.hotspotWindow=result;
        return result;
    }
    // Original ridge-coupled spatial footprint; "ice" is the legacy
    // projection name, not a climate or glacier layer.
    static double ridgeFootprintRadius(Station h){return lerp(420.0,680.0,.35+.65*h.amplitudeNorm());}
    static double ridgeSupportRadius(double footprintRadius){return 1.82*footprintRadius;}
    private static final class Unknown extends RuntimeException{}
    private static PlateMotion.Record motion(Scratch w,Plate p){
        var r=PlateMotion.at(w,p);if(!r.known())throw new Unknown();return r;
    }
    private static double unitHash(long h){return(h>>>11)*(1.0/(1L<<53));}
    // The legacy hotspot path uses a finite 5x5 fine-site scan, independent
    // of the current 11x11 pair window. It shares the existing Fine authority
    // and bounded owner memo, not a second source or a new mutable window.
    private static Fine nearest(Scratch w,Warped at){
        long gx0=(long)Math.floor(at.x()/FINE_GRID),gz0=(long)Math.floor(at.z()/FINE_GRID);
        Fine best=null;double bd2=Double.MAX_VALUE;
        for(long gz=gz0-2;gz<=gz0+2;gz++)for(long gx=gx0-2;gx<=gx0+2;gx++){
            Fine f=w.fine(gx,gz);double dx=at.x()-f.x(),dz=at.z()-f.z(),d2=dx*dx+dz*dz;
            if(d2<bd2){bd2=d2;best=f;}
        }
        return Objects.requireNonNull(best);
    }
    private static boolean convergent(Scratch w,PlateMotion.Record base,Warped at,Fine other){
        long gx0=(long)Math.floor(at.x()/FINE_GRID),gz0=(long)Math.floor(at.z()/FINE_GRID);
        Fine fBase=null,fOther=null;double d2Base=Double.MAX_VALUE,d2Other=Double.MAX_VALUE;
        for(long gz=gz0-2;gz<=gz0+2;gz++)for(long gx=gx0-2;gx<=gx0+2;gx++){
            Fine f=w.fine(gx,gz);double dx=at.x()-f.x(),dz=at.z()-f.z(),d2=dx*dx+dz*dz;
            if(f.plate().id()==base.plate().id()&&d2<d2Base){d2Base=d2;fBase=f;}
            else if(f.plate().id()==other.plate().id()&&d2<d2Other){d2Other=d2;fOther=f;}
        }
        double nx,nz;
        if(fBase!=null&&fOther!=null){nx=fOther.x()-fBase.x();nz=fOther.z()-fBase.z();}
        else{nx=other.plate().cx()-base.plate().cx();nz=other.plate().cz()-base.plate().cz();}
        double nl=Math.sqrt(nx*nx+nz*nz);if(nl<1e-6)return false;nx/=nl;nz/=nl;
        var bv=PlateMotion.velocity(base,at.x(),at.z());var ov=PlateMotion.velocity(motion(w,other.plate()),at.x(),at.z());
        return(bv.x()-ov.x())*nx+(bv.z()-ov.z())*nz>.08;
    }
    /** Cheap exact seeded source origin; never a chain or a measured position.
     * Private construction prevents a caller substituting unrelated geometry. */
    static final class Origin {
        final long seed,gx,gz,id;final double x,z,amp;
        private Origin(long seed,long gx,long gz,long id,double x,double z,double amp){
            this.seed=seed;this.gx=gx;this.gz=gz;this.id=id;this.x=x;this.z=z;this.amp=amp;
        }
    }
    static Origin origin(long seed,long gx,long gz){
        long id=mix(mix(seed^0x407590L,gx),gz);
        if(hash01(seed,id,1)>=.40)return null;
        double hx=(gx+.5+.8*(hash01(seed,id,2)-.5))*GRID,
               hz=(gz+.5+.8*(hash01(seed,id,3)-.5))*GRID,
               amp=lerp(.7,1.0,hash01(seed,id,4))*118;
        return new Origin(seed,gx,gz,id,hx,hz,amp);
    }
    static Station station(Scratch w,long gx,long gz){
        var origin=origin(w.seed,gx,gz);
        if(origin==null)return new Station(w.seed,gx,gz,Status.ABSENT,Double.NaN,Double.NaN,Double.NaN,
                List.of(),Double.NaN,Double.NaN,Double.NaN,null);
        return station(w,origin);
    }
    static Station station(Scratch w,Origin origin){
        if(w.seed!=origin.seed)throw new IllegalArgumentException("hotspot origin owner seed");
        double hx=origin.x,hz=origin.z,amp=origin.amp;
        double ampNorm=clamp01((amp/118-.70)/.30),headStr=smoothstep(.10,.62,ampNorm);
        try{
            return build(w,origin.gx,origin.gz,origin.id,hx,hz,amp,ampNorm,headStr);
        }catch(Unknown e){
            // Existing origin, but no certified chain.
            return new Station(w.seed,origin.gx,origin.gz,Status.UNRESOLVED_MOTION,hx,hz,amp,List.of(),Double.NaN,ampNorm,headStr,null);
        }
    }
    private static Station build(Scratch w,long gx,long gz,long id,double hx,double hz,double amp,double ampNorm,double headStr){
        long seed=w.seed;
        Fine fHead=nearest(w,warp(seed,hx,hz));long baseId=fHead.plate().id();var base=motion(w,fHead.plate());
        double hStep=(5200.0/(6-1))/4.0,tx=hx,tz=hz,maxChainDist=0.0;
        var chain=new ArrayList<Center>(6);boolean truncated=false;
        for(int j=0;j<6;j++){
            double t=j/(double)(6-1);
            if(j>0){
                Warped at=warp(seed,tx,tz);
                for(int sub=0;sub<4;sub++){
                    var k1=PlateMotion.velocity(base,at.x(),at.z());
                    at=warp(seed,tx+.5*hStep*k1.x(),tz+.5*hStep*k1.z());
                    var k2=PlateMotion.velocity(base,at.x(),at.z());
                    tx+=hStep*k2.x();tz+=hStep*k2.z();
                    at=warp(seed,tx,tz);
                    Fine fNow=nearest(w,at);
                    if(fNow.plate().id()!=baseId&&convergent(w,base,at,fNow)){
                        truncated=true;break;
                    }
                }
            }
            if(truncated)break;
            double cx=tx,cz=tz;
            if(j>0){
                double ddx=tx-hx,ddz=tz-hz,cdBase=Math.sqrt(ddx*ddx+ddz*ddz),ux,uz;
                if(cdBase>1e-3){ux=ddx/cdBase;uz=ddz/cdBase;}
                else{double a0=6.2831853*unitHash(mix(id,99L));ux=Math.cos(a0);uz=Math.sin(a0);}
                double px=-uz,pz=ux;
                double latAmp=(110.0+95.0*smoothstep(0.0,1200.0,cdBase))*(1.0-.15*t);
                double latOff=(2.0*unitHash(mix(id,100L+j))-1.0)*latAmp;
                double lonAmp=Math.min(70.0,.16*cdBase);
                double lonOff=(2.0*unitHash(mix(id,120L+j))-1.0)*lonAmp;
                cx=tx+px*latOff+ux*lonOff;cz=tz+pz*latOff+uz*lonOff;
                Warped jit=warp(seed,cx,cz);Fine fJit=nearest(w,jit);
                if(fJit.plate().id()!=baseId&&convergent(w,base,jit,fJit)){cx=tx;cz=tz;}
            }
            chain.add(new Center(cx,cz));
            double dx=cx-hx,dz=cz-hz,cd=Math.sqrt(dx*dx+dz*dz);if(cd>maxChainDist)maxChainDist=cd;
        }
        double rMaj=lerp(480,780,headStr),rMin=lerp(360,580,headStr);
        Head head;
        if(chain.size()>=3){
            Center last=chain.getLast();double dirX=last.x-hx,dirZ=last.z-hz,dirL=Math.sqrt(dirX*dirX+dirZ*dirZ);
            double px=last.x+(dirL>200.0?.16*dirX:0.0),pz=last.z+(dirL>200.0?.16*dirZ:0.0);
            Warped at=warp(seed,px,pz);Fine fLip=nearest(w,at);
            if(fLip.plate().id()!=baseId&&convergent(w,base,at,fLip)){px=last.x;pz=last.z;}
            double lim=1.55*rMaj;
            head=new Head(px,pz,dirL>1.0?dirX/dirL:1.0,dirL>1.0?dirZ/dirL:0.0,rMaj,rMin,headStr>1e-4?lim*lim:0.0);
        }else head=new Head(hx,hz,1.0,0.0,480.0,360.0,0.0);
        return new Station(seed,gx,gz,Status.RESOLVED,hx,hz,amp,chain,maxChainDist,ampNorm,headStr,head);
    }
}

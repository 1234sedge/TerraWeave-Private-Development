package tw.geo;

import java.util.*;
import static tw.geo.PlateGeometry.*;

/** Legacy per-plate record motion, not the old blended velocity or
 * a calibrated geophysical speed. Only the material-independent source
 * payload predicate is retained; no crust, height, climate or hydrology. */
final class PlateMotion {
    private PlateMotion(){}
    private static final double SPEED_MIN=.35,SPEED_MAX=1.0,CONT_PLATE_SLOW=.42,POLE_DIST_MIN=1.2,POLE_DIST_MAX=4.0;
    private static final double OCEAN_SPEED_FAR=.35,OCEAN_SPEED_DIST=16000,DRAGGED_PROB=.30,DRAGGED_SPEED_MIN=.75;
    private static final double VEL_CAP=1.45*SPEED_MAX;
    /** If simplified direct full lobe summation lies at threshold this
     * conservative model-numeric guard withholds the legacy boolean.
     * A true carriesCore result resolves the OR independently. */
    private static final double PAYLOAD_THRESHOLD_GUARD=1e-12;
    record Record(Plate plate,boolean known,boolean carriesContinentalProxy,double poleX,double poleZ,double omega){}
    record Vector(double x,double z){}
    private record Direction(double dx,double dz,double distance){}
    static Record at(Scratch w,Plate plate){
        Record old=w.motions.get(plate);if(old!=null)return old;
        Record next=compute(w,plate);if(w.motions.size()>=1024)w.motions.clear();w.motions.put(plate,next);return next;
    }
    private static Record compute(Scratch w,Plate plate){
        long seed=w.seed,id=plate.id();double cx=plate.cx(),cz=plate.cz();
        boolean core=carriesCore(w,id,cx,cz);
        double field=core?1:pangaeaAtCenter(w,cx,cz)-PANGAEA_THRESHOLD;
        Optional<Boolean> payload=payloadDecision(core,field);
        if(payload.isEmpty())return new Record(plate,false,false,Double.NaN,Double.NaN,Double.NaN);
        boolean cont=payload.orElseThrow();
        double sp=lerp(SPEED_MIN,SPEED_MAX,hash01(seed,id,22))*(cont?CONT_PLATE_SLOW:1.0);
        double rp=lerp(POLE_DIST_MIN,POLE_DIST_MAX,hash01(seed,id,24))*PLATE_GRID;
        double sgn=hash01(seed,id,25)<.5?-1:1,pa,omega;
        boolean dragged=cont&&hash01(seed,id,27)<DRAGGED_PROB;
        Direction dir=cont?(dragged?nearest(w,id,cx,cz,true):null):nearest(w,id,cx,cz,false);
        if(dir!=null){
            sp=dragged?lerp(DRAGGED_SPEED_MIN,SPEED_MAX,hash01(seed,id,22)):
                    lerp(SPEED_MAX,OCEAN_SPEED_FAR,smoothstep(0,OCEAN_SPEED_DIST,dir.distance))*lerp(.85,1.0,hash01(seed,id,22));
            double dx=dir.dx,dz=dir.dz,dev=.5*(hash01(seed,id,23)-.5);
            double cd=StrictMath.cos(dev),sd=StrictMath.sin(dev);
            double ex=dx*cd-dz*sd,ez=dx*sd+dz*cd;
            pa=StrictMath.atan2(sgn*ex,-sgn*ez);omega=sgn*sp/rp;
        }else{pa=2*Math.PI*hash01(seed,id,23);omega=sgn*sp/rp;}
        return new Record(plate,true,cont,cx+rp*StrictMath.cos(pa),cz+rp*StrictMath.sin(pa),omega);
    }
    /** Pure conservative threshold contract, synthetic boundary tests;
     * not a proof that the legacy optimized sum has a global error bound. */
    static Optional<Boolean> payloadDecision(boolean carriesCore,double offset){
        if(carriesCore)return Optional.of(true);
        if(!Double.isFinite(offset)||Math.abs(offset)<=PAYLOAD_THRESHOLD_GUARD)return Optional.empty();
        return Optional.of(offset>0);
    }
    static Vector velocity(Record r,double wx,double wz){
        if(!r.known)return new Vector(Double.NaN,Double.NaN);
        double rvx=-r.omega*(wz-r.poleZ),rvz=r.omega*(wx-r.poleX);
        double v2=rvx*rvx+rvz*rvz,c2=VEL_CAP*VEL_CAP,q=v2/c2;
        double vsat=1.0/Math.sqrt(Math.sqrt(1.0+q*q));
        return new Vector(rvx*vsat,rvz*vsat);
    }
    private static boolean carriesCore(Scratch w,long id,double x,double z){
        long gx0=(long)Math.floor(x/PANGAEA_GRID),gz0=(long)Math.floor(z/PANGAEA_GRID);
        for(long gz=gz0-2;gz<=gz0+2;gz++)for(long gx=gx0-2;gx<=gx0+2;gx++){
            List<Lobe> ls=w.continent(gx,gz);
            if(!ls.isEmpty()&&assignPlate(w.seed,ls.getFirst().x(),ls.getFirst().z()).id()==id)return true;
        }
        return false;
    }
    private static Direction nearest(Scratch w,long id,double x,double z,boolean other){
        long gx0=(long)Math.floor(x/PANGAEA_GRID),gz0=(long)Math.floor(z/PANGAEA_GRID);
        double best=Double.MAX_VALUE,bx=0,bz=0;
        for(long gz=gz0-2;gz<=gz0+2;gz++)for(long gx=gx0-2;gx<=gx0+2;gx++){
            List<Lobe> ls=w.continent(gx,gz);if(ls.isEmpty())continue;
            if(other&&assignPlate(w.seed,ls.getFirst().x(),ls.getFirst().z()).id()==id)continue;
            for(Lobe l:other?List.of(ls.getFirst()):ls){
                if(!l.positive())continue;
                double dx=l.x()-x,dz=l.z()-z,dl=Math.sqrt(dx*dx+dz*dz);
                if(dl-l.r()<best&&dl>1){best=dl-l.r();bx=dx/dl;bz=dz/dl;}
            }
        }
        return best==Double.MAX_VALUE?null:new Direction(bx,bz,best);
    }
    // One continental field authority; false-mode skips special micro lobes
    // and does not expose the legacy partial secondary diagnostics.
    private static double pangaeaAtCenter(Scratch w,double x,double z){
        return ContinentalField.evaluate(w,x,z,false).scalar();
    }
}

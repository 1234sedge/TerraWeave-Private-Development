package tw.geo;

import java.util.*;
import static tw.geo.PlateGeometry.*;

/** Legacy ocean large igneous province / ridge-coupled plume crust
 * background contribution. Does not evaluate land LIP, relief or thickness. */
final class OceanLip {
    private OceanLip(){}
    record Result(double raw,double weight,double ridgeCoupledWeight) {
        static final Result ZERO=new Result(0,0,0);
    }
    private static final double TWO_PI=2*Math.PI,INV_TWO_PI=1.0/TWO_PI;
    /** Only the original polynomial sine term needed; no replacement by
     * Math.sin because that would change the legacy numeric result. */
    private static double sinP(double t){
        t-=TWO_PI*Math.floor(t*INV_TWO_PI+.5);
        double hh=.5*t,h2=hh*hh;
        double s=hh*(1.0-h2*(1.0/6.0)*(1.0-h2*(1.0/20.0)*(1.0-h2*(1.0/42.0)*(1.0-h2*(1.0/72.0)*(1.0-h2*(1.0/110.0))))));
        double c=1.0-h2*.5*(1.0-h2*(1.0/12.0)*(1.0-h2*(1.0/30.0)*(1.0-h2*(1.0/56.0)*(1.0-h2*(1.0/90.0)*(1.0-h2*(1.0/132.0))))));
        return 2.0*s*c;
    }
    // Bound for the original finite path and envelope, not a geological
    // distance. 20*260*1.45 path cap, <=205+70 jitter, 1.16 terminal
    // extension, 1.55*780 bbox: 10274.4 model. Rounded outward to 10300.
    private static final double UNKNOWN_REACH=10300.0;
    static Optional<Result> evaluate(Scratch w,double x,double z,double crust,PairCrust.OceanSupport support){
        return evaluate(w,x,z,crust,support,null,0.0);
    }
    static final class ElevationExtra{
        double oceanRel,landRel,landW,oceanThick;
    }
    static Optional<Result> evaluate(Scratch w,double x,double z,double crust,PairCrust.OceanSupport support,ElevationExtra extra,double preReactMtn){
        double ocGate=(1.0-smoothstep(.14,.40,crust))*(1.0-smoothstep(8.0,26.0,support.trench()))
                *(1.0-smoothstep(.12,.40,support.backArcW()));
        double landGate=extra==null?0.0:smoothstep(.72,.90,crust)*(1.0-smoothstep(45.0,130.0,preReactMtn));
        if(ocGate<=1e-4&&landGate<=1e-4)return Optional.of(Result.ZERO);
        long gx0=(long)Math.floor(x/HotspotSource.GRID),gz0=(long)Math.floor(z/HotspotSource.GRID);
        var win=HotspotSource.window(w,gx0,gz0,extra!=null);
        for(var h:win.unknown()){
            double dx=x-h.x(),dz=z-h.z();
            if(dx*dx+dz*dz<=UNKNOWN_REACH*UNKNOWN_REACH)return Optional.empty();
        }
        double ridgeCouple=smoothstep(7.0,20.0,support.ridge());
        double bestDc=0,bestW=0,bestIce=0,lipWarpRaw=Double.NaN,rtx=Double.NaN,rtz=0;
        double bestOcRel=0,bestLandRel=0,bestLandW=0,bestOcThick=0,lipRelTex=Double.NaN;
        for(var h:win.heads()){
            var head=h.head();double px=head.x(),pz=head.z(),dx=x-px,dz=z-pz;
            if(dx*dx+dz*dz<head.limit2()){
                double ca=head.ca(),sa=head.sa(),rMaj=head.major(),rMin=head.minor(),headStr=h.headStrength();
                double ul=dx*ca+dz*sa,us=-dx*sa+dz*ca,u0=ul/rMaj,v0=us/rMin;
                if(u0*u0+v0*v0<2.02){
                    double ang=Math.atan2(us,ul),ph=.0013*px-.0009*pz;
                    double s2=sinP(2.0*ang+ph);
                    double lobeMod=1.0+.12*s2+.06*sinP(3.0*ang+1.7*ph);
                    if(Double.isNaN(lipWarpRaw))lipWarpRaw=perlinFbm(w.seed^0x11B02L,x,z,820.0,3);
                    double eL=ul/(rMaj*lobeMod),eS=us/(rMin*lobeMod);
                    double rWarp=Math.sqrt(eL*eL+eS*eS)+.20*StrictMath.tanh(lipWarpRaw);
                    if(rWarp<1.0){
                        if(extra!=null&&Double.isNaN(lipRelTex))lipRelTex=perlinFbm(w.seed^0x11B03L,x,z,480.0,2);
                        if(ocGate>1e-4){
                        double shapeW=smoothstep(1.0,.62,rWarp),dc=shapeW*lerp(.22,.29,headStr);
                        double thick=extra==null?0:shapeW*lerp(9.0,14.0,headStr);
                        if(headStr>.50){
                            double crX=px+.16*rMaj*ca-.10*rMaj*sa,crZ=pz+.16*rMaj*sa+.10*rMaj*ca;
                            double dcx=x-crX,dcz=z-crZ;
                            double uCrL=(dcx*ca+dcz*sa)/(.38*rMaj),uCrS=(-dcx*sa+dcz*ca)/(.16*rMin);
                            double rCr=Math.sqrt(uCrL*uCrL+uCrS*uCrS)+.22*StrictMath.tanh(lipWarpRaw);
                            if(rCr<1.0){
                                double cr=smoothstep(1.0,.15,rCr)*smoothstep(.50,.92,headStr);
                                dc+=cr*.28;if(extra!=null)thick+=cr*7.5;
                            }
                        }
                        if(dc>bestDc)bestDc=dc;if(shapeW>bestW)bestW=shapeW;
                        if(extra!=null){double rel=shapeW*3.5*lipRelTex;if(thick>bestOcThick)bestOcThick=thick;if(rel>bestOcRel)bestOcRel=rel;}
                        }
                        if(landGate>1e-4){
                            double s1=smoothstep(1.0,.80,rWarp),s2s=smoothstep(.64,.48,rWarp);
                            double trapProf=.58*s1+.42*s2s,landRel=3.5*s1*lipRelTex,lw=trapProf*lerp(.62,1.0,headStr);
                            if(landRel>bestLandRel)bestLandRel=landRel;if(lw>bestLandW)bestLandW=lw;
                        }
                    }
                }
            }
        }
        if(ocGate>1e-4&&ridgeCouple>1e-4)for(var h:win.ice()){
            double rIce=HotspotSource.ridgeFootprintRadius(h),iceLim=HotspotSource.ridgeSupportRadius(rIce),dx=x-h.x(),dz=z-h.z();
            if(dx*dx+dz*dz<iceLim*iceLim){
                if(Double.isNaN(rtx)){
                    if(support.axisN()>1e-4){
                        double rl=Math.sqrt(support.axisC()*support.axisC()+support.axisS()*support.axisS())+1e-12;
                        double c2=support.axisC()/rl,s2=support.axisS()/rl;
                        if(c2>=0){rtx=Math.sqrt(.5*(1.0+c2));rtz=s2/(2.0*rtx);}
                        else{rtz=Math.sqrt(.5*(1.0-c2));rtx=s2/(2.0*rtz);}
                    }else{rtx=h.head().ca();rtz=h.head().sa();}
                }
                double along=dx*rtx+dz*rtz,across=-dx*rtz+dz*rtx;
                double ua=along/(1.38*rIce),ub=across/(.82*rIce),ua2=ua*ua+ub*ub;
                if(ua2<1.60){
                    if(Double.isNaN(lipWarpRaw))lipWarpRaw=perlinFbm(w.seed^0x11B02L,x,z,820.0,3);
                    double rW=Math.sqrt(ua2)+.26*StrictMath.tanh(lipWarpRaw);
                    if(rW<1.0){
                        double iceShape=smoothstep(1.0,.52,rW),iceBody=iceShape*ridgeCouple;
                        double dc=iceShape*smoothstep(0.0,.65,ridgeCouple)*lerp(.38,.50,.35+.65*h.amplitudeNorm());
                        if(extra!=null){
                            if(Double.isNaN(lipRelTex))lipRelTex=perlinFbm(w.seed^0x11B03L,x,z,480.0,2);
                            double iceThick=iceBody*lerp(14.0,20.0,.35+.65*h.amplitudeNorm());
                            double axRift=11.0*iceBody*PairCrust.bell(across/(.20*rIce));
                            double rel=iceBody*(3.2*lipRelTex)-axRift;
                            if(iceThick>bestOcThick)bestOcThick=iceThick;if(rel>bestOcRel)bestOcRel=rel;
                        }
                        if(dc>bestDc)bestDc=dc;if(iceBody>bestW)bestW=iceBody;if(iceBody>bestIce)bestIce=iceBody;
                    }
                }
            }
        }
        if(extra!=null){extra.oceanRel=bestOcRel*ocGate;extra.landRel=bestLandRel*landGate;extra.landW=bestLandW*landGate;extra.oceanThick=bestOcThick*ocGate;}
        return Optional.of(new Result(bestDc*ocGate,bestW*ocGate,bestIce*ocGate));
    }
}

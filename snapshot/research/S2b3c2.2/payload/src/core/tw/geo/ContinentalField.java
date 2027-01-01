package tw.geo;

import java.util.*;
import static tw.geo.PlateGeometry.*;

/**
 * Static continental background from the same finite mother-grid lobes
 * as hard core assignment. Legacy sorted/pruned soft field is deliberately
 * not interpreted as crust thickness or a physical distance.
 * One immutable candidate plan may be reused by the caller-owned Scratch
 * for exactly the same model mother-grid subcell; no global state.
 */
final class ContinentalField {
    private ContinentalField(){}
    private static final int SUB=32;
    record Field(double scalar,double gap,double secondary,double micro,double sea,
                 int visitedPositiveCandidates,Optional<Source> dominantSource,Optional<Source> secondarySource){}
    record Source(long gx,long gz){}
    private record Candidate(Lobe l,Source source,double upper,double invR,double invEl,
                             double elRref,double perpScale,double qMaxR2){}
    private record Bounds(double max,double min){}
    /** Query-independent candidate bounds and stable sort order. No point
     * sample, per-point cutoff, auxiliary state or mutable list escapes. */
    record Plan(long seed,long gx,long gz,int subX,int subZ,List<Candidate> candidates){
        Plan { candidates=List.copyOf(candidates); }
    }
    /** The legacy cell-rectangle and subcell bounds share the same
     * conservative ellipse support; old summation and cut ordering matter. */
    private static Bounds bounds(Lobe l,double rx0,double rz0,double width,boolean extrema){
        double ddx=Math.max(0,Math.max(rx0-l.x(),l.x()-(rx0+width)));
        double ddz=Math.max(0,Math.max(rz0-l.z(),l.z()-(rz0+width)));
        if(ddx*ddx+ddz*ddz>=l.pangReach2())return null;
        double lr=l.r(),cs=l.cs(),sn=l.sn(),el=l.el(),tk=l.taper();
        double invR=1.0/lr,invEl=1.0/el,elRref=lr*el/l.referenceRadius();
        double qMaxR=l.qMaxPang()*lr,qMaxR2=qMaxR*qMaxR*1.000002;
        double half=.5*width,mcx=rx0+half,mcz=rz0+half;
        double csum=(Math.abs(cs)+Math.abs(sn))*(1.0+1e-6);
        double dxC=mcx-l.x(),dzC=mcz-l.z(),uC=(dxC*cs+dzC*sn)*el;
        double duMax=half*csum*el+1e-6,uMinAbs=Math.max(0,Math.abs(uC)-duMax);
        double perpC=-dxC*sn+dzC*cs,perpMinAbs=Math.max(0,Math.abs(perpC)-(half*csum+1e-6));
        double wfMax=1,wfMin=1,vScale=invEl,qMaxR2Sub=qMaxR2;
        if(tk>0){
            double tLo=(uC-duMax)*invR,tHi=(uC+duMax)*invR;
            wfMax=1-tk*tLo/Math.sqrt(1+tLo*tLo);vScale=invEl/wfMax;
            wfMin=1-tk*tHi/Math.sqrt(1+tHi*tHi);
            if(l.positive()){
                double m0Min=elRref*wfMin,mMinSub=Math.sqrt(m0Min*m0Min+LOBE_M_MIN*LOBE_M_MIN);
                double qMaxSub=1-LOBE_KINK/mMinSub+(LOBE_KINK-PANGAEA_FLOOR+SOFT_PANGAEA);
                double qMaxRSub=qMaxSub*lr;qMaxR2Sub=qMaxRSub*qMaxRSub*1.000002;
            }
        }
        double vMin=perpMinAbs*vScale;
        if(uMinAbs*uMinAbs+vMin*vMin>=qMaxR2Sub*1.00001)return null;
        if(!extrema||!l.positive())return new Bounds(Double.POSITIVE_INFINITY,Double.NEGATIVE_INFINITY);
        double uMaxAbs=Math.abs(uC)+duMax,perpMaxAbs=Math.abs(perpC)+(half*csum+1e-6);
        double qMin=Math.sqrt(uMinAbs*uMinAbs+vMin*vMin)*invR,vMax=perpMaxAbs*(invEl/wfMin);
        double qMax=Math.sqrt(uMaxAbs*uMaxAbs+vMax*vMax)*invR;
        double m0Min=elRref*wfMin,m0Max=elRref*wfMax;
        double mMin=Math.sqrt(m0Min*m0Min+LOBE_M_MIN*LOBE_M_MIN),mMax=Math.sqrt(m0Max*m0Max+LOBE_M_MIN*LOBE_M_MIN);
        double maxA=qMin<=1?mMax*(1-qMin):mMin*(1-qMin),minA=qMax<=1?mMin*(1-qMax):mMax*(1-qMax);
        double u1Max=qMin<1?1-qMin:0;
        double maxB=qMin<1&&mMin<1?(1-Math.max(.35,mMin))*smoothstep(.35,.6,mMax)*u1Max*u1Max*u1Max:0;
        double minB=qMin<1&&mMax>1?(1-mMax)*u1Max*u1Max*u1Max:0;
        double val0Max=maxA+maxB,val0Min=minA+minB;
        double kinkMax=LOBE_KINK-(qMin-(1-LOBE_KINK/mMin)),kinkMin=LOBE_KINK-(qMax-(1-LOBE_KINK/mMax));
        return new Bounds((val0Max<LOBE_KINK?kinkMax:val0Max)+1e-6,
                (val0Min>=LOBE_KINK?val0Min:Math.min(val0Min,kinkMin))-1e-6);
    }
    private static List<Candidate> candidates(Scratch w,double x,double z){
        long gx0=(long)Math.floor(x/PANGAEA_GRID),gz0=(long)Math.floor(z/PANGAEA_GRID);
        double sw=PANGAEA_GRID/SUB,bx0=gx0*PANGAEA_GRID,bz0=gz0*PANGAEA_GRID;
        int qsx=(int)Math.min(SUB-1,Math.max(0,Math.floor((x-bx0)/sw)));
        int qsz=(int)Math.min(SUB-1,Math.max(0,Math.floor((z-bz0)/sw)));
        Plan cached=w.cachedPlan(gx0,gz0,qsx,qsz);
        if(cached!=null){
            w.continentalPlanHits++;return cached.candidates();
        }
        double rx0=bx0+qsx*sw,rz0=bz0+qsz*sw;
        var candidates=new ArrayList<Candidate>();
        Source top1=null;double top1Min=PANGAEA_FLOOR,top2OtherMin=PANGAEA_FLOOR;
        for(long gz=gz0-4;gz<=gz0+4;gz++)for(long gx=gx0-4;gx<=gx0+4;gx++){
            Source source=new Source(gx,gz);
            for(Lobe l:w.continent(gx,gz)){
                if(bounds(l,bx0,bz0,PANGAEA_GRID,false)==null)continue;
                Bounds b=bounds(l,rx0,rz0,sw,true);if(b==null)continue;
                double qMaxR=l.qMaxPang()*l.r();
                candidates.add(new Candidate(l,source,b.max(),1/l.r(),1/l.el(),l.r()*l.el()/l.referenceRadius(),
                        1/(l.el()*(1+l.taper())),qMaxR*qMaxR*1.000002));
                if(!l.positive())continue;
                if(top1==null){top1=source;top1Min=b.min();}
                else if(source.equals(top1)){if(b.min()>top1Min)top1Min=b.min();}
                else if(b.min()>top1Min){top2OtherMin=top1Min;top1Min=b.min();top1=source;}
                else if(b.min()>top2OtherMin)top2OtherMin=b.min();
            }
        }
        double subCut=(top1!=null?Math.min(top2OtherMin,top1Min-SOFT_PANGAEA):PANGAEA_FLOOR)-1e-6;
        if(candidates.size()>1&&subCut>PANGAEA_FLOOR-SOFT_PANGAEA)
            candidates.removeIf(c->c.l.positive()&&c.upper<subCut);
        // TimSort is stable, matching old insertion-sort tie order.
        candidates.sort(Comparator.comparingDouble(Candidate::upper).reversed());
        Plan plan=new Plan(w.seed,gx0,gz0,qsx,qsz,candidates);
        w.rememberPlan(plan);w.continentalPlanBuilds++;
        return plan.candidates();
    }
    static Field evaluate(Scratch w,double x,double z,boolean needSec){
        double cut=PANGAEA_FLOOR-SOFT_PANGAEA,best=PANGAEA_FLOOR,sec=PANGAEA_FLOOR,sea=0,micro=0;
        Source bestSource=null,secSource=null;var values=new ArrayList<Double>();
        for(Candidate c:candidates(w,x,z)){
            Lobe l=c.l();if(c.upper()<cut)break;if(!needSec&&l.type()==2)continue;
            double dx=x-l.x(),dz=z-l.z();if(dx*dx+dz*dz>=l.pangReach2())continue;
            double u=(dx*l.cs()+dz*l.sn())*l.el(),perp=-dx*l.sn()+dz*l.cs(),vLower=perp*c.perpScale();
            if(u*u+vLower*vLower>=c.qMaxR2())continue;
            double wf=1,v;double tk=l.taper(),lr=l.r();
            if(tk>0){double t=u*c.invR();wf=1-tk*t/Math.sqrt(1+t*t);v=(perp*c.invEl())/wf;}
            else v=perp*c.invEl();
            double q2=u*u+v*v;if(tk>0&&q2>=c.qMaxR2())continue;
            if(!l.positive()){
                if(q2<lr*lr*1.000002){
                    double q=Math.sqrt(q2)*c.invR();
                    if(q<1){if(l.sea()){double b=1-q*q;sea+=SEA_DEPTH*(b*b);}else micro=Math.max(micro,1-q);}
                }
                continue;
            }
            double m0=c.elRref()*wf;
            if(tk>0){
                double qLim=(1-LOBE_KINK/Math.max(m0,LOBE_M_MIN)+(LOBE_KINK-PANGAEA_FLOOR+SOFT_PANGAEA))*lr;
                if(q2>=qLim*qLim*1.000002)continue;
            }
            double q=Math.sqrt(q2)*c.invR();if(q>=l.qMaxPang()+1e-9)continue;
            double m=Math.sqrt(m0*m0+LOBE_M_MIN*LOBE_M_MIN),val=m*(1-q);
            if(q<1){double u1=1-q;val+=(1-m)*smoothstep(.35,.6,m)*u1*u1*u1;}
            if(val<LOBE_KINK)val=LOBE_KINK-(q-(1-LOBE_KINK/m));
            if(val>PANGAEA_FLOOR-SOFT_PANGAEA){
                values.add(val);
                if(bestSource==null){best=val;bestSource=c.source();cut=needSec?Math.min(sec,best-SOFT_PANGAEA):best-SOFT_PANGAEA;}
                else if(c.source().equals(bestSource)){
                    if(val>best){best=val;cut=needSec?Math.min(sec,best-SOFT_PANGAEA):best-SOFT_PANGAEA;}
                }else if(val>best){
                    sec=best;secSource=bestSource;best=val;bestSource=c.source();cut=needSec?Math.min(sec,best-SOFT_PANGAEA):best-SOFT_PANGAEA;
                }else if(val>sec){sec=val;secSource=c.source();if(needSec)cut=Math.min(sec,best-SOFT_PANGAEA);}
            }
        }
        double scalar,gap;
        if(values.isEmpty()){scalar=PANGAEA_FLOOR-sea;gap=0;sec=PANGAEA_FLOOR;}
        else{
            gap=best-sec;
            if(values.size()==1)scalar=best+SOFT_PANGAEA*softTerm(Math.abs(values.getFirst()-PANGAEA_FLOOR),SOFT_PANGAEA)/6-sea;
            else{
                double sp=softTerm(best-PANGAEA_FLOOR,SOFT_PANGAEA);
                for(double val:values)sp+=softTerm(best-val,SOFT_PANGAEA);
                scalar=best+SOFT_PANGAEA*(sp-1)/6-sea;
            }
        }
        return new Field(scalar+0.0,gap,sec,micro,sea,values.size(),Optional.ofNullable(bestSource),Optional.ofNullable(secSource));
    }
}

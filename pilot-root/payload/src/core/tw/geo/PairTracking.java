package tw.geo;
import java.util.*;
import static tw.geo.PlateGeometry.*;

/** Legacy strike-tracking source support. Not a second plate authority:
 * immutable filtered references from the original same-query fine window. */
final class PairTracking {
    private PairTracking(){}
    record Track(double distance,double gx,double gz){}
    record Sites(List<Fine> over,List<Fine> down){
        Sites{over=List.copyOf(over);down=List.copyOf(down);}
    }
    static List<Fine> compact(InfluenceFrame frame){
        var f=frame.fineWindow();
        double x0=frame.windowX()*4000.0,x1=x0+4000,z0=frame.windowZ()*4000.0,z1=z0+4000;
        double maxDmin=Double.MAX_VALUE;
        for(int r=4;r<=6;r++)for(int c=4;c<=6;c++){
            Fine q=f.get(r*11+c);
            double mx=Math.max(Math.abs(q.x()-x0),Math.abs(q.x()-x1)),
                   mz=Math.max(Math.abs(q.z()-z0),Math.abs(q.z()-z1));
            double d=Math.sqrt(mx*mx+mz*mz);if(d<maxDmin)maxDmin=d;
        }
        double maxLim=maxDmin+2*4000+500+16.0,maxLim2=(maxLim+1)*(maxLim+1);
        double maxReach=maxLim+3000+2.0,maxReach2=maxReach*maxReach;
        var min=new HashMap<Long,Double>();double[] box=new double[f.size()];
        for(int i=0;i<f.size();i++){
            Fine q=f.get(i);
            double dx=q.x()<x0?x0-q.x():(q.x()>x1?q.x()-x1:0.0);
            double dz=q.z()<z0?z0-q.z():(q.z()>z1?q.z()-z1:0.0);
            double d=dx*dx+dz*dz;box[i]=d;
            min.merge(q.plate().id(),d,Math::min);
        }
        var out=new ArrayList<Fine>();
        for(int i=0;i<f.size();i++){
            Fine q=f.get(i);
            if(min.get(q.plate().id())<maxLim2&&box[i]<maxReach2)out.add(q);
        }
        return List.copyOf(out);
    }
    static Sites sides(List<Fine> compact,long over,long down){
        var a=new ArrayList<Fine>();var b=new ArrayList<Fine>();
        for(Fine q:compact){if(q.plate().id()==over)a.add(q);else if(q.plate().id()==down)b.add(q);}
        Collections.reverse(b); // old tk[--topD] iteration
        return new Sites(a,b);
    }
    static Track track(List<Fine> sites,double px,double pz){
        if(sites.isEmpty())return new Track(1e9,0,0);
        double[] d=new double[sites.size()];double bd2=Double.MAX_VALUE;
        for(int i=0;i<d.length;i++){
            Fine q=sites.get(i);double dx=px-q.x(),dz=pz-q.z(),q2=dx*dx+dz*dz;
            if(q2<bd2)bd2=q2;d[i]=q2;
        }
        double bd=Math.sqrt(bd2),lim=bd+1400.0,lim2=lim*lim,softLim=bd+650.0,bS=0;
        for(int i=0;i<d.length;i++){
            if(d[i]>=lim2){d[i]=-1;continue;}
            double dk=Math.sqrt(d[i]);if(dk<softLim)bS+=softTerm(dk-bd,650.0);d[i]=dk;
        }
        double dp=softMinFinish(bd,bS,650.0),gx=0,gz=0,gw=0;
        for(int i=0;i<d.length;i++){
            double dk=d[i];if(dk<0)continue;double dd=Math.max(0,dk-dp);
            if(dd>=1400.0)continue;
            double t=1-dd/1400.0,q=t*t*t,inv=q/Math.sqrt(dk*dk+700.0*700.0);
            Fine f=sites.get(i);gx+=inv*(px-f.x());gz+=inv*(pz-f.z());gw+=q;
        }
        if(gw>0){gx/=gw;gz/=gw;}
        return new Track(dp,gx,gz);
    }
}

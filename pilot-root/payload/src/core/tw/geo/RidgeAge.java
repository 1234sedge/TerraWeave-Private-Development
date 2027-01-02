package tw.geo;

import java.util.*;
import static tw.geo.PlateGeometry.*;

/** Original finite ridge-segment age proxy for the plateSlot=-1 consumer
 * of pair effects. Not a physical ocean-floor age map nor a claim of
 * certified hard-boundary segment connectivity. */
final class RidgeAge {
    private RidgeAge(){}
    private static final int WIDTH=11,MAX_SEGS=256;
    private static final double MAX_AGE=180.0,AGE_SCALE=28.0,AGE_TAU=22.0,WIN_LO=6800.0,WIN_HI=8350.0;
    record Segment(long a,long b,double mx,double mz,double tx,double tz,double halfLength,
                   double invRate,double divWeight,double maxDistance2){}
    record Field(long seed,long windowX,long windowZ,List<Segment> segments,Set<Long> sourcePlateIds,Set<Long> unresolvedPlateIds,boolean complete){
        Field{segments=List.copyOf(segments);sourcePlateIds=Set.copyOf(sourcePlateIds);unresolvedPlateIds=Set.copyOf(unresolvedPlateIds);}
        OptionalDouble age(long plate,double x,double z){
            double sum=rawSum(plate,x,z);
            return Double.isNaN(sum)?OptionalDouble.empty():OptionalDouble.of(finish(sum));
        }
        /** Preserve raw ordered sum before original nonlinear age; never
         * reconstruct this from a normalized/clamped age. */
        double rawSum(long plate,double x,double z){
            if(!Double.isFinite(x)||!Double.isFinite(z)||!sourcePlateIds.contains(plate)||!complete||unresolvedPlateIds.contains(plate))return Double.NaN;
            double sum=0;
            for(var s:segments){
                if(s.a!=plate&&s.b!=plate)continue;
                double dx=x-s.mx,dz=z-s.mz,proj=dx*s.tx+dz*s.tz,hl=s.halfLength;
                if(proj>hl)proj=hl;else if(proj< -hl)proj=-hl;
                double px=dx-proj*s.tx,pz=dz-proj*s.tz,d2=px*px+pz*pz;
                if(d2>=s.maxDistance2+1e-6)continue;
                double d=Math.sqrt(d2+3600.0)-60.0;
                if(d>=WIN_HI)continue;
                double t=d*s.invRate;
                if(t>=MAX_AGE)continue;
                double fade=1.0-smoothstep(WIN_LO,WIN_HI,d),weight=s.divWeight*fade;
                if(weight>0)sum+=weight*fastExpm1((MAX_AGE-t)/AGE_TAU);
            }
            return sum;
        }
    }
    private static double finish(double sum){
        return sum<=0?1.0:Math.max(0,MAX_AGE-AGE_TAU*fastLog1p(sum))/MAX_AGE;
    }
    record SlotAge(int slot,long plateId,double weight,double ageProxy,double ridgeOnlyProxy){}
    record Blended(double ageProxy,List<SlotAge> activeSlots){
        Blended{activeSlots=List.copyOf(activeSlots);}
    }
    /** Actual original slot-local + ridge support, in source order. This is
     * distinct from the existing pair-projected slot=-1 age. */
    static Optional<Blended> blended(Scratch w,InfluenceFrame frame,CrustBackground.Sample bg){
        if(bg.values().isEmpty()||frame.seed()!=w.seed)return Optional.empty();
        double wx=frame.background().hard().wx(),wz=frame.background().hard().wz();
        Field ridge=w.pairRidge(frame);
        int m=frame.background().candidates().size();
        if(m==1){
            long pid=frame.background().candidates().getFirst().plate().id();
            var a=ridge.age(pid,wx,wz);if(a.isEmpty())return Optional.empty();
            double age=a.orElseThrow();
            return Optional.of(new Blended(age,List.of(new SlotAge(0,pid,bg.contributions().getFirst().rawWeight(),age,age))));
        }
        var vectors=new PlateMotion.Vector[m];
        var active=new ArrayList<SlotAge>();
        double acc=0;
        for(int a=0;a<m;a++){
            var contribution=bg.contributions().get(a);double om=contribution.rawWeight();
            if(om<=0)continue;
            var ga=frame.influences().get(a);long pid=ga.plate().id();
            double sum=ridge.rawSum(pid,wx,wz);if(Double.isNaN(sum))return Optional.empty();
            double ridgeOnly=finish(sum);
            var av=velocity(w,frame,bg,vectors,a,wx,wz);if(av==null)return Optional.empty();
            for(int b=0;b<m;b++){
                if(b==a)continue;var gb=frame.influences().get(b);
                if(gb.deltaModel()>=7200)continue;
                double e=softMax(ga.deltaModel(),gb.deltaModel(),400.0);if(e>=3600)continue;
                // A zero prepair-weight b may still be a required local age source.
                var bv=velocity(w,frame,bg,vectors,b,wx,wz);if(bv==null)return Optional.empty();
                double nx=ga.gxProxy()-gb.gxProxy(),nz=ga.gzProxy()-gb.gzProxy();
                double nl=Math.sqrt(nx*nx+nz*nz+.25);nx/=nl;nz/=nl;
                double div=-((av.x()-bv.x())*nx+(av.z()-bv.z())*nz);
                if(div<=.05)continue;
                double t=e/(Math.max(.05,.5*div)*AGE_SCALE);if(t>=MAX_AGE)continue;
                double weight=smoothstep(.05,.35,div)*(1.0-smoothstep(2200.0,3600.0,e));
                if(weight>0.0)sum+=weight*fastExpm1((MAX_AGE-t)/AGE_TAU);
            }
            double age=finish(sum);
            acc+=om*age;
            active.add(new SlotAge(a,pid,om,age,ridgeOnly));
        }
        if(active.isEmpty()||bg.frame().rawWeightTotal()<=0)return Optional.empty();
        return Optional.of(new Blended(acc/bg.frame().rawWeightTotal(),active));
    }
    private static PlateMotion.Vector velocity(Scratch w,InfluenceFrame f,CrustBackground.Sample bg,
                                               PlateMotion.Vector[] memo,int a,double wx,double wz){
        if(memo[a]!=null)return memo[a];
        var supplied=bg.contributions().get(a).source();
        if(supplied.isPresent()){
            var s=supplied.orElseThrow();return memo[a]=new PlateMotion.Vector(s.velocityXProxy(),s.velocityZProxy());
        }
        var motion=PlateMotion.at(w,f.influences().get(a).plate());
        if(!motion.known())return null;
        return memo[a]=PlateMotion.velocity(motion,wx,wz);
    }
    /** No mutable arrays escape. The immutable original same-window Fine
     * references provide every candidate. No relocation to projected point. */
    static Field build(Scratch w,InfluenceFrame frame){
        var fine=frame.fineWindow();
        if(frame.seed()!=w.seed||fine.size()!=WIDTH*WIDTH)throw new IllegalArgumentException("incomplete ridge source window");
        var segments=new ArrayList<Segment>();
        var unknown=new HashSet<Long>();var sourceIds=new HashSet<Long>();for(var f:fine)sourceIds.add(f.plate().id());int uncertainSegments=0;
        int[] dr={0,1,1,1},dc={1,0,1,-1};
        for(int r=1;r<WIDTH-1;r++)for(int c=1;c<WIDTH-1;c++){
            int i=r*WIDTH+c;Fine a=fine.get(i);
            for(int dir=0;dir<4;dir++){
                int r2=r+dr[dir],c2=c+dc[dir];
                if(r2<1||r2>=WIDTH-1||c2<1||c2>=WIDTH-1)continue;
                int j=r2*WIDTH+c2;Fine b=fine.get(j);
                if(a.plate().id()==b.plate().id())continue;
                double dx=b.x()-a.x(),dz=b.z()-a.z(),l2=dx*dx+dz*dz;
                if(l2<1)continue;
                double mx=.5*(a.x()+b.x()),mz=.5*(a.z()+b.z()),rSq=.25*l2*.72;
                boolean blocked=false;
                int rLo=Math.max(0,Math.min(r,r2)-1),rHi=Math.min(WIDTH-1,Math.max(r,r2)+1),
                    cLo=Math.max(0,Math.min(c,c2)-1),cHi=Math.min(WIDTH-1,Math.max(c,c2)+1);
                for(int rr=rLo;rr<=rHi&&!blocked;rr++)for(int cc=cLo;cc<=cHi;cc++){
                    int o=rr*WIDTH+cc;if(o==i||o==j)continue;
                    Fine q=fine.get(o);double odx=q.x()-mx,odz=q.z()-mz;
                    if(odx*odx+odz*odz<rSq){blocked=true;break;}
                }
                if(blocked)continue;
                double invL=1.0/Math.sqrt(l2),nx=dx*invL,nz=dz*invL;
                var am=PlateMotion.at(w,a.plate());var bm=PlateMotion.at(w,b.plate());
                if(!am.known()||!bm.known()){unknown.add(a.plate().id());unknown.add(b.plate().id());uncertainSegments++;continue;}
                var av=PlateMotion.velocity(am,mx,mz);var bv=PlateMotion.velocity(bm,mx,mz);
                double div=-((av.x()-bv.x())*nx+(av.z()-bv.z())*nz);
                if(div<=.05)continue;
                if(segments.size()>=MAX_SEGS)break;
                double invRate=1.0/(Math.max(.05,.5*div)*AGE_SCALE);
                double maxD=Math.min(WIN_HI,MAX_AGE/invRate);
                segments.add(new Segment(a.plate().id(),b.plate().id(),mx,mz,-nz,nx,
                        .5*4000.0,invRate,smoothstep(.05,.35,div),maxD*(maxD+120.0)));
            }
        }
        // A withheld motion could affect the order at the finite legacy cap.
        // If cap reached or could be reached, do not assume any age survives.
        boolean complete=unknown.isEmpty()||segments.size()+uncertainSegments<MAX_SEGS;
        return new Field(w.seed,frame.windowX(),frame.windowZ(),segments,sourceIds,unknown,complete);
    }
    private static double fastExpm1(double x){
        if(x>=.01||x<=-.01)return Math.exp(x)-1.0;
        return x*(1.0+x*(.5+x*(.16666666666666666+x*(.041666666666666664+x*.008333333333333333))));
    }
    private static double fastLog1p(double x){return x>=.01?Math.log(1.0+x):Math.log1p(x);}
}

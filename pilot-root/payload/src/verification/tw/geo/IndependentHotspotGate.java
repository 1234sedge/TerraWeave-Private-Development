package tw.geo;
import java.nio.file.*;import java.util.*;
import static tw.geo.PlateGeometry.*;
/** Independent native station comparison; preserves old absent and invalid
 * suffix separately from actual unresolved authority. */
public class IndependentHotspotGate{
 static long checks,points,empty,present,truncated,head,shortChain;
 record Key(long gx,long gz){}
 static void ck(boolean b,String msg){checks++;if(!b)throw new AssertionError(msg);}
 static void bit(double x,double y,String msg){ck(Double.doubleToRawLongBits(x)==Double.doubleToRawLongBits(y),msg+" "+Double.toHexString(x)+" != "+Double.toHexString(y));}
 static double[] legacy(HotspotSource.Station s){
  if(s.status()==HotspotSource.Status.ABSENT)return new double[]{Double.NaN};
  ck(s.status()==HotspotSource.Status.RESOLVED,"native actual known source");
  var h=s.head();double[] a=new double[26];a[0]=s.x();a[1]=s.z();a[2]=s.amplitude();
  for(int j=0;j<6;j++){if(j<s.chain().size()){a[3+2*j]=s.chain().get(j).x();a[4+2*j]=s.chain().get(j).z();}else{a[3+2*j]=Double.NaN;a[4+2*j]=Double.NaN;}}
  a[15]=s.maxChainDistance();a[16]=s.amplitudeNorm();a[17]=s.headStrength();
  a[18]=h.x();a[19]=h.z();a[20]=h.ca();a[21]=h.sa();a[22]=h.major();a[23]=h.minor();a[24]=h.limit2();a[25]=s.chain().size();
  return a;
 }
 static Plate actualNearest(Scratch w,double x,double z){
  var at=warp(w.seed,x,z);long gx=(long)Math.floor(at.x()/4000),gz=(long)Math.floor(at.z()/4000);Fine best=null;double q=Double.MAX_VALUE;
  for(long iz=gz-2;iz<=gz+2;iz++)for(long ix=gx-2;ix<=gx+2;ix++){Fine f=w.fine(ix,iz);double dx=at.x()-f.x(),dz=at.z()-f.z(),d=dx*dx+dz*dz;if(d<q){q=d;best=f;}}
  return best.plate();
 }
 static void unknownTest(HotspotSource.Station original){
  Scratch w=new Scratch(original.seed());var base=actualNearest(w,original.x(),original.z());
  w.motions.put(base,new PlateMotion.Record(base,false,false,Double.NaN,Double.NaN,Double.NaN));
  var bad=HotspotSource.station(w,original.gx(),original.gz());
  ck(bad.status()==HotspotSource.Status.UNRESOLVED_MOTION&&bad.chain().isEmpty()&&bad.head()==null,"unknown not actual truncated prefix");
  bit(bad.x(),original.x(),"unknown identified station x");bit(bad.z(),original.z(),"unknown identified station z");bit(bad.amplitude(),original.amplitude(),"unknown amplitude");
  w.motions.remove(base);ck(HotspotSource.station(w,original.gx(),original.gz()).equals(original),"synthetic recovery exact");
 }
 public static void main(String[] args)throws Exception{
  for(String file:args){
   var rows=Files.readAllLines(Path.of(file));long seed=Long.parseLong(rows.getFirst().split("\\t")[0]);
   Scratch w=new Scratch(seed);var anchor=influenceFrame(w,-18027*2.,-13824*2.);var snapshot=w.pairFineSnapshot;
   var reverse=new LinkedHashMap<Key,HotspotSource.Station>();HotspotSource.Station witness=null;
   for(String line:rows){String[] t=line.split("\\t");Key key=new Key(Long.parseLong(t[1]),Long.parseLong(t[2]));var s=HotspotSource.station(w,key.gx,key.gz);
    ck(s.seed()==seed&&s.gx()==key.gx&&s.gz()==key.gz,"source lineage");
    ck(w.windowX==anchor.windowX()&&w.windowZ==anchor.windowZ()&&w.pairFineSnapshot==snapshot,"nested source must not replace pair window");
    double[] v=legacy(s);ck(v.length==Integer.parseInt(t[3])&&t.length==4+v.length,"old record complete");
    for(int i=0;i<v.length;i++)bit(v[i],Double.parseDouble(t[4+i]),"native "+key+" field "+i);
    if(v.length==1){empty++;ck(s.chain().isEmpty()&&s.head()==null,"absent not invented chain");}
    else{present++;if(v[25]<6)truncated++;if(v[25]<3)shortChain++;if(v[24]>0)head++;if(witness==null)witness=s;
     try{s.chain().clear();throw new AssertionError("mutable source chain");}catch(UnsupportedOperationException ex){checks++;}
    }
    ck(reverse.put(key,s)==null,"fixed unique key");points++;
   }
   var keys=new ArrayList<>(reverse.keySet());Collections.reverse(keys);
   for(Key key:keys)ck(HotspotSource.station(w,key.gx,key.gz).equals(reverse.get(key)),"reverse old owner exact");
   ck(w.pairFineSnapshot==snapshot,"reverse nested pair source retained");
   if(witness!=null){unknownTest(witness);ck(HotspotSource.station(new Scratch(seed),witness.gx(),witness.gz()).equals(witness),"fresh owner exact");}
  }
  ck(points>=255&&empty>0&&present>0&&truncated>0&&head>0,"actual controls present");
  System.out.printf(Locale.ROOT,"PASS native independent station points=%d absent=%d present=%d truncated=%d shortChain=%d head=%d checks=%d%n",points,empty,present,truncated,shortChain,head,checks);
 }
}

package tw.geo;
import java.util.*;
import java.lang.reflect.*;
import tw.core.WorldKey;
import static tw.geo.PlateGeometry.*;
/** Independent from window constructor: exhaustive legacy 5x5 station
 * oracle, actual immutable geometry and closed-cell relevance. */
public final class WindowEnvelopeGate{
 static int checks,windows,fullPresent,outerPresent,farPresent,nearInside,nearOutside;
 static void ck(boolean b,String m){if(!b)throw new AssertionError(m);checks++;}
 static double bd(double p,double a,double b){return p<a?a-p:p>b?p-b:0.0;}
 static double dist2(HotspotSource.Station h,double x0,double x1,double z0,double z1){double x=bd(h.x(),x0,x1),z=bd(h.z(),z0,z1);return x*x+z*z;}
 @SuppressWarnings("unchecked")
 static List<HotspotSource.Station> active(HotspotSource.Window win,boolean reachable)throws Exception{
  Method m=win.getClass().getDeclaredMethod(reachable?"reachableActive":"allActive");m.setAccessible(true);
  return ((Optional<List<HotspotSource.Station>>)m.invoke(win)).orElseThrow();
 }
 static void gate(long seed,long gx0,long gz0,boolean reachable)throws Exception{
  var base=new Scratch(seed);var candidate=new Scratch(seed);
  double x0=gx0*HotspotSource.GRID,x1=x0+HotspotSource.GRID,z0=gz0*HotspotSource.GRID,z1=z0+HotspotSource.GRID;
  var heads=new ArrayList<HotspotSource.Station>();var ice=new ArrayList<HotspotSource.Station>();var expected=new ArrayList<HotspotSource.Station>();
  for(long gz=gz0-2;gz<=gz0+2;gz++)for(long gx=gx0-2;gx<=gx0+2;gx++){
   var h=HotspotSource.station(base,gx,gz);
   if(h.status()==HotspotSource.Status.ABSENT)continue;
   ck(h.status()==HotspotSource.Status.RESOLVED,"actual old station");
   fullPresent++;boolean outer=Math.abs(gx-gx0)==2||Math.abs(gz-gz0)==2;
   double d2=dist2(h,x0,x1,z0,z1),d=Math.sqrt(d2);
   if(outer){outerPresent++;ck(d>=12100,"actual old outer conservative minimum");}
   if(d>10400)farPresent++;
   if(d>=9900&&d<=10400)nearInside++;
   if(d>10400&&d<=10900)nearOutside++;
   boolean retain=!outer&&(!reachable||d2<=10400.0*10400.0);
   if(retain)expected.add(h);
   var p=h.head();double dx=bd(p.x(),x0,x1),dz=bd(p.z(),z0,z1);
   if(p.limit2()>0&&dx*dx+dz*dz<p.limit2()){heads.add(h);ck(retain,"proven head needed never excluded");}
   double r=1.82*lerp(420,680,.35+.65*h.amplitudeNorm());
   if(d2<r*r){ice.add(h);ck(retain,"proven ice needed never excluded");}
   ck(h.maxChainDistance()<=7815.001,"actual model upper chain bound");
  }
  var win=HotspotSource.window(candidate,gx0,gz0,true);
  ck(win.heads().equals(heads)&&win.ice().equals(ice)&&win.unknown().isEmpty(),"full 25 exact contributing LIP/ice lists");
  ck(active(win,reachable).equals(expected),"all retained real station descriptions and row-major order");
  ck(active(win,reachable).size()<=9,"actual candidate capacity");
  ck(HotspotSource.window(candidate,gx0,gz0,false)==win,"same mother all consumed");
  ck(HotspotSource.window(candidate,gx0,gz0,true)==win,"same mother reuse");
  var next=HotspotSource.window(candidate,gx0+1,gz0,true);ck(next!=win,"new independent window");
  ck(HotspotSource.window(candidate,gx0,gz0,true).equals(win),"A-B-A same immutable data");
  windows++;
 }
 static void unknown()throws Exception{
  boolean near=false,far=false;
  for(long seed:new long[]{6542668978087074185L,42,-6139345139156314073L}){
   for(long gz=-2;gz<=2;gz++)for(long gx=-2;gx<=2;gx++){
    var f=new Scratch(seed);var st=HotspotSource.station(f,gx,gz);
    if(st.status()!=HotspotSource.Status.RESOLVED)continue;
    var plate=hardAt(f,st.x(),st.z()).winner().plate();
    f.motions.put(plate,new PlateMotion.Record(plate,false,false,Double.NaN,Double.NaN,Double.NaN));
    var bad=HotspotSource.station(f,gx,gz);ck(bad.status()==HotspotSource.Status.UNRESOLVED_MOTION,"actual origin synthetic missing motion");
    if(!near){
     ck(OceanLip.evaluate(f,st.x(),st.z(),0,PairCrust.OceanSupport.ZERO).isEmpty(),"required origin still withheld");
     ck(f.hotspotWindow==null,"required unknown not retained");near=true;
    }
    if(!far&&(Math.abs(gx)==2||Math.abs(gz)==2)){
     var win=HotspotSource.window(f,0,0,true);
     ck(win.unknown().stream().noneMatch(h->h.gx()==st.gx()&&h.gz()==st.gz()),"unreachable unknown excluded");
     if(win.unknown().isEmpty()){ck(f.hotspotWindow==win,"unreachable only unknown does not poison cache");far=true;}
    }
    f.motions.remove(plate);
    ck(HotspotSource.station(f,gx,gz).equals(st),"actual original station recovers");
   }
  }
  ck(near&&far,"actual synthetic near and only-far unknown controls");
 }
 public static void main(String[] args)throws Exception{
  boolean reachable=args[0].equals("reachable");
  long[][] keys={{0,0},{-1,0},{0,-1},{-3,-2},{3,2},{-17,19},{19,-17},{5454,5454},{-5455,-5455},{5454,-5455},{-5455,5454},{1,1},{-1,-1},{28,-17},{-28,17}};
  for(long seed:new long[]{6542668978087074185L,42,-6139345139156314073L})for(long[] k:keys)gate(seed,k[0],k[1],reachable);
  unknown();
  ck(windows==45&&fullPresent>0&&outerPresent>0&&farPresent>0,"actual fixed many windows");
  System.out.printf("PASS window envelope windows=%d actualPresent=%d outerPresent=%d farPresent=%d nearInside=%d nearOutside=%d checks=%d reachable=%s%n",windows,fullPresent,outerPresent,farPresent,nearInside,nearOutside,checks,reachable);
 }
}

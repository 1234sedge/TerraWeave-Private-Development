package tw.geo;
import java.nio.file.*;import java.util.*;import java.security.MessageDigest;
import tw.core.WorldKey;import static tw.geo.PlateGeometry.*;
public class VolcanicSourcesGate{
 static int checks;static void ck(boolean b,String m){if(!b)throw new AssertionError(m);checks++;}
 static double d(String[] t,int i){return Double.parseDouble(t[i]);}
 static void bit(double a,double b,String m){ck(Double.doubleToRawLongBits(a)==Double.doubleToRawLongBits(b),m+" "+Double.toHexString(a)+" != "+Double.toHexString(b));}
 public static void main(String[] args)throws Exception{
  var f=Path.of(args[0]);ck(HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(Files.readAllBytes(f))).equals("2e8dd952d602889267e2ff1f1ed5d8a9104c6941f2064dd765ba52e6a70046ee"),"native SHA");
  var owners=new HashMap<Long,Scratch>();var centerOwners=new HashMap<Long,Scratch>();
  int arc=0,arcLand=0,arcOcean=0,rift=0,empty=0,ch=0;int[] cal=new int[4];
  record Key(long seed,long gx,long gz){}
  var chainCache=new HashMap<Key,HotspotSource.Station>();var aExpected=new ArrayList<VolcanicSources.ArcStation>();var aWorld=new ArrayList<WorldKey>();
  for(var line:Files.readAllLines(f)){
   var t=line.split("\t",-1);if(!t[0].equals("ARC_SITE")&&!t[0].equals("CHAIN")&&!t[0].equals("CHAIN_EMPTY"))continue;
   long seed=Long.parseLong(t[1]),gx=Long.parseLong(t[2]),gz=Long.parseLong(t[3]);var k=new WorldKey("09-volc-source",seed,"overworld","reference");
   var w=owners.computeIfAbsent(seed,Scratch::new);var nested=centerOwners.computeIfAbsent(seed,Scratch::new);
   if(t[0].equals("ARC_SITE")){
    var a=VolcanicSources.arcStation(k,gx,gz,nested);arc++;
    bit(a.xModel(),d(t,5),"arc x");bit(a.zModel(),d(t,6),"arc z");bit(a.prob(),d(t,7),"arc prob");
    boolean accepted=t.length==32; ck(a.status()==(accepted?VolcanicSources.Status.RESOLVED:VolcanicSources.Status.ABSENT),"arc actual status "+t[4]);
    if(t.length>10){
     var s=a.source().orElseThrow();double[] vs={s.eModel(),s.kind(),s.sideModel(),s.crust(),s.convergence(),s.slabAge(),s.accrW(),s.accrShift(),s.backArcW(),s.platAndes()};
     for(int j=0;j<vs.length;j++)bit(vs[j],d(t,8+j),"arc source "+j+" "+seed+" "+gx+","+gz);
    }else ck(t[4].equals("HASH_ABSENT")?a.source().isEmpty():a.source().orElseThrow().far(),"actual early absence");
    if(accepted){
     var v=a.descriptor().orElseThrow();double[] vs={v.xModel(),v.zModel(),v.radiusModel(),v.peakY(),v.age(),v.ocean()?1:0,(int)v.key(),v.kind(),v.calderaType(),0,(int)(v.key()>>>32)};
     for(int j=0;j<vs.length;j++)bit(vs[j],d(t,21+j),"arc descriptor "+j);
     if(v.kind()==3)rift++;else if(v.ocean())arcOcean++;else arcLand++;
    }
    aExpected.add(a);aWorld.add(k);
   }else{
    var key=new Key(seed,gx,gz);var h=chainCache.computeIfAbsent(key,kk->HotspotSource.station(w,gx,gz));
    if(t[0].equals("CHAIN_EMPTY")){ck(h.status()==HotspotSource.Status.ABSENT,"actual empty");empty++;continue;}
    ch++;int j=Integer.parseInt(t[4]);var c=h.chain().get(j);
    bit(c.x(),d(t,5),"center x");bit(c.z(),d(t,6),"center z");
    var g=VolcanicSources.centerGeo(k,c.x(),c.z(),nested).orElseThrow();bit(g.crust(),d(t,7),"center crust");bit(g.core(),d(t,8),"center core");bit(g.latitudePrecip(),d(t,9),"pure zonal precip");
    var v=VolcanicSources.hotspotDescriptor(h,VolcanicSources.hotspotKey(seed,gx,gz),j,g);
    bit(v.radiusModel(),d(t,10),"chain radius");bit(v.peakY(),d(t,11),"chain peak");ck(v.calderaType()==Integer.parseInt(t[12]),"actual caldera");
    if(v.calderaType()>=0)cal[v.calderaType()]++;
   }
  }
  for(int i=aExpected.size()-1;i>=0;i--){var a=aExpected.get(i);var k=aWorld.get(i);ck(VolcanicSources.arcStation(k,a.gx(),a.gz(),centerOwners.get(k.seed())).equals(a),"arc reverse");}
  ck(arc==144&&arcLand==4&&arcOcean==1&&rift==2&&ch==147&&empty==14,"coverage");
  System.out.println("PASS arc="+arc+" land="+arcLand+" ocean="+arcOcean+" rift="+rift+" chains="+ch+" empty="+empty+" caldera="+Arrays.toString(cal)+" checks="+checks);
 }
}

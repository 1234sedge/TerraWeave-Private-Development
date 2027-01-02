package tw.geo;
import java.nio.file.*;import java.util.*;import static tw.geo.PlateGeometry.*;import static tw.geo.TectonicContext.*;import tw.core.WorldKey;
public class NovelLateGate{
 static int checks,points,lipPositive,m2Positive,icePositive,coPositive,neither;
 static void ck(boolean b,String msg){checks++;if(!b)throw new AssertionError(msg);}
 static void bit(double a,double b,String msg){ck(Double.doubleToRawLongBits(a)==Double.doubleToRawLongBits(b),msg+" "+Double.toHexString(a)+" != "+Double.toHexString(b));}
 static double d(String[] t,int j){return Double.parseDouble(t[j]);}
 static Plate nearest(Scratch w,double x,double z){var at=warp(w.seed,x,z);long gx=(long)Math.floor(at.x()/4000),gz=(long)Math.floor(at.z()/4000);Fine best=null;double q=Double.MAX_VALUE;
  for(long iz=gz-2;iz<=gz+2;iz++)for(long ix=gx-2;ix<=gx+2;ix++){Fine f=w.fine(ix,iz);double dx=at.x()-f.x(),dz=at.z()-f.z(),dd=dx*dx+dz*dz;if(dd<q){q=dd;best=f;}}return best.plate();}
 static void ownership(){
  long seed=42;Scratch w=new Scratch(seed);Point p=new Point(15360,-9216);WorldKey key=new WorldKey("late-owner",seed,"overworld","reference");
  var pair=PairCrust.sample(key,p,modelCoordinate(p.worldX()),modelCoordinate(p.worldZ()),w);ck(w.hotspotWindow==null,"pair old API lazy");
  var late=LateCrust.sample(key,p,modelCoordinate(p.worldX()),modelCoordinate(p.worldZ()),w);ck(late.values().orElseThrow().oceanLipRawProxy()>0,"known actual LIP");
  var first=w.hotspotWindow;ck(first!=null&&first.unknown().isEmpty()&&first.heads().size()<=25&&first.ice().size()<=25,"known lazy window");
  ck(HotspotSource.window(w,first.gx(),first.gz())==first,"same window reuse");
  var second=HotspotSource.window(w,first.gx()+1,first.gz());ck(second!=first&&w.hotspotWindow==second,"next window owner");
  var third=HotspotSource.window(w,first.gx(),first.gz());ck(third!=first&&third.equals(first),"A-B-A immutable source");
  Scratch other=new Scratch(seed);ck(HotspotSource.window(other,first.gx(),first.gz()).equals(first)&&other.hotspotWindow!=first,"fresh owner independent");
  ck(OceanLip.evaluate(new Scratch(seed),0.,0.,1.,PairCrust.OceanSupport.ZERO).orElseThrow().equals(OceanLip.Result.ZERO),"closed gate zero");
  var s=first.heads().getFirst();Scratch bad=new Scratch(seed);var source=nearest(bad,s.x(),s.z());
  bad.motions.put(source,new PlateMotion.Record(source,false,false,Double.NaN,Double.NaN,Double.NaN));
  ck(OceanLip.evaluate(bad,s.x(),s.z(),0.,PairCrust.OceanSupport.ZERO).isEmpty(),"relevant unknown withheld");
  ck(bad.hotspotWindow==null,"unknown window not cached");
  bad.motions.remove(source);ck(OceanLip.evaluate(bad,s.x(),s.z(),0.,PairCrust.OceanSupport.ZERO).isPresent(),"synthetic recovery known");
  ck(bad.hotspotWindow!=null,"known cached");
  var blocked=LateCrust.passiveMicro(seed,0,0,.8,0,PairCrust.OceanSupport.ZERO,.55);ck(blocked.equals(LateCrust.Micro.ZERO),"M2 lip weight blocks independently from raw dc");
 }
 public static void main(String[] args)throws Exception{
  var source=Files.readAllLines(Path.of(args[0]));long active=0;TectonicContext c=null;TectonicContext.Session session=null;
  var coords=new ArrayList<Point>();var expected=new ArrayList<LateCrust.Sample>();
  try{
   for(String line:source){String[] t=line.split("\\t");long seed=Long.parseLong(t[1]);if(c==null||seed!=active){if(c!=null){session.close();ck(c.lateCrustAll(coords.reversed()).reversed().equals(expected),"reverse fresh batch");}active=seed;c=new TectonicContext(new WorldKey("novel",seed,"overworld","reference"));session=c.openSession();coords.clear();expected.clear();}
    Point p=new Point(d(t,2),d(t,3));var s=session.lateCrust(p);ck(s.world().equals(c.world())&&s.position().equals(p)&&s.sourceStage().equals(LateCrust.STAGE),"lineage");
    ck(s.status()==LateCrust.Status.RESOLVED,"actual known");var v=s.values().orElseThrow();var pair=s.pair();var support=s.oceanSupport().orElseThrow();
    bit(pair.correctedCrustProxy().orElseThrow(),d(t,9),"early");bit(pair.rawCorrectionProxy().orElseThrow(),d(t,20),"raw pair");bit(pair.background().values().orElseThrow().submergedMicroProxy(),d(t,11),"micro source");
    bit(support.ridge(),d(t,12),"ridge");bit(support.trench(),d(t,13),"trench");bit(support.backArcW(),d(t,15),"backArc");
    bit(support.axisC(),d(t,17),"axisC");bit(support.axisS(),d(t,18),"axisS");bit(support.axisN(),d(t,19),"axisN");
    bit(v.oceanLipRawProxy(),d(t,31),"lip raw");bit(v.oceanLipWeight(),d(t,33),"lip weight");bit(v.ridgeCoupledLipWeight(),d(t,37),"ridge lip");
    bit(v.passiveMicroRawProxy(),d(t,40),"m2 raw");bit(v.passiveMicroShelfWeight(),d(t,43),"m2 shelf");bit(v.passiveMicroSpineWeight(),d(t,48),"m2 spine");
    bit(v.combinedRawProxy(),d(t,49),"combined raw");bit(v.crustProxy(),d(t,10),"legacy late");
    if(v.oceanLipRawProxy()>0)lipPositive++;if(v.passiveMicroRawProxy()>0)m2Positive++;if(v.ridgeCoupledLipWeight()>0)icePositive++;
    if(v.oceanLipRawProxy()>0&&v.passiveMicroRawProxy()>0)coPositive++;if(v.combinedRawProxy()==0)neither++;
    if(points%8==0)ck(session.pairCrust(p).equals(pair),"old pair output identical");
    coords.add(p);expected.add(s);points++;
   }
   ck(c.lateCrustAll(coords.reversed()).reversed().equals(expected),"last reverse fresh batch");ownership();
  }finally{if(session!=null)session.close();}
  System.out.printf(Locale.ROOT,"PASS novel late points=%d LIPpositive=%d M2positive=%d ridgeCoupled=%d coexist=%d neither=%d checks=%d%n",points,lipPositive,m2Positive,icePositive,coPositive,neither,checks);
 }
}

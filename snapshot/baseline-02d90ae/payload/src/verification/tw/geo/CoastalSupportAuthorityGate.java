package tw.geo;

import java.security.MessageDigest;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.IntToDoubleFunction;
import tw.core.WorldKey;
import static tw.geo.ChunkSupportBudget.*;

/** Independent V2 numerical law and accumulation order. Intentionally does
 * NOT call the new authority when computing expected values. */
public final class CoastalSupportAuthorityGate {
 static int checks,heights,contextPatterns,physicalCases;
 static final K P=new K(0,0);
 static final MessageDigest MD;
 static{try{MD=MessageDigest.getInstance("SHA-256");}catch(Exception e){throw new ExceptionInInitializerError(e);}}
 static void ck(boolean b,String message){if(!b)throw new AssertionError(message);checks++;}
 static void bit(double got,double original,String label){
  ck(Double.doubleToRawLongBits(got)==Double.doubleToRawLongBits(original),label+" != "+Double.toHexString(original)+" vs "+Double.toHexString(got));
  hash(got);
 }
 static void hash(double v){long bits=Double.doubleToRawLongBits(v);for(int i=56;i>=0;i-=8) MD.update((byte)(bits>>>i));}
 static double oldLand(double h){double t=(h-60.0)/6.0;t=t<0?0:(t>1?1:t);return t*t*(3-2*t);}
 static double oldElevation(double h){return Math.max(0,h-63);}
 static double oldDepth(double h){return Math.max(0,63-h);}
 static PlanetaryBlend.Triple oldGaussian(double[] h){
  double sl=0,se=0,sd=0,sw=0;
  for(int dz=-2;dz<=2;dz++)for(int dx=-2;dx<=2;dx++){
   int r2=dx*dx+dz*dz;if(r2>5)continue;
   double v=h[(dz+2)*5+dx+2],w=Math.exp((double)(-r2)/1.875);
   sl+=w*oldLand(v);se+=w*oldElevation(v);sd+=w*oldDepth(v);sw+=w;
  }
  return new PlanetaryBlend.Triple(sl/sw,se/sw,sd/sw);
 }
 static PlanetaryBlend.Triple gaussianActual(double[] h){
  var n=new AtomicInteger();
  var v=gaussian(P,0,q->{n.incrementAndGet();return OptionalDouble.of(h[(q.dz()+2)*5+q.dx()+2]);}).orElseThrow();
  ck(n.get()==21,"real old 21-node support stencil");
  var e=new ParentSupport(.5,v); // Also exercises the real physical-domain admission.
  ck(e.planetary()==v,"legal gaussian accepted without clipping");
  var old=oldGaussian(h);
  bit(v.land(),old.land(),"gaussian land");
  bit(v.elevation(),old.elevation(),"gaussian elevation");
  bit(v.depth(),old.depth(),"gaussian depth");
  return v;
 }
 static double local(double[] h){
  var n=new AtomicInteger();
  var g=new BudgetA2Consumer((x,z)->{
   ck(x==0||x==1,"local x");ck(z==0||z==1,"local z");
   ck(x+2*z==n.getAndIncrement(),"exact local quadrant visit order");
   return OptionalDouble.of(h[x+2*z]);
  }).landFrac512(0,0).orElseThrow();
  ck(n.get()==4,"real local 4-cell lattice");
  bit(g,.25*(oldLand(h[0])+oldLand(h[1])+oldLand(h[2])+oldLand(h[3])),"local land fraction");
  return g;
 }
 static void sample(double h){
  bit(BudgetA2Consumer.land(h),oldLand(h),"scalar smoothstep");
  var local=local(new double[]{h,h,h,h});
  var p=new double[25];Arrays.fill(p,h);
  var smooth=gaussianActual(p);
  ck(new ParentSupport(local,smooth).planetary()==smooth,"both scales accepted");
  heights++;
 }
 static boolean legacyPhysical(PlanetaryBlend.Triple v){
  double l=v.land(),e=v.elevation(),d=v.depth(),E=381,D=119;
  double epsE=64*Math.ulp(E),epsD=64*Math.ulp(D);
  return e<=E+epsE&&d<=D+epsD
    &&e<=E*l+2*epsE&&d<=D*(1-l)+2*epsD
    &&e+2*epsE>=4*l-2&&d+2*epsD>=2-4*l;
 }
 static void testPhysicalBound(PlanetaryBlend.Triple v){
  boolean accepted;
  try{accepted=new ParentSupport(.5,v).planetary()==v;}catch(IllegalArgumentException e){accepted=false;}
  ck(accepted==legacyPhysical(v),"matches independently fixed domain predicate "+v);
  MD.update((byte)(accepted?1:0));physicalCases++;
 }
 static double[] beside(double lo,double mid,double hi){
  return new double[]{0,Math.max(0,Math.nextDown(lo)),Math.max(0,lo),Math.max(0,Math.nextUp(lo)),
       Math.max(0,Math.nextDown(mid)),Math.max(0,mid),Math.max(0,Math.nextUp(mid)),
       Math.max(0,Math.nextDown(hi)),Math.max(0,hi),Math.max(0,Math.nextUp(hi)),500};
 }
 public static void main(String[]args){
  double[] boundaries={-56,60,63,66,444};
  for(double h=-56;h<=444;h+=.25)sample(h);
  for(double h:boundaries){
   // All three transition boundaries plus representable neighbors; only
   // physically admitted macro heights occur in support inputs.
   double down=h,up=h;
   for(int i=0;i<7;i++){
    if(down>=-56)sample(down);
    if(up<=444)sample(up);
    down=Math.nextDown(down);up=Math.nextUp(up);
   }
  }
  sample(0.0);sample(-0.0);sample(Double.MIN_VALUE);sample(-Double.MIN_VALUE);
  var middle=new double[25];
  for(int i=0;i<25;i++)middle[i]=new double[]{Math.nextDown(60.0),60,Math.nextUp(60.0),Math.nextDown(63.0),63,Math.nextUp(63.0),Math.nextDown(66.0),66,Math.nextUp(66.0)}[i%9];
  var planetary=gaussianActual(middle);
  var land=local(new double[]{72,72,72,72});ck(land==1.0&&planetary.land()<1.0,"local full land, wider coastal support not full land");contextPatterns++;
  var sea=local(new double[]{40,40,40,40});ck(sea==0.0&&planetary.land()>0.0,"local full sea, wider coastal support not full sea");contextPatterns++;
  ck(new ParentSupport(land,planetary).landFrac()==1.0&&new ParentSupport(sea,planetary).landFrac()==0.0,"different legitimate supports must not be forced equal");
  var mix=new double[]{Math.nextDown(60.0),Math.nextUp(63.0),Math.nextDown(66.0),Math.nextUp(66.0)};
  bit(local(mix),.25*(oldLand(mix[0])+oldLand(mix[1])+oldLand(mix[2])+oldLand(mix[3])),"mixed coast local order");contextPatterns++;
  for(int absent=0;absent<4;absent++){
   final int m=absent;
   ck(new BudgetA2Consumer((x,z)->x+2*z==m?OptionalDouble.empty():OptionalDouble.of(63)).landFrac512(0,0).isEmpty(),"unknown local source cannot become zero");
   contextPatterns++;
  }
  double ep=64*Math.ulp(381.0),dp=64*Math.ulp(119.0);
  for(double l:new double[]{0,Math.nextUp(0.0),.125,Math.nextDown(.5),.5,Math.nextUp(.5),.75,Math.nextDown(1.0),1}){
   var es=beside(4*l-2-2*ep,381*l+2*ep,381+ep);
   var ds=beside(2-4*l-2*dp,119*(1-l)+2*dp,119+dp);
   for(double e:es)for(double d:ds)testPhysicalBound(new PlanetaryBlend.Triple(l,e,d));
  }
  System.out.printf("COASTAL_SUPPORT_GATE checks=%d heights=%d contexts=%d physical=%d digest=%s; literal V2 oracle; zero geographic rule changes%n",
      checks,heights,contextPatterns,physicalCases,HexFormat.of().formatHex(MD.digest()));
 }
}

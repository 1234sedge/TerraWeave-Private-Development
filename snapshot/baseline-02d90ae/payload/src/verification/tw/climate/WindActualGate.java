package tw.climate;
import java.nio.file.*;
import java.util.*;
import tw.core.*;
import static tw.climate.SeasonalWind.*;
public final class WindActualGate {
 static int checks;
 static void ck(boolean b,String s){checks++;if(!b)throw new AssertionError(s);}
 static void bit(double a,double b,String s){ck(Double.doubleToRawLongBits(a)==Double.doubleToRawLongBits(b),s+" "+Double.toHexString(a)+" "+Double.toHexString(b));}
 static void reject(Runnable r){try{r.run();throw new AssertionError("invalid accepted");}catch(IllegalArgumentException e){checks++;}}
 record Parent(WorldKey world,int x,int z,int season,double g,double pole,double[] expected,List<Receipt> rs){}
 static void compare(Directions d,double[] exp){
  double[] a={d.surfaceUpwindX(),d.surfaceUpwindZ(),d.surfaceDownwindX(),d.surfaceDownwindZ(),d.upperUpwindX(),d.upperUpwindZ()};
  for(int i=0;i<6;i++)bit(a[i],exp[i],"wind "+i);
 }
 public static void main(String[]args)throws Exception{
  var ps=new ArrayList<Parent>();var rs=new ArrayList<Receipt>();int outside=0,upperBlend=0,upperCopy=0;
  for(String line:Files.readAllLines(Path.of(args[0]))){
   var t=line.split("\t");long seed=Long.parseLong(t[1]);var w=new WorldKey("fixture-"+seed,seed,"overworld","B2-old-receipt");int x=Integer.parseInt(t[2]),z=Integer.parseInt(t[3]),season=Integer.parseInt(t[4]);
   if(t[0].equals("RECEIPT")){
    ck(Integer.parseInt(t[5])==rs.size(),"ordinal");int rx=Integer.parseInt(t[7]),rz=Integer.parseInt(t[8]);rs.add(new Receipt(new Request(w,Role.valueOf(t[6]),rx,rz),Double.parseDouble(t[9])));
    if(Math.abs(rx*512.0+256)>60000000||Math.abs(rz*512.0+256)>60000000)outside++;
   }else{
    ck(t[0].equals("PARENT")&&rs.size()==9,"parent receipt count");
    double[] e=new double[6];for(int i=0;i<6;i++)e[i]=Double.parseDouble(t[i+7]);
    ps.add(new Parent(w,x,z,season,Double.parseDouble(t[5]),Double.parseDouble(t[6]),e,List.copyOf(rs)));rs.clear();
   }
  }
  ck(ps.size()==72&&rs.isEmpty(),"72 seasons");
  for(var p:ps){
   var lat=ZonalForcing.backgroundAtModelZ(p.world.seed(),p.z*512.0+256.0);
   bit(lat.geographicLatitudeFraction(),p.g,"actual latitude");bit(lat.polewardSign(),p.pole,"actual pole sign");
   double hi=(p.g-.52)/.24;hi=hi<0?0:hi>1?1:hi;hi=hi*hi*(3-2*hi);if(hi<=1e-6)upperCopy++;else upperBlend++;
   int[] cursor={0};
   compare(evaluate(p.world,p.x,p.z,p.season,r->{int i=cursor[0]++;ck(i<9,"receipt bounds");var v=p.rs.get(i);ck(r.equals(v.request()),"absolute role/order/owner");return Optional.of(v);}).orElseThrow(),p.expected);
   ck(cursor[0]==9,"exact requests");
   for(int absent=0;absent<9;absent++){int m=absent;int[] j={0};ck(evaluate(p.world,p.x,p.z,p.season,r->{int k=j[0]++;return k==m?Optional.empty():Optional.of(p.rs.get(k));}).isEmpty(),"unknown");ck(j[0]==m+1,"stop missing");}
   reject(()->evaluate(p.world,p.x,p.z,p.season,r->Optional.of(new Receipt(new Request(new WorldKey("other",p.world.seed(),p.world.dimension(),p.world.rules()),r.role(),r.x(),r.z()),0))));
   reject(()->evaluate(p.world,p.x,p.z,p.season,r->Optional.of(new Receipt(new Request(p.world,r.role(),r.x()+1,r.z()),0))));
   reject(()->evaluate(p.world,p.x,p.z,p.season,r->Optional.of(new Receipt(new Request(p.world,r.role()==Role.LAND?Role.ROSSBY:Role.LAND,r.x(),r.z()),0))));
  }
  Collections.reverse(ps);for(var p:ps){Map<Request,Receipt> map=new HashMap<>();for(var r:p.rs)ck(map.put(r.request(),r)==null,"unique role");compare(evaluate(p.world,p.x,p.z,p.season,r->Optional.ofNullable(map.get(r))).orElseThrow(),p.expected);}
  var w=ps.get(0).world;
  reject(()->evaluate(w,117188,0,1,r->{throw new AssertionError("outside requested");}));
  reject(()->evaluate(w,0,0,0,r->{throw new AssertionError("bad season");}));
  reject(()->evaluate(w,0,0,Integer.MIN_VALUE,r->{throw new AssertionError("bad season");}));
  reject(()->new Receipt(new Request(w,Role.LAND,0,0),1.1));
  reject(()->new Receipt(new Request(w,Role.ROSSBY,0,0),Double.NaN));
  reject(()->new Receipt(new Request(w,Role.ROSSBY,0,0),.126));
  ck(upperCopy>0&&upperBlend>0,"actual branches");
  System.out.printf("PASS pressure wind exact 36 parents 72 seasons 648 receipts outside=%d upperCopy=%d upperBlend=%d checks=%d%n",outside,upperCopy,upperBlend,checks);
 }
}

package tw.climate;
import java.nio.file.*;
import java.util.*;
import tw.core.*;
import static tw.climate.RossbyBackground.*;
public class RossbyActualGate {
 static int checks;
 static void ck(boolean b,String s){checks++;if(!b)throw new AssertionError(s);}
 static void bit(double a,double b,String s){ck(Double.doubleToRawLongBits(a)==Double.doubleToRawLongBits(b),s+" "+Double.toHexString(a)+" "+Double.toHexString(b));}
 static void reject(Runnable r){try{r.run();throw new AssertionError("accepted bad input");}catch(IllegalArgumentException e){checks++;}}
 record Parent(WorldKey w,int x,int z,double g,double wb,double target,List<Receipt> rs){}
 public static void main(String[]args)throws Exception{
  var parents=new ArrayList<Parent>();var ls=new ArrayList<Receipt>();int maxX=0,maxZ=0,out=0,early=0,thermal=0,oro=0,pos=0,neg=0,zero=0;
  for(String line:Files.readAllLines(Path.of(args[0]))){
   String[] t=line.split("\t");long seed=Long.parseLong(t[1]);var w=new WorldKey("fixture-"+seed,seed,"overworld","B1-old-receipt");int px=Integer.parseInt(t[2]),pz=Integer.parseInt(t[3]);
   if(t[0].equals("RECEIPT")){
    ck(Integer.parseInt(t[4])==ls.size(),"ordinal");
    int x=Integer.parseInt(t[6]),z=Integer.parseInt(t[7]);ls.add(new Receipt(new Request(w,Role.valueOf(t[5]),x,z),Double.parseDouble(t[8])));
    int mx=x*512+256,mz=z*512+256;if(Math.abs(mx)>60000000||Math.abs(mz)>60000000)out++;
    maxX=Math.max(maxX,Math.abs(mx)-60000000);maxZ=Math.max(maxZ,Math.abs(mz)-60000000);
   }else{
    ck(t[0].equals("PARENT"),"tag");ck(Integer.parseInt(t[8])==ls.size(),"receipt count");
    parents.add(new Parent(w,px,pz,Double.parseDouble(t[5]),Double.parseDouble(t[6]),Double.parseDouble(t[7]),List.copyOf(ls)));ls.clear();
   }
  }
  ck(ls.isEmpty()&&parents.size()==36,"36 fixture");
  int total=0;for(Parent p:parents){
   int n=p.rs.size();total+=n;bit(ZonalForcing.backgroundAtModelZ(p.w.seed(),p.z*512.0+256.0).geographicLatitudeFraction(),p.g,"actual lat");
   ck(n==(p.g<=.12?0:p.wb>1e-4?55:25),"actual consumption branch");
   if(n==0)early++;else if(n==25)thermal++;else oro++;
   if(p.target>0)pos++;else if(p.target<0)neg++;else zero++;
   int[] i={0};var result=evaluate(p.w,p.x,p.z,r->{ck(i[0]<n,"too many requests");var v=p.rs.get(i[0]++);ck(r.equals(v.request()),"absolute role/order/world");return Optional.of(v);});
   ck(i[0]==n,"exact receipt requests");bit(result.orElseThrow(),p.target,"direct native target");
   if(n>0){
    for(int missing=0;missing<n;missing++){int m=missing;int[] j={0};ck(evaluate(p.w,p.x,p.z,r->{int k=j[0]++;return k==m?Optional.empty():Optional.of(p.rs.get(k));}).isEmpty(),"missing is unknown "+missing);ck(j[0]==m+1,"stop missing");}
    reject(()->evaluate(p.w,p.x,p.z,r->Optional.of(new Receipt(new Request(new WorldKey("other",p.w.seed(),p.w.dimension(),p.w.rules()),r.role(),r.x(),r.z()),0))));
    reject(()->evaluate(p.w,p.x,p.z,r->Optional.of(new Receipt(new Request(p.w,r.role(),r.x()+1,r.z()),0))));
    reject(()->evaluate(p.w,p.x,p.z,r->Optional.of(new Receipt(new Request(p.w,r.role()==Role.LAND?Role.ELEV:Role.LAND,r.x(),r.z()),0))));
   }
  }
  Collections.reverse(parents);for(Parent p:parents){Map<Request,Receipt> m=new HashMap<>();for(Receipt r:p.rs)ck(m.put(r.request(),r)==null,"unique role receipt");bit(evaluate(p.w,p.x,p.z,r->Optional.ofNullable(m.get(r))).orElseThrow(),p.target,"reverse");}
  var w=parents.get(0).w;
  reject(()->evaluate(w,117188,0,r->{throw new AssertionError("invalid request");}));
  reject(()->evaluate(w,0,-117189,r->{throw new AssertionError("invalid request");}));
  reject(()->new Receipt(new Request(w,Role.LAND,0,0),1.01));
  reject(()->new Receipt(new Request(w,Role.ELEV,0,0),Double.NaN));
  reject(()->new Receipt(new Request(w,Role.ELEV,0,0),-1));
  ck(early>0&&thermal>0&&oro>0,"all three branches");
  System.out.printf("PASS Rossby exact 36 parents %d receipts early=%d thermal=%d oro=%d positive=%d negative=%d zero=%d exteriorVisits=%d maxPlanetaryCenterOutsideX=%d Z=%d checks=%d%n",total,early,thermal,oro,pos,neg,zero,out,maxX,maxZ,checks);
 }
}

package tw.geo;

import java.util.*;
import java.util.function.IntToDoubleFunction;
import tw.core.WorldKey;
import static tw.geo.ChunkSupportBudget.*;

public final class PlanetaryReceiptPhysicalDomainGate {
 static final WorldKey WORLD=new WorldKey("planetary-physical",6542668978087074185L,"overworld","A2c+B1+B2");
 static final Chunk CH=new Chunk(-18000,-13824);
 static final String STAGE="A2c-geographic-support";
 static int checks,violations;
 static void ck(boolean b,String m){if(!b)throw new AssertionError(m);checks++;}
 static PlanetaryBlend.Triple gaussianActual(K p,int c,IntToDoubleFunction sample){
  var visits=new int[]{0};
  var v=gaussian(p,c,q->OptionalDouble.of(sample.applyAsDouble(visits[0]++))).orElseThrow();
  ck(visits[0]==21,"original actual 21-leaf gaussian");
  return v;
 }
 static ParentSupport blendActual(K p,IntToDoubleFunction raw){
  var arr=new ArrayList<PlanetaryBlend.Triple>();
  for(int c=0;c<4;c++){int offset=c*21;arr.add(gaussianActual(p,c,i->raw.applyAsDouble(offset+i)));}
  return parent(WORLD,p,OptionalDouble.of(.5),c->Optional.of(arr.get(c))).orElseThrow();
 }
 static void rejected(Receipt real,String name,PlanetaryBlend.Triple triple){
  var p=real.parents().keySet().iterator().next();var old=real.parents().get(p);var parents=new HashMap<>(real.parents());
  try{
   var invalid=new ParentSupport(old.landFrac(),triple);parents.put(p,invalid);
   var bad=new NumericReceiptFixture(WORLD,STAGE,CH,real.cells(),parents);
   violations++;
   var rows=bad.columns();int refs=0;
   for(var r:rows)for(var x:r.parents())if(x.planetary().equals(triple))refs++;
   System.out.printf("invalid %s ACCEPTED rows=%d invalidTripleRefs=%d %s%n",name,rows.size(),refs,triple);
  }catch(IllegalArgumentException e){checks++;System.out.println("invalid "+name+" REJECTED "+e.getMessage());}
 }
 public static void main(String[] args){
  Receipt real;
  try(var p=new Producer(WORLD,List.of(CH))){real=p.build(CH).orElseThrow();}
  ck(BudgetExperiment114.consume(WORLD,CH,real).size()==256,"actual current receipt");
  double low=-56,high=444,E=381,D=119;
  double maxElevation=Double.NEGATIVE_INFINITY,maxDepth=Double.NEGATIVE_INFINITY,maxJointE=0,maxJointD=0;
  var key=new K(0,0);
  var top=gaussianActual(key,0,i->high);var bottom=gaussianActual(key,0,i->low);
  System.out.printf("actual all-high gaussian: %s, elevationBoundULP=%s%n",top,(top.elevation()-E)/Math.ulp(E));
  System.out.printf("actual all-low gaussian:  %s, depthBoundULP=%s%n",bottom,(bottom.depth()-D)/Math.ulp(D));
  ck(top.elevation()>E-8*Math.ulp(E)&&top.elevation()<=E+8*Math.ulp(E),"actual all-high near cap");
  ck(bottom.depth()>D-8*Math.ulp(D)&&bottom.depth()<=D+8*Math.ulp(D),"actual all-low near cap");
  // Actual old gaussian and bilinear, all four public lattice parities.
  var rnd=new SplittableRandom(0xDEADBEEFL);
  for(int x=0;x<2;x++)for(int z=0;z<2;z++){
   K p=new K(x,z);
   for(int i=0;i<135;i++){
    double[] leaves=new double[84];
    for(int j=0;j<leaves.length;j++)leaves[j]= switch (i){
     case 0 -> high;case 1 -> low;case 2 -> 63.0;case 3 -> 60.0;
     case 4 -> 66.0;case 5 -> j%2==0?high:low;
     case 6 -> 63.0+(j%7-3)*0.5;
     case 7 -> Math.nextUp(63.0);case 8 -> Math.nextDown(63.0);
     case 9 -> Math.nextUp(60.0);case 10 -> Math.nextDown(66.0);
     case 11 -> j%2==0?Math.nextUp(63.0):Math.nextDown(63.0);
     default -> rnd.nextDouble(low,high);
    };
    var accepted=blendActual(p,j->leaves[j]);var v=accepted.planetary();checks++;
    maxElevation=Math.max(maxElevation,v.elevation());maxDepth=Math.max(maxDepth,v.depth());
    maxJointE=Math.max(maxJointE,v.elevation()-E*v.land());maxJointD=Math.max(maxJointD,v.depth()-D*(1-v.land()));
   }
  }
  System.out.printf("actual 540 blended patterns maxE=%s (%s ULP), maxD=%s (%s ULP), maxJointE=%s, maxJointD=%s%n",
    Double.toHexString(maxElevation),(maxElevation-E)/Math.ulp(E),Double.toHexString(maxDepth),(maxDepth-D)/Math.ulp(D),maxJointE,maxJointD);
  // Null or negative already rejected by older general Triple; these are
  // all finite nonnegative values accepted by that generic pure carrier.
  rejected(real,"elevation +MAX",new PlanetaryBlend.Triple(1,Double.MAX_VALUE,0));
  rejected(real,"depth +MAX",new PlanetaryBlend.Triple(0,0,Double.MAX_VALUE));
  rejected(real,"elevation clearly above 381",new PlanetaryBlend.Triple(1,E+256*Math.ulp(E),0));
  rejected(real,"depth clearly above 119",new PlanetaryBlend.Triple(0,0,D+256*Math.ulp(D)));
  rejected(real,"all sea with positive elevation",new PlanetaryBlend.Triple(0,100,0));
  rejected(real,"all land with positive ocean depth",new PlanetaryBlend.Triple(1,0,80));
  rejected(real,"half land with excess elevation",new PlanetaryBlend.Triple(.5,250,0));
  rejected(real,"half land with excess depth",new PlanetaryBlend.Triple(.5,0,100));
  rejected(real,"all land with zero elevation",new PlanetaryBlend.Triple(1,0,0));
  rejected(real,"all sea with zero depth",new PlanetaryBlend.Triple(0,0,0));
  // Caller-supplied same-key fields inside necessary physical relations are
  // not proven genuine by range/consistency checks.
  var local=real.parents().values().iterator().next().landFrac();
  ck(new ParentSupport(local,new PlanetaryBlend.Triple(.5,20,20)).planetary().land()==.5,"plausible fields remain permitted");
  System.out.printf("PLANETARY_PHYSICAL_GATE checks=%d violations=%d%n",checks,violations);
  if(violations>0)throw new AssertionError("accepted physically inconsistent planetary fields "+violations);
 }
}

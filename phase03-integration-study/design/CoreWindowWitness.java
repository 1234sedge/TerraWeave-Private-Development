import java.util.*;
import tw.core.WorldKey;
import tw.core.HillResearchRule;
import tw.geo.AirReferenceScope;
import tw.surface.InitialSurfaceH0;
import static tw.surface.SurfaceContract.*;
import tw.hydro.SurfaceDrainage.Grid;
import tw.experiment.H3AssumedRunoff;
import tw.experiment.E1AssumedSlopeTransport;

class CoreWindowWitness {
 public static void main(String...args){
  for(Class<?> c:List.of(WorldKey.class,HillResearchRule.class,AirReferenceScope.class,H3AssumedRunoff.class,E1AssumedSlopeTransport.class)){
   var url=c.getProtectionDomain().getCodeSource().getLocation();
   if(!url.equals(WorldKey.class.getProtectionDomain().getCodeSource().getLocation()))throw new AssertionError("classpath shadow "+c);
   System.out.println("CLASS_SINGLE_ROOT "+c.getName()+" "+url);
  }
  for(long seed:new long[]{6542668978087074185L,42L}){
   var g=seed==42?new Grid(-9308,-6128,25,25,1):new Grid(20860,-9604,9,9,1);
   var old=new WorldKey("09-public-macro-map",seed,"overworld","reference");var candidate=HillResearchRule.candidateWorld(old);
   var cols=new ArrayList<Column>();for(int i=0;i<g.size();i++)cols.add(g.column(i));
   var s=new ArrayList<AirReferenceScope>();
   for(var w:List.of(old,candidate)){
    var p=new VerticalProfile(w,"S1a-test-overworld-v1",-64,320,63);
    var mapping=new InitialSurfaceH0.Mapping(p,0,160,64,304);
    var h=AirReferenceScope.sample(mapping,cols);s.add(h);
   }
   int changed=0,minChanged=0,maxChanged=0;double minDelta=0,maxDelta=0,oldMin=1e9,oldMax=-1e9,newMin=1e9,newMax=-1e9;
   for(var c:cols){
    var a=s.get(0).sampleAt(c);var b=s.get(1).sampleAt(c);
    if(a.water().state()!=WaterState.UNKNOWN||b.water().state()!=WaterState.UNKNOWN||a.water().waterHeadY().isPresent()||b.water().waterHeadY().isPresent())throw new AssertionError("water fabricated");
    if(!a.bed().revision().profile().world().equals(old)||!b.bed().revision().profile().world().equals(candidate)||a.bed().revision().equals(b.bed().revision()))throw new AssertionError("world mixed");
    double y=a.bed().solidTopY().orElseThrow(),z=b.bed().solidTopY().orElseThrow();
    oldMin=Math.min(oldMin,y);oldMax=Math.max(oldMax,y);newMin=Math.min(newMin,z);newMax=Math.max(newMax,z);
    if(Double.doubleToRawLongBits(y)!=Double.doubleToRawLongBits(z))changed++;
    if(z<y)minChanged++;if(z>y)maxChanged++;
    minDelta=Math.min(minDelta,z-y);maxDelta=Math.max(maxDelta,z-y);
    // Binding identical actual bed and source is already offered by both modules.
   }
   var a=s.get(0);var b=s.get(1);
   int rejects=0;
   for(var h:s){
     var r=H3AssumedRunoff.bind(h,h.revision(),g);var e=E1AssumedSlopeTransport.bind(h,h.revision(),g);
     for(int i=0;i<cols.size();i++){
      var c=cols.get(i);if(r.geometry().node(c).bed()!=h.sampleAt(c).bed()||e.source().get(i)!=h.sampleAt(c))throw new AssertionError("nonshared H0");
     }
   }
   try{H3AssumedRunoff.bind(a,b.revision(),g);throw new AssertionError("cross rule accepted");}catch(IllegalArgumentException x){rejects++;}
   try{E1AssumedSlopeTransport.bind(a,b.revision(),g);throw new AssertionError("cross rule accepted");}catch(IllegalArgumentException x){rejects++;}
   System.out.printf(Locale.ROOT,"ACTUAL seed=%d grid=%s oldMin=%.17g oldMax=%.17g newMin=%.17g newMax=%.17g changed=%d lowered=%d raised=%d minDelta=%.17g maxDelta=%.17g sameScopeH3E1=%d rejects=%d water=UNKNOWN%n",seed,g,oldMin,oldMax,newMin,newMax,changed,minChanged,maxChanged,minDelta,maxDelta,2*cols.size(),rejects);
  }
 }
}

package tw.geo;
import tw.core.*;
import tw.surface.*;
import static tw.surface.SurfaceContract.*;
import static tw.geo.PlateGeometry.Scratch;
import static tw.geo.TectonicContext.Point;
import static tw.geo.VolcanicSources.*;
import java.nio.file.*;
import java.security.MessageDigest;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.*;

public class B2bIndependent {
 static final long GOLD=6542668978087074185L;
 static final String RULE="tw-style-b2b:15a03b0977671cabc6e2a11d5c872c0d6fb53473367c3f5807243548ad274e7c";
 static int count,invalid,coreCases,coreCentres,coreCentreChanges,oldCrossRejected,climateCount,climateChanges,haloCount,haloChanges,haloGuardChanges;
 static int h0Count,h0Changes,geometryChanges,centerChanges,fullChanges,gridChanges,volcCount,volcChanges;
 static double maxError, maxCoreError, maxGuardError;
 static String h(double v){return Double.toHexString(v);}
 static void ck(boolean v){if(!v)throw new AssertionError("failed independent check "+count);count++;}
 static void eq(double a,double b){if(Double.doubleToRawLongBits(a)!=Double.doubleToRawLongBits(b))throw new AssertionError("bits "+h(a)+" != "+h(b));count++;}
 static void close(double a,double b){double d=Math.abs(a-b);if(!(d<=1e-10))throw new AssertionError("numeric "+h(a)+" != "+h(b)+" error "+d);maxError=Math.max(maxError,d);count++;}
 static void bad(Runnable r){try{r.run();throw new AssertionError("accepted invalid");}catch(IllegalArgumentException ok){invalid++;}}
 static WorldKey old(long seed){return new WorldKey("09-public-macro-map",seed,"overworld","reference");}
 static WorldKey newer(long seed){return HillResearchRule.candidateWorld(old(seed));}
 static Point point(double x,double z){return new Point(x,z);}
 static double bell(double t){double u=1-t*t;return Math.abs(t)>=1?0:u*u;}
 static double smooth(double a,double b,double v){double t=Math.max(0,Math.min(1,(v-a)/(b-a)));return t*t*(3-2*t);}
 static double cap(double v){if(v>372){double d=v-372;return 372+72*d/Math.sqrt(72*72+d*d);}if(v< -36)return -36-20*StrictMath.tanh((-36-v)/20);return v;}
 static double[] compose(NonVolcanicMacro.Geometry g,long seed,double x,double z,double hs,double arc,double scale){
  // Independent scalar expression: preserve all old authoritative terms.
  double uplift=g.isoFull()+g.mountainDelta()+g.folds()+g.basinRange()+g.hillRelief()*scale-g.trench()-g.forearc()*g.forearcGate()+g.transform()-g.foreland()+hs+g.dome()+arc+g.oceanExtraRel()+g.landLipRel()+g.microM1Rel();
  double cg=bell((uplift+g.regionalDetail()-63)/30)*bell((g.coastCrust()-.55)/.42);
  double coast=cg*22*PlateGeometry.perlinFbmP(seed^0xC0A58L,x,z,1024,6,.78);
  return new double[]{uplift-g.base(),g.regionalDetail()+coast,cg,coast,uplift+g.regionalDetail()+coast,uplift-hs-arc+g.regionalDetail()+coast};
 }
 static void checkGeometry(NonVolcanicMacro.Geometry g,NonVolcanicMacro.Geometry n,double factor)throws Exception{
  for(var c:NonVolcanicMacro.Geometry.class.getRecordComponents()){
   double a=(double)c.getAccessor().invoke(g),b=(double)c.getAccessor().invoke(n);
   eq(c.getName().equals("hillRelief")?a*factor:a,b);
  }
 }
 static void checkCentre(MacroHeight.Sample a,MacroHeight.Sample b,double factor)throws Exception{
  var old=a.geometry().geometry().orElseThrow();var neu=b.geometry().geometry().orElseThrow();checkGeometry(old,neu,factor);
  var c=b.geometry().centerBase().orElseThrow();var p=a.position();double[] expected=compose(old,a.world().seed(),p.worldX()*2,p.worldZ()*2,0,0,factor);
  eq(c.base(),old.base());close(c.tect(),expected[0]);close(c.detail(),expected[1]);close(c.coastGate(),expected[2]);close(c.coastRelief(),expected[3]);close(c.uncappedY(),expected[4]);close(c.queryWithoutVisibleVolcanoY(),expected[5]);
 }
 static double gridOracle(TectonicContext.Session s,Point p,MacroGrid4.Mode mode){
  if(mode==MacroGrid4.Mode.ALIGNED_EXACT||mode==MacroGrid4.Mode.FRACTIONAL_EXACT||mode==MacroGrid4.Mode.VOLCANO_EXACT)return s.rawMacro(p).values().orElseThrow().macroY();
  double gx=Math.floor(p.worldX()/2),gz=Math.floor(p.worldZ()/2),tx=p.worldX()/2-gx,tz=p.worldZ()/2-gz;
  double a=s.rawMacro(point(2*gx,2*gz)).values().orElseThrow().macroY();
  if(mode==MacroGrid4.Mode.LINEAR_X){double b=s.rawMacro(point(2*gx+2,2*gz)).values().orElseThrow().macroY();return a+(b-a)*tx;}
  if(mode==MacroGrid4.Mode.LINEAR_Z){double c=s.rawMacro(point(2*gx,2*gz+2)).values().orElseThrow().macroY();return a+(c-a)*tz;}
  if(mode!=MacroGrid4.Mode.BILINEAR)throw new AssertionError("not resolved mode");
  double b=s.rawMacro(point(2*gx+2,2*gz)).values().orElseThrow().macroY(),c=s.rawMacro(point(2*gx,2*gz+2)).values().orElseThrow().macroY(),d=s.rawMacro(point(2*gx+2,2*gz+2)).values().orElseThrow().macroY();
  double lo=a+(b-a)*tx,hi=c+(d-c)*tx;return lo+(hi-lo)*tz;
 }
 static double h0(double h){if(h<=160)return h;double u=h-63,t0=97,w=64,q=112.0/252.0;if(u>=161)return 63+t0+32+q*(u-t0-32);double t=(u-t0)/w;return 63+t0+w*(t-(1-q)*t*t*t*(1-.5*t));}
 static void validH0(WorldKey w,Point p,MacroGrid4.Sample sample){
  var profile=new VerticalProfile(w,"S1a-test-overworld-v1",-64,320,63);var m=new InitialSurfaceH0.Mapping(profile,0,160,64,304);
  var col=new Column((int)p.worldX(),(int)p.worldZ());var prior=new MacroPrior(profile,col,sample);
  var result=InitialSurfaceH0.generate(m,m.revision(),col,prior);
  ck(result.prior().source()==sample&&result.bed().revision().profile().world().equals(w)&&result.water().state()==WaterState.UNKNOWN&&result.water().waterHeadY().isEmpty());
  ck(result.status()==InitialSurfaceH0.Status.RESOLVED_H0);close(result.bed().solidTopY().orElseThrow(),h0(sample.heightY().orElseThrow()));
 }
 static List<Descriptor> allDescriptors(WorldKey w,double x,double z){
  var result=new ArrayList<Descriptor>();var scratch=new Scratch(w.seed());
  long ax=(long)Math.floor(x/ARC_GRID),az=(long)Math.floor(z/ARC_GRID);
  double cx=(ax+.5)*ARC_GRID,cz=(az+.5)*ARC_GRID;
  long hx=(long)Math.floor(cx/HotspotSource.GRID),hz=(long)Math.floor(cz/HotspotSource.GRID);
  var win=HotspotSource.window(scratch,hx,hz,true);
  for(var station:win.reachableActive().orElseThrow())for(int j=0;j<Math.min(2,station.chain().size());j++){
   // Only actual nearby centres can make a core contribution, regardless of original prescreen.
   var c=station.chain().get(j);if(Math.hypot(x-c.x(),z-c.z())>2000)continue;
   result.add(hotspotDescriptor(w,station,j,scratch).orElseThrow());
  }
  for(long dz=az-1;dz<=az+1;dz++)for(long dx=ax-1;dx<=ax+1;dx++){
   var k=arcKey(w.seed(),dx,dz);if(k.prob()>=.60||Math.hypot(x-k.xModel(),z-k.zModel())>270)continue;
   var station=arcStation(w,dx,dz,scratch);
   station.descriptor().ifPresent(result::add);
  }
  return result;
 }
 static void coreOracle(MacroHeight.Sample sample,WorldKey w,WorldKey previous)throws Exception{
  var val=sample.values().orElseThrow();var p=sample.position();double x=p.worldX()*2,z=p.worldZ()*2;
  double sum=0,weight=0,prod=1;int active=0;var memo=new Scratch(w.seed());
  for(var d:allDescriptors(w,x,z)){
   if(d.age()>1.5||d.ocean()||d.kind()==2||d.peakY()<45)continue;
   double q=Math.hypot(x-d.xModel(),z-d.zModel())/d.radiusModel();if(q>=.72)continue;
   double u=(d.age()<=.5?1:.70)*smooth(.72,.14,q);if(u<=1e-5)continue;
   double g=VolcanicMemo.guarded(w,memo,d.xModel(),d.zModel()).orElseThrow();
   eq(g,VolcanicMemo.guarded(w,memo,d.xModel(),d.zModel()).orElseThrow());
   // Actual source from same-world center path; independently recomposed old geometry.
   var center=new TectonicContext(w).rawMacro(point(d.xModel()*.5,d.zModel()*.5));
   double centerV=center.geometry().centerBase().orElseThrow().uncappedY();
   eq(g,centerV);
   if(!w.equals(previous)){
    var oldC=new TectonicContext(previous).rawMacro(center.position());checkCentre(oldC,center,.75);
    if(Double.doubleToRawLongBits(g)!=Double.doubleToRawLongBits(oldC.geometry().centerBase().orElseThrow().uncappedY()))coreCentreChanges++;
   }
   coreCentres++;sum+=u*u*g;weight+=u*u;prod*=1-u;active++;
  }
  double diff=weight<=1e-12?0:sum/weight-val.queryWithoutVisibleVolcanoY();
  double expect=weight<=1e-12?0:(diff>=0?diff:-4*(-diff/(4-diff)))*(1-prod);
  close(expect,val.coreBaseDelta());maxCoreError=Math.max(maxCoreError,Math.abs(expect-val.coreBaseDelta()));
  if(active>0)coreCases++;
 }
 static String one(String[] t,TectonicContext.Session a,TectonicContext.Session b)throws Exception{
  long seed=Long.parseLong(t[1]);var p=point(Double.valueOf(t[2]),Double.valueOf(t[3]));var ao=a.rawMacro(p);var bo=b.rawMacro(p);
  ck(ao.world().equals(old(seed))&&bo.world().equals(newer(seed))&&ao.position().equals(bo.position()));
  ck(ao.status()==bo.status());var av=ao.values().orElseThrow();var bv=bo.values().orElseThrow();var g=ao.geometry().geometry().orElseThrow();
  checkCentre(ao,bo,.75);
  eq(av.hotspotRelief(),bv.hotspotRelief());eq(av.arcReliefRaw(),bv.arcReliefRaw());eq(av.arcRelief(),bv.arcRelief());
  var exp=compose(g,seed,p.worldX()*2,p.worldZ()*2,av.hotspotRelief(),av.arcRelief(),.75);
  close(bv.base(),g.base());close(bv.tect(),exp[0]+bv.coreBaseDelta());close(bv.detail(),exp[1]);close(bv.queryWithoutVisibleVolcanoY(),exp[5]);close(bv.uncappedY(),exp[4]+bv.coreBaseDelta());close(bv.macroY(),cap(exp[4]+bv.coreBaseDelta()));
  if(g.hillRelief()>0)geometryChanges++;
  if(ao.geometry().centerBase().orElseThrow().uncappedY()!=bo.geometry().centerBase().orElseThrow().uncappedY())centerChanges++;
  if(av.macroY()!=bv.macroY())fullChanges++;
  if(av.hotspotRelief()!=0||av.arcRelief()!=0){volcCount++;if(av.macroY()!=bv.macroY())volcChanges++;if(av.coreBaseDelta()!=0||bv.coreBaseDelta()!=0){coreOracle(ao,ao.world(),ao.world());coreOracle(bo,bo.world(),ao.world());}}
  var ag=a.macroHeight(p);var bg=b.macroHeight(p);ck(ag.mode()==bg.mode());eq(ag.heightY().orElseThrow(),gridOracle(a,p,ag.mode()));eq(bg.heightY().orElseThrow(),gridOracle(b,p,bg.mode()));
  if(ag.heightY().orElseThrow()!=bg.heightY().orElseThrow())gridChanges++;
  if(p.worldX()==(int)p.worldX()&&p.worldZ()==(int)p.worldZ()){
   validH0(ao.world(),p,ag);validH0(bo.world(),p,bg);h0Count++;if(h0(ag.heightY().orElseThrow())!=h0(bg.heightY().orElseThrow()))h0Changes++;
  }
  return String.join("\t",t[0],t[1],h(p.worldX()),h(p.worldZ()),h(g.hillRelief()),h(bo.geometry().geometry().orElseThrow().hillRelief()),h(ao.geometry().centerBase().orElseThrow().uncappedY()),h(bo.geometry().centerBase().orElseThrow().uncappedY()),h(av.macroY()),h(bv.macroY()),h(ag.heightY().orElseThrow()),h(bg.heightY().orElseThrow()),ag.mode().name(),h(av.coreBaseDelta()),h(bv.coreBaseDelta()));
 }
 static void identities()throws Exception{
  ck(HillResearchRule.RULES.equals(RULE));ck(HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(HillResearchRule.CANONICAL.getBytes(StandardCharsets.UTF_8))).equals(HillResearchRule.DIGEST));
  WorldKey a=old(GOLD),b=newer(GOLD);ck(!a.equals(b)&&a.seed()==b.seed()&&a.identity().equals(b.identity())&&a.dimension().equals(b.dimension()));eq(HillResearchRule.scaleFor(a),1);eq(HillResearchRule.scaleFor(b),.75);
  for(String rules:new String[]{"reference","future","actual old source","tw-style-b2a:example","TW-STYLE-B2B:other"})eq(HillResearchRule.scaleFor(new WorldKey(a.identity(),a.seed(),a.dimension(),rules)),1);
  for(String r:new String[]{"tw-style-b2b:","tw-style-b2b:abc",RULE+" ",RULE.toUpperCase(Locale.ROOT).replace("TW-STYLE-B2B:","tw-style-b2b:"),RULE+"\n",RULE.substring(0,RULE.length()-1)})bad(()->new WorldKey(a.identity(),a.seed(),a.dimension(),r));
  bad(()->HillResearchRule.candidateWorld(b));bad(()->HillResearchRule.candidateWorld(null));bad(()->HillResearchRule.scaleFor(null));bad(()->HillResearchRule.candidateWorld(new WorldKey(a.identity(),a.seed(),a.dimension(),"future")));
  var p=point(8192,-11264);var ctxA=new TectonicContext(a);var ctxB=new TectonicContext(b);var ma=ctxA.macroHeight(p);var mb=ctxB.macroHeight(p);
  var pa=new VerticalProfile(a,"S1a-test-overworld-v1",-64,320,63);var pb=new VerticalProfile(b,"S1a-test-overworld-v1",-64,320,63);var col=new Column(8192,-11264);
  var mapA=new InitialSurfaceH0.Mapping(pa,0,160,64,304);var mapB=new InitialSurfaceH0.Mapping(pb,0,160,64,304);ck(!mapA.revision().equals(mapB.revision()));
  bad(()->new MacroPrior(pa,col,mb));bad(()->new MacroPrior(pb,col,ma));bad(()->InitialSurfaceH0.generate(mapB,mapB.revision(),col,new MacroPrior(pa,col,ma)));bad(()->InitialSurfaceH0.generate(mapB,mapA.revision(),col,new MacroPrior(pb,col,mb)));
  var scratch=new Scratch(GOLD);double x=p.worldX()*2,z=p.worldZ()*2;
  MacroGrid4.sample(a,p,x,z,scratch);bad(()->MacroGrid4.sample(b,p,x,z,scratch));bad(()->MacroGrid4.climateNode(b,0,0,256,scratch));
  var rev=new Scratch(GOLD);MacroGrid4.sample(b,p,x,z,rev);bad(()->MacroGrid4.sample(a,p,x,z,rev));bad(()->MacroGrid4.planetaryNode(a,0,0,0,0,0,rev));
  var memo=new Scratch(GOLD);double oldGuard=VolcanicMemo.guarded(a,memo,x,z).orElseThrow(),newGuard=VolcanicMemo.guarded(b,memo,x,z).orElseThrow();ck(oldGuard!=newGuard);eq(oldGuard,VolcanicMemo.guarded(a,memo,x,z).orElseThrow());eq(newGuard,VolcanicMemo.guarded(b,memo,x,z).orElseThrow());ck(memo.volcanicMemo.world.equals(b));
 }
 static void climate(long seed){
  var a=old(seed);var b=newer(seed);var as=new ClimateTerrainSupport(a);var bs=new ClimateTerrainSupport(b);
  double tx=seed==GOLD?8192:-23040,tz=seed==GOLD?-11264:-10752;
  for(int stride:new int[]{256,1024}){
   int ix=(int)Math.floor(tx*2/stride),iz=(int)Math.floor(tz*2/stride);
   for(int dx=-1;dx<=1;dx++)for(int dz=-1;dz<=1;dz++){
    int x=ix+dx,z=iz+dz;double mx=(x+.5)*stride,mz=(z+.5)*stride;var p=point(mx*.5,mz*.5);
    double vOld=MacroGrid4.climateNode(a,x,z,stride,as.scratch).orElseThrow(),vNew=MacroGrid4.climateNode(b,x,z,stride,bs.scratch).orElseThrow();
    eq(vOld,new TectonicContext(a).rawMacro(p).values().orElseThrow().macroY());eq(vNew,new TectonicContext(b).rawMacro(p).values().orElseThrow().macroY());
    eq(vNew,MacroGrid4.climateNode(b,x,z,stride,bs.scratch).orElseThrow());
    climateCount++;if(vOld!=vNew)climateChanges++;
   }
  }
 }
 static void halo(Path file)throws Exception{
  var sa=new HashMap<Long,Scratch>();var sb=new HashMap<Long,Scratch>();
  for(String ln:Files.readAllLines(file).subList(1,Files.readAllLines(file).size())){
   String[] t=ln.split("\t");long seed=Long.parseLong(t[0]);int ox=Integer.parseInt(t[1]),oz=Integer.parseInt(t[2]),c=Integer.parseInt(t[3]),dx=Integer.parseInt(t[4]),dz=Integer.parseInt(t[5]);
   double x=Double.valueOf(t[6]),z=Double.valueOf(t[7]);var a=old(seed);var b=newer(seed);
   var oldScratch=sa.computeIfAbsent(seed,Scratch::new);var newScratch=sb.computeIfAbsent(seed,Scratch::new);
   double ao=MacroGrid4.planetaryNode(a,ox,oz,c,dx,dz,oldScratch).orElseThrow(),bo=MacroGrid4.planetaryNode(b,ox,oz,c,dx,dz,newScratch).orElseThrow();
   double ag=NonVolcanicMacro.guardedCenterModel(a,x,z,new Scratch(seed)).orElseThrow(),bg=NonVolcanicMacro.guardedCenterModel(b,x,z,new Scratch(seed)).orElseThrow();
   eq(ao,Double.valueOf(t[8]));eq(ag,Double.valueOf(t[9]));
   eq(bo,MacroGrid4.planetaryNode(b,ox,oz,c,dx,dz,new Scratch(seed)).orElseThrow());
   eq(bg,VolcanicMemo.guarded(b,new Scratch(seed),x,z).orElseThrow());
   // In the observed nonvolcanic no-extra-core subset the old cap matches guard; require exact new equality when guard actually changes.
   if(ag!=bg){haloGuardChanges++;if(ao==cap(ag))eq(bo,cap(bg));}
   haloCount++;if(ao!=bo)haloChanges++;
  }
 }
 public static void main(String[] arg)throws Exception{
  identities();var lines=new ArrayList<>(Files.readAllLines(Path.of(arg[1])));lines.removeFirst();
  var out=new String[lines.size()];var as=new HashMap<Long,TectonicContext.Session>();var bs=new HashMap<Long,TectonicContext.Session>();
  var order=new ArrayList<Integer>();for(int i=0;i<lines.size();i++)order.add(i);if(arg[0].equals("reverse"))Collections.reverse(order);
  try{for(int i:order){var t=lines.get(i).split("\t");long s=Long.parseLong(t[1]);var a=as.computeIfAbsent(s,k->new TectonicContext(old(k)).openSession());var b=bs.computeIfAbsent(s,k->new TectonicContext(newer(k)).openSession());out[i]=one(t,a,b);}}finally{as.values().forEach(TectonicContext.Session::close);bs.values().forEach(TectonicContext.Session::close);}
  climate(GOLD);climate(42);halo(Path.of(arg[2]));
  // Concurrent unchanged same coordinates in distinct actual worlds. Compare exact new/old output.
  try(var pool=Executors.newFixedThreadPool(4)){var tasks=new ArrayList<Callable<Boolean>>();for(int i=0;i<lines.size();i+=23){final String row=out[i];final String[] t=lines.get(i).split("\t");tasks.add(()->{long seed=Long.parseLong(t[1]);var p=point(Double.valueOf(t[2]),Double.valueOf(t[3]));var ao=new TectonicContext(old(seed)).macroHeight(p);var bo=new TectonicContext(newer(seed)).macroHeight(p);String[] q=row.split("\t");return h(ao.heightY().orElseThrow()).equals(q[10])&&h(bo.heightY().orElseThrow()).equals(q[11]);});}for(var f:pool.invokeAll(tasks))ck(f.get());}
  System.out.println("tag\tseed\tx\tz\toldHill\tnewHill\toldCenter\tnewCenter\toldRaw\tnewRaw\toldGrid\tnewGrid\tmode\toldCore\tnewCore");
  for(String row:out)System.out.println(row);
  System.out.printf("PASS points=%d checks=%d invalid=%d hill=%d center=%d full=%d grid=%d h0=%d/%d visible=%d/%d coreCases=%d coreCentres=%d coreCentreChanges=%d climate=%d/%d halo=%d/%d haloGuardChanges=%d maxErr=%s maxCoreErr=%s%n",out.length,count,invalid,geometryChanges,centerChanges,fullChanges,gridChanges,h0Changes,h0Count,volcChanges,volcCount,coreCases,coreCentres,coreCentreChanges,climateChanges,climateCount,haloChanges,haloCount,haloGuardChanges,h(maxError),h(maxCoreError));
 }
}

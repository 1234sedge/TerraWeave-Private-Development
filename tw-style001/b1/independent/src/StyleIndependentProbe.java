import tw.style.experiment.StyleConfigExperiment;
import tw.core.WorldKey;
import tw.geo.TectonicContext;
import tw.surface.InitialSurfaceH0;
import java.util.*;
import java.util.concurrent.*;
import java.lang.reflect.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import static tw.surface.SurfaceContract.*;
import static tw.style.experiment.StyleConfigExperiment.*;

public final class StyleIndependentProbe {
 static final long GOLD=6542668978087074185L;
 static final String L="test:legacy_h0",D="test:diagnostic_h0",A="test:alternate_h0";
 static int checks,cases;static void ck(boolean b,String m){checks++;if(!b)throw new AssertionError(m);}
 static String base(String p){return "STYLE/1\nmode=MIXED_INSPIRED\nprimary="+p+"@1\n";}
 static String i(String s,String n){return "inspiration="+s+"@1:"+n+"\n";}
 static String i(String s,int n){return i(s,Integer.toString(n));}
 static boolean bits(double a,double b){return Double.doubleToRawLongBits(a)==Double.doubleToRawLongBits(b);}
 static String hx(double d){return Double.toHexString(d);}
 static String sha(String x)throws Exception{return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(x.getBytes(StandardCharsets.UTF_8)));}
 static void bad(String label,Runnable f){try{f.run();}catch(IllegalArgumentException e){cases++;checks++;System.out.println("REJECT\t"+label+"\t"+e.getClass().getSimpleName());return;}throw new AssertionError("accepted "+label);}
 static int upper(String name){return switch(name){case L->304;case D->280;case A->292;default->throw new AssertionError(name);};}
 static String definition(String name)throws Exception{return sha("id="+name+"\nrevision=1\nidentity=0x1.4p7\nwidth=0x1.0p6\nupper="+hx(upper(name))+"\n");}
 // From contract, not candidate serializer. BigDecimal-independent exact rational arithmetic on small integers.
 static double expectedUpper(String p,Map<String,Integer> opt){
  long total=opt.values().stream().mapToLong(x->x).sum(),top=0;for(var e:opt.entrySet())top+=(long)e.getValue()*(upper(e.getKey())-upper(p));
  long scale=Math.max(1000,total)*2;return (upper(p)*scale+top)/(double)scale;
 }
 static String expectedCanon(String p,Map<String,Integer> opt)throws Exception{
  StringBuilder b=new StringBuilder("STYLE/1\nmode=MIXED_INSPIRED\nnamespace=TEST_ONLY\nalgorithm=b1-constant-test-eligibility-half-budget-v1\n");
  b.append("primary=").append(p).append("@1:").append(definition(p)).append('\n');
  for(var e:new TreeMap<>(opt).entrySet())if(e.getValue()!=0)b.append("inspiration=").append(e.getKey()).append("@1:").append(e.getValue()).append(':').append(definition(e.getKey())).append('\n');
  b.append("effective.identity=0x1.4p7\neffective.width=0x1.0p6\neffective.upper=").append(hx(expectedUpper(p,opt))).append("\nmapping.version=s1b1-c1-sea-anchored-h0-v1\nmacro.version=fluxdetail-macro-grid4-v1\ndatum=-64,320,63\nepoch=0\n");
  return b.toString();
 }
 static Effective positive(String id,String p,Map<String,Integer> opt,String request)throws Exception{
  var x=resolveTest(request);String c=expectedCanon(p,opt);double u=expectedUpper(p,opt);
  ck(x.canonical().equals(c),id+" independent canonical");ck(x.digest().equals(sha(c)),id+" independent SHA256");
  ck(x.rules().equals("style-b1-test-v1@"+sha(c)),id+" rules to config digest");
  ck(bits(x.mappingParams().identityThroughMacroY(),160)&&bits(x.mappingParams().transitionWidthY(),64)&&bits(x.mappingParams().upperCandidateY(),u),id+" independently computed parameters");
  var map=x.mapping(legacyProfile(GOLD));
  ck(bits(map.upperCandidateY(),u)&&map.revision().profile().world().rules().equals(x.rules()),id+" rule->real mapping");
  ck(map.revision().producerVersion().endsWith("|upper="+hx(u)),id+" actual mapping revision");
  System.out.println("CONFIG\t"+id+"\t"+x.digest()+"\tupper="+hx(u));cases++;return x;
 }
 static void config()throws Exception{
  var old=positive("only_legacy",L,Map.of(),base(L));var direct=positive("only_diagnostic",D,Map.of(),base(D));
  ck(!old.digest().equals(direct.digest()),"distinct nonalias primary hash");
  var zero=positive("zero",L,Map.of(D,0,A,0),base(L)+i(D,0)+i(A,0));
  ck(zero.digest().equals(old.digest())&&zero.canonical().equals(old.canonical()),"zero normalize empty");
  var first=positive("blend_order_1",L,Map.of(A,333,D,777),base(L)+i(A,333)+i(D,777));
  var second=positive("blend_order_2",L,Map.of(D,777,A,333),base(L)+i(D,777)+i(A,333));
  ck(first.digest().equals(second.digest()),"list order canonical");
  var half=positive("one_full",L,Map.of(D,1000),base(L)+i(D,1000));ck(bits(half.mappingParams().upperCandidateY(),292),"half-budget bound");
  var tiny=positive("one_permille",L,Map.of(D,1),base(L)+i(D,1));
  ck(!tiny.digest().equals(old.digest())&&tiny.mappingParams().upperCandidateY()<304,"one permille effect");
  var sameEffective=positive("same_upper_alt",A,Map.of(),base(A));
  ck(bits(sameEffective.mappingParams().upperCandidateY(),half.mappingParams().upperCandidateY())&&!sameEffective.digest().equals(half.digest()),"distinct valid definitions even same numerical output");
  ck(catalog().size()==17&&catalog().stream().allMatch(c->c.availability()==Availability.PLAN),"only 17 planned");
  ck(catalog().stream().map(CatalogEntry::id).distinct().count()==17,"unique PLAN ID");
  for(var c:catalog()){
   bad("plan_product:"+c.id(),()->resolveProduct(base(c.id())));
   bad("plan_test:"+c.id(),()->resolveTest(base(c.id())));
   bad("plan_zero:"+c.id(),()->resolveTest(base(L)+i(c.id(),0)));
  }
  for(String s:List.of(L,D,A,"test:absent","terraweave:unknown")){
   bad("product:"+s,()->resolveProduct(base(s)));
  }
  try{catalog().clear();throw new AssertionError("catalog mutable");}catch(UnsupportedOperationException ok){checks++;cases++;}
  for(String n:List.of("-0","-1","+1","01","0000","0.0","1e3","100%","NaN","Infinity","1001","99999999999999999999","１２"," ")){
   bad("permille:"+n,()->resolveTest(base(L)+i(D,n)));
  }
  for(String v:List.of("0","01","-1","+1","1.0","9999999999","2")){
   bad("revision:"+v,()->resolveTest(base(L).replace("@1","@"+v)));
  }
  var invalid=List.of(
    "",base(L).stripTrailing(),base(L)+"\n",base(L).replace("\n","\r\n"),"\ufeff"+base(L),
    base(L).replace("STYLE/1","STYLE/2"),base(L).replace("MIXED_INSPIRED","mixed-inspired"),base(L).replace("mode=","schema="),
    base(L)+base(L),base(L)+"unknown=1\n",base(L)+i(D,1)+i(D,0),base(L)+i(L,0),
    base(L)+i(L,1000),base(L)+"inspiration="+D+"@2:0\n",base(L)+i(D,0)+i(D,0),
    base(L)+i("test:unknown",0),base(L)+"inspiration="+D+"@1\n",base(L)+"inspiration="+D+"@1:1:2\n",
    base(L).replace("test:","test:/"),base(L).replace(L,"TEST:legacy_h0"),base(L).replace(L,"test:legacy_h0 "),base(L).replace("primary"," primary"),
    base(L)+i("test:leg\u0000acy",0),base(L)+i("test:leg\tacy",0),base(L)+i("test:"+"a".repeat(80),1),base(L)+i(D,1).repeat(30),base(L)+" ".repeat(4100)+"\n"
  );
  int n=0;for(String x:invalid){String label="bad_format_"+(n++);bad(label,()->resolveTest(x));}
  bad("null",()->resolveTest(null));bad("null_product",()->resolveProduct(null));
  for(var cls:List.of(Effective.class,LegacyProof.class))ck(Arrays.stream(cls.getDeclaredConstructors()).allMatch(x->Modifier.isPrivate(x.getModifiers())),"nonforgeable authority "+cls);
 }
 static double oracle(double h,double upper){
  if(h<=160)return h;
  double q=(upper-192)/252;
  if(h<=224){double z=(h-160)/64;return 160+64*(z-(1-q)*z*z*z*(1-z/2));}
  return 192+q*(h-192);
 }
 static List<Column> window(int x,int z){var c=new ArrayList<Column>();for(int dz=0;dz<9;dz++)for(int dx=0;dx<9;dx++)c.add(new Column(x+dx,z+dz));return c;}
 static Map<Column,InitialSurfaceH0.Sample> actual(InitialSurfaceH0.Mapping map,List<Column> c){
  var a=samplePriors(map.revision().profile(),c);var out=new HashMap<Column,InitialSurfaceH0.Sample>();
  for(int k=0;k<c.size();k++)out.put(c.get(k),InitialSurfaceH0.generate(map,map.revision(),c.get(k),a.get(k)));return out;
 }
 static String desc(InitialSurfaceH0.Sample s){return hx(s.prior().macroY().orElseThrow())+"\t"+hx(s.bed().solidTopY().orElseThrow())+"\t"+s.status()+"\t"+s.water().state();}
 static void scope(long seed,String tag,List<Column> pos,boolean reverse)throws Exception{
  var oldP=legacyProfile(seed);var old=legacyMapping(oldP);
  var defaultTest=resolveTest(base(L));var parsedLegacy=defaultTest.diagnosticMapping(oldP);var parsedBound=defaultTest.mapping(oldP);
  var e=resolveTest(base(D));var same=e.diagnosticMapping(oldP);var mapped=e.mapping(oldP);var testP=e.bindProfile(oldP);
  ck(testP.world().seed()==seed&&testP.world().identity().equals(oldP.world().identity())&&testP.world().dimension().equals(oldP.world().dimension())&&testP.world().rules().equals(e.rules())&&!testP.equals(oldP),"new rules only no seed corruption");
  ck(same.revision().profile().equals(oldP)&&!same.revision().equals(old.revision())&&mapped.revision().profile().equals(testP)&&!mapped.revision().equals(old.revision()),"candidate legacy mapping distinction");
  var request=new ArrayList<Column>(pos);if(reverse)Collections.reverse(request);
  var before=actual(old,request);var newBound=actual(mapped,request);var sameOwner=actual(same,request);var defaultMapped=actual(parsedLegacy,request);var defaultBound=actual(parsedBound,request);
  int changed=0,low=0;
  for(Column c:pos){
   var a=before.get(c);var b=newBound.get(c);var s=sameOwner.get(c);var d0=defaultMapped.get(c);var d1=defaultBound.get(c);
   ck(desc(a).equals(desc(d0))&&desc(a).equals(desc(d1))&&d0.bed().revision().equals(old.revision())&&!d1.bed().revision().equals(old.revision()),"parsed default actual numeric legacy exact with explicit separate bound owner");
   double raw=a.prior().macroY().orElseThrow(),aa=a.bed().solidTopY().orElseThrow(),bb=b.bed().solidTopY().orElseThrow();
   ck(bits(raw,b.prior().macroY().orElseThrow())&&bits(raw,s.prior().macroY().orElseThrow())&&bits(bb,s.bed().solidTopY().orElseThrow()),"same numeric actual prior despite identity");
   ck(!a.prior().source().world().equals(b.prior().source().world())&&a.prior().source().world().seed()==b.prior().source().world().seed(),"actual owner separate");
   ck(Math.abs(aa-oracle(raw,304))<=4*Math.ulp(Math.max(1,Math.abs(aa)))&&Math.abs(bb-oracle(raw,280))<=4*Math.ulp(Math.max(1,Math.abs(bb))),"independent mapping formula");
   ck(b.water().state()==WaterState.UNKNOWN&&b.water().waterHeadY().isEmpty()&&a.water().state()==WaterState.UNKNOWN,"no water promotion");
   ck((aa>63)==(bb>63)&&(aa<63)==(bb<63)&&bb<=aa&&bb>=-64&&bb<=280,"sea side, range and compression direction");
   ck(a.bed().column().equals(c)&&b.bed().column().equals(c)&&b.bed().revision().equals(mapped.revision())&&s.bed().revision().equals(same.revision()),"exact column and revision");
   if(raw<=160){ck(bits(aa,bb),"exact low preservation");low++;}else {ck(bb<aa,"positive high change");changed++;}
   System.out.println("POINT\t"+seed+"\t"+tag+"\t"+c.x()+"\t"+c.z()+"\t"+hx(raw)+"\t"+hx(aa)+"\t"+hx(bb));
  }
  ck(changed+low==pos.size(),"all samples accounted");
  if(tag.contains("HIGH"))ck(changed==pos.size(),"high window effect");else ck(low==pos.size(),"low window negative");
  var first=pos.getFirst();
  bad(tag+"old_prior_new_owner",()->InitialSurfaceH0.generate(mapped,mapped.revision(),first,before.get(first).prior()));
  bad(tag+"new_prior_old_owner",()->InitialSurfaceH0.generate(old,old.revision(),first,newBound.get(first).prior()));
  bad(tag+"wrong_mapping_revision",()->InitialSurfaceH0.generate(same,old.revision(),first,before.get(first).prior()));
  var astyle=resolveTest(base(A));var bstyle=resolveTest(base(L)+i(D,1000));var am=astyle.mapping(oldP);var bm=bstyle.mapping(oldP);var apr=samplePriors(am.revision().profile(),List.of(first)).getFirst();var bpr=samplePriors(bm.revision().profile(),List.of(first)).getFirst();
  ck(bits(am.upperCandidateY(),bm.upperCandidateY())&&bits(apr.macroY().orElseThrow(),bpr.macroY().orElseThrow())&&bits(InitialSurfaceH0.generate(am,am.revision(),first,apr).bed().solidTopY().orElseThrow(),InitialSurfaceH0.generate(bm,bm.revision(),first,bpr).bed().solidTopY().orElseThrow()),"distinct config same effective numeric output shared formula");
  bad(tag+"same_numeric_cross_style",()->InitialSurfaceH0.generate(bm,bm.revision(),first,apr));
  // Cold/overlap, warm same owner session with opposite visitation, and independent concurrent A/B.
  try(var sess=new TectonicContext(testP.world()).openSession()){
   var rev=new ArrayList<Column>(pos);Collections.reverse(rev);
   for(var c:rev){var m=new MacroPrior(testP,c,sess.macroHeight(c.point()));var actual=InitialSurfaceH0.generate(mapped,mapped.revision(),c,m);ck(desc(actual).equals(desc(newBound.get(c))),"warm reverse owner");}
   for(var c:pos){var m=new MacroPrior(testP,c,sess.macroHeight(c.point()));var actual=InitialSurfaceH0.generate(mapped,mapped.revision(),c,m);ck(desc(actual).equals(desc(newBound.get(c))),"warm forward owner");}
  }
  try(var pool=Executors.newFixedThreadPool(2)){
   var half=pos.subList(19,30);
   var p1=pool.submit(()->actual(mapped,half));var p2=pool.submit(()->actual(old,half));
   var b=p1.get(30,TimeUnit.SECONDS);var a=p2.get(30,TimeUnit.SECONDS);
   for(var c:half){ck(desc(b.get(c)).equals(desc(newBound.get(c)))&&desc(a.get(c)).equals(desc(before.get(c))),"concurrent independent old/new overlap");}
  }
  System.out.println("WINDOW\t"+seed+"\t"+tag+"\tchanged="+changed+"\tlow="+low);cases++;
 }
 static void legacy(long seed){
  var p=legacyProfile(seed);var m=legacyMapping(p);var anchor=seed==GOLD?new Column(20480,-8192):new Column(12288,-10752);
  var good=samplePriors(p,List.of(anchor)).getFirst();var proof=verifyLegacy(p,m,good);
  ck(legacyDisposition(p,Optional.of(proof))==LegacyDisposition.LEGACY_VERIFIED_RESEARCH,"actual finite research legacy");
  ck(legacyDisposition(p,Optional.empty())==LegacyDisposition.HOLD_UNKNOWN_LEGACY,"absent legacy evidence hold");
  ck(legacyDisposition(null,Optional.of(proof))==LegacyDisposition.HOLD_UNKNOWN_LEGACY,"null profile not verified");
  ck(legacyDisposition(legacyProfile(seed==GOLD?42:GOLD),Optional.of(proof))==LegacyDisposition.HOLD_UNKNOWN_LEGACY,"foreign seed");
  var e=resolveTest(base(D));ck(legacyDisposition(e.bindProfile(p),Optional.of(proof))==LegacyDisposition.HOLD_UNKNOWN_LEGACY,"new rules not verified legacy");
  bad(seed+"/not_legacy_mapping",()->verifyLegacy(p,e.diagnosticMapping(p),good));
  bad(seed+"/wrong_coord",()->verifyLegacy(p,m,samplePriors(p,List.of(new Column(anchor.x()+1,anchor.z()))).getFirst()));
  bad(seed+"/new_owner_mapping",()->verifyLegacy(p,e.mapping(p),good));
  bad(seed+"/wrong_owner_prior",()->verifyLegacy(p,m,samplePriors(e.bindProfile(p),List.of(anchor)).getFirst()));
  bad(seed+"/null_prior",()->verifyLegacy(p,m,null));bad(seed+"/null_mapping",()->verifyLegacy(p,null,good));
  bad(seed+"/null_proof_optional",()->legacyDisposition(p,null));
  var w=p.world();
  for(var other:List.of(new WorldKey("another",seed,w.dimension(),w.rules()),new WorldKey(w.identity(),seed,"nether",w.rules()),new WorldKey(w.identity(),seed,w.dimension(),"other-rules"),new WorldKey(w.identity(),-1,w.dimension(),w.rules()))){
   var foreign=new VerticalProfile(other,p.version(),-64,320,63);
   ck(legacyDisposition(foreign,Optional.of(proof))==LegacyDisposition.HOLD_UNKNOWN_LEGACY,"foreign profile");
   bad(seed+"/foreign_bind_"+other.identity()+"/"+other.dimension()+"/"+other.rules()+"/"+other.seed(),()->e.bindProfile(foreign));
  }
  cases++;
 }
 public static void main(String[]args)throws Exception{
  boolean reverse=args.length>0&&args[0].equals("reverse");config();legacy(GOLD);legacy(42);
  scope(GOLD,"GOLD_HIGH",window(20448,-8224),reverse);scope(GOLD,"GOLD_LOW",window(20464,9200),reverse);
  scope(42,"SEED42_HIGH",window(12288,-10752),reverse);scope(42,"SEED42_LOW",window(-9298,-6200),reverse);
  System.out.println("STYLE_B1_INDEPENDENT_PASS cases="+cases+" checks="+checks+" actual_columns=324");
 }
}

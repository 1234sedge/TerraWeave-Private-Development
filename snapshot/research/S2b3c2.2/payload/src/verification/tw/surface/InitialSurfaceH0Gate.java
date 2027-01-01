package tw.surface;

import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.*;
import java.util.concurrent.*;
import tw.core.WorldKey;
import tw.geo.MacroGrid4;
import tw.geo.TectonicContext;
import static tw.surface.SurfaceContract.*;
import static tw.surface.InitialSurfaceH0.*;

/** Fixed actual S1a/V5 macro receipts, independent original C1 equation in
 * test only, and research-only H0/whole-block proxies. No fluid solve. */
public final class InitialSurfaceH0Gate {
    private static final long GOLD=6542668978087074185L;
    private static final long THIRD=-6139345139156314073L;
    private static int checks,rejected;
    private static void ck(boolean ok,String msg){if(!ok)throw new AssertionError(msg);checks++;}
    private static void bit(double a,double b,String msg){ck(Double.doubleToRawLongBits(a)==Double.doubleToRawLongBits(b),msg+" "+Double.toHexString(a)+" "+Double.toHexString(b));}
    private static void reject(Runnable r,String msg){try{r.run();throw new AssertionError("accepted "+msg);}catch(IllegalArgumentException e){checks++;rejected++;}}
    private static String sha(byte[] data)throws Exception{return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(data));}
    private static String y(OptionalDouble v){return v.isPresent()?Double.toHexString(v.getAsDouble()):"NA";}
    private static String n(OptionalInt v){return v.isPresent()?Integer.toString(v.getAsInt()):"NA";}
    private static WorldKey key(long seed){return new WorldKey("09-public-macro-map",seed,"overworld","reference");}
    private static VerticalProfile profile(long seed){return new VerticalProfile(key(seed),"S1a-test-overworld-v1",-64,320,63);}
    private static Mapping mapping(VerticalProfile p){return new Mapping(p,0,160.0,64.0,304.0);}
    // The independently studied Astra global_control/transfer example.
    // Literal older numeric equation, not a call to InitialSurfaceH0.
    private static double oldA(double h,double upper){
        if(h<=160)return h;
        double u=h-63.0,r=(upper-63.0-97.0-.5*64.0)/(381.0-97.0-.5*64.0);
        if(u<=97)return 63.0+u;
        if(u<97+64){
            double t=(u-97.0)/64.0;
            return 63.0+(97.0+64.0*(t-(1-r)*t*t*t*(1-.5*t)));
        }
        return 63.0+(97.0+.5*64.0+r*(u-97.0-.5*64.0));
    }
    private static double computed(Mapping m,double source){
        var v=mapPrior(m,OptionalDouble.of(source));
        ck(v.status()==Status.RESOLVED_H0&&v.topY().isPresent(),"ordinary numeric C1 sample");
        return v.topY().orElseThrow();
    }
    private static void math(){
        var p=profile(GOLD);int contexts=0;
        for(double upper:new double[]{304,312,296}){
            var m=new Mapping(p,0,160,64,upper);
            double last=Double.NEGATIVE_INFINITY;
            for(int i=0;i<=8000;i++){
                double h=-56.0+i*.0625, result=computed(m,h);
                bit(result,oldA(h,upper),"literal independent A formula");
                ck(result>last,"positive finite monotonic sample spacing");
                if(h<=160)bit(result,h,"low-side exact identity");
                ck(result>=-64&&result<=upper&&((h>63)==(result>63))&&((h<63)==(result<63)),"range and sea proxy side");
                last=result;contexts++;
            }
            bit(computed(m,-56),-56,"source lower kept");
            bit(computed(m,63),63,"sea anchor");bit(computed(m,160),160,"low join");
            bit(computed(m,444),upper,"high endpoint");
            for(double knee:new double[]{-56,63,160,224,444}){
                var xs=new ArrayList<Double>();
                for(double x:new double[]{Math.nextDown(knee),knee,Math.nextUp(knee)})if(x>=-56&&x<=444)xs.add(x);
                double v=Double.NEGATIVE_INFINITY;
                for(double x:xs){
                    double result=computed(m,x);bit(result,oldA(x,upper),"literal ULP boundary");ck(result>=v,"ULP order nondecreasing");v=result;contexts++;
                }
            }
            double q=(upper-63-97-32)/(381-97-32);
            bit(m.terminalSlope(),q,"independent terminal positive slope");
            // Derivative of older C1 formula: 1-(1-q)*(3t^2-2t^3).
            // Compare numerical derivatives approaching both joins and at
            // midtransition. Not an assertion that actual Minecraft steps
            // or old macro interpolation have derivative continuity.
            double eps=0x1.0p-10;
            for(double x:new double[]{160,176,192,208,224}){
                double t=(x-160)/64,expected=1-(1-q)*(3*t*t-2*t*t*t);
                double c=computed(m,x),l=(c-computed(m,x-eps))/eps,r=(computed(m,x+eps)-c)/eps;
                ck(l>0&&r>0&&Math.abs(l-expected)<2e-5&&Math.abs(r-expected)<2e-5,"C1 local derivative bounded");
            }
        }
        var m=mapping(p);
        bit(m.terminalSlope(),112.0/252.0,"default q");
        var shifted=new VerticalProfile(new WorldKey("translated-test",GOLD,"overworld","translated-only"),"S1b1-shifted-test",64,448,191);
        var shiftedMapping=new Mapping(shifted,0,160,64,432);
        for(double h:new double[]{-56,-1,63,80,160,180,192,224,300,399.125,444}){
            double original=computed(m,h),moved=computed(shiftedMapping,h);
            ck(Math.abs((moved-128)-original)<=4*Math.ulp(Math.max(1,Math.abs(moved))),"pure datum translation");
        }
        // In the shifted datum, the true old +/- one-ULP side is smaller
        // than the destination precision, so it cannot be faithfully stated.
        var justAbove=mapPrior(shiftedMapping,OptionalDouble.of(Math.nextUp(63.0)));
        var justBelow=mapPrior(shiftedMapping,OptionalDouble.of(Math.nextDown(63.0)));
        ck(justAbove.status()==Status.UNREPRESENTABLE_DATUM&&justAbove.topY().isEmpty(),"shifted old above sea side cannot round to new sea");
        ck(justBelow.status()==Status.UNREPRESENTABLE_DATUM&&justBelow.topY().isEmpty(),"shifted old below sea side cannot round to new sea");
        var narrow=new VerticalProfile(key(GOLD),"narrow-test",0,320,63);
        var narrowM=mapping(narrow);
        var outside=mapPrior(narrowM,OptionalDouble.of(-56));
        ck(outside.status()==Status.UNREPRESENTABLE_DATUM&&outside.topY().isEmpty(),"incompatible lower world datum returns unavailable");
        var absent=mapPrior(m,OptionalDouble.empty());
        ck(absent.status()==Status.UNKNOWN_PRIOR&&absent.topY().isEmpty(),"empty prior stays empty");
        for(double invalid:new double[]{Math.nextDown(-56.0),Math.nextUp(444.0),Double.NaN,Double.POSITIVE_INFINITY,Double.NEGATIVE_INFINITY})
            reject(()->mapPrior(m,OptionalDouble.of(invalid)),"invalid accepted macro numeric domain");
        reject(()->mapPrior(m,null),"missing optional");
        reject(()->new Mapping(p,-1,160,64,304),"negative epoch");
        reject(()->new Mapping(p,0,62,64,304),"cutoff below model sea");
        reject(()->new Mapping(p,0,440,64,304),"incomplete domain transition");
        reject(()->new Mapping(p,0,160,0,304),"zero transition");
        reject(()->new Mapping(p,0,160,Double.NaN,304),"nonfinite transition");
        reject(()->new Mapping(p,0,160,Double.MIN_VALUE,304),"unrepresentable transition");
        reject(()->new Mapping(p,0,160,64,320.01),"upper over profile");
        reject(()->new Mapping(p,0,160,64,192),"zero/negative slope");
        reject(()->new Mapping(new VerticalProfile(key(GOLD),"wide-test",-100,600,63),0,160,64,460),"amplifying slope");
        System.out.println("H0_LITERAL_MATH contexts="+contexts+" candidateUpper304/312/296; C1 numeric joins, pure datum translation, ULP, missing and unrepresentable scope; only304 actual sample candidate");
    }
    private record Window(String file,String hash,int count,int step){}
    private static final Window[] INPUTS={
        new Window("s1a-gold-mountain-native.tsv","59daf3d35563d2f0d4a30e387236d17cb372344caca50def330b7b0d0b5939ac",4225,16),
        new Window("s1a-42-volcano-native.tsv","39b607574403aad3b48dc66dd0b03ea351b245d4ed824dd4725a7733a9c99d41",4225,4),
        new Window("s1a-lowland-32-v5.tsv","ce6c9568dddace70a0b76339b14ce60221b579c70f3bd5aa68cb6353e522bc2f",1024,1),
        new Window("s1a-independent-32-v5.tsv","a69e0c20ab97d2ba0c605a717458d25a548ff31824101c2e5fb606643a3e30b9",1024,1),
        new Window("s1b1-gold-expanded65-p32.tsv","8028f268e0f0490e82d971f3f71895e9fccc1106f00cc4121e6f45703c2329a3",4225,32),
        new Window("s1b1-gold-center64-p1.tsv","856b60e2d5a3679b0e2e99696118422d5e2a76b5be219b0f89a0d80168734017",4096,1),
        new Window("s1b1-42-crossing64-p1.tsv","ce92008aa2a6bb0609c3fef8983a53f1b67aa3d7fdc2c79d4a022248e4039e7d",4096,1)
    };
    private static void eqSample(Sample a,Sample b,String msg){
        ck(a.prior().equals(b.prior())&&a.status()==b.status()&&a.bed().equals(b.bed())&&a.water().equals(b.water()),msg);
    }
    private static List<Column> grid(int x,int z,int size){
        var a=new ArrayList<Column>();for(int j=0;j<size;j++)for(int i=0;i<size;i++)a.add(new Column(x+i,z+j));return a;
    }
    private static List<Sample> sample(Mapping m,List<Column> points){
        var actual=samplePriors(m.revision().profile(),points);var result=new ArrayList<Sample>();
        for(int i=0;i<points.size();i++)result.add(generate(m,m.revision(),points.get(i),actual.get(i)));
        return result;
    }
    private static void overlap(Mapping m,int x,int z,Map<Column,Sample> expected)throws Exception{
        var first=grid(x,z,8);var second=grid(x+4,z+4,8);
        var a=sample(m,first);var b=sample(m,second);
        for(var v:a)eqSample(v,expected.get(v.prior().column()),"cold absolute subwindow exact");
        for(var v:b)eqSample(v,expected.get(v.prior().column()),"translated-overlap window exact");
        var reverse=new ArrayList<>(second);Collections.reverse(reverse);
        var ctx=new TectonicContext(m.revision().profile().world());
        try(var owner=ctx.openSession()){
            for(var col:second){var p=new MacroPrior(m.revision().profile(),col,owner.macroHeight(col.point()));eqSample(generate(m,m.revision(),col,p),expected.get(col),"same owner warm");}
            for(var col:reverse){var p=new MacroPrior(m.revision().profile(),col,owner.macroHeight(col.point()));eqSample(generate(m,m.revision(),col,p),expected.get(col),"same owner reverse");}
        }
        var pool=Executors.newFixedThreadPool(2);
        try{
            var futureA=pool.submit(()->sample(m,first));var futureB=pool.submit(()->sample(m,reverse));
            var valuesA=futureA.get(30,TimeUnit.SECONDS);var valuesB=futureB.get(30,TimeUnit.SECONDS);
            for(int i=0;i<a.size();i++)eqSample(a.get(i),valuesA.get(i),"independent owner concurrent");
            for(int i=0;i<b.size();i++)eqSample(b.get(i),valuesB.get(b.size()-1-i),"independent owner concurrent reverse");
        }finally{pool.shutdownNow();ck(pool.awaitTermination(10,TimeUnit.SECONDS),"bounded test executor released");}
    }
    private static void checkScopeActual(){
        var p=profile(42);var c=new Column(-9168,-6244);var m=mapping(p);
        var prior=samplePriors(p,List.of(c)).getFirst();
        var real=generate(m,m.revision(),c,prior);
        ck(real.status()==Status.RESOLVED_H0&&prior.macroY().orElseThrow()<0,"actual deep source witness");
        reject(()->generate(m,m.revision(),new Column(c.x()+1,c.z()),prior),"wrong output column");
        reject(()->generate(m,new CandidateRevision(p,m.revision().producerVersion(),1),c,prior),"wrong epoch");
        var different=new Mapping(p,0,160,64,312);
        reject(()->generate(m,different.revision(),c,prior),"different policy with same complete profile/epoch");
        var p2=new VerticalProfile(key(42),p.version(),0,320,63);
        var prior2=new MacroPrior(p2,c,prior.source());
        reject(()->generate(m,m.revision(),c,prior2),"same name differing datum values");
        var outsideM=mapping(p2);var outside=generate(outsideM,outsideM.revision(),c,prior2);
        ck(outside.status()==Status.UNREPRESENTABLE_DATUM&&outside.bed().solidTopY().isEmpty()&&outside.water().state()==WaterState.UNKNOWN&&discretize(outsideM.revision(),c,outside.bed(),outside.water()).isEmpty(),"real negative prior in explicit incompatible datum is unknown bed, no clip");
        for(var w:List.of(new WorldKey("another",42,"overworld","reference"),new WorldKey(key(42).identity(),GOLD,"overworld","reference"),
                new WorldKey(key(42).identity(),42,"other","reference"),new WorldKey(key(42).identity(),42,"overworld","other-rules"))){
            var foreign=new VerticalProfile(w,p.version(),-64,320,63);
            var wrong=samplePriors(foreign,List.of(c)).getFirst();
            reject(()->generate(m,m.revision(),c,wrong),"different full WorldKey actual prior");
        }
        reject(()->generate(m,m.revision(),c,null),"missing real prior");
        ck(real.prior()==prior&&real.water().state()==WaterState.UNKNOWN&&real.water().waterHeadY().isEmpty(),"prior is original object; water undetermined");
        System.out.println("ACTUAL_UNREPRESENTABLE negative42="+Double.toHexString(prior.macroY().orElseThrow())+" targetMin=0 status="+outside.status()+" bed=NA water=UNKNOWN");
    }
    private static int realWindows(Path input,Path output)throws Exception{
        int total=0;
        try(var out=Files.newBufferedWriter(output,StandardCharsets.UTF_8,StandardOpenOption.CREATE_NEW)){
            out.write("evidence\tregion\tidentity\tseed\tdimension\trules\tprofileVersion\tminBlockY\tmaxBlockYExclusive\tseaSurfacePlaneY\tproducerVersion\tepoch\tx\tz\tstep\tmacroStage\tmacroVersion\tmacroMode\tmacroStatus\tmacroY\th0Stage\th0Status\th0Y\tfirstAirAboveSolidY\thighestSolidBlockY\twaterState\twaterHeadY\twaterBlockCount\tpeakFootStatus\n");
            for(Window win:INPUTS){
                var f=input.resolve(win.file);ck(sha(Files.readAllBytes(f)).equals(win.hash),"original prior fixture bytes");
                var rows=Files.readAllLines(f);ck(rows.size()==1+win.count,"fixed original scope");
                var raw=rows.subList(1,rows.size()).stream().map(line->line.split("\t")).toList();
                var p=profile(Long.parseLong(raw.getFirst()[1]));var m=mapping(p);
                var cols=new ArrayList<Column>();
                for(var row:raw){double x=Double.parseDouble(row[2]),z=Double.parseDouble(row[3]);ck(x==Math.rint(x)&&z==Math.rint(z),"absolute old grid");cols.add(new Column((int)x,(int)z));}
                var actual=sample(m,cols);ck(actual.size()==win.count,"actual sample count");
                int low=0,high=0,unknown=0,unrepresentable=0,above=0,seaAbove=0,seaBelow=0;double minRaw=Double.POSITIVE_INFINITY,maxRaw=Double.NEGATIVE_INFINITY,minH=Double.POSITIVE_INFINITY,maxH=Double.NEGATIVE_INFINITY;
                var lookup=new HashMap<Column,Sample>();var modes=new EnumMap<MacroGrid4.Mode,Integer>(MacroGrid4.Mode.class);
                for(int j=0;j<actual.size();j++){
                    var v=actual.get(j);var row=raw.get(j);var c=cols.get(j);var prior=v.prior();var h=prior.macroY();var H0=v.bed().solidTopY();
                    ck(prior.profile().equals(p)&&prior.column().equals(c)&&prior.source().world().equals(p.world())&&prior.source().mode().name().equals(row[4]),"old origin/mode exact");
                    ck(v.bed().revision().equals(m.revision())&&v.bed().column().equals(c)&&v.water().revision().equals(m.revision())&&v.water().column().equals(c),"new H0 scope");
                    ck(v.stage().equals(STAGE)&&v.water().state()==WaterState.UNKNOWN&&v.water().waterHeadY().isEmpty(),"no actual hydrology");
                    modes.merge(prior.source().mode(),1,Integer::sum);
                    var blocks=discretize(m.revision(),c,v.bed(),v.water());
                    if(row[5].equals("RESOLVED")){
                        double source=h.orElseThrow();bit(source,Double.parseDouble(row[6]),"old prior unchanged");
                        minRaw=Math.min(minRaw,source);maxRaw=Math.max(maxRaw,source);
                        if(source>320)above++;
                        if(source>63)seaAbove++;else if(source<63)seaBelow++;
                        if(v.status()==Status.RESOLVED_H0){
                            double h0=H0.orElseThrow();bit(h0,oldA(source,304),"real H0 original C1 formula bits");
                            ck(h0>=-64&&h0<=304&&((h0>63)==(source>63))&&((h0<63)==(source<63)),"mapped legal H0, sea proxy side");
                            if(source<=160){bit(h0,source,"low original exact");low++;}else high++;
                            minH=Math.min(minH,h0);maxH=Math.max(maxH,h0);
                            var b=blocks.orElseThrow();int first=(int)Math.ceil(h0);
                            ck(b.firstAirAboveSolidY()==first&&b.highestSolidBlockY().equals(first==-64?OptionalInt.empty():OptionalInt.of(first-1)),"S1a shared whole-block contract");
                            ck(b.waterBlockCount().isEmpty()&&b.highestWaterBlockY().isEmpty()&&b.continuousWaterDepth().isEmpty(),"unknown water no fake blocks or depth");
                        }else{unrepresentable++;ck(v.status()==Status.UNREPRESENTABLE_DATUM&&H0.isEmpty()&&blocks.isEmpty(),"unavailable H0 no geometry");}
                    }else{unknown++;ck(h.isEmpty()&&H0.isEmpty()&&v.status()==Status.UNKNOWN_PRIOR&&blocks.isEmpty(),"unknown original receipt no geometry");}
                    ck(lookup.put(c,v)==null,"absolute unique real coordinates");
                    var b=blocks.orElse(null);
                    out.write(String.join("\t","ACTUAL_H0_RESEARCH_ONLY",row[0],p.world().identity(),Long.toString(p.world().seed()),p.world().dimension(),p.world().rules(),p.version(),Integer.toString(p.minBlockY()),Integer.toString(p.maxBlockYExclusive()),Integer.toString(p.seaSurfaceY()),m.revision().producerVersion(),Long.toString(m.revision().epoch()),Integer.toString(c.x()),Integer.toString(c.z()),Integer.toString(win.step),prior.source().sourceStage(),prior.source().sourceVersion(),prior.source().mode().name(),h.isPresent()?"RESOLVED":"UNRESOLVED",y(h),v.stage(),v.status().name(),y(H0),b==null?"NA":Integer.toString(b.firstAirAboveSolidY()),b==null?"NA":n(b.highestSolidBlockY()),v.water().state().name(),y(v.water().waterHeadY()),b==null?"NA":n(b.waterBlockCount()),"OPEN_NOT_RECOGNIZED"));
                    out.newLine();
                }
                ck(low+high+unknown+unrepresentable==win.count,"all prior statuses accounted");
                if(win.step==1)overlap(m,cols.getFirst().x(),cols.getFirst().z(),lookup);
                System.out.println("ACTUAL_H0 "+raw.getFirst()[0]+" seed="+p.world().seed()+" samples="+win.count+" step="+win.step+" lowIdentity="+low+" highMapped="+high+" unknownPrior="+unknown+" unavailable="+unrepresentable+" sourceAboveWorld320="+above+" proxyAboveSea="+seaAbove+" proxyBelowSea="+seaBelow+" macro="+Double.toHexString(minRaw)+".."+Double.toHexString(maxRaw)+" H0="+Double.toHexString(minH)+".."+Double.toHexString(maxH)+" modes="+modes+" peakFoot=OPEN water=UNKNOWN");
                total+=win.count;
            }
        }
        return total;
    }
    public static void main(String[] args)throws Exception{
        math();checkScopeActual();
        var path=Path.of(args[1]);Files.createDirectory(path);
        int count=realWindows(Path.of(args[0]),path.resolve("actual-h0-research.tsv"));
        ck(count==22915,"all actual fixed windows");
        System.out.println("S1B1_H0_PASS actual="+count+" checks="+checks+" rejected="+rejected+"; one C1 candidate, no actual bed/water network/peak foot/terminal terrain");
        System.out.println("EVIDENCE actual-h0-research.tsv "+sha(Files.readAllBytes(path.resolve("actual-h0-research.tsv"))));
    }
}

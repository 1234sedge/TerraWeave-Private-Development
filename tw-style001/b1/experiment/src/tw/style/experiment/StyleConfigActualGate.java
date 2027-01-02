package tw.style.experiment;

import java.io.*;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.*;
import tw.geo.TectonicContext;
import tw.geo.MacroGrid4;
import tw.surface.InitialSurfaceH0;
import static tw.surface.SurfaceContract.*;
import static tw.style.experiment.StyleConfigExperiment.*;

/** Author B1 test on pre-registered actual H0 windows. No real style preset. */
public final class StyleConfigActualGate {
    private record Window(String id,long seed,int cx,int cz,String fixture,boolean high){}
    private static final long GOLD=6542668978087074185L;
    private static final List<Window> WINDOWS=List.of(
            new Window("gold_high",GOLD,20480,-8192,"s1b1-gold-center64-p1.tsv",true),
            new Window("gold_low",GOLD,20480,9216,"s1a-lowland-32-v5.tsv",false),
            new Window("seed42_high",42,12288,-10752,"macro-grid-native.tsv",true),
            new Window("seed42_low",42,-9266,-6168,"s1b1-42-crossing64-p1.tsv",false));
    private static final String BASE="STYLE/1\nmode=MIXED_INSPIRED\nprimary=test:legacy_h0@1\n",
            CANDIDATE="STYLE/1\nmode=MIXED_INSPIRED\nprimary=test:diagnostic_h0@1\n";
    private static final String A="inspiration=test:diagnostic_h0@1:",B="inspiration=test:alternate_h0@1:";
    private int checks,invalid;
    private void ck(boolean valid,String why){if(!valid)throw new AssertionError(why);checks++;}
    private void bits(double a,double b,String why){ck(Double.doubleToRawLongBits(a)==Double.doubleToRawLongBits(b),why+" "+a+" != "+b);}
    private void near(double a,double b,double tol,String why){ck(Double.isFinite(a)&&Math.abs(a-b)<=tol,why+" "+a+" != "+b);}
    private void bad(Runnable fn,String reason){try{fn.run();}catch(IllegalArgumentException e){ck(e.getMessage()!=null&&e.getMessage().contains(reason),"unexpected failure: "+e);invalid++;return;}throw new AssertionError("accepted invalid: "+reason);}
    private void config(){
        ck(catalog().size()==17&&catalog().stream().allMatch(x->x.availability()==Availability.PLAN)
                &&catalog().stream().map(CatalogEntry::id).distinct().count()==17,"only planned product catalog");
        var a=resolveTest(BASE);var c=resolveTest(CANDIDATE);var zero=resolveTest(BASE+A+"0\n");
        ck(a.canonical().equals(zero.canonical())&&a.digest().equals(zero.digest()),"zero equivalent");
        bits(a.mappingParams().upperCandidateY(),304,"legacy fixture anchor");
        bits(c.mappingParams().upperCandidateY(),280,"diagnostic fixture anchor");
        ck(!a.digest().equals(c.digest())&&!a.rules().equals(c.rules()),"effective mapping revision binds rules");
        var one=resolveTest(BASE+A+"1000\n");
        bits(one.mappingParams().upperCandidateY(),292,"one optional exact weighted test");
        var x=resolveTest(BASE+A+"1000\n"+B+"1000\n");var y=resolveTest(BASE+B+"1000\n"+A+"1000\n");
        ck(x.canonical().equals(y.canonical())&&x.digest().equals(y.digest()),"order canonical");
        bits(x.mappingParams().upperCandidateY(),295,"multiple optional bounded normalized test");
        var z=resolveTest(BASE+A+"500\n"+B+"0\n");
        bits(z.mappingParams().upperCandidateY(),298,"half strength");
        ck(z.digest().equals(resolveTest(BASE+A+"500\n").digest()),"ignored valid zero order");
        ck(!z.digest().equals(resolveTest(BASE+A+"499\n").digest()),"nonzero intensity change affects identity");
        try{
            String independently=HexFormat.of().formatHex(java.security.MessageDigest.getInstance("SHA-256")
                    .digest(c.canonical().getBytes(StandardCharsets.UTF_8)));
            ck(independently.equals(c.digest())&&c.canonical().contains("effective.upper="+Double.toHexString(280.0)),"canonical digest raw bytes bind effective params");
        }catch(java.security.NoSuchAlgorithmException impossible){throw new AssertionError(impossible);}
        for(var plan:catalog()){
            bad(()->resolveProduct(BASE.replace("test:legacy_h0",plan.id())),"PLAN");
            bad(()->resolveTest(BASE+"inspiration="+plan.id()+"@1:0\n"),"PLAN");
        }
        bad(()->resolveProduct(BASE),"TEST-ONLY");
        bad(()->resolveTest(BASE+"inspiration=terraweave:unknown@1:0\n"),"unknown style");
        bad(()->resolveTest(BASE+"inspiration=test:diagnostic_h0@2:0\n"),"unknown style");
        bad(()->resolveTest(BASE+"inspiration=test:legacy_h0@1:0\n"),"duplicate style");
        bad(()->resolveTest(BASE+A+"0\n"+A+"1000\n"),"duplicate style");
        bad(()->resolveTest(BASE+A+"1001\n"),"permille outside");
        for(String n:List.of("-1","-0","+1","01","1.0","1e3","100%"," 1","", "10000000000000"))bad(()->resolveTest(BASE+A+n+"\n"),"invalid canonical permille");
        bad(()->resolveTest(null),"missing");
        bad(()->resolveTest(BASE.substring(0,BASE.length()-1)),"final LF");
        bad(()->resolveTest(BASE+"\n"),"unknown/duplicate");
        bad(()->resolveTest(BASE+"primary=test:alternate_h0@1\n"),"unknown/duplicate");
        bad(()->resolveTest(BASE.replace("STYLE/1","STYLE/2")),"schema");
        bad(()->resolveTest(BASE.replace("MIXED_INSPIRED","other")),"schema");
        bad(()->resolveTest(BASE.replace("test:legacy_h0","test:Legacy")),"invalid style");
        bad(()->resolveTest(BASE.replace("\n","\r\n")),"illegal config");
        bad(()->resolveTest(BASE+"\u0000\n"),"illegal config");
        bad(()->resolveTest(BASE+"甲\n"),"illegal config");
        bad(()->resolveTest(BASE+"x".repeat(5000)+"\n"),"over-budget");
        bad(()->resolveTest(BASE.replace("@1","@01")),"invalid style");
        bad(()->legacyProfile(0),"unapproved research seed");
        ck(legacyDisposition(null,Optional.empty())==LegacyDisposition.HOLD_UNKNOWN_LEGACY,"unknown prior hold");
        System.out.println("CONFIG_DIGEST\t"+c.digest()+"\t"+a.digest()+"\t"+x.digest());
    }
    private static List<Column> cols(Window w){
        ArrayList<Column> list=new ArrayList<>();
        for(int z=w.cz-8;z<=w.cz+8;z++)for(int x=w.cx-8;x<=w.cx+8;x++)list.add(new Column(x,z));
        return List.copyOf(list);
    }
    private static Map<Column,MacroPrior> byColumn(List<MacroPrior> priors){
        Map<Column,MacroPrior> m=new HashMap<>();
        for(MacroPrior p:priors)if(m.put(p.column(),p)!=null)throw new IllegalStateException("duplicate actual column");
        return Map.copyOf(m);
    }
    private void sameNative(MacroPrior a,MacroPrior b,String why){
        ck(a!=null&&b!=null&&a.column().equals(b.column())&&a.source().mode()==b.source().mode()&&
                a.macroY().isPresent()==b.macroY().isPresent(),why+" native identity");
        if(a.macroY().isPresent())bits(a.macroY().orElseThrow(),b.macroY().orElseThrow(),why+" native bit equality");
    }
    private static Map<Column,MacroPrior> warm(VerticalProfile p,List<Column> columns,boolean reverse){
        List<Column> read=reverse?columns.reversed():columns;
        var list=new ArrayList<MacroPrior>();
        try(var s=new TectonicContext(p.world()).openSession()){
            // Reuse actual same-thread Scratch; no separate owner/cache.
            for(Column c:columns)s.macroHeight(c.point());
            for(Column c:read)list.add(new MacroPrior(p,c,s.macroHeight(c.point())));
        }
        return byColumn(list);
    }
    private static double expectedReduction(double h){
        if(h<=160)return 0;
        double u=h-160;
        // Actual C1 mapping equation (only independent test algebra
        // difference; no new runtime geometry authority).
        double dq=(88.0-112.0)/252.0;
        if(u<64){double t=u/64;return 64*dq*t*t*t*(1-.5*t);}
        return dq*(u-32);
    }
    private void fixture(Window w,List<Column> cs,Map<Column,MacroPrior> raw,Path fixtures)throws IOException{
        Set<Column> remaining=new HashSet<>(cs);int n=0;
        for(String line:Files.readAllLines(fixtures.resolve(w.fixture))){
            String[] z=line.split("\t",-1);if(z[0].equals("tag"))continue;
            if(Long.parseLong(z[1])!=w.seed)continue;
            if(w.fixture.equals("macro-grid-native.tsv")&&!z[0].equals("OLD_REFERENCE"))continue;
            double x=Double.parseDouble(z[2]),y=Double.parseDouble(z[3]);
            if(x!=(int)x||y!=(int)y)continue;
            Column c=new Column((int)x,(int)y);if(!remaining.remove(c))continue;
            var p=raw.get(c);
            int mode=w.fixture.equals("macro-grid-native.tsv")?6:4, val=w.fixture.equals("macro-grid-native.tsv")?7:6;
            ck(p.source().mode().name().equals(z[mode])&&p.macroY().isPresent(),"frozen fixture mode/status");
            bits(p.macroY().orElseThrow(),Double.parseDouble(z[val]),"old independent native fixture");
            n++;
        }
        ck(n==(w.fixture.equals("macro-grid-native.tsv")?1:289),"frozen fixture coverage "+w.id+" "+n);
    }
    private void run(Path fixtures,Path tsv,boolean reverse)throws Exception{
        config();
        var e=resolveTest(CANDIDATE);var def=resolveTest(BASE+A+"0\n");
        Map<Long,LegacyProof> proofs=new HashMap<>();
        var windows=reverse?WINDOWS.reversed():WINDOWS;
        var rows=new TreeMap<String,List<String>>();
        var reports=new TreeMap<String,String>();
        for(Window w:windows){
            var legacy=legacyProfile(w.seed);var actual=e.bindProfile(legacy);
            var base=legacyMapping(legacy);var defaultMap=def.diagnosticMapping(legacy);var diagnostic=e.diagnosticMapping(legacy);var styled=e.mapping(legacy);
            ck(actual.world().seed()==legacy.world().seed()&&actual.world().identity().equals(legacy.world().identity())&&
                    actual.world().dimension().equals(legacy.world().dimension())&&actual.world().rules().equals(e.rules())&&
                    !actual.world().equals(legacy.world()),"seed, dimension and world identity unchanged; new rule owner");
            ck(!diagnostic.revision().equals(base.revision())&&styled.revision().profile().equals(actual),"actual mapping revision");
            List<Column> cs=cols(w),q=reverse?cs.reversed():cs;
            var old=byColumn(samplePriors(legacy,q));var newer=byColumn(samplePriors(actual,q));
            var warm=warm(legacy,cs,!reverse);var warmNew=warm(actual,cs,!reverse);
            fixture(w,cs,old,fixtures);
            if(w.high){
                var proof=verifyLegacy(legacy,base,old.get(new Column(w.cx,w.cz)));
                proofs.put(w.seed,proof);ck(legacyDisposition(legacy,Optional.of(proof))==LegacyDisposition.LEGACY_VERIFIED_RESEARCH,"actual finite pinned legacy proof");
                ck(legacyDisposition(actual,Optional.of(proof))==LegacyDisposition.HOLD_UNKNOWN_LEGACY,"style owner cannot use prior legacy proof");
                bad(()->verifyLegacy(legacy,diagnostic,old.get(new Column(w.cx,w.cz))),"different legacy mapping");
                bad(()->verifyLegacy(legacy,base,newer.get(new Column(w.cx,w.cz))),"foreign frozen legacy witness");
                bad(()->InitialSurfaceH0.generate(styled,styled.revision(),new Column(w.cx,w.cz),old.get(new Column(w.cx,w.cz))),"datum/WorldKey mismatch");
                bad(()->InitialSurfaceH0.generate(diagnostic,diagnostic.revision(),new Column(w.cx,w.cz),newer.get(new Column(w.cx,w.cz))),"datum/WorldKey mismatch");
            }
            // Independently owned two-worker overlapping queries must match
            // actual order/batch/cold results using absolute coordinates.
            try(var pool=Executors.newFixedThreadPool(2)){
                var small=cs.subList(110,139);
                var f=pool.submit(()->byColumn(samplePriors(legacy,small)));
                var g=pool.submit(()->byColumn(samplePriors(actual,small.reversed())));
                var a=f.get();var b=g.get();
                for(Column c:small){sameNative(old.get(c),a.get(c),"parallel legacy");sameNative(newer.get(c),b.get(c),"parallel styled");}
            }
            var data=new ArrayList<String>();double min=Double.POSITIVE_INFINITY,max=Double.NEGATIVE_INFINITY;
            double md=Double.POSITIVE_INFINITY,Md=Double.NEGATIVE_INFINITY;
            int changed=0,below=0,above=0;
            for(Column c:cs){
                MacroPrior prior=old.get(c),fresh=newer.get(c);
                sameNative(prior,fresh,"separate actual rule owner");sameNative(prior,warm.get(c),"warm legacy");sameNative(fresh,warmNew.get(c),"warm styled");
                var before=InitialSurfaceH0.generate(base,base.revision(),c,prior);
                var defaulted=InitialSurfaceH0.generate(defaultMap,defaultMap.revision(),c,prior);
                var after=InitialSurfaceH0.generate(diagnostic,diagnostic.revision(),c,prior);
                var legit=InitialSurfaceH0.generate(styled,styled.revision(),c,fresh);
                ck(before.prior()==prior&&defaulted.prior()==prior&&after.prior()==prior&&legit.prior()==fresh,"authentic source receipts");
                ck(before.status()==InitialSurfaceH0.Status.RESOLVED_H0&&before.status()==after.status()&&after.status()==legit.status()&&
                        before.status()==defaulted.status(),"actual requested sample resolved");
                ck(before.water().state()==WaterState.UNKNOWN&&after.water().state()==WaterState.UNKNOWN&&legit.water().state()==WaterState.UNKNOWN&&
                        before.water().waterHeadY().isEmpty()&&after.water().waterHeadY().isEmpty()&&legit.water().waterHeadY().isEmpty(),"actual water not promoted");
                double m=prior.macroY().orElseThrow(),a=before.bed().solidTopY().orElseThrow(),b=after.bed().solidTopY().orElseThrow();
                bits(a,defaulted.bed().solidTopY().orElseThrow(),"legacy DEFAULT exact");
                bits(b,legit.bed().solidTopY().orElseThrow(),"separate bound profile actual candidate identical");
                ck((a<63)==(b<63)&&(a>63)==(b>63),"sea-relative sign preserved");
                if(a<63)below++;else if(a>63)above++;
                near(b-a,expectedReduction(m),2e-12,"independent analytic delta on real native source");
                if(m<=160)bits(a,b,"unchanged identity region");
                if(Double.doubleToRawLongBits(a)!=Double.doubleToRawLongBits(b))changed++;
                ck(b<=a&&b<=280&&b>=-64,"bounded non-amplifying diagnostic");
                min=Math.min(min,m);max=Math.max(max,m);md=Math.min(md,b-a);Md=Math.max(Md,b-a);
                data.add(String.join("\t",w.id,Long.toString(w.seed),Integer.toString(c.x()),Integer.toString(c.z()),
                        prior.source().mode().name(),Double.toHexString(m),before.status().name(),Double.toHexString(a),
                        defaulted.status().name(),Double.toHexString(defaulted.bed().solidTopY().orElseThrow()),
                        after.status().name(),Double.toHexString(b),base.revision().producerVersion(),
                        styled.revision().producerVersion(),e.digest()));
            }
            ck(changed==(w.high?289:0),"expected fixed-window sensitivity "+w.id+" "+changed);
            rows.put(w.id,data);reports.put(w.id,"WINDOW\t"+w.id+"\t"+cs.size()+"\t"+changed+"\t"+below+"\t"+above+
                    "\t"+Double.toHexString(min)+"\t"+Double.toHexString(max)+"\t"+Double.toHexString(md)+"\t"+Double.toHexString(Md));
        }
        for(long seed:new long[]{GOLD,42}){
            ck(legacyDisposition(legacyProfile(seed),Optional.empty())==LegacyDisposition.HOLD_UNKNOWN_LEGACY,"absent evidence not default");
            ck(legacyDisposition(legacyProfile(seed),Optional.of(proofs.get(seed==GOLD?42L:GOLD)))==LegacyDisposition.HOLD_UNKNOWN_LEGACY,"other seed proof rejected");
        }
        try(var out=Files.newBufferedWriter(tsv,StandardCharsets.UTF_8,StandardOpenOption.CREATE_NEW)){
            out.write("window\tseed\tx\tz\tmacroMode\tmacroY\tbaselineStatus\tbaselineY\tdefaultStatus\tdefaultY\tcandidateStatus\tcandidateY\tbaseRevision\tcandidateRevision\tcandidateConfigSha\n");
            for(var data:rows.values())for(String line:data){out.write(line);out.write('\n');}
        }
        reports.values().forEach(System.out::println);
        System.out.println("PASS_STYLE_B1\tchecks="+checks+"\tinvalid="+invalid+"\t1156_ACTUAL_TWO_SEEDS\tTEST_ONLY_H0");
    }
    public static void main(String[] args)throws Exception{
        if(args.length!=3||!List.of("forward","reverse").contains(args[2]))throw new IllegalArgumentException("fixtures out.tsv forward|reverse");
        new StyleConfigActualGate().run(Path.of(args[0]),Path.of(args[1]),args[2].equals("reverse"));
    }
}

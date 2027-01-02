package tw.style.experiment;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.*;
import tw.core.*;
import tw.geo.*;
import tw.surface.InitialSurfaceH0;
import static tw.surface.SurfaceContract.*;

/** New actual source read only: two fixed B2b partial windows; no new
 * generating rule, no source overlay, no change to existing study. */
public final class HillAttributionReplay{
    private int checks;
    private void ck(boolean b,String m){if(!b)throw new AssertionError(m);checks++;}
    private void bits(double a,double b,String m){ck(Double.doubleToRawLongBits(a)==Double.doubleToRawLongBits(b),m);}
    private static String h(double x){return Double.toHexString(x);}
    private static double d(String[] r,int n){return Double.parseDouble(r[n]);}
    private record Read(MacroHeight.Sample raw,MacroGrid4.Sample grid,InitialSurfaceH0.Sample h0){}
    private record Row(String[] original,Read old,Read next){}
    private static Read read(TectonicContext.Session s,VerticalProfile p,InitialSurfaceH0.Mapping m,Column c){
        var r=s.rawMacro(c.point());var g=s.macroHeight(c.point());var prior=new MacroPrior(p,c,g);
        return new Read(r,g,InitialSurfaceH0.generate(m,m.revision(),c,prior));
    }
    private void match(String[] r,Read a,Read b){
        ck(a.raw.status()==MacroHeight.Status.RESOLVED&&b.raw.status()==MacroHeight.Status.RESOLVED,"real raw resolved");
        ck(a.h0.status()==InitialSurfaceH0.Status.RESOLVED_H0&&b.h0.status()==InitialSurfaceH0.Status.RESOLVED_H0,"real H0 resolved");
        ck(a.h0.water().state()==WaterState.UNKNOWN&&b.h0.water().state()==WaterState.UNKNOWN
                &&a.h0.water().waterHeadY().isEmpty()&&b.h0.water().waterHeadY().isEmpty(),"water remains unknown");
        ck(a.grid.mode().name().equals(r[10])&&b.grid.mode().name().equals(r[10]),"same actual mode");
        ck(b.raw.world().rules().equals(r[18])&&a.raw.world().rules().equals("reference"),"full WorldKey");
        bits(a.raw.geometry().geometry().orElseThrow().hillRelief(),d(r,4),"old actual hill");
        bits(b.raw.geometry().geometry().orElseThrow().hillRelief(),d(r,5),"new actual hill");
        bits(a.raw.geometry().centerBase().orElseThrow().uncappedY(),d(r,6),"old actual center");
        bits(b.raw.geometry().centerBase().orElseThrow().uncappedY(),d(r,7),"new actual center");
        bits(a.raw.values().orElseThrow().macroY(),d(r,8),"old actual raw");
        bits(b.raw.values().orElseThrow().macroY(),d(r,9),"new actual raw");
        bits(a.grid.heightY().orElseThrow(),d(r,11),"old actual grid");
        bits(b.grid.heightY().orElseThrow(),d(r,12),"new actual grid");
        bits(a.h0.bed().solidTopY().orElseThrow(),d(r,13),"old actual H0");
        bits(b.h0.bed().solidTopY().orElseThrow(),d(r,14),"new actual H0");
        bits(a.raw.values().orElseThrow().coreBaseDelta(),d(r,15),"old actual core");
        bits(b.raw.values().orElseThrow().coreBaseDelta(),d(r,16),"new actual core");
    }
    private void run(Path source,Path output,boolean reverse)throws Exception{
        String hash=HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(Files.readAllBytes(source)));
        ck(hash.equals("9f3cc3714755559402e8b12aa6f8dd20c43132c47cf83f165da56531451b17ac"),"frozen B2b actual byte identity");
        var lines=Files.readAllLines(source);
        List<String[]> rows=lines.stream().skip(1).map(s->s.split("\t",-1)).filter(r->r[0].equals("gold_partial")||r[0].equals("seed42_partial")).toList();
        ck(rows.size()==98,"two fixed windows");
        Map<String,Row> data=new HashMap<>();
        for(long seed:new long[]{6542668978087074185L,42L}){
            var a=new WorldKey("09-public-macro-map",seed,"overworld","reference");var b=HillResearchRule.candidateWorld(a);
            var pa=new VerticalProfile(a,"S1a-test-overworld-v1",-64,320,63);var pb=new VerticalProfile(b,"S1a-test-overworld-v1",-64,320,63);
            var ma=new InitialSurfaceH0.Mapping(pa,0,160,64,304);var mb=new InitialSurfaceH0.Mapping(pb,0,160,64,304);
            try(var sa=new TectonicContext(a).openSession();var sb=new TectonicContext(b).openSession()){
                for(var r:reverse?rows.reversed():rows)if(Long.parseLong(r[1])==seed){
                    var c=new Column((int)d(r,2),(int)d(r,3));var x=read(sa,pa,ma,c);var y=read(sb,pb,mb,c);match(r,x,y);
                    ck(data.put(r[1]+":"+r[2]+":"+r[3],new Row(r,x,y))==null,"one fixed coordinate");
                }
            }
        }
        var out=new ArrayList<String>();out.add("site\tseed\tx\tz\tlegacyHill\tcandidateHill\tlegacyIso\tlegacyMountainDelta\tlegacyFolds\tlegacyBasinRange\tlegacyDome\tlegacyTrench\tlegacyForearcContribution\tlegacyTransform\tlegacyForeland\tlegacyOceanExtra\tlegacyLandLip\tlegacyMicroM1\tlegacyRegionalDetail\tlegacyCoastRelief\tcandidateCoastRelief\tlegacyRaw\tcandidateRaw\tlegacyGrid\tcandidateGrid\tlegacyH0\tcandidateH0\tlegacyCenter\tcandidateCenter\tlegacyHotspot\tlegacyArc\tlegacyCore\tcandidateHotspot\tcandidateArc\tcandidateCore");
        for(var r:rows){
            var q=data.get(r[1]+":"+r[2]+":"+r[3]);var a=q.old;var b=q.next;
            var g=a.raw.geometry().geometry().orElseThrow();var t=b.raw.geometry().geometry().orElseThrow();
            var c=a.raw.geometry().centerBase().orElseThrow();var e=b.raw.geometry().centerBase().orElseThrow();
            var av=a.raw.values().orElseThrow();var bv=b.raw.values().orElseThrow();
            out.add(String.join("\t",r[0],r[1],r[2],r[3],h(g.hillRelief()),h(t.hillRelief()),h(g.isoFull()),h(g.mountainDelta()),h(g.folds()),h(g.basinRange()),h(g.dome()),h(-g.trench()),h(-g.forearc()*g.forearcGate()),h(g.transform()),h(-g.foreland()),h(g.oceanExtraRel()),h(g.landLipRel()),h(g.microM1Rel()),h(g.regionalDetail()),h(c.coastRelief()),h(e.coastRelief()),h(av.macroY()),h(bv.macroY()),h(a.grid.heightY().orElseThrow()),h(b.grid.heightY().orElseThrow()),h(a.h0.bed().solidTopY().orElseThrow()),h(b.h0.bed().solidTopY().orElseThrow()),h(c.uncappedY()),h(e.uncappedY()),h(av.hotspotRelief()),h(av.arcRelief()),h(av.coreBaseDelta()),h(bv.hotspotRelief()),h(bv.arcRelief()),h(bv.coreBaseDelta())));
        }
        Files.writeString(output,String.join("\n",out)+"\n",StandardCharsets.UTF_8);
        System.out.printf(Locale.ROOT,"B2C_REAL_REPLAY_PASS sites=%d checks=%d all_b2b_values_bitwise%n",rows.size(),checks);
    }
    public static void main(String[] a)throws Exception{
        if(a.length!=3||(!a[2].equals("forward")&&!a[2].equals("reverse")))throw new IllegalArgumentException("frozenB2bTSV outputTSV forward|reverse");
        new HillAttributionReplay().run(Path.of(a[0]),Path.of(a[1]),a[2].equals("reverse"));
    }
}

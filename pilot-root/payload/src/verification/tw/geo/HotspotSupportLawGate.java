package tw.geo;
import java.nio.file.*;
import java.security.MessageDigest;
import java.util.*;
import static tw.geo.VolcanicSources.*;

/** Independent literal V3 arithmetic and original native-input-derived
 * static witness; same shared helper never provides the expected values. */
public final class HotspotSupportLawGate {
    private static int n;
    private static void ck(boolean ok,String what){if(!ok)throw new AssertionError(what);n++;}
    private static void bit(double actual,double expected,String what){
        ck(Double.doubleToRawLongBits(actual)==Double.doubleToRawLongBits(expected),what+": "+Double.toHexString(actual)+" != "+Double.toHexString(expected));
    }
    private static double d(String[] t,int i){return Double.parseDouble(t[i]);}
    private static final double LEGACY_CAL=1.7*380/456*(.95/.95);
    private static void oracle(int j,double size,boolean ocean,int calderaType){
        // 09.17 V3 visible branch. Keep old literal formula, Java order.
        double t=j/(double)(6-1),base=456*(1.0-.3*t);
        double maxScale=Math.max(j<=3?1.95:1.0,.95*LEGACY_CAL);
        double widen=ocean?1.0:.95;
        double rmFactor=calderaType>=0?LEGACY_CAL:(ocean&&j<=3?1.95:1.0);
        bit(hotspotAgeBase(j),base,"age");
        bit(hotspotMaxScale(j),maxScale,"max scale");
        bit(hotspotPrescreen(hotspotAgeBase(j),1.19,hotspotMaxScale(j)),base*1.19*maxScale,"upper");
        bit(hotspotPrescreen(hotspotAgeBase(j),Math.sqrt(size),hotspotMaxScale(j)),base*Math.sqrt(size)*maxScale,"size prefilter");
        double rb=base*widen*Math.sqrt(size);
        bit(hotspotBaseRadius(hotspotAgeBase(j),widen,size),rb,"base radius");
        double visible=rb*rmFactor,actual=hotspotVisibleSupport(hotspotBaseRadius(hotspotAgeBase(j),widen,size),ocean,j,calderaType>=0);
        bit(actual,visible,"visible");
        // V3 bounds used the same formulas inline; AABB remains +8 model.
        bit(hotspotPrescreen(hotspotAgeBase(j),1.19,hotspotMaxScale(j))+8.0,
            456*(1.0-.3*(j/5.0))*1.19*Math.max(j<=3?1.95:1.0,.95*LEGACY_CAL)+8.0,"AABB upper");
        bit(hotspotPrescreen(hotspotAgeBase(j),Math.sqrt(size),hotspotMaxScale(j))+8.0,
            456*(1.0-.3*(j/5.0))*Math.sqrt(size)*Math.max(j<=3?1.95:1.0,.95*LEGACY_CAL)+8.0,"AABB size");
        bit(actual+8.0,456*(1.0-.3*(j/5.0))*widen*Math.sqrt(size)*rmFactor+8.0,"AABB support");
    }
    public static void main(String[] args)throws Exception{
        byte[] fixture=Files.readAllBytes(Path.of(args[0]));
        var sha=HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(fixture));
        ck(sha.equals("b582ed8cd639a770d21cbec64aab56e8b4019b349ac90532416cc1453c5c996e"),"independent static fixture SHA");
        bit(hotspotMaxSupport(),1.19*456*Math.max(.95*LEGACY_CAL,1.95),"global site reach");
        var sizes=new ArrayList<Double>();for(int i=0;i<=800;i++)sizes.add(.6+i*.001);
        for(double s:new double[]{.6,1.0,1.4}){sizes.add(Math.nextDown(s));sizes.add(s);sizes.add(Math.nextUp(s));}
        int synth=0;
        for(int j=0;j<=5;j++)for(double size:sizes){
            oracle(j,size,true,-1);synth++;
            for(int cal=-1;cal<=3;cal++){oracle(j,size,false,cal);synth++;}
        }
        int actual=0,young=0;
        var categories=new TreeMap<String,Integer>();
        for(String line:Files.readAllLines(Path.of(args[0]))){
            var t=line.split("\t");if(t.length!=15||!t[0].equals("ROW")||t[1].equals("seed"))continue;
            long seed=Long.parseLong(t[1]),gx=Long.parseLong(t[2]),gz=Long.parseLong(t[3]);int j=Integer.parseInt(t[4]);
            boolean ocean=t[7].startsWith("ocean_"),cal=t[7].startsWith("caldera_");
            double size=volcSize(hotspotKey(seed,gx,gz),j),base=hotspotAgeBase(j),max=hotspotMaxScale(j);
            double upper=hotspotPrescreen(base,1.19,max),pre=hotspotPrescreen(base,Math.sqrt(size),max);
            double support=hotspotVisibleSupport(hotspotBaseRadius(base,ocean?1.0:HS_LAND_WIDEN,size),ocean,j,cal);
            bit(upper,d(t,8),"native upper");bit(pre,d(t,9),"native size");
            bit(support,d(t,10),"native visible");
            bit(upper+8.0,d(t,11),"native AABB upper");bit(pre+8.0,d(t,12),"native AABB size");bit(support+8.0,d(t,13),"native AABB radius");
            boolean different=Double.doubleToRawLongBits(support)!=Double.doubleToRawLongBits(d(t,14));
            ck(different==(ocean&&j<=3),"descriptor radius must retain distinct island meaning");
            if(different)young++;
            categories.merge(t[7],1,Integer::sum);actual++;
        }
        ck(actual==147&&young==63&&categories.size()==6,"all native branches, cones subtype numeric-only");
        System.out.println("HOTSPOT_LAW_PASS synthetic="+synth+" native="+actual+" descriptorDistinct="+young+" branches="+categories+" checks="+n+"; cones-caldera numeric-only; independent V3 literals");
    }
}

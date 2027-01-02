package tw.experiment;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.*;
import tw.core.ZonalForcing;
import tw.geo.TectonicContext;

/** Read-only feasibility diagnostic of the existing dimensionless zonal
 * index on precisely the actual H3 two fixed windows. No new precipitation
 * solver, no budget authority, no change to H3 or real bed/water. */
public final class H4LatitudeFeasibility {
    private int checks;
    private void ck(boolean b,String m){if(!b)throw new AssertionError(m);checks++;}
    private static String h(double x){return Double.toHexString(x);}
    private void run(Path actual,Path output,boolean reverse)throws Exception{
        byte[] bytes=Files.readAllBytes(actual);
        String sha=HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
        ck(sha.equals("f6d3eca6705ccad69ca936abe2fc1d505d3523c897f2182ced206bc7e0050392"),"fixed H3 actual evidence");
        var rows=Files.readAllLines(actual);ck(rows.size()==707,"706 actual columns");
        var data=new LinkedHashMap<String,String>();var original=rows.subList(1,rows.size());
        for(String line:reverse?original.reversed():original){
            String[] r=line.split("\t",-1);
            long seed=Long.parseLong(r[1]);int x=Integer.parseInt(r[2]),z=Integer.parseInt(r[3]);
            ck(seed==6542668978087074185L||seed==42,"actual fixed seed");
            ck(r[8].equals("4")&&r[9].equals("1")&&r[15].equals("UNKNOWN"),"fixed assumed source and H0 unknown");
            double zModel=TectonicContext.modelCoordinate(z);
            var lat=ZonalForcing.backgroundAtModelZ(seed,zModel);
            double p=lat.precipitationIndex();
            ck(Double.doubleToRawLongBits(p)==Double.doubleToRawLongBits(ZonalForcing.latitudePrecipAt(seed,zModel)),"actual same existing index");
            ck(Double.isFinite(p)&&p>=0&&p<=1&&Double.isFinite(lat.upwindX())&&Double.isFinite(lat.upwindZ()),"dimensionless index/direction only");
            // Existing SeasonalWind raster is in 512 MODEL (256 world)
            // parent cells; record each column's parent, not a new wind value.
            int parentX=Math.floorDiv(x,256),parentZ=Math.floorDiv(z,256);
            String key=seed+":"+x+":"+z;
            String row=String.join("\t",r[0],r[1],r[2],r[3],h(zModel),h(lat.geographicLatitudeFraction()),
                    h(p),h(lat.upwindX()),h(lat.upwindZ()),Integer.toString(parentX),Integer.toString(parentZ));
            ck(data.put(key,row)==null,"unique actual H3 coordinate");
        }
        var out=new ArrayList<String>();
        out.add("window\tseed\tx\tz\tzModel\tgeographicLatitudeFraction\tprecipitationIndexDimensionless\tzonalUpwindX\tzonalUpwindZ\twindParentX\twindParentZ");
        for(String line:original){String[] r=line.split("\t",-1);out.add(data.get(r[1]+":"+r[2]+":"+r[3]));}
        Files.writeString(output,String.join("\n",out)+"\n",StandardCharsets.UTF_8);
        System.out.printf(Locale.ROOT,"H4_LATITUDE_FEASIBILITY_PASS columns=%d checks=%d; EXISTING_DIMENSIONLESS_INDEX_ONLY_NO_RAIN_OR_NEW_RULE%n",data.size(),checks);
    }
    public static void main(String[] args)throws Exception{
        if(args.length!=3||!List.of("forward","reverse").contains(args[2]))throw new IllegalArgumentException("actualH3TSV output forward|reverse");
        new H4LatitudeFeasibility().run(Path.of(args[0]),Path.of(args[1]),args[2].equals("reverse"));
    }
}

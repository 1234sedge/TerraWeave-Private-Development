package tw.core;
import java.security.MessageDigest;
import java.util.HexFormat;
import tw.geo.TectonicContext;

/** Exactly the same test source compiles against the old and new core.
 * All existing accessible numeric functions; no reflection or new method. */
public final class LegacyZonalReplay {
    private static final MessageDigest digest;
    static { try {digest=MessageDigest.getInstance("SHA-256");}catch(Exception e){throw new AssertionError(e);} }
    private static long count;
    private static void put(double... values) {
        for(double v:values){long b=Double.doubleToRawLongBits(v);for(int i=7;i>=0;i--)digest.update((byte)(b>>>(8*i)));count++;}
    }
    public static void main(String[]args) {
        long[] seeds={6542668978087074185L,42,-6139345139156314073L,0,Long.MIN_VALUE,Long.MAX_VALUE};
        for(long seed:seeds) {
            double phase=ZonalForcing.latitudePhase(seed);
            put(phase);
            for (int i=-128;i<=128;i++) {
                double z=TectonicContext.modelCoordinate(i*123457.0);
                var a=ZonalForcing.backgroundAtModelZ(seed,z);
                put(a.seed(),a.zModel(),a.phaseModel(),a.foldedLatitude(),a.geographicLatitudeFraction(),a.absoluteLatitudeDegrees(),a.polewardSign(),a.meanZonalTemperatureC(),a.seasonalRadiationProxy(),a.annualAbsorbedRadiationProxy(),a.precipitationIndex(),a.upwindX(),a.upwindZ(),ZonalForcing.latitudePrecipAt(seed,z),ZonalForcing.latitude01AtPhase(z,phase),ZonalForcing.wrapLat(z),ZonalForcing.hash01(seed,i,425));
            }
        }
        for(int i=0;i<=1024;i++){
            double g=i/1024.0;
            put(ZonalForcing.geoLat01(g),ZonalForcing.latitudePrecip(g),ZonalForcing.ebmZonalTemp(g));
            for(int c=0;c<=8;c++){
                double cont=c/8.0;
                put(ZonalForcing.seasonalAmplitudeC(g,cont));
                for(int s=-1;s<=1;s++) {
                    put(ZonalForcing.zonalPressureGradientProxy(g,s),ZonalForcing.dynSynopticRate(g,1-g,s,cont*2-1,cont-0.5,cont));
                }
            }
        }
        for(int i=-75;i<=70;i++) {
            put(ZonalForcing.waterSaturationPressureHpa(i));
            for(int h=-64;h<=512;h+=16)put(ZonalForcing.satSpecificHumidity(i,h));
        }
        System.out.println("LEGACY_ZONAL_PUBLIC_PACKAGE_BITS\t"+count+"\t"+HexFormat.of().formatHex(digest.digest()));
    }
}

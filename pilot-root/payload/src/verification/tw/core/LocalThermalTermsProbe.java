package tw.core;
import java.util.OptionalDouble;
/** TEST-ONLY partial research terms. Not a local climate state, not shore,
 * humidity, precipitation, actual pressure or hydrological authority.
 * Uses existing package-owned zonal EBM, no duplicate latitude model. */
public final class LocalThermalTermsProbe {
    private LocalThermalTermsProbe(){}
    public record Terms(double zonalShiftedReferenceTemperatureC,
            double seasonalAmplitudeFromGeometricContinentalityC,
            double possibleLapseCoolingLowC, double possibleLapseCoolingHighC,
            double plateauHeatLegacyProxyC,
            OptionalDouble actualSeaLevelTemperatureC,
            OptionalDouble actualLocalTemperatureC) {}
    public record PressureScenario(double metresPerWorldBlock,double seaReferenceHpa,double scaleHeightMetres){
        public PressureScenario {
            if(!Double.isFinite(metresPerWorldBlock)||metresPerWorldBlock<=0
                    ||!Double.isFinite(seaReferenceHpa)||seaReferenceHpa<=0
                    ||!Double.isFinite(scaleHeightMetres)||scaleHeightMetres<=0)
                throw new IllegalArgumentException("explicit positive finite research scale");
        }
        // Above-datum research scenario only. Do not settle below-datum
        // atmospheric height, physics, sea pressure or water status here.
        public OptionalDouble pressureHpa(double hAboveDatum){
            if(!Double.isFinite(hAboveDatum))throw new IllegalArgumentException("finite actual candidate relief");
            if(hAboveDatum<0)return OptionalDouble.empty();
            double altitude=hAboveDatum*metresPerWorldBlock;
            double pressure=seaReferenceHpa*Math.exp(-altitude/scaleHeightMetres);
            return Double.isFinite(altitude)&&Double.isFinite(pressure)&&pressure>0
                    ?OptionalDouble.of(pressure):OptionalDouble.empty();
        }
    }
    private static double smooth(double x){x=Math.max(0,Math.min(1,x));return x*x*(3-2*x);}
    public static Terms evaluate(ZonalForcing.LatitudeBackground latitude,double rossby,
            double geometricContinentality,double actualH0,double actualSmoothH0,double datum){
        if(latitude==null||!latitude.equals(ZonalForcing.backgroundAtModelZ(latitude.seed(),latitude.zModel()))
            ||!Double.isFinite(rossby)||Math.abs(rossby)>.125
            ||!Double.isFinite(geometricContinentality)||geometricContinentality<0||geometricContinentality>1
            ||!Double.isFinite(actualH0)||!Double.isFinite(actualSmoothH0)||datum!=63.0)
            throw new IllegalArgumentException("invalid zonal/geometry proxy input/legacy datum");
        double g=latitude.geographicLatitudeFraction(),gRaw=g-rossby;
        double gEff=Math.max(0,Math.min(1,gRaw));
        // Same thermal reference term as historical D1, excluding UNKNOWN coastDt.
        double zonal=ZonalForcing.ebmZonalTemp(gEff)+(gRaw>1?Math.max(-4,-24*(gRaw-1)):0);
        double amp=ZonalForcing.seasonalAmplitudeC(Math.max(0,Math.min(1,g-.85*rossby)),geometricContinentality);
        // Old lapse family spans this range, but exact lapse needs actual
        // sea-level T including coastDt. Legacy model 22m/worldBlock is an
        // explicit research hypothesis, not a final TW physical scale.
        double dh=Math.max(0,actualH0-datum);
        double lo=.143*.86*dh,hi=.143*(.86+.22)*dh;
        double plat=actualH0>100&&actualSmoothH0>125
                ?3.4*smooth((actualH0-100)/40)*smooth((actualSmoothH0-125)/135):0;
        return new Terms(zonal,amp,lo,hi,plat,OptionalDouble.empty(),OptionalDouble.empty());
    }
}

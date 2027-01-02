package tw.core;


/**
 * Terrain-independent latitude-band forcing in model coordinates. Both the
 * tectonic caldera model and terrain-aware climate use these same formulas.
 * The seed and position are explicit; no world scope, tile cache, or local
 * climate query may enter this upstream stage.
 *
 * <p>The EBM tables are initialized once and never mutated or exposed.
 */
public final class ZonalForcing {
    private static final double LATITUDE_PERIOD_MODEL_UNITS = 16000.0;

    private static final double EBM_OBLIQUITY_RAD = Math.toRadians(23.44);
    private static final double[] EBM_TZONAL = new double[257];
    private static final double[] EBM_QABS1 = new double[257];
    private static final double[] EBM_SABS = new double[257];
    // The original qDay inputs, before legacy absorption and harmonic fit.
    // Class initialization is the only writer; the arrays never escape.
    private static final double[][] TOA_DAILY_W_M2 = new double[24][257];
    private static final double LAT_CAP_G0 = 0.75 * (Math.asin(0.83) / 1.5707963267948966) + 0.2075;
    private static final double LAT_CAP_M0 = 0.477464829275686 / Math.sqrt(0.31110000000000004) + 0.25;
    private static final double LAT_CAP_DG = 1.0 - LAT_CAP_G0;
    private static final double LAT_CAP_A = LAT_CAP_M0 * 0.17000000000000004;
    private static final double LAT_CAP_B = 3.0 * LAT_CAP_DG - 2.0 * LAT_CAP_A;
    private static final double LAT_CAP_C = LAT_CAP_A - 2.0 * LAT_CAP_DG;

    static {
        initEbmLut();
    }

    private ZonalForcing() {
    }

    /** Dimensionless [0,1] background precipitation, not local orographic rainfall. */
    public static double latitudePrecipAt(long seed, double z) {
        return latitudePrecip(latitude01AtPhase(z, latitudePhase(seed)));
    }

    /**
     * Pure latitude-band forcing: no terrain, coastline, hydrology or local
     * climate. Coordinates are model z (twice horizontal world coordinates
     * after the existing world/model adapter). Latitude is a folded 0..1
     * game coordinate, not actual Earth latitude. Radiation and pressure
     * gradient are legacy proxies; wind components point upwind.
     */
    public record LatitudeBackground(long seed, double zModel, double phaseModel,
            double foldedLatitude, double geographicLatitudeFraction, double absoluteLatitudeDegrees,
            double polewardSign, double meanZonalTemperatureC, double seasonalRadiationProxy,
            double annualAbsorbedRadiationProxy, double precipitationIndex,
            double upwindX, double upwindZ) {}

    /** New background query; pure, finite model coordinate, no cache. The
     * existing latitudePrecipAt contract remains unchanged for volcanoes. */
    public static LatitudeBackground backgroundAtModelZ(long seed, double z) {
        if (!Double.isFinite(z)) throw new IllegalArgumentException("finite model z");
        double phase = latitudePhase(seed);
        double lat = latitude01AtPhase(z, phase);
        double g = geoLat01(lat);
        double pole = poleSignAtPhase(z, phase);
        double[] wind = new double[2];
        windUpwindGInto(g, pole, wind);
        return new LatitudeBackground(seed, z, phase, lat, g, 90.0 * g, pole,
                ebmZonalTemp(g), interpLut(EBM_QABS1, g), interpLut(EBM_SABS, g),
                latitudePrecipG(g), wind[0], wind[1]);
    }

    /**
     * Model daily-average incoming top-of-atmosphere shortwave, W/m²,
     * on a horizontal area. Same folded latitude and original EBM source
     * grid; 24 local seasonal slots (0 warm solstice, 12 cold solstice).
     * This is not surface/net radiation, actual local air temperature,
     * a global calendar, or a duration-integrated energy amount.
     * z is the existing horizontal MODEL coordinate, not world blocks.
     */
    public static double dailyMeanToaWm2AtModelZ(long seed, double z, int localSlot) {
        if (!Double.isFinite(z)) throw new IllegalArgumentException("finite model z");
        return dailyMeanToaWm2AtLatitudeFraction(
                geoLat01(latitude01AtPhase(z, latitudePhase(seed))), localSlot);
    }

    static double dailyMeanToaWm2AtLatitudeFraction(double g, int localSlot) {
        if (!Double.isFinite(g) || g < 0.0 || g > 1.0
                || localSlot < 0 || localSlot >= TOA_DAILY_W_M2.length)
            throw new IllegalArgumentException("latitude / local seasonal slot");
        double q = interpLut(TOA_DAILY_W_M2[localSlot], g);
        // Original near-pole/equinox trigonometry can leave a tiny negative
        // roundoff (observed ~-2.3e-14 W/m²). Only the physical new query
        // canonicalizes that residual: the old EBM receives the raw qDay.
        if (!Double.isFinite(q) || q < -1.0e-10)
            throw new IllegalStateException("invalid model daily TOA input");
        return Math.max(0.0, q);
    }

    /** Original seasonal amplitude kernel given *actual* supplied
     * continentality, not a substitute for terrain-aware continentality. */
    public static double seasonalAmplitudeC(double g, double continentality) {
        if (!Double.isFinite(g) || g < 0.0 || g > 1.0 || !Double.isFinite(continentality)
                || continentality < 0.0 || continentality > 1.0)
            throw new IllegalArgumentException("latitude / continentality");
        double c = clamp01(continentality);
        double omegaC = 2.4 + 19.6 * Math.pow(1.0 - c, 1.8);
        return interpLut(EBM_QABS1, g) / Math.sqrt(21.159999999999997 + omegaC * omegaC);
    }

    /** Seasonal background pressure-gradient proxy, for later wind
     * support, not the actual regional seasonal wind. */
    public static double zonalPressureGradientProxy(double g, int season) {
        if (!Double.isFinite(g) || g < 0.0 || g > 1.0 || season < -1 || season > 1)
            throw new IllegalArgumentException("latitude / season");
        return zonalSlpGradPoleward(g, season);
    }

    private static double poleSignAtPhase(double z, double phase) {
        double tz = wrapLat(z + phase);
        double u = (tz - 8000.0) / 8000.0;
        double au = Math.abs(u);
        double eqFade = sstep01(au / 0.025);
        double polFade = 1.0 - sstep01((au - 0.975) / 0.025);
        return (u >= 0.0 ? 1.0 : -1.0) * eqFade * polFade;
    }

    private static double zonalSlpGradPoleward(double g, int season) {
        double shiftAmp = 0.075 - 0.036 * sstep01((g - 0.45) / 0.35);
        double gShift = (double)season * shiftAmp * Math.sin(Math.PI * g);
        double ge = clamp01(g - gShift);
        double dSub = -2.0 * ((ge - 0.34) / 0.0256) * 11.5 * Math.exp(-Math.pow((ge - 0.34) / 0.16, 2.0));
        double dPolLow = 2.0 * ((ge - 0.84) / 0.0324) * 6.5 * Math.exp(-Math.pow((ge - 0.84) / 0.18, 2.0));
        double dPolar = -2.0 * ((ge - 1.0) / 0.019600000000000003) * 3.5 * Math.exp(-Math.pow((ge - 1.0) / 0.14, 2.0));
        double dEq = 2.0 * (ge / 0.0225) * 4.5 * Math.exp(-Math.pow(ge / 0.15, 2.0));
        return dSub + dPolLow + dPolar + dEq;
    }

    private static void windUpwindGInto(double g, double poleSign, double[] out2) {
        double vp, gam, denom, fReg;
        double pGradPole = zonalSlpGradPoleward(g, 0) + 14.0 * Math.exp(-Math.pow(g / 0.09, 2.0));
        double f = Math.sin(1.5707963267948966 * g);
        double fEff = Math.sqrt(f * f + (fReg = 0.32 * Math.exp(-Math.pow(g / 0.12, 2.0))) * fReg);
        double u = -fEff * pGradPole / Math.max(1.0E-6,
                denom = fEff * fEff + (gam = 0.22 * sstep01(g / 0.12) * (1.0 - sstep01((g - 0.86) / 0.14))) * gam);
        double spd = Math.sqrt(u * u + (vp = -gam * pGradPole / Math.max(1.0E-6, denom)) * vp);
        if (spd < 1.0E-9) { out2[0] = 1.0; out2[1] = 0.0; }
        else { out2[0] = -u / spd; out2[1] = -vp / spd * poleSign; }
    }

    static double latitudePhase(long seed) {
        return hash01(seed, 115L, 423L) * LATITUDE_PERIOD_MODEL_UNITS;
    }

    static double latitude01AtPhase(double z, double phase) {
        double t = wrapLat(z + phase);
        return Math.abs(t - 8000.0) / 8000.0;
    }

    private static void initEbmLut() {
        double sinObl = Math.sin(EBM_OBLIQUITY_RAD);
        double[] qMeanPhi = new double[257];
        double[] qHarm1Phi = new double[257];
        double[] sAbsPhi = new double[257];
        double[] xSin = new double[257];
        for (int i = 0; i <= 256; ++i) {
            double g = (double)i / 256.0;
            double phi = g * 1.5707963267948966;
            double sinP = Math.sin(phi);
            double cosP = Math.cos(phi);
            double tanP = cosP > 1.0E-8 ? sinP / cosP : 1.0E8;
            xSin[i] = sinP;
            double sumQ = 0.0;
            double sumQ1 = 0.0;
            for (int m = 0; m < 24; ++m) {
                double lam = Math.PI * 2 * (double)m / 24.0;
                double sinD = sinObl * Math.cos(lam);
                double cosD = Math.sqrt(Math.max(0.0, 1.0 - sinD * sinD));
                double tanD = sinD / Math.max(1.0E-8, cosD);
                double cosH0 = Math.max(-1.0, Math.min(1.0, -tanP * tanD));
                double h0 = Math.acos(cosH0);
                double qDay = 433.2197550961391 * (h0 * sinP * sinD + cosP * cosD * Math.sin(h0));
                TOA_DAILY_W_M2[m][i] = qDay;
                sumQ += qDay;
                sumQ1 += qDay * Math.cos(lam);
            }
            qMeanPhi[i] = sumQ / 24.0;
            qHarm1Phi[i] = 2.0 * sumQ1 / 24.0;
            double alpha = 0.3 + 0.4 * sstep01((90.0 * g - 54.0) / 30.0);
            sAbsPhi[i] = (1.0 - alpha) * qMeanPhi[i];
            EBM_SABS[i] = sAbsPhi[i];
            double qSemiEq = 24.0 * cosP * cosP;
            EBM_QABS1[i] = (1.0 - alpha) * Math.sqrt(qHarm1Phi[i] * qHarm1Phi[i] + qSemiEq * qSemiEq);
        }
        double s0Hat = 0.0;
        double s2Hat = 0.0;
        double s4Hat = 0.0;
        int XN = 512;
        for (int k = 0; k < 512; ++k) {
            double xm = ((double)k + 0.5) / 512.0;
            double gm = Math.asin(xm) / 1.5707963267948966;
            double sAbs = interpLut(sAbsPhi, gm);
            double xm2 = xm * xm;
            double p2 = 0.5 * (3.0 * xm2 - 1.0);
            double p4 = 0.125 * (35.0 * xm2 * xm2 - 30.0 * xm2 + 3.0);
            double dx = 0.001953125;
            s0Hat += sAbs * dx;
            s2Hat += 5.0 * sAbs * p2 * dx;
            s4Hat += 9.0 * sAbs * p4 * dx;
        }
        double t0 = (s0Hat - 203.0) / 2.06;
        double t2 = s2Hat / 4.82;
        double t4 = s4Hat / 11.260000000000002;
        for (int i = 0; i <= 256; ++i) {
            double x = xSin[i];
            double x2 = x * x;
            double p2 = 0.5 * (3.0 * x2 - 1.0);
            double p4 = 0.125 * (35.0 * x2 * x2 - 30.0 * x2 + 3.0);
            EBM_TZONAL[i] = t0 + t2 * p2 + t4 * p4;
        }
    }

    private static double interpLut(double[] lut, double g) {
        double u = Math.max(0.0, Math.min(1.0, g)) * 256.0;
        int i = (int)u;
        if (i >= 256) {
            return lut[256];
        }
        double f = u - (double)i;
        return lut[i] + (lut[i + 1] - lut[i]) * f;
    }

    static double wrapLat(double v) {
        double t = v % LATITUDE_PERIOD_MODEL_UNITS;
        return t < 0.0 ? t + LATITUDE_PERIOD_MODEL_UNITS : t;
    }

    private static double latitudePrecipG(double g) {
        double qSat = satSpecificHumidity(ebmZonalTemp(g), 63.0);
        double rate = dynSynopticRate(g, 0, 0.0);
        double pMm = 3500.0 * rate * (0.85 * qSat) * (1.0 + 0.35 * sstep01((g - 0.45) / 0.25));
        return clamp01(pMm / (pMm + 900.0));
    }

    private static double dynSynopticRate(double g, int season, double monsoonConv) {
        return dynSynopticRate(g, g, season, monsoonConv, 0.0, 0.0);
    }

    static double dynSynopticRate(double g, double gBaro, int season, double monsoonConv, double subHighAsym, double cont) {
        double gItcz = season > 0 ? 0.085 + 0.08 * sstep01((cont - 0.15) / 0.65) : (season < 0 ? -0.085 : 0.0);
        double subBeltEnv = 1.0 - sstep01((g - 0.36) / 0.1);
        double subAsymEff = subHighAsym * subBeltEnv;
        double gSub = 0.29 + (double)season * 0.06 + 0.02 * subAsymEff;
        double gStorm = 0.54 + (double)season * 0.035;
        double gStormEff = 0.65 * g + 0.35 * gBaro;
        double itczAscent = Math.exp(-Math.pow((g - gItcz) / 0.14, 2.0));
        double subAmp = Math.max(0.22, Math.min(1.55, 1.0 + 0.52 * subAsymEff - 0.35 * monsoonConv));
        double subDry = Math.exp(-Math.pow((g - gSub) / 0.095, 2.0)) * subAmp;
        double stormAscent = Math.exp(-Math.pow((gStormEff - gStorm) / 0.21, 2.0));
        double polarDry = sstep01((gBaro - 0.81) / 0.22);
        double eddyConvBoost = 1.0 + 0.85 * sstep01((gStormEff - 0.33) / 0.22) * (1.0 - 0.45 * polarDry);
        double rate = (0.022 + 0.044 * itczAscent + 0.045 * stormAscent - 0.017 * subDry) * eddyConvBoost * (1.0 - 0.36 * polarDry);
        if (season > 0) {
            rate += 0.036 * monsoonConv;
        } else if (season < 0) {
            rate *= 1.0 - 0.45 * monsoonConv;
        }
        return Math.max(0.004, Math.min(0.115, rate));
    }

    static double ebmZonalTemp(double g) {
        return interpLut(EBM_TZONAL, g);
    }

    static double geoLat01(double lat01) {
        double l;
        double d = l = lat01 < 0.0 ? 0.0 : Math.min(1.0, lat01);
        if (l <= 0.83) {
            return 0.75 * (Math.asin(l) / 1.5707963267948966) + 0.25 * l;
        }
        double t = (l - 0.83) / 0.17000000000000004;
        return Math.max(0.0, Math.min(1.0, LAT_CAP_G0 + t * (LAT_CAP_A + t * (LAT_CAP_B + t * LAT_CAP_C))));
    }

    static double latitudePrecip(double lat01) {
        return latitudePrecipG(geoLat01(lat01));
    }

    static double satSpecificHumidity(double tempC, double hBlocks) {
        double t = Math.max(-60.0, Math.min(55.0, tempC));
        double es = waterSaturationPressureHpa(t);
        double zMeters = 22.0 * Math.max(0.0, hBlocks - 63.0);
        double pAtm = 1013.25 * Math.exp(-zMeters / 8400.0);
        return 622.0 * es / Math.max(10.0, pAtm - 0.378 * es);
    }

    /** Existing Bolton liquid-water scalar law in hPa. Legacy caller owns
     * its historical clamp; a new explicit thermodynamic diagnostic owns
     * its own validated physical range and pressure, not this old policy. */
    static double waterSaturationPressureHpa(double tempC) {
        return 6.112 * Math.exp(17.67 * tempC / (tempC + 243.5));
    }

    static double hash01(long seed, long a, long b) {
        long h = seed * -7046029254386353131L + a * -4658895280553007687L + b;
        h ^= h >>> 30;
        h *= -7723592293110705685L;
        h ^= h >>> 27;
        return (double)((h *= -4658895280553007687L) >>> 11) * (double)1.110223E-16f;
    }
    private static double sstep01(double t) {
        t=t<0.0?0.0:(t>1.0?1.0:t);return t*t*(3.0-2.0*t);
    }
    private static double clamp01(double v){return v<0.0?0.0:(v>1.0?1.0:v);}
}

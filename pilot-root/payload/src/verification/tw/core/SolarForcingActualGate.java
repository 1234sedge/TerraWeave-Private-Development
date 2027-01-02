package tw.core;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import tw.geo.TectonicContext;
import tw.surface.SurfaceContract;

/** Actual single-source daily TOA research gate. No local surface/air/weather inference. */
public final class SolarForcingActualGate {
    private static final int N = 256, SLOTS = 24, SUBDIVISIONS = 256, INTEGRAL_N = 65536;
    private static final long GOLD = 6542668978087074185L;
    private static final double SOLAR = 1361.0, SIN_EPS = StrictMath.sin(StrictMath.toRadians(23.44));
    private static final double BOUND = 0.10;
    private int checks, expectedRejects;

    private void check(boolean ok, String reason) {
        ++checks;
        if (!ok) throw new AssertionError(reason);
    }

    private void bits(double actual, double expected, String reason) {
        ++checks;
        if (Double.doubleToRawLongBits(actual) != Double.doubleToRawLongBits(expected))
            throw new AssertionError(reason + " expected=" + hex(expected) + " actual=" + hex(actual));
    }

    private void reject(Runnable action) {
        try { action.run(); } catch (IllegalArgumentException good) { ++expectedRejects; return; }
        throw new AssertionError("expected IllegalArgumentException");
    }

    private static String hex(double d) { return Double.toHexString(d); }

    // Historical exact source-text oracle. No new production formula or legacy consumer.
    private static double oldRaw(double g, int m) {
        double phi = g * 1.5707963267948966;
        double sinP = Math.sin(phi), cosP = Math.cos(phi);
        double tanP = cosP > 1.0E-8 ? sinP / cosP : 1.0E8;
        double lam = Math.PI * 2 * (double)m / 24.0;
        double sinD = Math.sin(Math.toRadians(23.44)) * Math.cos(lam);
        double cosD = Math.sqrt(Math.max(0.0, 1.0 - sinD * sinD));
        double tanD = sinD / Math.max(1.0E-8, cosD);
        double cosH0 = Math.max(-1.0, Math.min(1.0, -tanP * tanD));
        double h0 = Math.acos(cosH0);
        return 433.2197550961391 * (h0 * sinP * sinD + cosP * cosD * Math.sin(h0));
    }

    // Independent physics: clipped zenith projection a+b*cos(hour-angle).
    // No tan cap, no source interpolation, explicit polar-day/night cases.
    private static double a(double g, int slot) {
        return StrictMath.sin(g * StrictMath.PI / 2) * SIN_EPS * StrictMath.cos(StrictMath.PI * 2 * slot / SLOTS);
    }
    private static double b(double g, int slot) {
        double sinD = SIN_EPS * StrictMath.cos(StrictMath.PI * 2 * slot / SLOTS);
        return StrictMath.cos(g * StrictMath.PI / 2) * StrictMath.sqrt(1 - sinD * sinD);
    }
    private static double analytic(double a, double b) {
        if (a + b <= 0.0) return 0.0;
        if (a - b >= 0.0 || b == 0.0) return SOLAR * Math.max(0.0, a);
        double h = StrictMath.acos(-a / b);
        return SOLAR / StrictMath.PI * (h * a + b * StrictMath.sin(h));
    }

    private static double integral(double a, double b, double[] cosHour) {
        double sum = 0.0;
        for (double ch : cosHour) sum += Math.max(0.0, a + b * ch);
        return SOLAR * sum / cosHour.length;
    }

    private void physical(double q) {
        check(Double.isFinite(q) && q >= 0.0 && q <= SOLAR &&
                (q != 0.0 || Double.doubleToRawLongBits(q) == 0L), "nonnegative finite TOA W/m²");
    }

    private void allNodesAndContinuousSweep() {
        final double[] cosHour = new double[INTEGRAL_N];
        for (int i = 0; i < cosHour.length; i++)
            cosHour[i] = StrictMath.cos(-StrictMath.PI + (2 * StrictMath.PI * (i + .5)) / INTEGRAL_N);
        double[][] old = new double[SLOTS][N + 1];
        double worstAnalytic = 0.0, worstIntegral = 0.0, worstContinuous = 0.0, worstSlope = 0.0;
        int neg = 0, actualNight = 0, mixedNight = 0, worstK = 0, worstSlot = 0;
        for (int m = 0; m < SLOTS; m++) {
            for (int i = 0; i <= N; i++) {
                double g = i / (double)N, raw = oldRaw(g,m);
                old[m][i] = raw;
                double q = ZonalForcing.dailyMeanToaWm2AtLatitudeFraction(g,m);
                double aa = a(g,m), bb = b(g,m), exact = analytic(aa,bb), integrated = integral(aa,bb,cosHour);
                physical(q);
                bits(q, Math.max(0.0,raw), "original qDay source node");
                if (raw < 0) { ++neg; check(raw >= -1e-10 && q == 0.0,"only tiny negative source residual"); }
                if (aa + bb <= 0) { ++actualNight; bits(q,0.0,"node polar night"); }
                double ea = Math.abs(q-exact), ei = Math.abs(q-integrated);
                worstAnalytic = Math.max(worstAnalytic,ea); worstIntegral = Math.max(worstIntegral,ei);
                check(ea <= 3e-10 && ei <= 1e-5,"independent node astronomy/quadrature");
                if (i > 0) worstSlope = Math.max(worstSlope, N*Math.abs(raw-old[m][i-1]));
                System.out.println("NODE\t"+m+"\t"+i+"\t"+hex(g)+"\t"+hex(raw)+"\t"+hex(q)+"\t"+hex(exact)+"\t"+hex(integrated));
            }
        }
        check(neg > 0,"actual original signed near-pole residual exercised");
        check(worstSlope <= 681.0,"legacy grid slope bounded");
        for(int m = 0; m < SLOTS; m++) {
            for(int k = 0; k <= N*SUBDIVISIONS; k++) {
                double g = k / (double)(N*SUBDIVISIONS), u = g*N;
                int i=(int)u;
                double raw=i>=N ? old[m][N] : old[m][i]+(old[m][i+1]-old[m][i])*(u-i);
                double q=ZonalForcing.dailyMeanToaWm2AtLatitudeFraction(g,m);
                physical(q);bits(q,Math.max(0.0,raw),"original node interpolation exact");
                double aa=a(g,m), bb=b(g,m), exact=analytic(aa,bb), err=Math.abs(q-exact);
                if (err > worstContinuous) { worstContinuous=err;worstK=k;worstSlot=m; }
                check(err <= BOUND,"preregistered 0.10 W/m² continuous envelope");
                if(aa+bb<=0 && q>0) ++mixedNight;
            }
        }
        // Combined derivative bound extends the dense dyadic grid maximum
        // to every continuous g at most half of one sweep interval away.
        double guard=(SOLAR*StrictMath.PI/2 + worstSlope)/(2*N*SUBDIVISIONS);
        check(worstContinuous + guard <= BOUND,"continuous between fine samples bound");
        System.out.println("GRID_SUMMARY\t"+((N+1)*SLOTS)+"\t"+(SLOTS*(N*SUBDIVISIONS+1))+"\t"+neg+"\t"+actualNight+"\t"+mixedNight+"\t"+hex(worstAnalytic)+"\t"+hex(worstIntegral)+"\t"+hex(worstContinuous)+"\t"+worstSlot+"\t"+worstK+"\t"+hex(worstSlope)+"\t"+hex(guard));
        double equatorWarm=ZonalForcing.dailyMeanToaWm2AtLatitudeFraction(0,0);
        bits(equatorWarm,ZonalForcing.dailyMeanToaWm2AtLatitudeFraction(0,12),"equator warm/cold symmetry");
        check(ZonalForcing.dailyMeanToaWm2AtLatitudeFraction(1,0)>541.0,"pole local warm solstice");
        bits(ZonalForcing.dailyMeanToaWm2AtLatitudeFraction(1,12),0.0,"pole local cold solstice night");
    }

    private record Point(String role, int x, int z, double oldG, double bed) {}
    private static int compare(Point x, Point y) {
        int r=x.role.compareTo(y.role);if(r!=0)return r;
        r=Integer.compare(x.x,y.x);return r!=0?r:Integer.compare(x.z,y.z);
    }

    private List<Point> actualPoints(Path wind, Path root) throws Exception {
        Map<String,Double> leaves = new HashMap<>();
        ArrayList<Point> points = new ArrayList<>();
        int identity=0;
        for(String line:Files.readAllLines(wind)) {
            String[] r=line.split("\t");
            if(r[0].equals("H0_ID")) {
                check(r.length>=6 && r[1].equals("09-public-macro-map") && Long.parseLong(r[2])==GOLD &&
                        r[3].equals("overworld") && r[4].equals("reference"),"frozen WorldKey identity");
                identity++;
            }
            if(r[0].equals("H0_LEAF")) leaves.put(r[1]+","+r[2],Double.valueOf(r[4]));
            if(r[0].equals("WIND") && r[3].equals("1")) {
                int x=Math.addExact(Math.multiplyExact(256,Integer.parseInt(r[1])),128);
                int z=Math.addExact(Math.multiplyExact(256,Integer.parseInt(r[2])),128);
                points.add(new Point("WIND_PARENT",x,z,Double.valueOf(r[4]),Double.valueOf(r[6])));
            }
        }
        check(identity==1 && leaves.size()==321 && points.size()==33,"33 real parents and original H0 support");
        for(Point p:points)bits(leaves.get(p.x+","+p.z),p.bed,"actual frozen parent source");
        Map<Integer,Point> rows=new TreeMap<>();
        int rootCols=0;
        for(String line:Files.readAllLines(root)) {
            String[] r=line.split("\t"); if(!r[0].equals("PATCH_H0"))continue;
            int x=Integer.parseInt(r[1]),z=Integer.parseInt(r[2]);
            check(r[5].equals("RESOLVED_H0")&&r[7].equals("UNKNOWN"),"root H0 only; actual water unknown");
            ++rootCols;
            if(x==21760) {
                check(rows.put(z,new Point("ROOT_Z_ROW",x,z,Double.NaN,Double.valueOf(r[6])))==null,"root row unique");
            }
        }
        check(rootCols==289&&rows.size()==17,"original complete root fine area, one representative per latitude");
        points.addAll(rows.values());points.sort(SolarForcingActualGate::compare);
        return List.copyOf(points);
    }

    private String actual(Point p, int slot) {
        SurfaceContract.Column col=new SurfaceContract.Column(p.x,p.z);
        double z=TectonicContext.modelCoordinate(col.z());
        double g=ZonalForcing.geoLat01(ZonalForcing.latitude01AtPhase(z,ZonalForcing.latitudePhase(GOLD)));
        if(!Double.isNaN(p.oldG))bits(g,p.oldG,"same real OLD wind latitude");
        double q=ZonalForcing.dailyMeanToaWm2AtModelZ(GOLD,z,slot);
        bits(q,ZonalForcing.dailyMeanToaWm2AtLatitudeFraction(g,slot),"single authority model adapter");
        check(Math.abs(q-analytic(a(g,slot),b(g,slot)))<=BOUND,"real own model row physics");
        physical(q);
        return "ACTUAL\t"+p.role+"\t"+p.x+"\t"+p.z+"\t"+hex(z)+"\t"+hex(g)+"\t"+slot+"\t"+hex(q)+"\t"+hex(p.bed)+"\tUNKNOWN\tUNKNOWN\tUNKNOWN\tUNKNOWN";
    }

    private void realAndOrder(Path wind,Path root) throws Exception {
        System.out.println("IDENTITY\t09-public-macro-map\t"+GOLD+"\toverworld\treference\tMODEL_DAILY_TOA_LOCAL_SLOT_V1\tW/m²");
        List<Point> points=actualPoints(wind,root);
        Map<String,String> first=new TreeMap<>();
        for(Point p:points)for(int m=0;m<SLOTS;m++) {
            String key=p.role+","+p.x+","+p.z+","+m;
            check(first.put(key,actual(p,m))==null,"same source coordinate scope unique");
        }
        check(first.size()==1200,"true fixed actual points x slots");
        var reversed=new ArrayList<>(points);Collections.reverse(reversed);
        for(Point p:reversed)for(int m=SLOTS-1;m>=0;m--)
            check(first.get(p.role+","+p.x+","+p.z+","+m).equals(actual(p,m)),"reverse read exact");
        for(String row:first.values())System.out.println(row);
        final int[] coords={-6894,-6893, -9600,0,12345,-30000000,30000000};
        final long[] seeds={GOLD,42,-6139345139156314073L,Long.MIN_VALUE,Long.MAX_VALUE};
        for(long seed:seeds)for(int wz:coords) {
            double z=TectonicContext.modelCoordinate(wz);
            for(int m=0;m<SLOTS;m++) {
                double q=ZonalForcing.dailyMeanToaWm2AtModelZ(seed,z,m);
                physical(q);
                double g=ZonalForcing.geoLat01(ZonalForcing.latitude01AtPhase(z,ZonalForcing.latitudePhase(seed)));
                bits(q,ZonalForcing.dailyMeanToaWm2AtLatitudeFraction(g,m),"cross-seed source");
                System.out.println("COORD\t"+seed+"\t"+wz+"\t"+m+"\t"+hex(g)+"\t"+hex(q));
            }
        }
        for(int m=0;m<SLOTS;m++) {
            double z1=TectonicContext.modelCoordinate(-6894),z2=TectonicContext.modelCoordinate(-6893);
            double q1=ZonalForcing.dailyMeanToaWm2AtModelZ(GOLD,z1,m),q2=ZonalForcing.dailyMeanToaWm2AtModelZ(GOLD,z2,m);
            check(Math.abs(q1-q2)<=0.448,"local slot across folded near-pole adjacent world columns");
            System.out.println("SEAM\t"+m+"\t"+hex(q1)+"\t"+hex(q2));
        }
        // Read-only concurrency independent of diagnostic counters: each task
        // returns exact same vector, not shared mutable per-request state.
        Callable<List<Long>> job=()->{
            ArrayList<Long> v=new ArrayList<>();
            for(long seed:seeds)for(int wz:coords)for(int m=0;m<SLOTS;m++)
                v.add(Double.doubleToRawLongBits(ZonalForcing.dailyMeanToaWm2AtModelZ(seed,TectonicContext.modelCoordinate(wz),m)));
            return v;
        };
        List<Long> expect=job.call();
        try(var pool=Executors.newFixedThreadPool(2)) {
            var a=pool.submit(job);var b=pool.submit(job);
            check(a.get().equals(expect)&&b.get().equals(expect),"two simultaneous immutable queries");
        }
        System.out.println("ACTUAL_ORDER_THREADS_PASS\t"+first.size()+"\t"+expect.size()+"\t2");
    }

    private void edgeCases() {
        for(double g:new double[]{Double.NaN,Double.POSITIVE_INFINITY,Double.NEGATIVE_INFINITY,Math.nextDown(0.0),Math.nextUp(1.0)})
            reject(()->ZonalForcing.dailyMeanToaWm2AtLatitudeFraction(g,0));
        for(int m:new int[]{-1,24,Integer.MIN_VALUE,Integer.MAX_VALUE}) {
            reject(()->ZonalForcing.dailyMeanToaWm2AtLatitudeFraction(0.0,m));
            reject(()->ZonalForcing.dailyMeanToaWm2AtModelZ(GOLD,0.0,m));
        }
        for(double z:new double[]{Double.NaN,Double.NEGATIVE_INFINITY,Double.POSITIVE_INFINITY})
            reject(()->ZonalForcing.dailyMeanToaWm2AtModelZ(GOLD,z,0));
        reject(()->TectonicContext.modelCoordinate(Math.nextUp(TectonicContext.MAX_ABSOLUTE_WORLD_COORDINATE)));
        reject(()->TectonicContext.modelCoordinate(Math.nextDown(-TectonicContext.MAX_ABSOLUTE_WORLD_COORDINATE)));
        for(double g:new double[]{-0.0,0.0,Math.nextUp(0.0),Math.nextDown(1.0),1.0})
            for(int m=0;m<SLOTS;m++)physical(ZonalForcing.dailyMeanToaWm2AtLatitudeFraction(g,m));
    }

    public static void main(String[] args) throws Exception {
        if(args.length!=2)throw new IllegalArgumentException("wind.tsv root.tsv");
        SolarForcingActualGate t=new SolarForcingActualGate();
        t.allNodesAndContinuousSweep();
        t.realAndOrder(Path.of(args[0]),Path.of(args[1]));
        t.edgeCases();
        System.out.println("DAILY_TOA_SINGLE_SOURCE_ACTUAL_PASS\t"+t.checks+"\t"+t.expectedRejects+"\tRESEARCH_MODEL_TOA_ONLY_ACTUAL_SURFACE_AIR_WATER_RAIN_UNKNOWN");
    }
}

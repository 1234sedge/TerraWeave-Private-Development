package tw.geo;
import java.util.OptionalDouble;
import tw.core.WorldKey;
import static tw.geo.PlateGeometry.*;
import static tw.geo.VolcanicSources.*;
import static tw.geo.PairCrust.bell;

/** Original visible volcanic profiles, no base-height recursion. Hotspot and
 * arc stations are the same previously proven source authority. */
final class VolcanicRelief {
    private VolcanicRelief(){}
    private static void checkQuery(WorldKey world,Scratch w,double x,double z){
        if(world.seed()!=w.seed||!Double.isFinite(x)||!Double.isFinite(z)||Math.abs(x)>60_000_000.0||Math.abs(z)>60_000_000.0)
            throw new IllegalArgumentException("visible volcanic public model query outside domain or wrong owner");
    }
static OptionalDouble hotspots(WorldKey world,Scratch w,double x,double z) {
        checkQuery(world,w,x,z);return hotspotsImpl(world,w,x,z);
    }
    static OptionalDouble hotspotsClimate(WorldKey world,Scratch w,MacroGrid4.SupportQuery q){
        MacroGrid4.requireSupport(world,w,q);return hotspotsImpl(world,w,q.x,q.z);
    }
    private static OptionalDouble hotspotsImpl(WorldKey world,Scratch w,double x,double z){
        long seed=world.seed();
        double maxRm = hotspotMaxSupport();
        
        long gx0 = (long) Math.floor(x / HotspotSource.GRID), gz0 = (long) Math.floor(z / HotspotSource.GRID);
        double coneSum4 = 0.0;
        double pedSum4 = 0.0;
        double calDepSum = 0.0;
        double[] crat = null;   // 0082 落在火山口里的锥：{c⁴, 口深, j, 保留} × n——两遍：先 L⁴ 融锥，再按 c⁴/coneSum4 占比挖火山口
        int nc = 0;
        var win=HotspotSource.window(w,gx0,gz0,true);
        for(var unknown:win.unknown()){
            double dx=x-unknown.x(),dz=z-unknown.z();
            if(dx*dx+dz*dz<=10300.0*10300.0)return OptionalDouble.empty();
        }
        for(var hsr:win.reachableActive().orElseThrow()){
            long vkey=hotspotKey(seed,hsr.gx(),hsr.gz());
            double hx=hsr.x(),hz=hsr.z();
            double ox=x-hx,oz=z-hz,siteReach=hsr.maxChainDistance()+maxRm;
            if(ox*ox+oz*oz>siteReach*siteReach)continue;
            double amp = hsr.amplitude();
            double siteCalRr = Double.POSITIVE_INFINITY;
            double olderCraterRetain = 1.0;
            for (int j = 0; j < hsr.chain().size(); j++) {
                var center=hsr.chain().get(j);double cx=center.x(),cz=center.z();
                double dx = x - cx, dz = z - cz, d2 = dx * dx + dz * dz;
                double rbMax = hotspotAgeBase(j);
                double maxScaleJ = hotspotMaxScale(j);
                double rmMaxUpper = hotspotPrescreen(rbMax,1.19,maxScaleJ);
                if (d2 >= rmMaxUpper * rmMaxUpper) continue;
                double sz = volcSize(vkey, j);
                double rmMax = hotspotPrescreen(rbMax,Math.sqrt(sz),maxScaleJ);
                if (d2 >= rmMax * rmMax) continue;
                var cg=VolcanicMemo.geo(world,w,cx,cz);if(cg.isEmpty())return OptionalDouble.empty();
                boolean isOcean=ocean(cg.orElseThrow());
                double widen = isOcean ? 1.0 : HS_LAND_WIDEN;
                boolean oceanIsl = isOcean && j <= 3;
                int ck = !isOcean ? calderaKind(vkey,cg.orElseThrow()) : -1;
                boolean isCal = ck >= 0;
                double rb = hotspotBaseRadius(rbMax,widen,sz);
                double rm = hotspotVisibleSupport(rb,isOcean,j,isCal);
                if (d2 >= rm * rm) continue;
                double dist = Math.sqrt(d2);
                double ampScale = isOcean ? 1.0 : HS_LAND_AMP;
                double subFactor = subside(j);
                if (isCal) {
                    // 0090/0.7.0 硅铝质破火山口序列（黄石—蛇河平原）：高原走 L⁴ 融合，环形断层深度随 j 侵蚀变浅
                    double rr = dist / (rb * CAL_W);
                    if (rr < 1.0) {
                        if (j == 0) siteCalRr = rr;
                        double a = amp * ampScale * subFactor * sz * CAL_H;
                        double shp = craterShape(vkey, j, Math.atan2(z - cz, x - cx));
                        double cr = rb * CAL_W;
                        double calPlat = a * (1.0 - smoothstep(j >= 3 ? 0.35 : 0.45, 1.0, rr));
                        double calFull = a * calderaShape(rr, rr / (1 + 0.6 * (shp - 1)), ck, (x - cx) / cr, (z - cz) / cr, vkey, j);
                        double cp2 = calPlat * calPlat;
                        coneSum4 += cp2 * cp2;
                        double depRetain = j == 0 ? 1.0 : olderCraterRetain;
                        calDepSum += (calFull - calPlat) * depRetain;
                        if (j == 0) olderCraterRetain *= smoothstep(0.35, 0.72, rr);
                        else if (j == 1) olderCraterRetain *= smoothstep(0.28, 0.58, rr);
                    }
                    continue;
                }
                double calAtten = (j > 0 && siteCalRr < 0.95) ? smoothstep(0.55, 0.95, siteCalRr) : 1.0;
                if (calAtten <= 1e-6) continue;
                if (oceanIsl) {
                    double a = amp * ampScale * subFactor * sz;
                    double thOff = 6.2831853 * unit(mix(vkey, 0x151A0L + j));
                    double dOff = (0.20 + 0.16 * unit(mix(vkey, 0x151A1L + j))) * rb;
                    double px = cx + dOff * Math.cos(thOff), pz = cz + dOff * Math.sin(thOff);
                    double angP = Math.atan2(z - pz, x - px);
                    double islLobe = 1.0 + 0.20 * Math.sin(2 * angP + 6.2831853 * unit(mix(vkey, 0x151A2L + j)))
                        + 0.12 * Math.sin(3 * angP + 6.2831853 * unit(mix(vkey, 0x151A3L + j)))
                        + 0.06 * Math.sin(4 * angP + 6.2831853 * unit(mix(vkey, 0x151A4L + j)));
                    double pdx = x - px, pdz = z - pz;
                    double rP = Math.sqrt(pdx * pdx + pdz * pdz) / (1.12 * rb * islLobe);
                    double ped = 0;
                    if (rP < 1.0) {
                        double bP = bell(rP);
                        ped = (j == 3 ? 0.62 : 1.0) * 0.78 * a * (bP * (1.0 - 0.34 * bP) / 0.66) * calAtten;
                        double p2 = ped * ped;
                        pedSum4 += p2 * p2;
                    }
                    double r = dist / rb;
                    double rCone = r / 0.60;
                    if (rCone < 1.0) {
                        double cone = 0.44 * a * (0.55 * bell(rCone) + 0.45 * Math.pow(1.0 - rCone, 1.65));
                        double ang = Math.atan2(z - cz, x - cx);
                        double shp = craterShape(vkey, j, ang), re = r / shp, rcj = craterRadius(vkey, j);
                        double craterRetain = j == 0 ? 1.0 : olderCraterRetain;
                        if (re < rcj && craterRetain > 1e-4) {
                            double shpC = 1 + (shp - 1) * smoothstep(0, 0.6 * rcj, r);
                            double rRim = Math.min(0.99, (rcj * shpC) / 0.60);
                            double rimH = 0.44 * a * (0.55 * bell(rRim) + 0.45 * Math.pow(1.0 - rRim, 1.65));
                            if (rimH < cone) cone = cone + (rimH - cone) * craterRetain;
                        }
                        cone *= volcanicBarrancos(vkey, j, rCone, re, rcj, ang, false);
                        cone *= calAtten;
                        double c2 = cone * cone, c4 = c2 * c2;
                        coneSum4 += c4;
                        if (re < 1.6 * rcj && craterRetain > 1e-4) {
                            if (crat == null) crat = new double[32];
                            if (nc < 8) {
                                crat[nc * 4] = c4;
                                crat[nc * 4 + 1] = a * craterDepth(vkey, j, re, ang, 0.8 * rcj * rb / Math.max(1, a)) * calAtten * craterRetain;
                                crat[nc * 4 + 2] = j;
                                nc++;
                            }
                        }
                    }
                    if (j == 0) olderCraterRetain *= smoothstep(0.22, 0.52, r);
                    else if (j == 1) olderCraterRetain *= smoothstep(0.16, 0.38, r);
                    continue;
                }
                double r = dist / rb;
                if (r < 1) {
                    double a = amp * ampScale * subFactor * sz, cone = a * hsShape(r, widen);
                    double ang = Math.atan2(z - cz, x - cx);
                    double shp = craterShape(vkey, j, ang), re = r / shp, rcj = craterRadius(vkey, j);   // 0082 火山口轮廓不规则
                    double craterRetain = j == 0 ? 1.0 : olderCraterRetain;
                    if (re < rcj && !isOcean && craterRetain > 1e-4) {
                        // 0084 陆上锥（含凹形分量）先在口沿高度截平再挖（同岛弧层状火山），被年轻锥掩埋的老锥平滑退化为索马肩脊而不留假平台
                        double shpC = 1 + (shp - 1) * smoothstep(0, 0.6 * rcj, r);
                        double rimH = a * hsShape(Math.min(0.99, rcj * shpC), widen);
                        if (rimH < cone) cone = cone + (rimH - cone) * craterRetain;
                    }
                    if (!isOcean) {
                        cone *= volcanicBarrancos(vkey, j, r, re, rcj, ang, false);
                    }
                    cone *= calAtten;
                    double c2 = cone * cone, c4 = c2 * c2;
                    coneSum4 += c4;
                    if (re < 1.6 * rcj && craterRetain > 1e-4) {   // 含缺口
                        if (crat == null) crat = new double[32];
                        if (nc < 8) { crat[nc * 4] = c4; crat[nc * 4 + 1] = a * craterDepth(vkey, j, re, ang, 0.8 * rcj * rb / Math.max(1, a)) * calAtten * craterRetain; crat[nc * 4 + 2] = j; nc++; }
                    }
                    if (j == 0) olderCraterRetain *= smoothstep(0.22, 0.52, r);
                    else if (j == 1) olderCraterRetain *= smoothstep(0.16, 0.38, r);
                }
            }
        }
        double sum = (coneSum4 > 0.0 ? Math.pow(coneSum4, 0.25) : 0.0)
            + (pedSum4 > 0.0 ? Math.pow(pedSum4, 0.25) : 0.0)
            + calDepSum;
        // 0082 老火山口按本锥 L⁴ 占比挖（≥0.55 全深、≤0.35 不挖），活火山全深——慢速板块叠加复合火山保留主峰口而不乱咬老坑
        for (int k = 0; k < nc; k++) {
            double share = coneSum4 > 1e-18 ? crat[k * 4] / coneSum4 : 0.0;
            int jj = (int) crat[k * 4 + 2];   // 活火山（链上最年轻）不会被盖住，全深
            sum -= crat[k * 4 + 1] * (jj == 0 ? 1.0 : smoothstep(0.35, 0.55, share));
        }
        return OptionalDouble.of(sum);
    }

static OptionalDouble arcVolcanoes(WorldKey world,Scratch owner,double x,double z) {
        checkQuery(world,owner,x,z);return arcImpl(world,owner,x,z);
    }
    static OptionalDouble arcClimate(WorldKey world,Scratch owner,MacroGrid4.SupportQuery q){
        MacroGrid4.requireSupport(world,owner,q);return arcImpl(world,owner,q.x,q.z);
    }
    private static OptionalDouble arcImpl(WorldKey world,Scratch owner,double x,double z){
        long gx0 = (long) Math.floor(x / ARC_GRID), gz0 = (long) Math.floor(z / ARC_GRID);
        long seed=world.seed();
        double coneSum4 = 0.0;
        double pedSum4 = 0.0;
        double[] crat = null;
        int nc = 0;
        double xMin=gx0*ARC_GRID,xMax=xMin+ARC_GRID,zMin=gz0*ARC_GRID,zMax=zMin+ARC_GRID;
        for(long gz=gz0-1;gz<=gz0+1;gz++)for(long gx=gx0-1;gx<=gx0+1;gx++){
            var key=arcKey(seed,gx,gz);if(key.prob()>=.60)continue;
            double sx=key.xModel(),sz=key.zModel();
            if(gx!=gx0||gz!=gz0){
                double ddx=Math.max(0.0,Math.max(xMin-sx,sx-xMax)),ddz=Math.max(0.0,Math.max(zMin-sz,sz-zMax));
                if(ddx*ddx+ddz*ddz>=640.0*640.0)continue;
            }
            double dx=x-sx,dz=z-sz;if(dx*dx+dz*dz>=590.0*590.0)continue;
            var station=VolcanicMemo.arc(world,owner,gx,gz);
            if(station.status()==Status.UNRESOLVED)return OptionalDouble.empty();
            if(station.descriptor().isEmpty())continue;
            var v=station.descriptor().orElseThrow();
            double q=Math.sqrt(dx*dx+dz*dz)/v.radiusModel();int j=v.age();long vk=v.key();
            if (v.ocean()) {
                if (q >= 2.45) continue;
                double thOff = 6.2831853 * unit(mix(vk, 0xA2C4L));
                double dOff = (0.16 + 0.14 * unit(mix(vk, 0xA2C5L))) * v.radiusModel();
                double px = v.xModel() + dOff * Math.cos(thOff), pz = v.zModel() + dOff * Math.sin(thOff);
                double angP = Math.atan2(z - pz, x - px);
                double islLobe = 1.0 + 0.22 * Math.sin(2 * angP + 6.2831853 * unit(mix(vk, 0xA2C6L)))
                    + 0.12 * Math.sin(3 * angP + 6.2831853 * unit(mix(vk, 0xA2C7L)));
                double rP = Math.sqrt((x - px) * (x - px) + (z - pz) * (z - pz)) / (1.55 * v.radiusModel() * islLobe);
                if (rP < 1.0) {
                    double bP = bell(rP);
                    double ped = 0.52 * v.peakY() * (bP * (1.0 - 0.34 * bP) / 0.66);
                    double p2 = ped * ped;
                    pedSum4 += p2 * p2;
                }
                double qCone = q / 0.60;
                if (qCone < 1.0) {
                    double cone = 0.64 * v.peakY() * Math.pow(1.0 - qCone, 2.2);
                    double ang = Math.atan2(dz, dx);
                    double shp = craterShape(vk, j, ang), re = q / shp;
                    double rc = craterRadius(vk, j);
                    if (re < rc) {
                        double shpC = 1 + (shp - 1) * smoothstep(0, 0.6 * rc, q);
                        double rRim = Math.min(0.99, (rc * shpC) / 0.60);
                        double rimH = 0.64 * v.peakY() * Math.pow(1.0 - rRim, 2.2);
                        cone = Math.min(cone, rimH);
                    }
                    cone *= volcanicBarrancos(vk, j, qCone, re, rc, ang, false);
                    double c2 = cone * cone, c4 = c2 * c2;
                    coneSum4 += c4;
                    if (re < 1.6 * rc) {
                        double cd = v.peakY() * craterDepth(vk, j, re, ang, 0.8 * rc * v.radiusModel() / Math.max(1, v.peakY()));
                        if (cd > 0.0 && nc < 8) {
                            if (crat == null) crat = new double[16];
                            crat[nc * 2] = c4;
                            crat[nc * 2 + 1] = cd;
                            nc++;
                        }
                    }
                }
                continue;
            }
            if (q >= 1) continue;
            boolean isRiftShield = v.kind()==3;
            double cone = v.peakY() * (isRiftShield ? riftBasaltCone(q) : landArcCone(q));
            double ang = Math.atan2(dz, dx);
            double shp = craterShape(vk, j, ang), re = q / shp;
            double rc = craterRadius(vk, j);
            if (re < rc) {
                // 尖锥在火山口半径处已比峰顶低 ~24%：先在口沿高度截平再挖（原直接从锥面减，口底与口沿几乎一样高，火山口只 ~5 格深）
                double shpC = 1 + (shp - 1) * smoothstep(0, 0.6 * rc, q);   // 同热点：中心渐变到平均口沿高度
                double qRim = Math.min(0.99, rc * shpC);
                double rimH = v.peakY() * (isRiftShield ? riftBasaltCone(qRim) : landArcCone(qRim));
                cone = Math.min(cone, rimH);
            }
            cone *= volcanicBarrancos(vk, j, q, re, rc, ang, isRiftShield);
            double c2 = cone * cone, c4 = c2 * c2;
            coneSum4 += c4;
            if (re < 1.6 * rc) {
                double cd = v.peakY() * craterDepth(vk, j, re, ang, 0.8 * rc * v.radiusModel() / Math.max(1, v.peakY()));
                if (cd > 0.0 && nc < 8) {
                    if (crat == null) crat = new double[16];
                    crat[nc * 2] = c4;
                    crat[nc * 2 + 1] = cd;
                    nc++;
                }
            }
        }
        double sum = (coneSum4 > 0.0 ? Math.pow(coneSum4, 0.25) : 0.0)
            + (pedSum4 > 0.0 ? Math.pow(pedSum4, 0.25) : 0.0);
        for (int k = 0; k < nc; k++) {
            double share = coneSum4 > 1e-18 ? crat[k * 2] / coneSum4 : 0.0;
            sum -= crat[k * 2 + 1] * share;
        }
        return OptionalDouble.of(sum);
    }

static double calderaShape(double rr, double re, int type, double lx, double lz, long key, int ageJ) {
        if (rr >= 1) return 0;
        double plateau = 1 - smoothstep(ageJ >= 3 ? 0.35 : 0.45, 1.0, rr);   // 平顶高原，最老阶段夷平为宽缓流纹岩台地
        double rc = CAL_RC;
        double ageDep = ageJ <= 0 ? 1.0 : ageJ == 1 ? 0.55 : ageJ == 2 ? 0.30 : 0.10;
        double dep = ageDep * CAL_D * (1 - smoothstep(0.84 * rc, rc, re));   // 环形断层：随年龄沉积填浅
        double domeH = type == CAL_MEADOW ? 0.6 : type == CAL_CRATER_LAKE ? 0.45 : 0.35;
        double dome = ageDep * domeH * CAL_D * bell(re / (0.38 * rc));        // 中央复活穹隆
        double cones = 0;
        if (type == CAL_CONES && ageJ <= 2) {
            for (int i = 0; i < 3; i++) {
                double a = 2 * Math.PI * unit(mix(key, 0xC0E0L + i)), r0 = 0.12 + 0.18 * unit(mix(key, 0xC0F0L + i));
                double cdx = lx - r0 * Math.cos(a), cdz = lz - r0 * Math.sin(a);
                double d = Math.sqrt(cdx * cdx + cdz * cdz) / (0.055 * (0.8 + 0.4 * unit(mix(key, 0xC100L + i))));
                if (d < 1) cones = Math.max(cones, ageDep * 0.4 * CAL_D * Math.pow(1 - d, 1.4));
            }
        }
        return plateau - dep + dome + cones;
    }

private static double landArcCone(double q) {
        double qc = q / 0.78;
        return (qc < 1.0 ? 0.62 * Math.pow(1.0 - qc, 1.65) : 0.0) + 0.38 * bell(q);
    }

private static double riftBasaltCone(double q) {
        return 0.55 * bell(q) + 0.45 * Math.pow(Math.max(0.0, 1.0 - q), 1.5);
    }

public static double craterRadius(long key, int j) {
        if (j > 2) return 0;
        double u = unit(mix(key, 0xC7A0L + j));
        // 0100 0.06–0.14 / 0.10–0.26 → 0.035–0.06 / 0.04–0.14（多数 ~5%，死火山偶有大火山口）：原火山口占底座 10–14%，每座火山顶都像破火山口
        return j == 0 ? 0.035 + 0.025 * u : 0.04 + 0.10 * u * u * u;
    }

static double craterDepth(long key, int j, double re, double ang, double maxD) {
        double rc = craterRadius(key, j);
        if (rc <= 0 || re >= 1.6 * rc) return 0;
        // 口深（占峰高）不超过 maxD（调用方按"0.8 × 火山口半径（格）/ 峰高"给）——火山口变小、山体加高后，按峰高比例的口深让内壁成墙
        //（构造探针：岛弧层状火山 4 格落差 ≥24）
        double d = Math.min(j == 0 ? 0.22 : 0.30, maxD);
        double v = 0;
        if (re < rc) {
            double t = 1 - re / rc;   // 0 口沿 … 1 中心
            double b = 0.35 + 0.15 * Math.sin(2 * ang + 6.283 * unit(mix(key, 0xB0L + j)));
            double steep = 0.8 + 0.4 * (0.5 + 0.5 * Math.sin(3 * ang + 6.283 * unit(mix(key, 0xB1L + j))));
            double tt = 1 - Math.pow(1 - t, steep);   // 口沿 0 → 中心 1（任何方向在中心都到 1；原 min(1, t·steep) 中心随方向不同，成一个点状深坑）
            v = d * (0.55 * smoothstep(0, b, tt) + 0.45 * smoothstep(b + 0.12, Math.min(1, b + 0.5), tt));
        }
        if (j >= 1 && unit(mix(key, 0xB2L + j)) < 0.4) {   // 缺口只给死火山（活火山的岩浆会从缺口溢出）
            double ba = 6.283 * unit(mix(key, 0xB3L + j));
            double dth = Math.atan2(Math.sin(ang - ba), Math.cos(ang - ba));
            v = Math.max(v, d * 0.6 * Math.exp(-(dth * dth) / (2 * 0.3 * 0.3)) * smoothstep(1.6 * rc, 0.9 * rc, re));
        }
        return v;
    }

public static double craterShape(long key, int j, double ang) {
        long h = mix(key, 0xC4A7L + j);
        return 1 + 0.16 * Math.sin(2 * ang + 6.283 * unit(mix(h, 1))) + 0.10 * Math.sin(3 * ang + 6.283 * unit(mix(h, 2)))
                 + 0.06 * Math.sin(5 * ang + 6.283 * unit(mix(h, 3)));
    }

static double hsShape(double r, double widen) {
        double b = bell(r);
        return widen != 1.0 ? 0.3 * b + 0.7 * Math.pow(Math.max(0, 1 - r), 2.0) : b;
    }

private static double volcanicBarrancos(long vkey, int j, double r, double re, double rc, double ang, boolean isRiftShield) {
        double innerStart = Math.max(1.48 * rc, 0.16);
        if (re <= innerStart || r >= 0.98) return 1.0;
        double env = smoothstep(innerStart, innerStart + 0.14, re) * (1.0 - smoothstep(0.74, 0.98, r));
        if (env <= 1e-5) return 1.0;
        long kh = mix(vkey, 0xBA22A0L + j);
        double twist = 0.16 * Math.sin(5.0 * r + 6.2831853 * unit(mix(kh, 1L)))
                     + 0.08 * Math.sin(11.0 * r + 6.2831853 * unit(mix(kh, 2L)));
        double a = ang + twist;
        int n1 = 5 + (int) (4.0 * unit(mix(kh, 3L)));
        int n2 = n1 * 2 + 1;
        double s1 = Math.sin(n1 * a + 6.2831853 * unit(mix(kh, 4L)));
        double s2 = Math.sin(n2 * a + 6.2831853 * unit(mix(kh, 5L)));
        double ridge1 = Math.sqrt(s1 * s1 + 0.06) - 0.62;
        double ridge2 = Math.sqrt(s2 * s2 + 0.08) - 0.63;
        double rBranch = smoothstep(0.28, 0.55, r);
        double pat = 0.72 * ridge1 + 0.36 * rBranch * ridge2;
        double ageAmp;
        if (j <= 0) ageAmp = isRiftShield ? 0.055 : 0.075;
        else if (j == 1) ageAmp = isRiftShield ? 0.095 : 0.145;
        else if (j == 2) ageAmp = 0.195;
        else ageAmp = 0.24;
        return Math.max(0.55, 1.0 + ageAmp * env * pat);
    }
}

package tw.geo;
import static tw.geo.PlateGeometry.*;
/** Original gap/secondary-driven tectonic proxy, explicitly not a measured
 * continuous suture distance. Used only by original later relief/base gates. */
final class LegacySuture {
    private LegacySuture(){}
    record Values(double narrow,double wide){}
    static Values evaluate(long seed,double wx,double wz,CrustBackground.Values bg){
        double gap=bg.legacyGapDiagnostic(),sec=bg.legacySecondaryDiagnostic();
        if(sec>0.0&&gap<2.5*.08*1.35){
            double sutW=.08*(.75+.55*(.5+.5*noise1(seed^0x50711L,wx,wz,2400.0)));
            return new Values(bell(gap/sutW)*smoothstep(0.0,.15,sec),
                    bell(gap/(2.5*sutW))*smoothstep(0.0,.15,sec));
        }
        return new Values(0,0);
    }
    private static double bell(double t){double a=Math.abs(t);if(a>=1)return 0;double q=1-a*a;return q*q;}
}

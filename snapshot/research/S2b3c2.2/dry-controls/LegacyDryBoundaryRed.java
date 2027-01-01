package tw.geo;
import java.math.BigDecimal;
import java.util.*;
import tw.core.WorldKey;
import tw.surface.InitialSurfaceH0;
import static tw.surface.SurfaceContract.*;
import static tw.geo.AirReferenceScope.*;
import static tw.geo.MarinePotential.*;
public final class LegacyDryBoundaryRed {
    private static final WorldKey W=new WorldKey("09-public-macro-map",6542668978087074185L,"overworld","reference");
    private static final RootKey KEY=new RootKey(W,42,-19);
    private static AirReferenceScope scope(int shift){
        var cols=new HashSet<>(patchColumns(KEY));cols.addAll(wideColumns(KEY));
        return AirReferenceScope.sample(new InitialSurfaceH0.Mapping(new VerticalProfile(W,"S1a-test-overworld-v1",-64+shift,320+shift,63+shift),0,160,64,304+shift),new ArrayList<>(cols));
    }
    private static void report(int shift, Scenario s){
        var scope=scope(shift);var ref=scope.reference(scope.revision(),KEY.column(),scope.marine(KEY,289),s);
        double h=ref.conditionalSurfaceY().orElseThrow(),y=ref.conditionalAirSampleY().orElseThrow(), z=(y-h)*s.metersPerWorldBlock();
        var exact=new BigDecimal(y).subtract(new BigDecimal(h)).multiply(new BigDecimal(s.metersPerWorldBlock()));
        double t=Math.fma(-.0065,z,288.15),p=101325*StrictMath.exp((9.80665/((8314.32/28.9644)*.0065))*StrictMath.log1p(-.0065*z/288.15));
        System.out.printf("NAIVE_UNGUARDED_CONTROL\tshift=%d\tY=%s\ts=%s\tz=%s\texactZ=%s\tabove11000=%s\tT=%s\tp=%s\tgradientLost=%s%n",
            shift,Double.toHexString(y),Double.toHexString(s.metersPerWorldBlock()),Double.toHexString(z),exact.toPlainString(),exact.compareTo(BigDecimal.valueOf(11000))>0,Double.toHexString(t),Double.toHexString(p),t==288.15||p==101325);
        if(shift==0){
            if(Double.doubleToLongBits(y)!=0x4073ea69dc1d1032L||z!=11000||exact.compareTo(BigDecimal.valueOf(11000))<=0)throw new AssertionError("counterexample not reproduced");
        }else if(!(z>0&&z==Double.MIN_NORMAL&&t==288.15&&p==101325))throw new AssertionError("underflow control not reproduced");
    }
    public static void main(String[] args){
        report(0,new Scenario("red-boundary",Double.longBitsToDouble(0x40458382fa1ae3b2L),11000));
        report(-63,new Scenario("red-tiny",Double.MIN_NORMAL,Double.MIN_NORMAL));
        System.out.println("RED_REPRODUCED_TWO_UNGUARDED_NUMERIC_CONTRACT_FAILURES; prior Air had no atmosphere implementation");
    }
}

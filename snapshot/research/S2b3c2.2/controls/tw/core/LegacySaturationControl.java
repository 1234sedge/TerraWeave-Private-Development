package tw.core;
/** Old actual numeric witness, NOT a new production source. */
public final class LegacySaturationControl {
 public static void main(String[] args){
  double q=ZonalForcing.satSpecificHumidity(15,63)/1000.0;
  double r=q/(1-q),md=100;
  if(!(r>q&&md*r>md*q))throw new AssertionError("legacy dry/moist distinction");
  double high=ZonalForcing.satSpecificHumidity(15,107.13345880801964);
  if(!(high>q*1000))throw new AssertionError("legacy altitude assumption");
  System.out.printf("LEGACY_ACTUAL qWetKgKg=%s rDryKgKgConverted=%s wrongDryCapacity=%s correctConditionalDryCapacity=%s hidden22AltitudeValueGKg=%s%n",
    Double.toHexString(q),Double.toHexString(r),Double.toHexString(md*q),Double.toHexString(md*r),Double.toHexString(high));
  System.out.println("OLD_METHOD_NOT_EXPLICIT_TOTAL_PRESSURE_OR_DRY_MASS_CONTRACT; NOT_A_NEW_PHYSICAL_ORACLE");
 }
}

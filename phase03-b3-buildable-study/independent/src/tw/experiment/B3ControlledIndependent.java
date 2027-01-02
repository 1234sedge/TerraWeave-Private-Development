package tw.experiment;
public final class B3ControlledIndependent{
 static int tests;
 static void ck(boolean x){if(!x)throw new AssertionError("controlled "+tests);tests++;}
 public static void main(String[] args){
  B3BuildableActualGate.controlled();
  int authorChecks=B3BuildableActualGate.checks,authorRejects=B3BuildableActualGate.invalid;
  for(int t:new int[]{1,2,4,7}){
   ck(B3BuildableActualGate.pass(0,t,t));
   ck(B3BuildableActualGate.pass(Math.nextUp(0.0),t,t));
   ck(!B3BuildableActualGate.pass(-Double.MIN_VALUE,t,t));
   ck(B3BuildableActualGate.pass(0,Math.nextDown((double)t),t));
   ck(!B3BuildableActualGate.pass(0,Math.nextUp((double)t),t));
   // Negative-to-positive exact and quantized thresholds.
   ck(B3BuildableActualGate.pass(-.75,t-.75,t));
   ck(!B3BuildableActualGate.pass(-.75,Math.nextUp(t-.75),t));
   ck(!B3BuildableActualGate.pass(.1,t+.2,t)&&Math.ceil(t+.2)-Math.ceil(.1)==t);
   // A chain of individually passing overlapping footprints may cover more relief than the limit.
   ck(B3BuildableActualGate.pass(0,t,t)&&B3BuildableActualGate.pass(t,2*t,t)&&!B3BuildableActualGate.pass(0,2*t,t));
  }
  System.out.printf("B3_CONTROLLED_AUTHOR_ONLY checks=%d invalid=%d independent=%d NO_FULL_SAMPLE%n",authorChecks,authorRejects,tests);
 }
}

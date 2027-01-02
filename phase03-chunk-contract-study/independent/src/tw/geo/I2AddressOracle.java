package tw.geo;
import tw.experiment.I2Oracle;
import static tw.surface.SurfaceContract.*;
public class I2AddressOracle {
 static int checks,rejects;
 static void ck(boolean b){if(!b)throw new AssertionError(checks);checks++;}
 static void rejected(Runnable r){try{r.run();throw new AssertionError("unexpected valid");}catch(IllegalArgumentException e){rejects++;}}
 public static void main(String[] args){
  int[] x={-30000000,-29999999,-33,-32,-31,-17,-16,-15,-1,0,1,15,16,17,31,32,33,29999984,29999999,30000000};
  for(int a:x)for(int b:x){
   int cx=I2Oracle.chunk(a),cz=I2Oracle.chunk(b),lx=I2Oracle.local(a),lz=I2Oracle.local(b);
   ck(cx==Math.floorDiv(a,16)&&cz==Math.floorDiv(b,16)&&lx==Math.floorMod(a,16)&&lz==Math.floorMod(b,16));
   ck(I2Oracle.absolute(cx,cz,lx,lz).equals(new Column(a,b)));
   if(a==30000000||b==30000000)rejected(()->new ChunkSupportBudget.Chunk(cx*16,cz*16));
   else {var old=new ChunkSupportBudget.Chunk(cx*16,cz*16);ck(old.wx()+lx==a&&old.wz()+lz==b);}
  }
  for(int k:new int[]{-1875001,1875001,Integer.MIN_VALUE,Integer.MAX_VALUE}){rejected(()->I2Oracle.absolute(k,0,0,0));rejected(()->I2Oracle.absolute(0,k,0,0));}
  for(int q:new int[]{Integer.MIN_VALUE,-1,16,Integer.MAX_VALUE}){rejected(()->I2Oracle.absolute(0,0,q,0));rejected(()->I2Oracle.absolute(0,0,0,q));}
  for(int q:new int[]{-30000001,30000000,29999999,-1,1}){rejected(()->new ChunkSupportBudget.Chunk(q,0));rejected(()->new ChunkSupportBudget.Chunk(0,q));}
  ck(I2Oracle.absolute(1875000,0,0,0).x()==30000000);rejected(()->I2Oracle.absolute(1875000,0,1,0));
  ck(I2Oracle.absolute(-1875000,0,15,0).x()==-29999985);ck(I2Oracle.absolute(1874999,0,15,0).x()==29999999);
  System.out.printf("I2_ADDRESS_ORACLE checks=%d rejected=%d existing full-chunk support geometry only%n",checks,rejects);
 }
}

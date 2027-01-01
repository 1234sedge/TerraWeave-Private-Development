package tw.geo;

import java.nio.file.*;
import java.util.*;
import tw.core.WorldKey;
import static tw.geo.ChunkSupportBudget.*;

public final class ParentSwapOracle {
 static final Chunk CH=new Chunk(0,0);
 static final WorldKey WORLD=new WorldKey("parent-witness",42,"overworld","A2c provenance");
 static final K LEFT=new K(-1,-1),RIGHT=new K(0,0);
 static final String STAGE="A2c-geographic-support";
 static void ck(boolean value,String message){if(!value)throw new AssertionError(message);}
 static Map<K,PlanetaryBlend.Triple> oracle(Path f)throws Exception{
  var a=new HashMap<K,PlanetaryBlend.Triple>();
  for(String row:Files.readAllLines(f)){
   var t=row.split("\t");if(!t[0].equals("PARENT")||!t[1].equals("42"))continue;
   K k=new K(Integer.parseInt(t[2]),Integer.parseInt(t[3]));
   if(k.equals(LEFT)||k.equals(RIGHT))ck(a.put(k,new PlanetaryBlend.Triple(Double.parseDouble(t[9]),Double.parseDouble(t[10]),Double.parseDouble(t[11])))==null,"duplicate oracle");
  }
  ck(a.keySet().equals(Set.of(LEFT,RIGHT)),"two actual oracle parents");return a;
 }
}

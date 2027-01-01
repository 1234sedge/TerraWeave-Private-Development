import java.lang.reflect.*;import java.util.*;
public class WorldKeyContract {
 static int n;static void ok(boolean b,String why){n++;if(!b)throw new AssertionError(why);}
 static Object make(Constructor<?> c,String id,long seed,String dim,String rules)throws Exception{return c.newInstance(id,seed,dim,rules);}
 static void rejects(Constructor<?> c,String id,String dim,String rules)throws Exception{
  try{make(c,id,1,dim,rules);throw new AssertionError("invalid world identity accepted");}catch(InvocationTargetException e){ok(e.getCause() instanceof IllegalArgumentException&&e.getCause().getMessage().equals("world identity"),"same constructor rejection");}
 }
 public static void main(String[] args)throws Exception{
  Class<?> k=Class.forName(args[0]);ok(k.isRecord()&&java.lang.reflect.Modifier.isFinal(k.getModifiers()),"immutable record");
  var rc=k.getRecordComponents();ok(rc.length==4&&String.join(",",Arrays.stream(rc).map(RecordComponent::getName).toList()).equals("identity,seed,dimension,rules"),"exact field names");
  var c=k.getConstructor(String.class,long.class,String.class,String.class);var a=make(c,"世界A",Long.MIN_VALUE,"overworld","R06");var b=make(c,"世界A",Long.MIN_VALUE,"overworld","R06");
  ok(a.equals(b)&&a.hashCode()==b.hashCode(),"value equality");ok(!a.equals(make(c,"世界B",Long.MIN_VALUE,"overworld","R06"))&&!a.equals(make(c,"世界A",0,"overworld","R06"))&&!a.equals(make(c,"世界A",Long.MIN_VALUE,"nether","R06"))&&!a.equals(make(c,"世界A",Long.MIN_VALUE,"overworld","R07")),"all fields discriminate");
  for(String s:new String[]{null,""," ","\t","\n","\u2003"}){rejects(c,s,"D","R");rejects(c,"I",s,"R");rejects(c,"I","D",s);}
  // WorldKey validation previously accepts nonblank controls/long text (codec separately restricts).
  for(String id:List.of("A\u0000B","X".repeat(300),"  i  ","🐋")){var v=make(c,id,Long.MAX_VALUE,"D","R");ok(k.getMethod("identity").invoke(v).equals(id),"unchanged raw accepted identity");}
  System.out.println("PASS checks="+n+" value="+a+" hash="+a.hashCode());
 }
}

"""Read exact JFR events rendered by JDK jfr print, no additional recording."""
import json,csv,re,sys,collections,datetime
from pathlib import Path
def sec_ns(x):
 m=re.fullmatch(r'PT(\d+)(?:\.(\d+))?S',x);assert m,x
 return int(m[1])*10**9+int((m[2] or '').ljust(9,'0'))
def when(x):
 m=re.fullmatch(r'(\d{4}-\d\d-\d\dT\d\d:\d\d:\d\d)(?:\.(\d+))?([+-]\d\d:\d\d|Z)',x);assert m,x
 return int(datetime.datetime.fromisoformat(m[1]+m[3]).timestamp())*10**9+int((m[2] or '').ljust(9,'0'))
events=json.loads(Path(sys.argv[1]).read_text())['recording']['events']; d=Path(sys.argv[2]);spans=[]
from collections import Counter
counts=Counter(x['type'] for x in events); assert counts['tw.research.ArmChunk']==12
chunk=list(csv.DictReader((d/'chunk-timing.tsv').open(),delimiter='\t'))
meta={(int(r['chunkX']),int(r['chunkZ']),r['arm'],int(r['orderSlot'])):r for r in chunk}
for e in events:
 if e['type']!='tw.research.ArmChunk':continue
 v=e['values']; k=v['chunkX'],v['chunkZ'],v['arm'],v['order']
 assert k in meta and v['eventThread']['javaThreadId']==1
 sta=when(v['startTime']);end=sta+sec_ns(v['duration']); wall=int(meta[k]['wallNs'])
 spans.append((sta,end,k,end-sta-wall))
spans.sort()
assert len({k for _,_,k,_ in spans})==12 and all(spans[i][1]<=spans[i+1][0] for i in range(11))
assert all(x>=0 for _,_,_,x in spans)
groups=Counter(); totals=Counter(); outside_thread=Counter()
for e in events:
 name=e['type'];v=e['values']
 if name not in ('jdk.ExecutionSample','jdk.ObjectAllocationSample'):continue
 th=v.get('sampledThread') or v.get('eventThread')
 if th is None or th.get('javaThreadId')!=1:outside_thread[name]+=1;continue
 t=when(v['startTime']);a=next((k[2] for s,z,k,_ in spans if s<=t<z),'OUTSIDE_ARM')
 frames=(v.get('stackTrace') or {}).get('frames',[])
 if frames:
  m=frames[0]['method'];top=m['type']['name'].replace('/','.')+'.'+m['name']
 else:top='NO_STACK'
 totals[a,name]+=1;groups[a,name,top]+=1
actual={(r['arm'],r['event'],r['topFrame']):int(r['sampleCount']) for r in csv.DictReader((d/'jfr-hotspots.tsv').open(),delimiter='\t')}
assert actual==groups,(len(actual),len(groups),set(actual)-set(groups))
gc=[sec_ns(e['values']['duration']) for e in events if e['type']=='jdk.GarbageCollection']
r={'events':dict(counts),'spans_exact_order':[{'chunkX':k[0],'chunkZ':k[1],'arm':k[2],'slot':k[3],'event_minus_wall_ns':x} for _,_,k,x in spans],
 'main_thread_samples':sum(totals.values()),'top_group_count':len(groups),'non_main_thread_samples':dict(outside_thread),'sample_counts_by_arm_and_kind':{' / '.join(k):v for k,v in sorted(totals.items())},'gc_global_count':len(gc),'gc_duration_exact_ms':sum(gc)/1e6,'author_gc_duration_ms_truncated':sum(x//10**6 for x in gc),'author_hotspots_exact':True}
print(json.dumps(r,indent=2))

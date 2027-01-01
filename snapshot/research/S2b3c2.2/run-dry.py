#!/usr/bin/env python3
from pathlib import Path
import os,time,json,subprocess
d=Path(__file__).resolve().parent
for mode in ('forward','reverse'):
 label='dry-'+mode
 cmd=['java','-XX:ActiveProcessorCount=2','-XX:-UsePerfData','-Xmx768m','-Dfile.encoding=UTF-8','-Dstdout.encoding=UTF-8','-Dstderr.encoding=UTF-8','-Dline.separator=\n','-cp',str(d/'baseline-clean/classes'),'tw.climate.DryReferenceActualGate',mode]
 (d/'logs'/f'{label}.command.json').write_text(json.dumps(cmd)+'\n')
 t=time.monotonic()
 with (d/'logs'/f'{label}.stdout').open('wb') as o,(d/'logs'/f'{label}.stderr').open('wb') as e:
  p=subprocess.Popen(cmd,stdout=o,stderr=e);_,s,r=os.wait4(p.pid,0);p.returncode=os.waitstatus_to_exitcode(s)
 m={'elapsed_s':time.monotonic()-t,'user_s':r.ru_utime,'system_s':r.ru_stime,'maxrss_kB':r.ru_maxrss,'exit':p.returncode}
 (d/'logs'/f'{label}.resource.json').write_text(json.dumps(m,sort_keys=True)+'\n')
 print(label,json.dumps(m,sort_keys=True),flush=True)
 if p.returncode:raise SystemExit((d/'logs'/f'{label}.stderr').read_text())

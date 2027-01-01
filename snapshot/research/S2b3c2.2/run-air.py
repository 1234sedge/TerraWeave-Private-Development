#!/usr/bin/env python3
"""Run the new air scope in actual fresh unified candidate classes, recording
raw stdout/stderr, command and Linux resource measurements. Not game TPS."""
from pathlib import Path
import os,time,json,subprocess
d=Path(__file__).resolve().parent
for mode in ('forward','reverse'):
 label='air-'+mode
 cmd=['java','-XX:ActiveProcessorCount=2','-XX:-UsePerfData','-Xmx768m','-Dfile.encoding=UTF-8','-Dstdout.encoding=UTF-8','-Dstderr.encoding=UTF-8','-Dline.separator=\n','-cp',str(d/'baseline-clean/classes'),'tw.geo.AirReferenceActualGate',mode]
 (d/'logs'/f'{label}.command.json').write_text(json.dumps(cmd,ensure_ascii=False)+'\n')
 t=time.monotonic()
 with (d/'logs'/f'{label}.stdout').open('wb') as o,(d/'logs'/f'{label}.stderr').open('wb') as e:
  p=subprocess.Popen(cmd,stdout=o,stderr=e);pid,status,r=os.wait4(p.pid,0);p.returncode=os.waitstatus_to_exitcode(status)
 m={'elapsed_s':time.monotonic()-t,'user_s':r.ru_utime,'system_s':r.ru_stime,'maxrss_kB':r.ru_maxrss,'exit':p.returncode}
 (d/'logs'/f'{label}.resource.json').write_text(json.dumps(m,sort_keys=True)+'\n')
 print(label,json.dumps(m,sort_keys=True),flush=True)
 if p.returncode:raise SystemExit((d/'logs'/f'{label}.stderr').read_text())

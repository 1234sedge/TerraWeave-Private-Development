#!/usr/bin/env python3
"""Fresh Java verification-only overlay, actual baseline classes used for core."""
from pathlib import Path
import json, os, sys, time, subprocess, hashlib
d=Path(__file__).resolve().parent; b=d/'baseline-clean'; o=d/'overlay-classes'; logs=d/'logs'
j=['java','-Dfile.encoding=UTF-8','-Dstdout.encoding=UTF-8','-Dstderr.encoding=UTF-8','-Dline.separator=\n','-XX:-UsePerfData','-XX:ActiveProcessorCount=2','-Xmx768m','-cp',os.pathsep.join(map(str,[o,b/'classes']))]
def need(ok,msg):
    if not ok:raise SystemExit(msg)
def run(label,args):
    cmd=j+args; (logs/(label+'.command.json')).write_text(json.dumps(cmd,ensure_ascii=False)+'\n')
    t=time.monotonic()
    with (logs/(label+'.stdout')).open('wb') as out,(logs/(label+'.stderr')).open('wb') as err:
        p=subprocess.Popen(cmd,stdout=out,stderr=err,cwd=d)
        pid,status,r=os.wait4(p.pid,0);p.returncode=os.waitstatus_to_exitcode(status)
    m={'elapsed_s':time.monotonic()-t,'user_s':r.ru_utime,'system_s':r.ru_stime,'maxrss_kB':r.ru_maxrss,'exit':p.returncode}
    (logs/(label+'.resource.json')).write_text(json.dumps(m,sort_keys=True)+'\n')
    print(label,json.dumps(m,sort_keys=True),flush=True)
    if p.returncode:
        print((logs/(label+'.stderr')).read_text(),file=sys.stderr)
        raise SystemExit('failed '+label)
    return (logs/(label+'.stdout')).read_bytes()
if sys.argv[1]=='forward':
    run('actual-forward',['tw.geo.GoldVaporTagProbe','forward'])
elif sys.argv[1]=='reverse':
    run('actual-reverse',['tw.geo.GoldVaporTagProbe','reverse'])
elif sys.argv[1]=='warm':
    for direction in ('forward','reverse'):
        run('warm-final-'+direction,['tw.core.WarmSaturationCapacityGate',direction])
elif sys.argv[1]=='capacity':
    for direction in ('forward','reverse'):
        run('capacity-'+direction,['tw.geo.GoldVaporTagProbe','--capacity-study',direction])
elif sys.argv[1]=='old':
    for direction in ('forward','reverse'):
        v=run('old-wind-overlay-'+direction,['tw.geo.GoldMarineWindFunnelProbe',str(d/'payload/fixtures/s2b2e-gold-prior-overlap.tsv'),direction])
        need(hashlib.sha256(v).hexdigest()=='fdd37173bd319c23596b94b872cebae6b98165faa800c22c8fae4ae4b6d46e08','old wind output mutated')
    print('OLD_WIND_TWO_ORDERS_EXACT')
else:raise SystemExit('choose forward reverse old')

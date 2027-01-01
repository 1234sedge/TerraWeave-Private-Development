#!/usr/bin/env python3
"""Exact 46->47 source/class and optional-platform role audit."""
from pathlib import Path
import hashlib,json,sys
old,new,oc,nc,optional=map(Path,sys.argv[1:6])
def need(ok,msg):
    if not ok:raise SystemExit(msg)
def sha(p):return hashlib.sha256(p.read_bytes()).hexdigest()
def cls(p):return {q.relative_to(p).as_posix():sha(q) for q in p.rglob('*.class')}
need(sha(old/'source-lock.json')=='9df2f50f29fde19f3a9910ad9ea7f5e00ce9b5cc63f00d5f3e50e896a58a0641','wrong frozen old46 lock')
need(sha(new/'source-lock.json')=='e4188719a336c00c8d907d59338ed5bcd4c9664857329ed0b2235b88fab5752b','wrong frozen candidate47 lock')
a=json.loads((old/'source-lock.json').read_bytes());b=json.loads((new/'source-lock.json').read_bytes())
need(len(a['sources'])==91 and len(b['sources'])==94 and a['fixtures']==b['fixtures'] and len(b['fixtures'])==43,'wrong source/fixture inventory')
am={s['java']:s for s in a['sources']};bm={s['java']:s for s in b['sources']}
changed='tw/land/CheckpointStore.java'
added={'tw/land/CheckpointUnixCompatibilityGate.java','tw/land/UnixCheckpointProtocolGate.java','tw/land/CheckpointOutcomeRecoveryGate.java'}
need(set(bm)-set(am)==added,'wrong extra source')
need(sum(s['role']=='core' for s in b['sources'])==36,'changed core count')
for k,s in am.items():
    loc='src/'+s['role']+'/'+k;p=old/loc;q=new/loc
    need(sha(p)==s['sha256'] and sha(q)==bm[k]['sha256'],'source witness '+k)
    if k==changed:
        need(s['sha256']=='18ccc4cf1e208c05f2aa68d0cf25530ed7ff93d931188488eb1dd48a745c3475' and bm[k]['sha256']=='220dbe34053a6bf72839764a8b7e29501a2cc72e47c08a421ff6ec74b39834d1','approved exact CheckpointStore change')
    else:need(s==bm[k] and p.read_bytes()==q.read_bytes(),'old unrelated source differs '+k)
prior={k:list(v) for k,v in a['prior_alternatives'].items()}
prior.setdefault(changed,[]).append({k:am[changed][k] for k in ('path','sha256')})
need(prior==b['prior_alternatives'],'original history lineage preserved')
for k in sorted(added):
    s=bm[k];need(s['role']=='verification' and sha(new/'src/verification'/k)==s['sha256'],'verification source '+k)
    print('NEW_VERIFICATION_SOURCE',k,s['sha256'])
for f in a['fixtures']:
    q='fixtures/'+f['target'];need(sha(old/q)==sha(new/q)==f['sha256'],'old fixture '+q)
aa,bb=cls(oc),cls(nc)
need(aa==a['expected_classes'] and bb==b['expected_classes'],'actual compiled source witnesses')
need(len(aa)==402 and len(bb)==417,'compiled size')
need({k for k in aa if aa[k]!=bb.get(k)}=={'tw/land/CheckpointStore.class'},'unrelated class changed or missing')
expect={'tw/land/CheckpointStore$1$1.class','tw/land/CheckpointStore$1.class','tw/land/CheckpointStore$PlatformAccess.class','tw/land/CheckpointStore$SidecarLease.class'}|{f'tw/land/CheckpointUnixCompatibilityGate{x}.class' for x in ('','$IO')}|{f'tw/land/UnixCheckpointProtocolGate{x}.class' for x in ('','$IO')}|{f'tw/land/CheckpointOutcomeRecoveryGate{x}.class' for x in ('','$IO','$Fault','$FaultAccess','$FaultAccess$1','$ActualUnknownAccess','$ActualUnknownAccess$1')}
need(set(bb)-set(aa)==expect,'unexpected new compiled class')
need(not any('WindowsCheckpoint' in x or x.startswith('com/sun/jna/') for x in bb),'optional JNA/Windows bytecode leaked into default build')
need(all('com.sun.jna' not in (new/'src/core'/s['java']).read_text() for s in b['sources'] if s['role']=='core'),'pure core contains JNA reference')
for k in sorted(expect):print('NEW_CLASS',k,bb[k])
print('ONE_REBUILT_CORE_CLASS',aa['tw/land/CheckpointStore.class'],bb['tw/land/CheckpointStore.class'])
m=json.loads((optional/'platform-lock.json').read_bytes())
need(m['format']=='tw-optional-checkpoint-v1' and m['javaMajor']==21 and m['payloadSourceLockSHA']==sha(new/'source-lock.json'),'optional bundle bound to full 47 source lock')
expected_optional={'src/platform/tw/land/WindowsCheckpointStores.java':'36bf6a15dc2cb779282dd0eb88d0c81c41fa603155ce0b38206288a961078ac6',
 'src/verification/tw/land/WindowsCheckpointGate.java':'dc9014ac3f6c16226daff2bf9be02af361816432c3b35629fd6a40ffc74fcfb6',
 'src/verification/tw/land/WindowsCheckpointProtocolGate.java':'4f114c2eaed079a0892ba716ebc44142c6be09a660c016370598d92bcb55ba65',
 'src/verification/tw/land/WindowsCheckpointExistenceGate.java':'9003ed89acaef1900df72a55d05db477eb58d1422a3c044ab0df1f1710253b2f'}
for k,v in expected_optional.items():need(sha(optional/k)==v,'optional exact v3b source '+k)
need({r['path']:r['sha256'] for r in m['platformInputs']+m['windowsVerificationInputs']}==expected_optional,'optional role lock')
need({q.relative_to(optional).as_posix() for q in (optional/'src').rglob('*.java')}==set(expected_optional),'optional source inventory')
need(len(m['coreInputs'])==6 and len(m['oldVerificationInputs'])==2,'optional compile subset')
for s in m['coreInputs']+m['oldVerificationInputs']:
    q=new/s['path'];need(sha(q)==s['sha256'],'actual selected optional compile dependency '+s['path'])
    row=next(x for x in b['sources'] if 'src/'+x['role']+'/'+x['java']==s['path'])
    need(row['sha256']==s['sha256'],'same source authority')
need(m['jnaSHA']=='34ed1e1f27fa896bca50dbc4e99cf3732967cec387a7a0d5e3486c09673fe8c6' and
     m['jnaPlatformSHA']=='ae4caceb3840730c2537f9b7fb55a01baba580286b4122951488bcee558c2449','known actual JNA version witnesses')
print('CHECKPOINT_47_TRANSITION_PASS','90 unchanged source records, 401 old byte-identical class files, 1 revised core source, 4 new internal core definitions, 3 new verification source/11 classes; 43 fixtures unchanged; optional side source separate')

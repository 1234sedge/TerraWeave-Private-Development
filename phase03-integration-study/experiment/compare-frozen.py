"""Check I1 unified actual output against frozen source stage outputs."""
import csv,math
from pathlib import Path
def read(p):
    with open(p,encoding='utf8',newline='') as f:return list(csv.DictReader(f,delimiter='\t'))
def key(r):return (int(r['seed']),int(r['x']),int(r['z']))
h={key(r):r for r in read('phase03-h3-study/experiment/ea-forward.tsv')}
e={key(r):r for r in read('phase03-erosion-study/experiment/final/ea-forward.tsv')}
b={(int(r['seed']),int(float.fromhex(r['x'])),int(float.fromhex(r['z']))):r for r in read('tw-style001/b2b/experiment/runtime-replay/ea-forward/actual.tsv') if float.fromhex(r['x']).is_integer() and float.fromhex(r['z']).is_integer()}
i=read('phase03-integration-study/experiment/final/ea-forward.tsv')
seen=set();aux=0
assert h.keys()==e.keys() and len(h)==706
for r in i:
    k=key(r); kind=r['kind'];assert (kind,k) not in seen;seen.add((kind,k))
    assert r['actualWater']==r['actualMaterial']=='UNKNOWN' and r['Publication']=='HOLD' and r['E1StockStatus']=='MODEL_ASSUMED'
    assert int(r['H0FirstAirBoundary'])==math.ceil(float.fromhex(r['actualH0hex']))
    if kind.endswith('-aux'):
        aux+=1; prev=b[k]
        assert r['actualH0hex']==prev['legacyH0' if kind.startswith('reference') else 'candidateH0']
    else:
        hr,er=h[k],e[k]
        assert r['actualH0hex']==hr['bedY']==er['H0hex']
        assert r['observedRoute']==hr['route']
        assert r['observedReceiver']==('-' if hr['receiverX']=='NA' else hr['receiverX']+','+hr['receiverZ'])
        assert r['H3AssumedThroughputQ']==hr['throughputQ'] and r['H3AssumedHoldQ']==hr['heldQ']
        assert r['E1AssumedProjectionHex']==er['nexthex']
assert aux==4 and len(seen)==1416
print('FROZEN_OUTPUT_MATCH 1412 full-window rows + 4 preexisting positive H0 anchor rows; water/material UNKNOWN; no publish')

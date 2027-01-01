#!/usr/bin/env python3
"""Recreate source-only projections from pinned genuine PREVIOUS/independent
raw inputs; never register an arbitrary candidate output as its own oracle."""
from pathlib import Path
import hashlib,sys,json
def h(b):return hashlib.sha256(b).hexdigest()
def need(ok,msg):
 if not ok:raise SystemExit('REGISTRATION_REJECT '+msg)
if len(sys.argv)!=5:raise SystemExit('usage <old Dry actual> <old P3 actual three> <independent Eng actual six> <new output dir>')
inputs=map(Path,sys.argv[1:4]);out=Path(sys.argv[4]);out.mkdir()
checks=[('base','2a7127af3fbc55d8d6351974d51bcf90f32e00a2169267ec66bf8973ccf9bbc9','cedef9496767fc4afbd93330636736ad664188dc09d1baefaa471bd87624970a',6157),
 ('three','02f7e072b58d7af23998bc476edd9631eb93a338110845da28d921fda9a332c5','975e7783cbdbceb31660dca07ca71d60755040db89b1dcf58675743cb7e8f9cb',3),
 ('six','4920f8468a40b16385438c7f8ae7fb3f34dbfe2e371699a3f71b8ec3fb24d39e','eec5f00225951879393495b0ecc136a6548a5e60e28c4ea5566a3fddde06bbc9',6)]
for p,(name,hs,projection,c) in zip(inputs,checks):
 b=p.read_bytes();need(h(b)==hs,'exact actual input '+name)
 rs=[r.split('\t') for r in b.decode().splitlines()];need(len(rs)==c,'source rows')
 # Omit all result state and optional numeric fields from the registration.
 q=(''.join('\t'.join(r[:23] if r[0] in ('FIXED','CONTROL','SWEEP') else r)+'\n' for r in rs)).encode()
 need(h(q)==projection,'exact source projection '+name)
 (out/(name+'-source.tsv')).write_bytes(q)
 print(name,c,hs,projection)

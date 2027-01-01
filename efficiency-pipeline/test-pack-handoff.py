import tempfile,pathlib,json,hashlib,subprocess,sys
tool=pathlib.Path(__file__).resolve().with_name('pack-handoff.py')
with tempfile.TemporaryDirectory() as t:
 r=pathlib.Path(t);(r/'f').write_bytes(b'abc');h=hashlib.sha256(b'abc').hexdigest()
 cases=[('valid',{'docs/f':{'path':'f','sha256':h}},5000000,True),('wrong-hash',{'docs/f':{'path':'f','sha256':'0'*64}},5000000,False),('unsafe',{'../bad':{'path':'f','sha256':h}},5000000,False),('escapes',{'a':{'path':'../f','sha256':h}},5000000,False),('over-budget',{'a':{'path':'f','sha256':h}},10,False),('reserved',{'SHA256SUMS.txt':{'path':'f','sha256':h}},5000000,False)]
 (r/'link').symlink_to(r/'f');cases.append(('symlink',{'a':{'path':'link','sha256':h}},5000000,False))
 for name,m,limit,ok in cases:
  p=r/'m.json';p.write_text(json.dumps(m));out=r/(name+'.zip')
  q=subprocess.run([sys.executable,str(tool),str(r),str(p),str(out),'--limit',str(limit)],capture_output=True,text=True)
  assert (q.returncode==0)==ok and out.exists()==ok,(name,q.returncode,q.stdout,q.stderr)
  print(name,'PASS',q.returncode)
 p.write_text(json.dumps(cases[0][1]));out=r/'second.zip'
 q=subprocess.run([sys.executable,str(tool),str(r),str(p),str(out)],capture_output=True)
 assert q.returncode==0 and out.read_bytes()==(r/'valid.zip').read_bytes();print('repeat-identical PASS')
 orig=out.read_bytes();q=subprocess.run([sys.executable,str(tool),str(r),str(p),str(out)],capture_output=True)
 assert q.returncode!=0 and out.read_bytes()==orig;print('no-overwrite PASS')
 p.write_text('{"a":{"path":"f","sha256":"'+h+'"},"a":{"path":"f","sha256":"'+h+'"}}')
 q=subprocess.run([sys.executable,str(tool),str(r),str(p),str(r/'duplicates.zip')],capture_output=True)
 assert q.returncode!=0 and not (r/'duplicates.zip').exists();print('duplicate-json PASS')
 for name,m in [
  ('drive',{ 'C:/x':{'path':'f','sha256':h}}),
  ('control',{ 'bad\nname':{'path':'f','sha256':h}}),
  ('reserved-device',{ 'x/CON.txt':{'path':'f','sha256':h}}),
  ('trailing-space',{ 'file ': {'path':'f','sha256':h}}),
  ('trailing-dot',{ 'file.': {'path':'f','sha256':h}}),
  ('case-collision',{ 'Foo':{'path':'f','sha256':h},'foo':{'path':'f','sha256':h}}),
  ('dir-case-collision',{ 'Foo/a':{'path':'f','sha256':h},'foo/b':{'path':'f','sha256':h}}),
  ('file-dir-collision',{ 'x':{'path':'f','sha256':h},'x/z':{'path':'f','sha256':h}}),
  ('reserved-sha-case',{ 'sha256sums.TXT':{'path':'f','sha256':h}}),
  ('colon',{ 'x:y':{'path':'f','sha256':h}}),
 ]:
  p.write_text(json.dumps(m));out=r/(name+'.zip')
  q=subprocess.run([sys.executable,str(tool),str(r),str(p),str(out)],capture_output=True)
  assert q.returncode!=0 and not out.exists(),(name,q.returncode)
  print(name,'PASS')
 print('TOTAL 20 PASS')

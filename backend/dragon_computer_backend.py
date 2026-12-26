import os,json,time,subprocess,hashlib,hmac,re
from http.server import BaseHTTPRequestHandler,ThreadingHTTPServer
from pathlib import Path
HOME=Path.home(); WS=HOME/'dragon-computer-workspace'; WS.mkdir(exist_ok=True)
CFG=HOME/'.config/dragon-computer'; CFG.mkdir(parents=True,exist_ok=True)
TOKEN_FILE=CFG/'owner_token_hash'; AUDIT=CFG/'audit.log'; START=time.time(); SETUP_WINDOW=900
DANGER=re.compile(r'\b(rm\s+-rf|mkfs|dd\s+if=|shutdown|reboot|passwd|chmod\s+777|curl[^|]*\|\s*(sh|bash)|wget[^|]*\|\s*(sh|bash)|\.env|id_rsa|token|secret)\b',re.I)
def audit(ev,detail=''):
 with open(AUDIT,'a') as f: f.write(json.dumps({'ts':time.time(),'event':ev,'detail':str(detail)[:500]})+'\n')
def hash_token(t): return hashlib.sha256(t.encode()).hexdigest()
class H(BaseHTTPRequestHandler):
 def log_message(self,*a): pass
 def send_json(self,code,obj):
  b=json.dumps(obj).encode(); self.send_response(code); self.send_header('Content-Type','application/json'); self.send_header('Content-Length',str(len(b))); self.end_headers(); self.wfile.write(b)
 def body(self):
  n=int(self.headers.get('Content-Length') or 0); return json.loads(self.rfile.read(n) or b'{}')
 def authed(self):
  if not TOKEN_FILE.exists(): return False
  t=(self.headers.get('Authorization') or '').replace('Bearer ','')
  return bool(t) and hmac.compare_digest(hash_token(t),TOKEN_FILE.read_text().strip())
 def do_GET(self):
  if self.path=='/health': return self.send_json(200,{'ok':True,'service':'dragon-computer','setup_required':not TOKEN_FILE.exists()})
  if not self.authed(): return self.send_json(401,{'error':'unauthorized'})
  if self.path=='/api/status':
   import shutil; d=shutil.disk_usage(HOME)
   return self.send_json(200,{'ok':True,'host':os.uname().nodename,'workspace':str(WS),'disk_free_gb':round(d.free/1e9,2),'uptime_s':int(time.time()-START)})
  if self.path.startswith('/api/files'):
   items=[]
   for p in sorted(WS.rglob('*'))[:500]: items.append({'path':str(p.relative_to(WS)),'dir':p.is_dir(),'size':p.stat().st_size if p.is_file() else 0})
   return self.send_json(200,{'files':items})
  if self.path=='/api/audit':
   lines=AUDIT.read_text().splitlines()[-100:] if AUDIT.exists() else []
   return self.send_json(200,{'audit':lines})
  return self.send_json(404,{'error':'not found'})
 def do_POST(self):
  try: data=self.body()
  except Exception: return self.send_json(400,{'error':'bad json'})
  if self.path=='/api/setup':
   if TOKEN_FILE.exists(): return self.send_json(409,{'error':'already setup'})
   if time.time()-START>SETUP_WINDOW: return self.send_json(403,{'error':'setup window expired; restart backend'})
   t=str(data.get('token') or '')
   if len(t)<12: return self.send_json(400,{'error':'token must be at least 12 chars'})
   TOKEN_FILE.write_text(hash_token(t)); os.chmod(TOKEN_FILE,0o600); audit('setup','owner claimed'); return self.send_json(200,{'ok':True})
  if not self.authed(): return self.send_json(401,{'error':'unauthorized'})
  if self.path=='/api/exec':
   cmd=str(data.get('command') or '')[:2000]
   if not cmd: return self.send_json(400,{'error':'empty command'})
   if DANGER.search(cmd) and not data.get('approved'): audit('approval_required',cmd); return self.send_json(403,{'error':'approval_required','message':'Destructive/network/credential command needs in-app approval'})
   audit('exec',cmd)
   try:
    p=subprocess.run(['/bin/bash','-lc',cmd],cwd=WS,capture_output=True,text=True,timeout=30)
    return self.send_json(200,{'exit':p.returncode,'output':(p.stdout+p.stderr)[:20000]})
   except subprocess.TimeoutExpired: return self.send_json(408,{'error':'timeout 30s'})
  if self.path=='/api/files/write':
   rel=str(data.get('path') or 'note.txt'); target=(WS/rel).resolve()
   if WS.resolve() not in target.parents and target!=WS.resolve(): return self.send_json(400,{'error':'path outside workspace'})
   target.parent.mkdir(parents=True,exist_ok=True); target.write_text(str(data.get('content') or '')[:100000]); audit('file_write',rel); return self.send_json(200,{'ok':True,'path':rel})
  return self.send_json(404,{'error':'not found'})
if __name__=='__main__':
 audit('start','127.0.0.1:8790')
 ThreadingHTTPServer(('127.0.0.1',8790),H).serve_forever()

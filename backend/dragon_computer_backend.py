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
TASKS_FILE=CFG/'tasks.json'
def load_tasks():
 try: return json.loads(TASKS_FILE.read_text())
 except Exception: return []
def save_tasks(t): TASKS_FILE.write_text(json.dumps(t,ensure_ascii=False))
def ollama_plan(goal):
 try:
  import urllib.request
  req=urllib.request.Request('http://127.0.0.1:11434/api/generate',data=json.dumps({'model':'qwen2.5:1.5b','prompt':'Plan in 5 short steps, safe tools only, goal: '+goal,'stream':False}).encode(),headers={'Content-Type':'application/json'})
  return json.load(urllib.request.urlopen(req,timeout=25)).get('response','')[:2000]
 except Exception as e: return 'Local model unavailable, safe heuristic plan. '+str(e)
def run_task(goal):
 import uuid,datetime
 tid=uuid.uuid4().hex[:8]; steps=[]; status='completed'; result=''
 steps.append({'step':'model_plan','detail':ollama_plan(goal),'status':'done'}); steps.append({'step':'plan','detail':'Understand goal, use safe tools, verify result','status':'done'})
 if DANGER.search(goal):
  status='approval_required'; steps.append({'step':'approval','detail':'Sensitive/destructive goal needs owner approval','status':'waiting'}); result='Approval required before execution.'
 else:
  steps.append({'step':'system','detail':os.uname().nodename,'status':'done'})
  report=WS/('report-'+tid+'.md')
  files=[str(x.relative_to(WS)) for x in sorted(WS.rglob('*'))[:100]]
  report.write_text('# Dragon Ai Task '+tid+chr(10)+'Goal: '+goal+chr(10)+'Files: '+', '.join(files)+chr(10))









  steps.append({'step':'create_report','detail':report.name,'status':'done'})
  steps.append({'step':'verify','detail':'Report exists, size '+str(report.stat().st_size),'status':'done'})
  result='Created '+report.name+' in workspace.'
 task={'id':tid,'goal':goal,'status':status,'steps':steps,'result':result,'created':time.time()}
 tasks=load_tasks(); tasks.append(task); save_tasks(tasks[-100:]); audit('task',tid+' '+status); return task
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
  if self.path=='/api/tasks': return self.send_json(200,{'tasks':load_tasks()})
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
  if self.path=='/api/tasks': return self.send_json(200,run_task(str(data.get('goal') or '')[:2000]))
  if self.path=='/api/browser':
   url=str(data.get('url') or 'https://example.com')[:500]
   if not url.startswith('http'): return self.send_json(400,{'error':'http url required'})
   audit('browser',url)
   try:
    shot=str(WS/'browser.png')
    subprocess.run(['chromium','--headless=new','--no-sandbox','--disable-gpu','--window-size=1280,800','--screenshot='+shot,url],capture_output=True,text=True,timeout=40)
    dom=subprocess.run(['chromium','--headless=new','--no-sandbox','--disable-gpu','--dump-dom',url],capture_output=True,text=True,timeout=40)
    import base64,os
    img=base64.b64encode(open(shot,'rb').read()).decode() if os.path.exists(shot) else ''
    return self.send_json(200,{'url':url,'text':dom.stdout[:12000],'screenshot_base64_len':len(img),'screenshot_file':'browser.png'})
   except Exception as e: return self.send_json(500,{'error':str(e)})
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
# agent tasks appended via monkey patch in main below

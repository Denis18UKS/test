"""Loopback-only UI transport: no synchronous WebView/DOM bridge calls."""
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from pathlib import Path
from urllib.parse import unquote
import json, secrets, threading, tempfile, shutil, logging

ALLOWED=frozenset('start_scan scan_poll progress cancel_operation status locate choose_game choose_archives inspect install adopt toggle remove save_collection activate collection_toggle collection_disable_all collection_rename collection_remove reconcile startup_collection export_collection import_collection restore open_game launch'.split())
ARCHIVES={'.zip','.rar','.7z','.spmm','.spcollection'}
MAX_UPLOAD=2*1024**3

class LocalUI:
    def __init__(self,api,ui,smoke=False):
        self.api=api; self.ui=Path(ui); self.token=secrets.token_urlsafe(32); self.temp=tempfile.TemporaryDirectory(prefix='spmm-drop-'); self.smoke=smoke; self.smoke_events=[]
        outer=self
        class Handler(BaseHTTPRequestHandler):
            protocol_version='HTTP/1.1'
            def log_message(self,*args): pass
            def send(self,status,data,mime='application/json'):
                self.send_response(status); self.send_header('Content-Type',mime); self.send_header('Content-Length',str(len(data))); self.send_header('Cache-Control','no-store'); self.send_header('X-Content-Type-Options','nosniff'); self.send_header('X-Frame-Options','DENY'); self.send_header('Referrer-Policy','no-referrer'); self.send_header('Connection','close'); self.end_headers(); self.close_connection=True
                try: self.wfile.write(data)
                except (BrokenPipeError,ConnectionResetError): pass
            def reply(self,status,data): self.send(status,json.dumps(data,ensure_ascii=False).encode('utf-8'))
            def host_ok(self): return self.headers.get('Host')==outer.host
            def do_GET(self):
                if not self.host_ok(): return self.reply(403,{'error':'Forbidden'})
                routes={'/':('index.html','text/html; charset=utf-8'),'/app.js':('app.js','application/javascript; charset=utf-8'),'/style.css':('style.css','text/css; charset=utf-8')}
                if self.path not in routes: return self.reply(404,{'error':'Not found'})
                name,mime=routes[self.path]; data=(outer.ui/name).read_bytes()
                if name=='index.html':
                    tag=f'<meta name="spmm-token" content="{outer.token}"><meta name="spmm-smoke" content="{int(outer.smoke)}">'.encode()
                    data=data.replace(b'<head>',b'<head>'+tag,1)
                self.send(200,data,mime)
            def authorized(self):
                return self.host_ok() and secrets.compare_digest(self.headers.get('X-SPMM-Token',''),outer.token) and self.headers.get('Origin',outer.url.rstrip('/'))==outer.url.rstrip('/')
            def do_POST(self):
                if not self.authorized(): return self.reply(403,{'error':'Forbidden'})
                try:
                    length=int(self.headers.get('Content-Length','0'))
                    if self.path=='/upload':
                        if not 0<length<=MAX_UPLOAD: raise ValueError('Размер архива превышает ограничение 2 ГиБ')
                        name=unquote(self.headers.get('X-SPMM-Filename','')); name=name.replace('\\','/').rsplit('/',1)[-1]
                        if Path(name).suffix.lower() not in ARCHIVES or not name or any(x in name for x in ('\x00',':','<','>','|','?','*','"')): raise ValueError('Недопустимый архив')
                        folder=Path(tempfile.mkdtemp(dir=outer.temp.name)); path=folder/name
                        try:
                            with path.open('xb') as f:
                                left=length
                                while left:
                                    chunk=self.rfile.read(min(left,1024*1024))
                                    if not chunk: raise ValueError('Передача архива прервана')
                                    f.write(chunk); left-=len(chunk)
                        except Exception: shutil.rmtree(folder,ignore_errors=True); raise
                        return self.reply(200,{'ok':True,'data':str(path)})
                    if not 0<length<=2*1024*1024: raise ValueError('Некорректный запрос')
                    req=json.loads(self.rfile.read(length)); method=req.get('method'); args=req.get('args',[])
                    if self.path=='/smoke' and outer.smoke:
                        outer.smoke_events.append(req); return self.reply(200,{'ok':True})
                    if self.path!='/api' or not isinstance(args,list): return self.reply(404,{'error':'Not found'})
                    if method=='release_drop':
                        for value in args:
                            try:
                                p=Path(value).resolve(); root=Path(outer.temp.name).resolve()
                                if p.parent.parent==root: shutil.rmtree(p.parent,ignore_errors=True)
                            except (OSError,ValueError,TypeError): pass
                        return self.reply(200,True)
                    if method not in ALLOWED: return self.reply(403,{'error':'Unknown method'})
                    self.reply(200,getattr(outer.api,method)(*args))
                except Exception as e:
                    logging.exception('Local UI request failed'); self.reply(400,{'ok':False,'error':str(e)})
        self.http=ThreadingHTTPServer(('127.0.0.1',0),Handler); self.http.daemon_threads=True
        self.host=f'127.0.0.1:{self.http.server_port}'; self.url=f'http://{self.host}/'
        self.thread=threading.Thread(target=self.http.serve_forever,daemon=True,name='spmm-local-ui'); self.thread.start()
    def close(self):
        self.http.shutdown(); self.http.server_close(); self.temp.cleanup()

from pathlib import Path
import os, sys, json, re, threading, subprocess, tempfile, logging, faulthandler, time
from functools import wraps
BASE=Path(getattr(sys,'_MEIPASS',Path(__file__).parent))
SMOKE_MODE='--ui-smoke' in sys.argv
SMOKE_TMP=tempfile.TemporaryDirectory(prefix='spmm-ui-test-') if SMOKE_MODE else None
HOME=Path(SMOKE_TMP.name)/'home' if SMOKE_MODE else Path(os.environ.get('LOCALAPPDATA',str(Path.home()/'.local/share')))/'SPModManager'
SAFE_MODE='--safe-mode' in sys.argv
HOME.mkdir(parents=True,exist_ok=True)
logging.basicConfig(filename=str(HOME/'startup.log'),level=logging.INFO,format='%(asctime)s %(levelname)s %(message)s',encoding='utf-8')
logging.info('Starting SPMM 0.1.6; safe_mode=%s',SAFE_MODE)
trace_file=open(HOME/'startup-trace.log','w',encoding='utf-8')
faulthandler.dump_traceback_later(30,file=trace_file)
from core import Manager, prepare, archive_files, operation_progress, Cancelled, report
from bundle import make_bundle
from local_ui import LocalUI
logging.info('Imports complete')

def detect():
    roots=[]
    if sys.platform=='win32':
        import winreg
        for key in (r'Software\Valve\Steam',r'SOFTWARE\WOW6432Node\Valve\Steam'):
            for hive in (winreg.HKEY_CURRENT_USER,winreg.HKEY_LOCAL_MACHINE):
                try:
                    with winreg.OpenKey(hive,key) as k:
                        for val in ('SteamPath','InstallPath'):
                            try: roots.append(Path(winreg.QueryValueEx(k,val)[0]))
                            except OSError: pass
                except OSError: pass
    roots += [Path(os.environ.get('ProgramFiles(x86)','C:/Program Files (x86)'))/'Steam',Path.home()/'.steam/steam']
    libraries=set(roots)
    for i,r in enumerate(roots,1):
        report('Поиск библиотек Steam: '+str(r),i-1,len(roots))
        f=r/'steamapps/libraryfolders.vdf'
        if f.is_file():
            for p in re.findall(r'"path"\s*"([^"\n]+)"',f.read_text('utf-8',errors='replace')): libraries.add(Path(p.replace('\\\\','\\')))
    for i,r in enumerate(sorted(libraries,key=str),1):
        report('Поиск папки игры: '+str(r),i-1,len(libraries))
        common=r/'steamapps/common'
        if common.is_dir():
            for p in common.iterdir():
                if p.is_dir() and re.sub('[^a-z]','',p.name.lower())=='standardprocedures': return str(p)
    return None

def guarded(fn):
    @wraps(fn)
    def run(self,*a):
        if not self.lock.acquire(blocking=False): return {'ok':False,'error':'Другая операция уже выполняется.'}
        try:
            self.cancel_event.clear(); self._committing=False; self._scan_metrics=None
            self._progress={'stage':'Подготовка: '+fn.__name__,'done':0,'total':0,'cancellable':True,'active':True}
            logging.info('Begin %s',fn.__name__)
            with operation_progress(self._report): result=fn(self,*a)
            logging.info('End %s',fn.__name__); return {'ok':True,'data':result}
        except Cancelled: return {'ok':False,'error':'Операция отменена; незавершённые изменения восстановлены.'}
        except Exception as e:
            logging.exception('Failed %s',fn.__name__); return {'ok':False,'error':str(e)}
        finally:
            self._progress={'active':False}; self.lock.release()
    run.__name__=fn.__name__; return run

class Api:
    def __init__(self): self._m=None; self.lock=threading.Lock(); self.window=None; self.cancel_event=threading.Event(); self._progress={"active":False}; self._committing=False; self._scan_lock=threading.Lock(); self._scan=None; self._scan_preview=None; self._scan_metrics=None
    def _report(self,stage,done,total,cancellable):
        if not cancellable: self._committing=True
        can_cancel=cancellable and not self._committing
        self._progress={"stage":stage,"done":done,"total":total,"cancellable":can_cancel,"active":True}
        if self._scan_metrics is not None:
            self._progress.update(self._scan_metrics); self._progress['cancellable']=can_cancel
        if can_cancel and self.cancel_event.is_set(): raise Cancelled("Отменено")
    def _scan_report(self,stage,done,total,mods_done,mods_total,files_done,files_total,item):
        self._scan_metrics={'stage':stage,'done':done,'total':total,'mods_done':mods_done,'mods_total':mods_total,'files_done':files_done,'files_total':files_total,'item':item}
        self._report(stage,done,total,True)
        if SMOKE_MODE and stage=='Проверка файлов игры': time.sleep(.035)
    def _preview(self,result):
        with self._scan_lock: self._scan_preview={**result,'safe_mode':SAFE_MODE}
    def start_scan(self,method,force=False):
        # Return immediately; never occupy a PyWebView bridge call during scanning.
        if method not in ('status','locate'): return {'ok':False,'error':'Неизвестная операция'}
        with self._scan_lock:
            if self._scan is not None: return {'ok':False,'error':'Сканирование уже выполняется'}
            self._scan={'done':False,'result':None}; self._scan_preview=None
        def worker():
            try: result=getattr(self,method)(force)
            except Exception as e: result={'ok':False,'error':str(e)}
            with self._scan_lock: self._scan={'done':True,'result':result}
        threading.Thread(target=worker,daemon=True,name='spmm-scan').start()
        return {'ok':True}
    def scan_poll(self):
        with self._scan_lock:
            if self._scan is None: return {'done':True,'result':{'ok':False,'error':'Сканирование не запущено'}}
            if self._scan['done']:
                result=self._scan['result']; self._scan=None; self._scan_preview=None
                return {'done':True,'result':result}
            preview=self._scan_preview; self._scan_preview=None
        return {'done':False,'progress':dict(self._progress),'preview':preview}
    def progress(self): return dict(self._progress)
    def cancel_operation(self):
        if self._progress.get("cancellable"): self.cancel_event.set(); return True
        return False
    def _manager(self):
        if self._m is None:
            logging.info('Loading manager state'); self._m=Manager(HOME,autoload=not SAFE_MODE); logging.info('Manager state loaded')
        return self._m
    @guarded
    def status(self,force=False):
        result=self._manager().status(force=force,scan_progress=self._scan_report,preview=self._preview); result['safe_mode']=SAFE_MODE; faulthandler.cancel_dump_traceback_later(); return result
    @guarded
    def locate(self,force=False):
        p=detect()
        if not p: raise ValueError('Steam-библиотека с игрой не найдена. Укажите папку вручную.')
        self._manager().set_game(p); return self._manager().status(force=force,scan_progress=self._scan_report,preview=self._preview)
    @guarded
    def choose_game(self):
        import webview
        p=self.window.create_file_dialog(webview.FileDialog.FOLDER)
        if p: self._manager().set_game(p[0])
        return self._manager().status()
    @guarded
    def choose_archives(self):
        import webview
        return list(self.window.create_file_dialog(webview.FileDialog.OPEN,allow_multiple=True,file_types=('Архивы и коллекции (*.zip;*.rar;*.7z;*.spcollection;*.spmm)','Все файлы (*.*)')) or [])
    @guarded
    def inspect(self,path):
        if str(path).lower().endswith(('.spcollection','.spmm')): return {'collection':True,'path':path,'name':Path(path).stem}
        files,auto,loose,extras=prepare(path); self._manager().require(); existing=[]
        for i,(rel,data) in enumerate(files.items(),1):
            report("Сравнение с установленными файлами",i-1,len(files))
            p=self._manager().game/rel
            if p.is_file() and p.read_bytes()!=data: existing.append(rel)
        return {'path':path,'name':Path(path).stem,'files':list(files),'autoload':auto,'loose':loose,'extras':extras,'existing':existing}
    @guarded
    def install(self,path,name,mapping,folder,allow): self._manager().install(path,name,mapping,folder,allow); return self._manager().status()
    @guarded
    def adopt(self,name): self._manager().adopt(name); return self._manager().status()
    @guarded
    def toggle(self,mid,enabled,allow): self._manager().toggle(mid,enabled,allow); return self._manager().status()
    @guarded
    def remove(self,mid,allow): self._manager().remove(mid,allow); return self._manager().status()
    @guarded
    def save_collection(self,name,description,ids): self._manager().save_collection(name,description,ids); return self._manager().status()
    @guarded
    def activate(self,cid,allow): self._manager().activate(cid,allow); return self._manager().status()
    @guarded
    def collection_toggle(self,cid,enabled,allow): self._manager().collection_toggle(cid,enabled,allow); return self._manager().status()
    @guarded
    def collection_disable_all(self,allow): self._manager().collection_disable_all(allow); return self._manager().status()
    @guarded
    def collection_rename(self,cid,name): self._manager().collection_rename(cid,name); return self._manager().status()
    @guarded
    def collection_remove(self,cid,allow): self._manager().collection_remove(cid,allow); return self._manager().status()
    @guarded
    def reconcile(self,mid,choice,allow): self._manager().reconcile(mid,choice,allow); return self._manager().status()
    @guarded
    def startup_collection(self):
        return next((str(Path(x).resolve()) for x in sys.argv[1:] if x.lower().endswith(('.spmm','.spcollection')) and Path(x).is_file()),None)
    @guarded
    def export_collection(self,cid,mode='spmm'):
        import webview
        extension='.exe' if mode=='exe' else '.spmm'
        p=self.window.create_file_dialog(webview.FileDialog.SAVE,save_filename='collection'+extension,file_types=(('Самоустановка (*.exe)' if mode=='exe' else 'Коллекция (*.spmm)'),))
        if not p: return None
        p=p[0] if isinstance(p,(tuple,list)) else p
        if not p.lower().endswith(extension): p+=extension
        setup=Path(sys.executable).parent/'SPModManager-Setup.exe'
        if not setup.is_file(): setup=None
        if mode=='exe':
            if setup is None: raise ValueError('Для EXE-коллекции установите менеджер через полный установщик.')
            with tempfile.TemporaryDirectory() as d:
                pack=Path(d)/'collection.spmm'; self._manager().export(cid,pack,setup); make_bundle(BASE/'CollectionBootstrap.exe',pack,p)
        else: self._manager().export(cid,p,setup)
        return p
    @guarded
    def import_collection(self,p,allow): self._manager().import_collection(p,allow); return self._manager().status()
    @guarded
    def restore(self,name): self._manager().restore(name); return self._manager().status()
    @guarded
    def open_game(self):
        self._manager().require(); os.startfile(str(self._manager().game)); return True
    @guarded
    def launch(self):
        self._manager().require(); exe=next((x for x in self._manager().game.glob('*.exe') if 'standard' in x.name.lower()),None)
        if not exe: raise ValueError('EXE игры не найден')
        subprocess.Popen([str(exe)],cwd=self._manager().game); return True

def run():
    import webview
    api=Api()
    if SMOKE_MODE:
        from ui_smoke import fixture, watch_native
        fixture(HOME)
    server=LocalUI(api,BASE/'ui',smoke=SMOKE_MODE)
    title='SPMM UI Smoke' if SMOKE_MODE else 'SP // Mod Manager'
    window=webview.create_window(title,server.url,width=1220,height=800,min_size=(850,600),background_color='#10141d',text_select=True)
    api.window=window
    window.events.loaded += lambda: logging.info('Window loaded (local HTTP UI)')
    logging.info('Starting webview; no JS API/DOM binding on startup')
    def smoke_watch():
        if SMOKE_MODE: watch_native(server,window,sys.argv[sys.argv.index('--ui-smoke')+1],title)
    try: webview.start(smoke_watch if SMOKE_MODE else None,gui='edgechromium' if sys.platform=='win32' else None,debug=False)
    except Exception:
        logging.exception('Webview startup failed'); raise
    finally:
        server.close(); faulthandler.cancel_dump_traceback_later()

if __name__=='__main__': run()

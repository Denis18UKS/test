"""Local mod manager. Never executes mod code; game does so when launched."""
from __future__ import annotations
import hashlib, json, os, re, shutil, stat, subprocess, tempfile, time, uuid, zipfile
from datetime import datetime
from pathlib import Path, PurePosixPath
from collections import defaultdict
import threading
from contextlib import contextmanager

class Cancelled(ValueError): pass
_progress=threading.local()

@contextmanager
def operation_progress(callback):
    old=getattr(_progress,"callback",None); _progress.callback=callback
    try: yield
    finally: _progress.callback=old

def report(stage,done=0,total=0,cancellable=True):
    cb=getattr(_progress,"callback",None)
    if cb: cb(stage,done,total,cancellable)

MAX_BYTES = 2 * 1024**3
MAX_FILES = 20000
SECTION = re.compile(r'^\s*\[([^]]+)\]\s*(?:[;#].*)?$')
ENTRY = re.compile(r'^\s*([\w.\-]+)\s*=\s*(.*?)\s*$')
AUTO = re.compile(r'^"(\*?res://[^"\r\n]+)"\s*(?:[;#].*)?$')
RESERVED = {'CON','PRN','AUX','NUL',*(f'COM{i}' for i in range(1,10)),*(f'LPT{i}' for i in range(1,10))}

def sha(data): return hashlib.sha256(data).hexdigest()
def read(p): return p.read_bytes() if p.is_file() else None
def atomic(p, data):
    p.parent.mkdir(parents=True, exist_ok=True)
    if data is None:
        p.unlink(missing_ok=True); return
    fd, tmp = tempfile.mkstemp(dir=p.parent, prefix='.spmm-')
    try:
        with os.fdopen(fd,'wb') as f: f.write(data); f.flush(); os.fsync(f.fileno())
        os.replace(tmp,p)
    finally:
        if os.path.exists(tmp): os.unlink(tmp)
def jbytes(v): return json.dumps(v,ensure_ascii=False,indent=2).encode('utf-8')
def safe_rel(s):
    s=str(s).replace('\\','/').rstrip('/')
    parts=s.split('/')
    if not s or any(not x or x in ('.','..') or x[-1:] in (' ','.') or re.search(r'[<>:"|?*\x00-\x1f]',x) or x.split('.')[0].upper() in RESERVED for x in parts):
        raise ValueError(f'Небезопасный путь: {s}')
    return '/'.join(parts)
def game_rel(s):
    s=safe_rel(s)
    parts=s.split('/')
    if len(parts)<2 or parts[0].startswith('.') or parts[0].casefold() in ('steam','steamapps','windows','system32','_internal'):
        raise ValueError(f'Недопустимый путь мода: {s}')
    if parts[0]!='mods' and Path(s).suffix.lower() in ('.exe','.dll','.bat','.cmd','.ps1','.msi','.sys','.com','.scr','.lnk'):
        raise ValueError(f'Исполняемый файл вне mods/: {s}')
    return s
def target(root, rel):
    p=root / safe_rel(rel)
    if not p.resolve().is_relative_to(root.resolve()): raise ValueError(f'Путь вне игры: {rel}')
    for q in [p,*p.parents]:
        if q == root: break
        if q.is_symlink() or (hasattr(q,'is_junction') and q.is_junction()): raise ValueError(f'Ссылка в пути: {q}')
    if p.exists() and not p.is_file(): raise ValueError(f'Ожидался файл: {p}')
    return p

def cfg_decode(raw):
    raw=raw or b''; bom=raw.startswith(b'\xef\xbb\xbf')
    return raw.decode('utf-8-sig'),bom

def entries(raw):
    txt,_=cfg_decode(raw); sec=''; out={}
    for line in txt.splitlines():
        s=SECTION.match(line)
        if s: sec=s[1].lower(); continue
        m=ENTRY.match(line) if sec=='autoload' else None
        if m:
            if m[1] in out: raise ValueError(f'Дублирующийся ключ в [autoload]: {m[1]}')
            v=AUTO.match(m[2]); out[m[1]]=v[1] if v else m[2]
    return out

def merge_cfg(raw, desired, owned):
    """Only remove exact manager-owned entries; preserve all other bytes/lines."""
    txt,bom=cfg_decode(raw); nl='\r\n' if '\r\n' in txt else '\n'; lines=txt.splitlines(keepends=True)
    current=entries(raw); sec=''; new=[]
    for line in lines:
        s=SECTION.match(line.rstrip('\r\n'))
        if s: sec=s[1].lower()
        m=ENTRY.match(line.rstrip('\r\n')) if sec=='autoload' else None
        if m and m[1] in owned and current.get(m[1])==owned[m[1]] and m[1] not in desired: continue
        new.append(line)
    current=entries(''.join(new).encode()); add={}; next_owned={}
    for k,v in desired.items():
        if not re.fullmatch(r'[\w.\-]+',k) or not AUTO.fullmatch(json.dumps(v,ensure_ascii=False)): raise ValueError(f'Некорректный autoload: {k}')
        if k in current:
            if current[k]!=v: raise ValueError(f'Конфликт autoload {k}: {current[k]} / {v}. Исходная запись сохранена.')
            if owned.get(k)==v: next_owned[k]=v
        else: add[k]=v; next_owned[k]=v
    if add:
        at=None; section_count=0
        for i,line in enumerate(new):
            s=SECTION.match(line.rstrip('\r\n'))
            if s and s[1].lower()=='autoload': section_count+=1; at=i+1
            elif s and at is not None: break
            elif at is not None: at=i+1
        if at is None:
            if new and not new[-1].endswith(('\n','\r')): new[-1]+=nl
            if new and new[-1].strip(): new.append(nl)
            new.append('[autoload]'+nl); at=len(new)
        if at and not new[at-1].endswith(('\n','\r')): new[at-1]+=nl
        new[at:at]=[f'{k}="{v}"{nl}' for k,v in add.items()]
    result=''.join(new).encode('utf-8'); return (b'\xef\xbb\xbf'+result if bom else result),next_owned

LEGACY_LOADER = '*res://mods/modloader.gd'
MODERN_LOADER = '*res://mods/ModLoader/loader.gd'
LOADER_ALIAS = 'LegacyModLoader'

def edit_autoload(raw, key, replacement=None):
    """Rename or remove one known [autoload] key, retaining line endings and comments."""
    txt,bom=cfg_decode(raw); sec=''; managed=False; out=[]
    for line in txt.splitlines(keepends=True):
        stripped=line.rstrip('\r\n'); header=SECTION.match(stripped)
        if header: sec=header[1].lower(); managed=False
        if sec=='autoload' and stripped.strip()=='; >>> SP Mod Loader: managed, do not edit': managed=True
        if sec=='autoload' and stripped.strip()=='; <<< SP Mod Loader': managed=False
        m=ENTRY.match(stripped) if sec=='autoload' else None
        if m and m[1]==key:
            if managed: raise ValueError(f'Запись {key} находится в блоке SP Mod Loader; автоматический перенос небезопасен.')
            if replacement is not None: out.append(re.sub(r'^(\s*)'+re.escape(key)+r'(?=\s*=)',lambda m:m[1]+replacement,line,count=1))
        else: out.append(line)
    return (b'\xef\xbb\xbf' if bom else b'')+''.join(out).encode('utf-8')

def manifest_autoloads(data, folder):
    """Only exact manifest entries pointing within the managed mod folder."""
    try:
        obj=json.loads(data or b'{}'); result={}
        for entry in obj.get('autoloads',[]):
            name=entry.get('name'); path=entry.get('path')
            if not isinstance(name,str) or not re.fullmatch(r'[\w.\-]+',name) or not isinstance(path,str): continue
            path=path.lstrip('*')
            if not path.startswith('res://'): continue
            rel=game_rel(path[6:])
            if rel.startswith(folder+'/'): result[name]='*res://'+rel
        return result
    except (ValueError,TypeError,AttributeError): return {}

def managed_block_entries(raw):
    """Trust only a single well-formed SP Mod Loader block in [autoload]."""
    txt,_=cfg_decode(raw); sec=''; inside=False; count=0; result={}
    for line in txt.splitlines():
        h=SECTION.match(line)
        if h:
            if inside: return {}
            sec=h[1].lower()
        if line.strip()=='; >>> SP Mod Loader: managed, do not edit':
            if sec!='autoload' or inside or count: return {}
            inside=True; count+=1; continue
        if line.strip()=='; <<< SP Mod Loader':
            if not inside: return {}
            inside=False; continue
        if inside:
            m=ENTRY.match(line)
            if m:
                v=AUTO.match(m[2])
                if v: result[m[1]]=v[1]
    return result if count==1 and not inside else {}

def prioritize_modern(raw):
    """Modern loader must precede the mod autoloads; keep all other lines in order."""
    txt,bom=cfg_decode(raw); lines=txt.splitlines(keepends=True); sec=''; first=None; index=None
    for i,line in enumerate(lines):
        header=SECTION.match(line.rstrip('\r\n'))
        if header:
            sec=header[1].lower()
            if sec=='autoload' and first is None: first=i+1
        m=ENTRY.match(line.rstrip('\r\n')) if sec=='autoload' else None
        if m and m[1]=='ModLoader': index=i; break
    if first is not None and index is not None and index!=first:
        line=lines.pop(index)
        if not line.endswith(('\r','\n')): line+='\r\n' if '\r\n' in txt else '\n'
        lines.insert(first,line)
    return (b'\xef\xbb\xbf' if bom else b'')+''.join(lines).encode('utf-8')

def compatible_autoloads(raw, pairs, owned):
    """Known loader collision only. Unknown collisions still fail closed.
    Existing manual legacy entry remains manual after renaming; manager-owned entries
    retain ownership so removing the associated mod removes only its own records.
    """
    current=entries(raw); owned=dict(owned); desired={}; legacy=False; modern=False
    for k,v in pairs:
        if k in ('ModLoader',LOADER_ALIAS) and v==LEGACY_LOADER:
            legacy=True; continue
        if k=='ModLoader' and v==MODERN_LOADER:
            modern=True; continue
        if k in desired and desired[k]!=v: raise ValueError(f'Несовместимые autoload: {k}')
        desired[k]=v
    external=lambda k,v: current.get(k)==v and owned.get(k)!=v
    external_legacy=external('ModLoader',LEGACY_LOADER) or external(LOADER_ALIAS,LEGACY_LOADER)
    external_modern=external('ModLoader',MODERN_LOADER)
    want_legacy=legacy or external_legacy; want_modern=modern or external_modern
    use_alias=want_legacy and (want_modern or current.get(LOADER_ALIAS)==LEGACY_LOADER or current.get('ModLoader')==MODERN_LOADER)
    if use_alias:
        if LOADER_ALIAS in desired and desired[LOADER_ALIAS]!=LEGACY_LOADER: raise ValueError('Конфликт LegacyModLoader: имя уже занято.')
        if LOADER_ALIAS in current and current[LOADER_ALIAS]!=LEGACY_LOADER: raise ValueError('Конфликт LegacyModLoader: имя уже занято.')
        if current.get('ModLoader')==LEGACY_LOADER:
            if LOADER_ALIAS in current: raise ValueError('Старый загрузчик уже зарегистрирован дважды; операция отменена.')
            raw=edit_autoload(raw,'ModLoader',LOADER_ALIAS)
            if owned.get('ModLoader')==LEGACY_LOADER: owned[LOADER_ALIAS]=owned.pop('ModLoader')
    elif want_modern and current.get('ModLoader')==LEGACY_LOADER and owned.get('ModLoader')==LEGACY_LOADER:
        raw=edit_autoload(raw,'ModLoader'); owned.pop('ModLoader')
    def add(k,v):
        if k in desired and desired[k]!=v: raise ValueError(f'Несовместимые autoload: {k}')
        desired[k]=v
    if legacy: add(LOADER_ALIAS if use_alias else 'ModLoader',LEGACY_LOADER)
    if modern: add('ModLoader',MODERN_LOADER)
    # Put modern first among new entries too (it initializes before other mods).
    if desired.get('ModLoader')==MODERN_LOADER: desired={'ModLoader':desired['ModLoader'],**{k:v for k,v in desired.items() if k!='ModLoader'}}
    return raw,desired,owned


def sevenzip():
    import sys
    base=Path(getattr(sys,'_MEIPASS',Path(__file__).parent))
    candidates=[base/'tools'/'7z.exe',Path(os.environ.get('ProgramFiles','C:/Program Files'))/'7-Zip'/'7z.exe']
    return next((str(x) for x in candidates if x.is_file()),None) or shutil.which('7z') or shutil.which('7zz')

def archive_files(path):
    """Read each archive member independently, never extract untrusted paths directly."""
    path=Path(path); out={}; keys=set(); total=0
    def add(name,data):
        nonlocal total
        name=safe_rel(name); key=name.casefold()
        if key in keys: raise ValueError(f'Дубликат пути: {name}')
        keys.add(key); total+=len(data)
        if len(keys)>MAX_FILES or total>MAX_BYTES: raise ValueError('Превышен лимит архива (2 ГБ / 20 000 файлов)')
        out[name]=data
    if zipfile.is_zipfile(path):
        with zipfile.ZipFile(path) as z:
            members=z.infolist()
            if len(members)>MAX_FILES or sum(x.file_size for x in members)>MAX_BYTES: raise ValueError('Слишком большой архив')
            done=0; size=sum(x.file_size for x in members if not x.is_dir())
            report("Распаковка ZIP",0,size)
            for i in members:
                safe_rel(i.filename)
                if stat.S_ISLNK(i.external_attr>>16) or i.flag_bits&1: raise ValueError('Ссылки и зашифрованные архивы не поддерживаются')
                if not i.is_dir():
                    chunks=[]
                    with z.open(i) as stream:
                        while True:
                            chunk=stream.read(1024*1024)
                            if not chunk: break
                            chunks.append(chunk); done+=len(chunk); report("Распаковка ZIP",done,size)
                    add(i.filename,b"".join(chunks))
    else:
        exe=sevenzip()
        if not exe: raise ValueError('Для RAR/7z нужен 7-Zip. Установите 7-Zip или соберите приложение с ним.')
        flags={'creationflags':getattr(subprocess,'CREATE_NO_WINDOW',0)}
        cmd=[exe,'l','-slt','-sccUTF-8','-p-','--',str(path)]
        listing=subprocess.run(cmd,capture_output=True,timeout=60,**flags)
        if listing.returncode: raise ValueError('7-Zip не смог прочитать архив')
        chunks=listing.stdout.decode('utf-8',errors='strict').split('----------',1)
        if len(chunks)!=2: raise ValueError('Не удалось разобрать список 7-Zip')
        records=[]
        for block in re.split(r'\r?\n\s*\r?\n',chunks[1].strip()):
            info=dict(x.split(' = ',1) for x in block.splitlines() if ' = ' in x)
            if 'Path' not in info: continue
            name=safe_rel(info['Path']); attr=info.get('Attributes','')
            if any(k in info for k in ('Symbolic Link','Hard Link','Alternate Stream')) or re.search(r'(^|\s)l[rwx-]{9}',attr) or info.get('Encrypted')=='+': raise ValueError('Неподдерживаемая ссылка или шифрование')
            if info.get('Folder')=='+' or attr.startswith('D'): continue
            size=int(info.get('Size','0')); records.append((name,info['Path'],size))
        if len(records)>MAX_FILES or sum(r[2] for r in records)>MAX_BYTES: raise ValueError('Слишком большой архив')
        done=0; total_size=sum(r[2] for r in records)
        for name,original,size in records:
            report('Распаковка RAR/7z: '+name,done,total_size)
            r=subprocess.run([exe,'x','-so','-spd','-p-','--',str(path),original],capture_output=True,timeout=180,**flags)
            if r.returncode or len(r.stdout)!=size: raise ValueError(f'Не удалось извлечь {name}')
            add(name,r.stdout); done+=size; report("Распаковка RAR/7z",done,total_size)
    if not out: raise ValueError('Архив пуст')
    return out

def shared_config(raw):
    """Only treat missing entries as optional when the config explicitly says so."""
    text,_=cfg_decode(raw)
    comments=' '.join(x.lstrip(';# ').casefold() for x in text.splitlines() if x.lstrip().startswith((';','#')))
    return 'same file comes with all of them' in comments and 'a line for a mod that you do not have does nothing' in comments

# Recognize the supplied legacy loader exactly (line endings/BOM are irrelevant).
LEGACY_SCRIPT_SHA='3f8d7e63dcdc5447e62293746e93260240dc0f786ae63584b089c71f24d32156'
LEGACY_ANCHOR=b'\t\t# res:// falls back to the game folder for files that aren\'t in the .pck\n'
LEGACY_GUARD=b'\t\t# SPMM: skip scripts already registered as standalone autoloads.\n\t\tvar spmm_path := "res://mods/%s/mod.gd" % folder\n\t\tvar spmm_registered := false\n\t\tfor spmm_prop in ProjectSettings.get_property_list():\n\t\t\tvar spmm_key := String(spmm_prop["name"])\n\t\t\tif spmm_key.begins_with("autoload/") and String(ProjectSettings.get_setting(spmm_key)).trim_prefix("*") == spmm_path:\n\t\t\t\tspmm_registered = true\n\t\t\t\tbreak\n\t\tif spmm_registered:\n\t\t\tcontinue\n'

def legacy_original(data):
    if data is None: return None
    nl=b'\r\n' if b'\r\n' in data else b'\n'
    guard=LEGACY_GUARD.replace(b'\n',nl)
    candidate=data.replace(guard,b'',1)
    try: normalized=candidate.decode('utf-8-sig').replace('\r\n','\n').rstrip('\n').encode()
    except UnicodeError: return None
    return candidate if sha(normalized)==LEGACY_SCRIPT_SHA else None

def guarded_legacy(data):
    original=legacy_original(data)
    if original is None: return None
    nl=b'\r\n' if b'\r\n' in original else b'\n'
    anchor=LEGACY_ANCHOR.replace(b'\n',nl)
    return original.replace(anchor,LEGACY_GUARD.replace(b'\n',nl)+anchor,1)

def prepare(path, mapping=None, folder=''):
    files=archive_files(path); mapped={}; auto={}; loose=[]; extras=[]; mapping=mapping or {}; optional=set(); required=set()
    roots={'mods'}
    for src,data in files.items():
        if src.split('/')[-1].lower()=='override.cfg':
            for k,v in entries(data).items():
                if not v.lstrip('*').startswith('res://'): raise ValueError(f'Некорректный autoload: {k}={v}')
                roots.add(game_rel(v.lstrip('*')[6:]).split('/')[0])
    mapped_keys=set()
    for index,(src,data) in enumerate(files.items(),1):
        report("Проверка структуры архива",index,len(files))
        parts=src.split('/'); low=[p.lower() for p in parts]
        if parts[-1].lower()=='override.cfg':
            for k,v in entries(data).items():
                if k in auto and auto[k]!=v: raise ValueError(f'Разные значения {k} в архиве')
                auto[k]=v
                (optional if shared_config(data) else required).add(k)
            continue
        if src in mapping:
            dst=mapping[src].strip()
            if not dst: continue
            dst=game_rel(dst)
        elif any(part in roots for part in parts[:-1]):
            at=next(i for i,part in enumerate(parts[:-1]) if part in roots)
            dst='/'.join(parts[at:])
        elif 'mods' in low and low.index('mods')<len(parts)-1:
            dst='mods/'+'/'.join(parts[low.index('mods')+1:])
        elif parts[-1].lower()=='modloader.gd': dst='mods/modloader.gd'
        elif parts[-1].lower().endswith(('.txt','.md','.pdf','.url')) or low[0]=='__macosx': extras.append(src); continue
        elif folder: dst='mods/'+safe_rel(folder)+'/'+src
        else: loose.append(src); continue
        dst=game_rel(dst)
        if dst.casefold() in mapped_keys: raise ValueError(f'Дублирующийся целевой путь {dst}')
        mapped[dst]=data; mapped_keys.add(dst.casefold())
    for k in sorted(optional-required):
        rel=game_rel(auto[k].lstrip('*')[6:])
        if rel not in mapped:
            extras.append(f'Не относится к архиву: {k} = {auto.pop(k)}')
    if 'mods/modloader.gd' in mapped and not any(v.lstrip('*')=='res://mods/modloader.gd' for v in auto.values()): auto['ModLoader']='*res://mods/modloader.gd'
    for k,v in auto.items():
        if not isinstance(v,str) or not v.lstrip('*').startswith('res://'): raise ValueError(f'Некорректный autoload: {k}={v}')
        game_rel(v.lstrip('*')[6:])
    return mapped,auto,loose,extras

class Manager:
    def __init__(self,home,autoload=True):
        self.home=Path(home); self.home.mkdir(parents=True,exist_ok=True); self.settings=self.home/'settings.json'; self.game=None; self.startup_error=None; self._hash_cache={}
        report('Чтение настроек менеджера',0,1)
        if autoload and self.settings.exists():
            try:
                p=Path(json.loads(self.settings.read_text('utf-8'))['game']); self.set_game(p) if p.is_dir() else None
            except Cancelled: raise
            except Exception as e:
                self.game=None; self.startup_error=str(e)
        report('Чтение настроек менеджера',1,1)
    def set_game(self,p):
        report('Проверка папки игры')
        p=Path(p).resolve()
        if not p.is_dir() or not (any(x.suffix.lower()=='.pck' for x in p.iterdir() if x.is_file()) or any('standard' in x.name.lower() and x.suffix.lower()=='.exe' for x in p.iterdir())): raise ValueError('Выберите корневую папку игры (EXE или PCK)')
        self.game=p
        try:
            self.work=self.home/'games'/sha(str(p).casefold().encode())[:20]; self.work.mkdir(parents=True,exist_ok=True)
            self.statefile=self.work/'state.json'; self.blobs=self.work/'blobs'; self.blobs.mkdir(exist_ok=True)
            report('Загрузка библиотеки',0,1)
            self.state=json.loads(self.statefile.read_text('utf-8')) if self.statefile.exists() else {'mods':{},'active':[],'baseline':{},'owned':{},'applied':{},'collections':{},'log':[]}
            report('Загрузка библиотеки',1,1)
            self.recover(); self.migrate(self.state); self._hash_cache.clear()
            self._load_scan_cache()
            settings=jbytes({'game':str(p)})
            if read(self.settings)!=settings: atomic(self.settings,settings)
            self.startup_error=None
        except Exception as e:
            self.game=None; self.startup_error=str(e); raise
    @staticmethod
    def migrate(s):
        if 'manual_active' not in s:
            # Old versions had a single effective active list. Recover an exact matching collection when possible.
            active=s['active']; match=next((k for k,c in s['collections'].items() if active and set(c.get('active',c['mods']))==set(active)),None)
            s['enabled_collections']=[match] if match else []
            s['manual_active']=[] if match else list(active)
        s.setdefault('enabled_collections',[])
        return s
    @staticmethod
    def effective(s):
        active=list(s['manual_active'])
        for cid in s['enabled_collections']:
            c=s['collections'].get(cid)
            if c: active.extend(c.get('active',c['mods']))
        # Preserve existing file priority where possible.
        wanted=set(active); s['active']=list(dict.fromkeys([x for x in s['active'] if x in wanted]+active))
    @staticmethod
    def set_mod(s,mid,enabled):
        s['manual_active']=[x for x in s['manual_active'] if x!=mid]
        containing=[s['collections'][k] for k in s['enabled_collections'] if mid in s['collections'][k]['mods']]
        for c in containing:
            c['active']=[x for x in c.get('active',c['mods']) if x!=mid]
            if enabled: c['active'].append(mid)
        if enabled and not containing: s['manual_active'].append(mid)
        Manager.effective(s)
    def require(self):
        if self.game is None: raise ValueError('Сначала выберите папку игры')
    def put(self,b):
        if b is None: return None
        h=sha(b); p=self.blobs/h
        if not p.exists(): atomic(p,b)
        return h
    def blob(self,h): return None if h is None else (self.blobs/h).read_bytes()
    def clone(self): return self.migrate(json.loads(json.dumps(self.state)))
    def save(self,s): atomic(self.statefile,jbytes(s)); self.state=s
    def recover(self):
        journal=self.work/'pending.json'
        if journal.exists():
            j=json.loads(journal.read_text('utf-8'))
            for i,(rel,h) in enumerate(j['before'].items()):
                report('Восстановление файлов',i,len(j['before']),False); atomic(target(self.game,rel),self.blob(h))
            self.save(self.migrate(j['old'])); journal.unlink()
    def apply(self,s,action,allow=False,adopt_owned=None,drift=None):
        self.require(); old=self.state; layers={}; pairs=[]; conflicts=[]; drift=drift or {}; unresolved=set()
        def permitted(message): return allow is True or (isinstance(allow,list) and message in allow)
        report("Подготовка операции")
        for mid in s['active']:
            m=s['mods'][mid]
            for rel,h in m['files'].items():
                if rel in layers and layers[rel]!=h: conflicts.append(rel)
                if rel=='mods/modloader.gd' and rel in layers: continue
                layers[rel]=h
            pairs.extend(m['autoload'].items())
        cfg=target(self.game,'override.cfg'); raw=read(cfg)
        working,desired,ownership=compatible_autoloads(raw,pairs,{**old['owned'],**(adopt_owned or {})})
        tracked=set(layers); affected=set(old['applied'])|tracked; before={}; writes={}
        legacy_rel='mods/modloader.gd'
        if LEGACY_LOADER in entries(raw).values() and target(self.game,legacy_rel).is_file(): affected.add(legacy_rel)
        if len({r.casefold() for r in affected}) != len(affected): raise ValueError('Конфликт регистра путей')
        for i,rel in enumerate(sorted(affected),1):
            report('Проверка файлов игры: '+rel,i-1,len(affected))
            p=target(self.game,rel); current=self.put(read(p)); before[rel]=current
            if rel in old['applied'] and current!=old['applied'][rel]:
                if rel in drift and current==drift[rel]: pass
                elif current is None and rel not in layers: s['baseline'][rel]=None
                elif rel in layers and layers[rel]==old['applied'][rel] and rel!='mods/modloader.gd': unresolved.add(rel)
                else: raise ValueError(f'Файл изменён вне менеджера: {rel}. Откройте «Мои моды» → Проверить файлы и выберите действие.')
            if rel not in s['baseline']: s['baseline'][rel]=current
            base=s['baseline'][rel]; wanted=layers.get(rel,base)
            if rel=='mods/modloader.gd' and base is not None: wanted=base
            elif rel in layers and base is not None and base!=wanted and old['applied'].get(rel)!=wanted and current!=wanted and rel not in drift: conflicts.append(rel)
            writes[rel]=wanted
        # Modern loader may add manifest autoloads after our original install.
        # If an exact declared entry would point at a file we are removing, take
        # ownership only inside its managed block. Never erase unrelated manual entries.
        generated=managed_block_entries(working); current_entries=entries(working)
        for manifest,h in old['applied'].items():
            if not manifest.endswith('/mod.json') or not h or manifest in layers: continue
            for key,val in manifest_autoloads(self.blob(h),manifest.rsplit('/',1)[0]).items():
                rel=val.lstrip('*')[6:]
                if current_entries.get(key)!=val or key in desired or rel not in old['applied'] or rel in layers or writes.get(rel,'unchanged') is not None: continue
                if generated.get(key)!=val and ownership.get(key)!=val:
                    message=f'Конфликт файлов; запись {key} вручную ссылается на отключаемый мод: {rel}. Удалить эту запись из override.cfg?'
                    if not permitted(message): raise ValueError(message)
                ownership[key]=val
        if conflicts:
            message='Конфликт файлов; требуется явное подтверждение: '+', '.join(sorted(set(conflicts)))
            if not permitted(message): raise ValueError(message)
        for k,v in desired.items():
            rel=game_rel(v.lstrip('*')[6:]); h=writes.get(rel,'not-managed')
            if rel in unresolved and entries(raw).get(k)!=v: raise ValueError('Сначала восстановите изменённую зависимость: '+rel)
            if (h is None) or (h=='not-managed' and not target(self.game,rel).is_file()): raise ValueError(f'Отсутствует зависимость autoload {k}: {rel}')
        merged,s['owned']=merge_cfg(working,desired,ownership); before['override.cfg']=self.put(raw)
        actual=entries(merged)
        modern_live=actual.get('ModLoader')==MODERN_LOADER
        legacy_live=LEGACY_LOADER in actual.values()
        if modern_live and legacy_live: merged=prioritize_modern(merged)
        if legacy_live:
            def exists(rel):
                return writes[rel] is not None if rel in writes else target(self.game,rel).is_file()
            for path in (('mods/modloader.gd','mods/ModLoader/loader.gd') if modern_live else ('mods/modloader.gd',)):
                if not exists(path): raise ValueError('Отсутствует загрузчик: '+path)
            # Legacy scans every direct mods/<folder>/mod.gd. Do not start it twice.
            duplicate=[]
            for key,val in actual.items():
                rel=val.lstrip('*')[6:] if val.lstrip('*').startswith('res://') else ''
                if re.fullmatch(r'mods/[^/]+/mod\.gd',rel) and exists(rel):
                    duplicate.append(f'{key}: {rel}')
            # For the known legacy loader, preserve the original in the transaction and skip explicit autoloads.
            direct_paths={val.lstrip('*')[6:] for val in actual.values() if val.lstrip('*').startswith('res://')}
            if duplicate:
                data=self.blob(writes[legacy_rel]) if legacy_rel in writes else read(target(self.game,legacy_rel))
                patched=guarded_legacy(data)
                if patched is not None:
                    writes[legacy_rel]=self.put(patched); tracked.add(legacy_rel); duplicate=[]
            else: patched=None
            folders={r.split('/')[1] for r in writes if r.startswith('mods/') and r.count('/')>=2} if modern_live else set()
            mod_dir=self.game/'mods'
            if modern_live and mod_dir.is_dir(): folders.update(x.name for x in mod_dir.iterdir() if x.is_dir() and not x.is_symlink())
            for folder in folders:
                legacy=f'mods/{folder}/mod.gd'; manifest=f'mods/{folder}/mod.json'
                if exists(legacy) and exists(manifest):
                    data=self.blob(writes[manifest]) if manifest in writes else read(target(self.game,manifest))
                    try:
                        meta=json.loads(data)
                        for entry in meta.get('autoloads',[]):
                            if isinstance(entry,dict) and str(entry.get('path','')).lstrip('*')==f'res://{legacy}' and not (patched is not None and legacy in direct_paths): duplicate.append(f'{folder}: {legacy}')
                    except (ValueError,TypeError,AttributeError):
                        duplicate.append(f'{folder}: манифест не читается')
            if duplicate:
                message='Риск двойного запуска: '+', '.join(sorted(set(duplicate)))+'. Подтвердите установку только если доверяете совместимости.'
                if not permitted(message): raise ValueError(message)
        for key,val in entries(merged).items():
            rel=val.lstrip('*')[6:] if val.lstrip('*').startswith('res://') else ''
            if rel in writes and writes[rel] is None: raise ValueError(f'Файл используется существующей записью {key}: {rel}')
        if raw is not None or merged: writes['override.cfg']=self.put(merged)
        s['applied']={rel:writes[rel] for rel in tracked}; s['baseline']={rel:s['baseline'][rel] for rel in tracked}
        s['log']=(s['log']+[{'time':time.strftime('%Y-%m-%d %H:%M:%S'),'action':action}])[-200:]
        report('Резервное копирование',0,1)
        journal=self.work/'pending.json'; backup=self.work/'backups'/f'{datetime.now().strftime("%Y%m%d-%H%M%S-%f")}-{uuid.uuid4().hex[:6]}.json'
        atomic(backup,jbytes({'before':before,'old':old})); atomic(journal,jbytes({'before':before,'old':old}))
        try:
            for i,(rel,h) in enumerate(writes.items(),1):
                report("Установка файлов: "+rel,i-1,len(writes))
                p=target(self.game,rel)
                if rel in unresolved: continue
                if before[rel]!=h: atomic(p,self.blob(h))
                if h is None and rel.startswith('mods/'):
                    d=p.parent
                    while d!=self.game/'mods':
                        try: d.rmdir()
                        except OSError: break
                        d=d.parent
            report("Сохранение состояния",0,1,False)
            self.save(s); journal.unlink(); self._hash_cache.clear()
        except Exception:
            self.recover(); backup.unlink(missing_ok=True); raise
    def install(self,path,name='',mapping=None,folder='',allow=False):
        self.require(); files,auto,loose,_=prepare(path,mapping,folder)
        if loose: raise ValueError('Назначьте целевые пути: '+', '.join(loose))
        if not files: raise ValueError('Нет файлов мода')
        # A patch replacing another mod's script is not a standalone dependency.
        if mapping and any(str(v).replace('\\','/').lower()=='mods/n0l1kcustomization/mod.gd' for v in mapping.values()) and not target(self.game,'mods/n0l1kCustomization/mod.gd').is_file():
            raise ValueError('Сначала установите n0l1kCustomization: архив содержит замену его mod.gd, а не весь мод.')
        loader=self.game/'mods/modloader.gd'
        if loader.is_file() and ('mods/modloader.gd' in files or not auto):
            current=entries(read(self.game/'override.cfg'))
            for k,v in current.items():
                if v.lstrip('*')=='res://mods/modloader.gd':
                    data=read(target(self.game,'mods/modloader.gd')); files['mods/modloader.gd']=legacy_original(data) or data; auto[k]=v
        s=self.clone(); name=name.strip() or Path(path).stem; mid=next((k for k,v in s['mods'].items() if v['name'].casefold()==name.casefold()),uuid.uuid4().hex)
        stored={}
        for i,(k,v) in enumerate(files.items(),1):
            report('Сохранение в библиотеку',i-1,len(files)); stored[k]=self.put(v)
        s['mods'][mid]={'name':name,'source':Path(path).name,'files':stored,'autoload':auto}
        self.set_mod(s,mid,True)
        self.apply(s,'Установка: '+name,allow); return mid
    def adopt(self,name):
        self.require(); name=safe_rel(name)
        if '/' in name or name.casefold() in ('modloader.gd','modloader'): raise ValueError('Общий загрузчик нельзя импортировать отдельно')
        p=self.game/'mods'/name
        if p.is_symlink() or not p.exists(): raise ValueError('Мод не найден')
        candidates=[p] if p.is_file() else [x for x in p.rglob('*') if x.is_file()]
        if not candidates or len(candidates)>MAX_FILES or sum(x.stat().st_size for x in candidates)>MAX_BYTES: raise ValueError('Пустой или слишком большой мод')
        s=self.clone(); files={}; auto={}; mid=uuid.uuid4().hex
        for f in candidates:
            rel=game_rel(f.relative_to(self.game).as_posix()); h=self.put(read(target(self.game,rel)))
            if rel in s['applied']: raise ValueError(f'Файл уже управляется: {rel}')
            files[rel]=h; s['baseline'][rel]=None
        current=entries(read(self.game/'override.cfg'))
        for k,v in current.items():
            if v.lstrip('*').startswith('res://') and v.lstrip('*')[6:] in files:
                auto[k]=v; s['owned'][k]=v
        loader=self.game/'mods/modloader.gd'
        if loader.is_file() and any(v.lstrip('*')=='res://mods/modloader.gd' for v in current.values()):
            data=read(target(self.game,'mods/modloader.gd')); files['mods/modloader.gd']=self.put(legacy_original(data) or data)
            for k,v in current.items():
                if v.lstrip('*')=='res://mods/modloader.gd': auto[k]=v
        s['mods'][mid]={'name':name,'source':'Импорт с диска','files':files,'autoload':auto}; self.set_mod(s,mid,True)
        # Adopt existing entries only if explicitly associated with this mod; shared entries stay external.
        self.apply(s,'Импорт установленного: '+name,adopt_owned={k:v for k,v in auto.items() if v.lstrip('*')[6:] in files and v.lstrip('*')!='res://mods/modloader.gd'})
    def toggle(self,mid,enabled,allow=False):
        s=self.clone(); self.set_mod(s,mid,enabled)
        self.apply(s,('Включён: ' if enabled else 'Отключён: ')+s['mods'][mid]['name'],allow)
    @staticmethod
    def forget(s,mid):
        s['mods'].pop(mid); s['manual_active']=[x for x in s['manual_active'] if x!=mid]
        for c in s['collections'].values():
            c['mods']=[x for x in c['mods'] if x!=mid]
            if 'active' in c: c['active']=[x for x in c['active'] if x!=mid]
        Manager.effective(s)
    def remove(self,mid,allow=False):
        s=self.clone(); name=s['mods'][mid]['name']; self.forget(s,mid)
        self.apply(s,'Удалён: '+name,allow)
    def save_collection(self,name,description,ids):
        s=self.clone(); cid=uuid.uuid4().hex; chosen=[x for x in dict.fromkeys(ids) if x in s['mods']]; active=[x for x in s['active'] if x in chosen]
        s['collections'][cid]={'name':name.strip() or 'Коллекция','description':description,'version':'1.0','mods':chosen,'active':active}
        if active:
            s['enabled_collections'].append(cid); s['manual_active']=[x for x in s['manual_active'] if x not in active]
        report('Сохранение коллекции',0,1,False); self.save(s); return cid
    def activate(self,cid,allow=False):
        # Backwards-compatible exclusive activation for existing callers.
        s=self.clone(); s['manual_active']=[]; s['enabled_collections']=[cid]; self.effective(s); self.apply(s,'Коллекция: '+s['collections'][cid]['name'],allow)
    def collection_toggle(self,cid,enabled,allow=False):
        s=self.clone(); c=s['collections'][cid]; s['enabled_collections']=[x for x in s['enabled_collections'] if x!=cid]
        if enabled:
            s['enabled_collections'].append(cid); s['manual_active']=[x for x in s['manual_active'] if x not in c.get('active',c['mods'])]
        self.effective(s); self.apply(s,'Коллекция: '+c['name'],allow)
    def collection_disable_all(self,allow=False):
        s=self.clone(); s['enabled_collections']=[]; self.effective(s); self.apply(s,'Все коллекции отключены',allow)
    def collection_rename(self,cid,name):
        s=self.clone(); s['collections'][cid]['name']=name.strip() or 'Коллекция'; report('Сохранение коллекции',0,1,False); self.save(s)
    def collection_remove(self,cid,allow=False):
        s=self.clone(); name=s['collections'].pop(cid)['name']; s['enabled_collections']=[x for x in s['enabled_collections'] if x!=cid]; self.effective(s); self.apply(s,'Коллекция удалена: '+name,allow)
    def _load_scan_cache(self):
        # Read-only optimization. Every mutation still independently checks real bytes.
        try:
            data=json.loads((self.work/'scan-cache-v1.json').read_text('utf-8'))
            if data.get('version')!=1: return
            self._hash_cache={rel:(tuple(v[0]),v[1]) for rel,v in data.get('hashes',{}).items()
                              if rel in self.state['applied'] and len(v[0])==5 and re.fullmatch(r'[a-f0-9]{64}',v[1])}
        except (OSError,ValueError,TypeError,KeyError,AttributeError): self._hash_cache={}
    def _save_scan_cache(self):
        try:
            data={'version':1,'hashes':{rel:v for rel,v in self._hash_cache.items() if rel in self.state['applied']}}
            path=self.work/'scan-cache-v1.json'; content=jbytes(data)
            if read(path)!=content: atomic(path,content)
        except OSError: pass
    def changes(self, force=False, on_file=None):
        self.require(); result={}; owners=defaultdict(list)
        for mid in self.state['active']:
            for rel in self.state['mods'][mid]['files']: owners[rel].append(mid)
        applied=self.state['applied']
        for i,(rel,h) in enumerate(applied.items(),1):
            report('Сверка файлов игры: '+rel,i-1,len(applied))
            if on_file: on_file(i-1,rel,False)
            p=target(self.game,rel)
            if not p.is_file(): actual=None; self._hash_cache.pop(rel,None)
            else:
                st=p.stat(); stamp=(st.st_size,st.st_mtime_ns,st.st_ctime_ns,st.st_ino,st.st_dev); cached=self._hash_cache.get(rel)
                if not force and cached and cached[0]==stamp: actual=cached[1]
                else:
                    digest=hashlib.sha256()
                    with p.open('rb') as f:
                        for chunk in iter(lambda:f.read(1024*1024),b''):
                            report('Сверка файлов игры: '+rel,i-1,len(applied)); digest.update(chunk)
                    actual=digest.hexdigest()
                    after=p.stat()
                    if (after.st_size,after.st_mtime_ns,after.st_ctime_ns,after.st_ino,after.st_dev)==stamp: self._hash_cache[rel]=(stamp,actual)
                    else: self._hash_cache.pop(rel,None)
            if actual!=h:
                for mid in owners[rel] or ['@loader']:
                    result.setdefault(mid,[]).append({'path':rel,'kind':'missing' if actual is None else 'changed'})
            if on_file: on_file(i,rel,True)
        report('Сверка файлов игры завершена',len(applied),len(applied))
        return result
    def reconcile(self,mid,choice,allow=False):
        self.require(); s=self.clone(); mod=s['mods'].get(mid); paths=set(mod['files']) if mod else {'mods/modloader.gd'} if mid=='@loader' else set()
        if not paths: raise ValueError('Мод не найден')
        drift={}
        for rel in paths & self.state['applied'].keys():
            actual=self.put(read(target(self.game,rel)))
            if actual!=self.state['applied'][rel]: drift[rel]=actual
        if not drift: return
        if choice=='restore':
            self.apply(s,'Восстановление файлов',allow,drift=drift); return
        if mod is None: raise ValueError('Общий загрузчик можно только восстановить')
        others={r for x in s['active'] if x!=mid for r in s['mods'][x]['files']}
        if others.intersection(drift): raise ValueError('Изменены общие файлы. Сначала восстановите их или отключите зависимые моды.')
        if choice=='import':
            if any(h is None for h in drift.values()): raise ValueError('Удалённые файлы нельзя импортировать. Выберите отключение или восстановление.')
            mod['files'].update(drift)
        elif choice in ('accept','remove'):
            if choice=='remove': self.forget(s,mid)
            else: self.set_mod(s,mid,False)
            # Respect the current disk state for the explicitly reconciled files.
            s['baseline'].update(drift)
        else: raise ValueError('Неизвестное действие')
        self.apply(s,'Синхронизация: '+mod['name'],allow,drift=drift)
    def export(self,cid,path,setup=None):
        c=self.state['collections'][cid]; mods={x:self.state['mods'][x] for x in c['mods']}; hashes={h for m in mods.values() for h in m['files'].values()}; modern=Path(path).suffix.lower()=='.spmm'
        manifest={'format':2 if modern else 1,'collection':c,'mods':mods}
        if modern and setup is not None:
            setup=Path(setup).read_bytes(); manifest['setup_sha256']=sha(setup)
        else: setup=None
        with zipfile.ZipFile(path,'w',zipfile.ZIP_DEFLATED) as z:
            z.writestr('manifest.json',jbytes(manifest))
            for h in sorted(hashes): z.writestr('blobs/'+h,self.blob(h))
            if setup is not None: z.writestr('manager/SPModManager-Setup.exe',setup)
    def import_collection(self,path,allow=False):
        data=archive_files(path); m=json.loads(data['manifest.json']);
        if m.get('format') not in (1,2): raise ValueError('Неизвестный формат коллекции')
        if 'setup_sha256' in m and sha(data.get('manager/SPModManager-Setup.exe',b''))!=m['setup_sha256']: raise ValueError('Повреждён установщик менеджера')
        s=self.clone(); ids={}
        for oldid,mod in m['mods'].items():
            files={}; auto=mod['autoload'];
            for rel,h in mod['files'].items():
                rel=game_rel(rel)
                if not re.fullmatch('[a-f0-9]{64}',h) or sha(data['blobs/'+h])!=h: raise ValueError('Повреждённая коллекция')
                files[rel]=self.put(data['blobs/'+h])
            for k,v in auto.items(): game_rel(v.lstrip('*')[6:]) if v.lstrip('*').startswith('res://') else (_ for _ in ()).throw(ValueError('Неверный autoload'))
            mid=next((k for k,v in s['mods'].items() if v['name'].casefold()==str(mod['name']).casefold()),uuid.uuid4().hex); ids[oldid]=mid; s['mods'][mid]={'name':str(mod['name']),'source':'Коллекция','files':files,'autoload':auto}
        c=m['collection']; cid=uuid.uuid4().hex; chosen=[ids[x] for x in c['mods']]; active=[ids[x] for x in c.get('active',c['mods'])]
        if not set(active)<=set(chosen): raise ValueError('Некорректный состав коллекции')
        s['collections'][cid]={'name':str(c['name']),'description':str(c.get('description','')),'version':str(c.get('version','1.0')),'mods':chosen,'active':active}; s['manual_active']=[]; s['enabled_collections']=[cid]; s['active']=active; self.apply(s,'Импорт: '+str(c['name']),allow)
    def backups(self): return sorted((self.work/'backups').glob('*.json'),reverse=True)
    def restore(self,name):
        if not re.fullmatch(r'[\w-]+\.json',name) or not self.backups() or self.backups()[0].name!=name: raise ValueError('Можно откатить только последнюю операцию')
        b=json.loads((self.work/'backups'/name).read_text('utf-8')); before={rel:self.put(read(target(self.game,rel))) for rel in b['before']}; j=self.work/'pending.json'; atomic(j,jbytes({'before':before,'old':self.state}))
        try:
            report('Восстановление резервной копии',0,len(b['before']),False)
            for rel,h in b['before'].items(): atomic(target(self.game,rel),self.blob(h))
            self.save(self.migrate(b['old'])); self._hash_cache.clear(); j.unlink(); (self.work/'backups'/name).unlink()
        except Exception: self.recover(); raise
    def snapshot(self):
        """Library-only view; safe to display before touching any installed mod files."""
        if not self.game: return {'game':None,'mods':[],'collections':[],'external':[],'backups':[],'log':[],'startup_error':self.startup_error}
        return {'game':str(self.game),'mods':[{'id':k,'name':v['name'],'source':v['source'],'count':len(v['files']),'files':list(v['files']),'autoload':v['autoload'],'enabled':k in self.state['active']} for k,v in self.state['mods'].items()], 'collections':[{'id':k,**v,'enabled':k in self.state['enabled_collections']} for k,v in self.state['collections'].items()], 'external':[],'backups':[],'log':self.state['log'][::-1],'autoload':{},'changes':{},'unverified':True}
    def status(self, force=False, scan_progress=None, preview=None):
        result=self.snapshot()
        if preview: preview(dict(result))
        if not self.game: return result
        cfg=read(target(self.game,'override.cfg')); err=None
        try: autoload=entries(cfg)
        except Exception as e: autoload={}; err=str(e)
        report('Поиск установленных модов')
        managed=set(); mods=list(self.state['mods'].values()); directory=self.game/'mods'
        disk=list(directory.iterdir()) if directory.is_dir() else []
        files=len(self.state['applied']); mod_total=len(mods)+len(disk); total=mod_total+files+1
        def scan(stage,done,mods_done,files_done,item=''):
            if scan_progress: scan_progress(stage,done,total,mods_done,mod_total,files_done,files,item)
        scan('Индекс библиотеки',0,0,0)
        for i,m in enumerate(mods,1):
            report('Индекс библиотеки: '+m['name'],i-1,len(mods))
            scan('Индекс библиотеки',i-1,i-1,0,m['name'])
            managed.update(p.split('/')[1].casefold() for p in m['files'] if p.startswith('mods/'))
            scan('Индекс библиотеки',i,i,0,m['name'])
        external=[]
        for i,p in enumerate(disk,1):
            report('Поиск модов: '+p.name,i-1,len(disk))
            scan('Поиск модов в папке игры',len(mods)+i-1,len(mods)+i-1,0,p.name)
            if p.name.casefold() not in managed: external.append(p.name)
            scan('Поиск модов в папке игры',len(mods)+i,len(mods)+i,0,p.name)
        report('Поиск модов завершён',len(disk),len(disk))
        def file_progress(done,rel,complete): scan('Проверка файлов игры',mod_total+done,mod_total,done,rel)
        changes=self.changes(force=force,on_file=file_progress)
        scan('Сохранение результата проверки',total-1,mod_total,files)
        self._save_scan_cache()
        result.update(external=external,backups=[x.name for x in self.backups()],autoload=autoload,cfg_error=err,changes=changes,unverified=False)
        scan('Сканирование завершено',total,mod_total,files)
        return result

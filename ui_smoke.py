"""Synthetic scan fixture and native Windows smoke checks. Never uses real game data."""
import ctypes, json, time, zipfile
from pathlib import Path
from core import Manager


def fixture(home):
    root=Path(home).parent; game=root/'smoke-game'; game.mkdir(exist_ok=True); (game/'game.pck').touch()
    m=Manager(home); m.set_game(game)
    for i in range(3):
        path=root/f'Smoke{i}.zip'
        with zipfile.ZipFile(path,'w') as z:
            for k in range(30): z.writestr(f'mods/Smoke{i}/file{k:02d}.txt',f'test {i}-{k}')
            z.writestr(f'mods/Smoke{i}/script.gd','extends Node')
            z.writestr('override.cfg',f'[autoload]\nSmoke{i}="*res://mods/Smoke{i}/script.gd"\n')
        m.install(path)
    return m


def evaluate(events):
    events=sorted(events,key=lambda e:e.get('seq',0))
    progress=[e for e in events if e.get('kind')=='progress' and e.get('visible')]
    complete=[e for e in events if e.get('kind')=='complete' and e.get('ok') and e.get('mods',0)>=3]
    nav=[e for e in events if e.get('kind')=='navigation' and e.get('busy')]
    beat=[e for e in events if e.get('kind')=='heartbeat' and e.get('busy')]
    preview=[e for e in events if e.get('kind')=='preview' and e.get('mods',0)>=3]
    monotonic=all(a['done']<=b['done'] and a['total']==b['total'] for a,b in zip(progress,progress[1:]))
    inaccurate=[e for e in progress if not (0<=e['done']<=e['total'] and e['pc']==e['done']*100//e['total'])]
    return {'ok':bool(len(progress)>=4 and len({e['done'] for e in progress})>=3 and monotonic and not inaccurate and complete and nav and len(beat)>=3 and preview), 'progress_samples':len(progress),'monotonic':monotonic,'accurate_percentages':not inaccurate,'inaccurate_samples':inaccurate[:5],'navigation':len(nav),'heartbeats':len(beat),'preview':len(preview),'completed':len(complete)}


def watch_native(server,window,output,title):
    from ctypes import wintypes
    user32=ctypes.WinDLL('user32',use_last_error=True)
    user32.FindWindowW.argtypes=[wintypes.LPCWSTR,wintypes.LPCWSTR]; user32.FindWindowW.restype=wintypes.HWND
    user32.SendMessageTimeoutW.argtypes=[wintypes.HWND,wintypes.UINT,wintypes.WPARAM,wintypes.LPARAM,wintypes.UINT,wintypes.UINT,ctypes.POINTER(ctypes.c_size_t)]; user32.SendMessageTimeoutW.restype=wintypes.LPARAM
    user32.IsHungAppWindow.argtypes=[wintypes.HWND]; user32.IsHungAppWindow.restype=wintypes.BOOL
    good=hung=timeouts=scan_timeouts=0; max_delay=0.0; deadline=time.monotonic()+45; checks={}; failures=[]
    try:
        while time.monotonic()<deadline:
            events=list(server.smoke_events); checks=evaluate(events)
            if checks.get('completed'): break
            scanning=any(e.get('kind')=='progress' for e in events)
            hwnd=user32.FindWindowW(None,title)
            if hwnd:
                value=ctypes.c_size_t(); start=time.monotonic()
                ok=user32.SendMessageTimeoutW(hwnd,0,0,0,2,500,ctypes.byref(value))
                elapsed=time.monotonic()-start; max_delay=max(max_delay,elapsed)
                is_hung=bool(user32.IsHungAppWindow(hwnd))
                if ok and not is_hung: good+=1
                else:
                    hung+=int(is_hung); timeouts+=int(not ok); scan_timeouts+=int(scanning and not ok)
                    failures.append({'during_scan':scanning,'is_hung':is_hung,'response_ms':round(elapsed*1000),'message_ok':bool(ok)})
            time.sleep(.25)
        checks.update(native_responsive_samples=good,native_hung_samples=hung,native_timeout_samples=timeouts,scan_timeout_samples=scan_timeouts,max_native_response_ms=round(max_delay*1000),native_failures=failures)
        # A sub-second initialization delay is distinct from a Windows "Not responding"
        # state; during the actual scan, require every message probe to respond.
        checks['ok']=bool(checks.get('ok') and good>=3 and hung==0 and scan_timeouts==0 and timeouts<=1)
        Path(output).write_text(json.dumps(checks,indent=2),'utf-8')
    except Exception as e: Path(output).write_text(json.dumps({'ok':False,'error':str(e)}),'utf-8')
    finally: window.destroy()

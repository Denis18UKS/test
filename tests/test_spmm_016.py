import json, tempfile, unittest, zipfile, time, urllib.request, urllib.error
from pathlib import Path
from unittest.mock import patch
from core import Manager, Cancelled, operation_progress
from local_ui import LocalUI
from ui_smoke import fixture

class Test016(unittest.TestCase):
    def setUp(self):
        self.tmp=tempfile.TemporaryDirectory(); self.root=Path(self.tmp.name)
        self.m=fixture(self.root/'home'); self.home=self.root/'home'
    def tearDown(self): self.tmp.cleanup()
    def test_preview_and_monotonic_scan(self):
        events=[]; snapshots=[]; st=self.m.status(scan_progress=lambda *x:events.append(x),preview=snapshots.append)
        self.assertTrue(snapshots[0]['unverified']); self.assertEqual(len(snapshots[0]['mods']),3)
        self.assertFalse(st['unverified']); self.assertEqual(events[0][1],0)
        self.assertEqual(events[-1][1],events[-1][2]); self.assertTrue(all(a[1]<=b[1] and a[2]==b[2] for a,b in zip(events,events[1:])))
        self.assertEqual(events[-1][5],len(self.m.state['applied'])); self.assertEqual(events[-1][3],events[-1][4])
    def test_cache_survives_restart_and_force_hashes(self):
        self.m.status(); m=Manager(self.home)
        self.assertEqual(len(m._hash_cache),len(m.state['applied']))
        with patch('core.hashlib.sha256',wraps=__import__('hashlib').sha256) as h:
            m.changes(); self.assertEqual(h.call_count,0)
            m.changes(force=True); self.assertEqual(h.call_count,len(m.state['applied']))
        rel=next(iter(m.state['applied'])); (m.game/rel).write_bytes(b'changed content')
        self.assertTrue(m.changes())
    def test_cancel_during_hash(self):
        def stop(stage,*args):
            if stage.startswith('Сверка файлов игры:'): raise Cancelled('stop')
        with operation_progress(stop),self.assertRaises(Cancelled): self.m.status(force=True)
    def test_loopback_auth_and_upload(self):
        class Api:
            def progress(self): return {'done':1,'total':5}
        server=LocalUI(Api(),Path(__file__).resolve().parents[1]/'ui')
        try:
            def post(path,data,token=None,more=None):
                headers={'X-SPMM-Token':token or '',**(more or {})}; req=urllib.request.Request(server.url+path,data=data,headers=headers)
                with urllib.request.urlopen(req,timeout=3) as r: return json.load(r)
            with self.assertRaises(urllib.error.HTTPError) as err: post('api',b'{"method":"progress"}')
            self.assertEqual(err.exception.code,403)
            self.assertEqual(post('api',b'{"method":"progress"}',server.token)['done'],1)
            with self.assertRaises(urllib.error.HTTPError): post('api',b'{"method":"_manager"}',server.token)
            with self.assertRaises(urllib.error.HTTPError): post('api',b'{"method":"progress"}',server.token,{'Origin':'https://example.com'})
            r=post('upload',b'zip',server.token,{'X-SPMM-Filename':'test.zip'}); path=Path(r['data']); self.assertEqual(path.read_bytes(),b'zip')
            post('api',json.dumps({'method':'release_drop','args':[str(path)]}).encode(),server.token); self.assertFalse(path.exists())
        finally: server.close()

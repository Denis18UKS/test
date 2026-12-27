import json, tempfile, unittest, zipfile
from pathlib import Path
from core import Manager, entries, operation_progress, Cancelled, prepare

class Test014(unittest.TestCase):
    def setUp(self):
        self.tmp=tempfile.TemporaryDirectory(); self.root=Path(self.tmp.name)
        self.game=self.root/'game'; self.game.mkdir(); (self.game/'game.pck').touch()
        self.m=Manager(self.root/'home'); self.m.set_game(self.game)
    def tearDown(self): self.tmp.cleanup()
    def archive(self,n,content='extends Node',extra=None):
        p=self.root/(n+'.zip'); files={f'mods/{n}/mod.gd':content,'override.cfg':f'[autoload]\n{n}="*res://mods/{n}/mod.gd"\n'}; files.update(extra or {})
        with zipfile.ZipFile(p,'w') as z:
            for k,v in files.items(): z.writestr(k,v)
        return p
    def install(self,n): return self.m.install(self.archive(n))
    def file(self,n): return self.game/f'mods/{n}/mod.gd'
    def test_collection_union(self):
        a,b,c,d=[self.install(n) for n in ('A','B','C','D')]
        one=self.m.save_collection('One','',[a,b]); two=self.m.save_collection('Two','',[b,c])
        self.m.collection_toggle(one,False); self.assertFalse(self.file('A').exists()); self.assertTrue(self.file('B').exists()); self.assertTrue(self.file('D').exists())
        self.m.collection_disable_all(); self.assertEqual(self.m.state['active'],[d]); self.assertFalse(self.file('B').exists()); self.assertFalse(self.file('C').exists())
        self.m.collection_toggle(one,True); self.assertEqual(set(self.m.state['active']),{a,b,d})
        self.m.collection_toggle(two,True); self.assertEqual(set(self.m.state['active']),{a,b,c,d})
    def test_individual_collection_state(self):
        a,b=self.install('A'),self.install('B'); cid=self.m.save_collection('One','',[a,b]); self.m.toggle(b,False)
        self.m.collection_toggle(cid,False); self.m.collection_toggle(cid,True)
        self.assertTrue(self.file('A').exists()); self.assertFalse(self.file('B').exists()); self.assertEqual(self.m.state['collections'][cid]['active'],[a]); self.m.collection_rename(cid,'Renamed'); self.assertEqual(self.m.state['collections'][cid]['name'],'Renamed'); self.m.collection_remove(cid); self.assertIn(a,self.m.state['mods']); self.assertFalse(self.file('A').exists())
    def test_migration(self):
        a=self.install('A'); cid=self.m.save_collection('One','',[a]); old=self.m.clone(); del old['manual_active']; del old['enabled_collections']; self.m.save(old)
        m=Manager(self.root/'home'); self.assertEqual(m.state['enabled_collections'],[cid]); m.collection_toggle(cid,False); self.assertFalse(self.file('A').exists())
    def test_remove_missing(self):
        a=self.install('A'); self.file('A').unlink(); self.assertEqual(self.m.status()['changes'][a][0]['kind'],'missing'); self.m.remove(a)
        self.assertNotIn(a,self.m.state['mods']); self.assertNotIn('A',entries((self.game/'override.cfg').read_bytes())); self.assertFalse(self.file('A').exists())
    def test_accept_missing_and_restore(self):
        a=self.install('A'); self.file('A').unlink(); self.m.reconcile(a,'restore'); self.assertTrue(self.file('A').exists()); self.file('A').unlink(); self.m.reconcile(a,'accept'); self.assertIn(a,self.m.state['mods']); self.assertNotIn(a,self.m.state['active']); self.m.toggle(a,True); self.assertTrue(self.file('A').exists())
    def test_import_changes(self):
        a=self.install('A'); self.file('A').write_text('external change'); self.assertEqual(self.m.changes()[a][0]['kind'],'changed'); self.m.reconcile(a,'import'); self.m.toggle(a,False); self.m.toggle(a,True); self.assertEqual(self.file('A').read_text(),'external change')
    def test_multiple_missing_resolve_separately(self):
        a,b=self.install('A'),self.install('B'); self.file('A').unlink(); self.file('B').unlink(); self.m.reconcile(a,'restore'); self.assertFalse(self.file('B').exists()); self.assertIn(b,self.m.changes()); self.m.remove(b); self.assertFalse(self.file('B').exists()); self.assertTrue(self.file('A').exists())
    def test_manual_baseline_deleted(self):
        p=self.file('A'); p.parent.mkdir(parents=True); p.write_text('old'); a=self.m.install(self.archive('A'),allow=True); p.unlink(); self.m.remove(a); self.assertFalse(p.exists())
    def test_progress_cancel_during_apply(self):
        a=self.install('A'); old=self.m.clone(); backups=len(self.m.backups()); cfg=(self.game/'override.cfg').read_bytes(); seen=[]
        def cb(stage,done,total,cancellable):
            seen.append((stage,done,total,cancellable))
            if stage.startswith('Установка файлов') and done>=1 and cancellable: raise Cancelled('cancel')
        with operation_progress(cb), self.assertRaises(Cancelled): self.m.install(self.archive('B',extra={'mods/B/asset.txt':'asset'}))
        self.assertEqual(self.m.state,old); self.assertFalse(self.file('B').exists()); self.assertEqual((self.game/'override.cfg').read_bytes(),cfg); self.assertEqual(len(self.m.backups()),backups); self.assertTrue(any(x[0]=='Восстановление файлов' for x in seen))
    def test_zip_bytes(self):
        events=[]; p=self.archive('A',content='a'*(3*1024*1024))
        with operation_progress(lambda *x:events.append(x)): prepare(p)
        z=[x for x in events if x[0]=='Распаковка ZIP']; self.assertGreater(len(z),3); self.assertEqual(z[-1][1],z[-1][2]); self.assertTrue(all(x[1]<=x[2] for x in z))
    def test_exact_conflict_grant(self):
        p=self.file('A'); p.parent.mkdir(parents=True); p.write_text('old'); archive=self.archive('A')
        with self.assertRaises(ValueError) as err: self.m.install(archive,allow=['unrelated'])
        self.assertTrue(str(err.exception).startswith('Конфликт файлов')); self.m.install(archive,allow=[str(err.exception)]); self.assertEqual(p.read_text(),'extends Node')

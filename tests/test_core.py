import tempfile, unittest, zipfile
from pathlib import Path
from core import Manager, merge_cfg, entries, archive_files

def archive(p, files):
    with zipfile.ZipFile(p,'w') as z:
        for k,v in files.items(): z.writestr(k,v)
    return p

class TestManager(unittest.TestCase):
    def setUp(self):
        self.tmp=tempfile.TemporaryDirectory(); self.root=Path(self.tmp.name); self.game=self.root/'game'; self.game.mkdir(); (self.game/'game.pck').touch(); (self.game/'mods').mkdir(); self.manager=Manager(self.root/'home'); self.manager.set_game(self.game)
        self.cfg=self.game/'override.cfg'; self.orig=b'; comment\r\n[autoload]\r\nOther="*res://mods/Other.gd"\r\n\r\n[rendering]\r\nquality=2\r\n'; self.cfg.write_bytes(self.orig); (self.game/'mods/Other.gd').write_bytes(b'other')
    def tearDown(self): self.tmp.cleanup()
    def mod(self,name='A',content='test',extra=None):
        f={f'wrapper/mods/{name}/mod.gd':content,'wrapper/override.cfg':f'[autoload]\n{name}="*res://mods/{name}/mod.gd"\n'}; f.update(extra or {}); return archive(self.root/(name+'.zip'),f)
    def test_merge_and_toggle(self):
        mid=self.manager.install(self.mod()); new=self.cfg.read_bytes(); self.assertIn(b'A="*res://mods/A/mod.gd"\r\n',new); self.assertIn(b'[rendering]\r\nquality=2\r\n',new); self.manager.toggle(mid,False); self.assertEqual(self.cfg.read_bytes(),self.orig); self.assertFalse((self.game/'mods/A/mod.gd').exists()); self.manager.toggle(mid,True); self.manager.remove(mid); self.assertEqual(self.cfg.read_bytes(),self.orig)
    def test_loader_preserved(self):
        p=self.game/'mods/modloader.gd'; p.write_bytes(b'working'); mid=self.manager.install(self.mod(extra={'mods/modloader.gd':'different'}),allow=True); self.assertEqual(p.read_bytes(),b'working'); self.manager.toggle(mid,False); self.assertEqual(p.read_bytes(),b'working')
    def test_conflict_requires_confirmation(self):
        p=self.game/'mods/A/mod.gd'; p.parent.mkdir(); p.write_bytes(b'old'); a=self.mod();
        with self.assertRaisesRegex(ValueError,'Конфликт файлов'): self.manager.install(a)
        self.assertEqual(p.read_bytes(),b'old'); mid=self.manager.install(a,allow=True); self.assertEqual(p.read_bytes(),b'test'); self.manager.remove(mid); self.assertEqual(p.read_bytes(),b'old')
    def test_config_conflict(self):
        self.cfg.write_bytes(self.orig+b'\n[autoload]\nA="*res://mods/Other.gd"\n'); before=self.cfg.read_bytes()
        with self.assertRaisesRegex(ValueError,'Конфликт autoload'): self.manager.install(self.mod())
        self.assertEqual(self.cfg.read_bytes(),before); self.assertFalse((self.game/'mods/A/mod.gd').exists())
    def test_collection(self):
        a=self.manager.install(self.mod()); b=self.manager.install(self.mod('B')); c=self.manager.save_collection('Friends','two',[a,b]); out=self.root/'pack.spcollection'; self.manager.export(c,out)
        game2=self.root/'game2'; game2.mkdir(); (game2/'game.pck').touch(); (game2/'override.cfg').write_text('[display]\nfoo=1\n'); m=Manager(self.root/'home2'); m.set_game(game2); m.import_collection(out); self.assertEqual((game2/'mods/A/mod.gd').read_text(),'test'); self.assertEqual(len(m.state['active']),2); self.assertIn('[display]',(game2/'override.cfg').read_text()); self.assertEqual(len(m.state['collections']),1)
    def test_zip_traversal(self):
        p=archive(self.root/'bad.zip',{'../evil':'bad'}); self.assertRaises(ValueError,archive_files,p); self.assertFalse((self.root/'evil').exists())
    def test_mapping(self):
        p=archive(self.root/'tec9.zip',{'mods/tec9/item.gd':'item','mod.gd':'patch'}); mapping={'mod.gd':'mods/n0l1kCustomization/mod.gd'}; self.assertRaises(ValueError,self.manager.install,p,mapping=mapping); target=self.game/'mods/n0l1kCustomization/mod.gd'; target.parent.mkdir(); target.write_text('original'); self.manager.install(p,mapping=mapping,allow=True); self.assertEqual((self.game/'mods/n0l1kCustomization/mod.gd').read_text(),'patch')
    def test_rollback(self):
        self.manager.install(self.mod()); self.manager.install(self.mod('B')); self.manager.restore(self.manager.backups()[0].name); self.assertTrue((self.game/'mods/A/mod.gd').exists()); self.assertFalse((self.game/'mods/B/mod.gd').exists()); self.manager.restore(self.manager.backups()[0].name); self.assertEqual(self.cfg.read_bytes(),self.orig)
    def test_existing_adoption(self):
        a=self.game/'mods/A/mod.gd'; a.parent.mkdir(); a.write_bytes(b'old'); self.cfg.write_bytes(self.orig.replace(b'[rendering]',b'A="*res://mods/A/mod.gd"\r\n[rendering]')); self.manager.adopt('A'); mid=self.manager.state['active'][0]; self.manager.toggle(mid,False); self.assertFalse(a.exists()); self.assertNotIn('A',entries(self.cfg.read_bytes())); self.manager.toggle(mid,True); self.assertEqual(a.read_bytes(),b'old')
    def test_manual_edit_detection(self):
        mid=self.manager.install(self.mod()); p=self.game/'mods/A/mod.gd'; p.write_text('outside'); self.assertRaises(ValueError,self.manager.remove,mid); self.assertEqual(p.read_text(),'outside')
    def test_no_duplicate(self):
        raw=b'[autoload]\nA="*res://mods/A.gd"\n'; new,owned=merge_cfg(raw,{'A':'*res://mods/A.gd'},{}); self.assertEqual(raw,new); self.assertEqual(owned,{})
    def test_bom(self):
        raw=b'\xef\xbb\xbf[rendering]\r\nfoo=1'; new,owned=merge_cfg(raw,{'A':'*res://mods/A.gd'},{}); self.assertTrue(new.startswith(b'\xef\xbb\xbf')); self.assertEqual(entries(new)['A'],'*res://mods/A.gd')
if __name__=='__main__': unittest.main()

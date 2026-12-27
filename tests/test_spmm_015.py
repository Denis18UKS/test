import json, tempfile, unittest, zipfile
from pathlib import Path
from core import Manager, entries, operation_progress, Cancelled

START='*res://mods/ShopRework/start.gd'
BEGIN='; >>> SP Mod Loader: managed, do not edit'
END='; <<< SP Mod Loader'
class Test015(unittest.TestCase):
    def setUp(self):
        self.tmp=tempfile.TemporaryDirectory(); self.root=Path(self.tmp.name)
        self.game=self.root/'game'; self.game.mkdir(); (self.game/'game.pck').touch()
        self.m=Manager(self.root/'home'); self.m.set_game(self.game); self.cfg=self.game/'override.cfg'
    def tearDown(self): self.tmp.cleanup()
    def install(self,n,files):
        p=self.root/(n+'.zip')
        with zipfile.ZipFile(p,'w') as z:
            for k,v in files.items(): z.writestr(k,v)
        return self.m.install(p)
    def shop(self):
        return self.install('Shop',{'mods/ShopRework/mod.gd':'extends Node','mods/ShopRework/start.gd':'extends Node','mods/ShopRework/mod.json':json.dumps({'autoloads':[{'name':'ShopReworkStart','path':START[1:]}]})})
    def cfgwrite(self,managed=True,extra=''):
        text='[autoload]\nOther="*res://mods/Other/x.gd"\n'
        if managed: text+=BEGIN+'\n'
        text+=f'ShopReworkStart="{START}"\n'+extra
        if managed: text+=END+'\n'
        text+='[rendering]\nfoo=3\n'; self.cfg.write_text(text); return self.cfg.read_bytes()
    def test_collection_disable_generated(self):
        a=self.shop(); cid=self.m.save_collection('One','',[a]); old=self.cfgwrite()
        self.m.collection_toggle(cid,False); self.assertFalse((self.game/'mods/ShopRework/start.gd').exists()); self.assertNotIn('ShopReworkStart',entries(self.cfg.read_bytes())); self.assertIn('Other',entries(self.cfg.read_bytes())); self.assertIn(b'[rendering]\nfoo=3',self.cfg.read_bytes())
        self.m.restore(self.m.backups()[0].name); self.assertEqual(self.cfg.read_bytes(),old); self.assertTrue((self.game/'mods/ShopRework/start.gd').exists())
        self.m.collection_toggle(cid,False); self.m.collection_toggle(cid,True); self.assertTrue((self.game/'mods/ShopRework/start.gd').exists())
    def test_shared_collection_keeps_entry(self):
        a=self.shop(); one=self.m.save_collection('One','',[a]); two=self.m.save_collection('Two','',[a]); old=self.cfgwrite()
        self.m.collection_toggle(one,False); self.assertTrue((self.game/'mods/ShopRework/start.gd').exists()); self.assertEqual(entries(self.cfg.read_bytes())['ShopReworkStart'],START)
        self.m.collection_toggle(two,False); self.assertNotIn('ShopReworkStart',entries(self.cfg.read_bytes()))
    def test_manual_confirm(self):
        a=self.shop(); cid=self.m.save_collection('One','',[a]); old=self.cfgwrite(False)
        with self.assertRaisesRegex(ValueError,'Конфликт файлов') as e: self.m.collection_toggle(cid,False)
        self.assertEqual(self.cfg.read_bytes(),old); self.m.collection_toggle(cid,False,allow=[str(e.exception)]); self.assertNotIn('ShopReworkStart',entries(self.cfg.read_bytes()))
    def test_unknown_reference_remains_protected(self):
        a=self.shop(); cid=self.m.save_collection('One','',[a]); old=self.cfgwrite(True,f'Unknown="{START}"\n')
        with self.assertRaisesRegex(ValueError,'Файл используется существующей записью Unknown'): self.m.collection_toggle(cid,False)
        self.assertEqual(self.cfg.read_bytes(),old); self.assertTrue((self.game/'mods/ShopRework/start.gd').exists())
    def test_startup_progress(self):
        self.shop(); p=self.game/'mods/Manual'; p.mkdir(); (p/'mod.gd').write_text('external'); events=[]
        with operation_progress(lambda *x:events.append(x)):
            m=Manager(self.root/'home'); st=m.status()
        self.assertIn('Manual',st['external']); self.assertTrue(any(x[0].startswith('Поиск модов: Manual') for x in events)); self.assertIn(('Поиск модов завершён',2,2,True),events)
        n=len(m.state['applied']); self.assertIn(('Сверка файлов игры завершена',n,n,True),events)
        self.assertTrue(any(x[0]=='Загрузка библиотеки' for x in events))
    def test_scan_cancel(self):
        self.shop()
        def stop(stage,*args):
            if stage.startswith('Поиск модов:'): raise Cancelled('stop')
        with operation_progress(stop),self.assertRaises(Cancelled): self.m.status()
        self.assertTrue((self.game/'mods/ShopRework/start.gd').exists())

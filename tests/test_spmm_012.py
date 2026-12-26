import hashlib, json, struct, tempfile, unittest, zipfile
from pathlib import Path
from core import Manager, entries, prepare, game_rel, LEGACY_LOADER, MODERN_LOADER
from bundle import make_bundle

class NewFeatures(unittest.TestCase):
    def setUp(self):
        self.tmp=tempfile.TemporaryDirectory(); self.root=Path(self.tmp.name)
        self.game=self.root/'game'; self.game.mkdir(); (self.game/'game.pck').touch()
        self.m=Manager(self.root/'home'); self.m.set_game(self.game)
        self.cfg=self.game/'override.cfg'; self.orig=b'; existing\r\n[rendering]\r\nquality=2\r\n'; self.cfg.write_bytes(self.orig)
    def tearDown(self): self.tmp.cleanup()
    def archive(self,name,files):
        p=self.root/(name+'.zip')
        with zipfile.ZipFile(p,'w') as z:
            for k,v in files.items(): z.writestr(k,v)
        return p
    def sp_modes(self):
        return self.archive('mode',{'Wrapper/sp_modes/loader.gd':'extends Node','Wrapper/sp_modes/data/map.json':'{}','Wrapper/override.cfg':'[autoload]\nSPModes="*res://sp_modes/loader.gd"\n'})
    def test_custom_directory(self):
        mid=self.m.install(self.sp_modes()); self.assertTrue((self.game/'sp_modes/data/map.json').exists()); self.assertIn('SPModes',entries(self.cfg.read_bytes())); self.assertIn(self.orig,self.cfg.read_bytes()); self.m.remove(mid); self.assertFalse((self.game/'sp_modes/loader.gd').exists()); self.assertNotIn('SPModes',entries(self.cfg.read_bytes()))
    def test_invalid_paths(self):
        for path in ('../bad','file.exe','sp_modes/evil.exe','_internal/file','C:/bad'):
            with self.assertRaises(ValueError): game_rel(path)
    def test_real_duplicate_confirmation(self):
        self.m.install(self.archive('old',{'mods/modloader.gd':'old','mods/ShopRework/mod.gd':'shop','override.cfg':f'[autoload]\nModLoader="{LEGACY_LOADER}"\n'}))
        p=self.archive('new',{'mods/ModLoader/loader.gd':'new','mods/ShopRework/mod.json':'{"autoloads":[{"name":"Shop","path":"res://mods/ShopRework/mod.gd"}]}','override.cfg':f'[autoload]\nModLoader="{MODERN_LOADER}"\nShop="*res://mods/ShopRework/mod.gd"\n'})
        before=self.cfg.read_bytes()
        with self.assertRaisesRegex(ValueError,'Риск двойного запуска'): self.m.install(p)
        self.assertEqual(self.cfg.read_bytes(),before); self.m.install(p,allow=True); self.assertIn('LegacyModLoader',entries(self.cfg.read_bytes()))
    def test_collection_spmm(self):
        a=self.m.install(self.sp_modes()); b=self.m.install(self.archive('extra',{'mods/X/x.gd':'x','override.cfg':'[autoload]\nX="*res://mods/X/x.gd"\n'})); self.m.toggle(b,False)
        cid=self.m.save_collection('Friends','test',[a,b]); setup=self.root/'setup.exe'; setup.write_bytes(b'MZtest'); out=self.root/'pack.spmm'; self.m.export(cid,out,setup)
        with zipfile.ZipFile(out) as z:
            mf=json.loads(z.read('manifest.json')); self.assertEqual(mf['format'],2); self.assertEqual(mf['setup_sha256'],hashlib.sha256(setup.read_bytes()).hexdigest()); self.assertEqual(z.read('manager/SPModManager-Setup.exe'),setup.read_bytes())
        g=self.root/'other'; g.mkdir(); (g/'game.pck').touch(); m=Manager(self.root/'otherhome'); m.set_game(g); m.import_collection(out); self.assertTrue((g/'sp_modes/loader.gd').exists()); self.assertFalse((g/'mods/X/x.gd').exists()); self.assertEqual(len(m.state['mods']),2)
        self.m.remove(b); self.assertNotIn(b,self.m.state['collections'][cid]['active'])
    def test_bundle_footer(self):
        stub=self.root/'stub.exe'; stub.write_bytes(b'MZstub'); pack=self.root/'pack.spmm'; pack.write_bytes(b'payload'); out=self.root/'collection.exe'; make_bundle(stub,pack,out); data=out.read_bytes(); self.assertEqual(data[-48:-40],b'SPMMEXE2'); self.assertEqual(struct.unpack('<Q',data[-40:-32])[0],7); self.assertEqual(data[-32:],hashlib.sha256(b'payload').digest()); self.assertEqual(data[6:-48],b'payload')

import tempfile, unittest, zipfile
from pathlib import Path
from core import Manager, entries, LEGACY_LOADER, MODERN_LOADER, LOADER_ALIAS

class DualLoaderTests(unittest.TestCase):
    def setUp(self):
        self.tmp=tempfile.TemporaryDirectory(); self.root=Path(self.tmp.name)
        self.game=self.root/'game'; self.game.mkdir(); (self.game/'game.pck').touch()
        self.m=Manager(self.root/'home'); self.m.set_game(self.game)
        self.cfg=self.game/'override.cfg'
    def tearDown(self): self.tmp.cleanup()
    def put(self, rel, data):
        p=self.game/rel; p.parent.mkdir(parents=True,exist_ok=True); p.write_bytes(data); return p
    def archive(self, name, files):
        p=self.root/(name+'.zip')
        with zipfile.ZipFile(p,'w') as z:
            for k,v in files.items(): z.writestr(k,v)
        return p
    def legacy(self):
        return self.archive('legacy',{'mods/modloader.gd':b'old','mods/MeleeRevamped/mod.gd':b'melee','override.cfg':f'[autoload]\nModLoader="{LEGACY_LOADER}"\n'})
    def modern(self):
        return self.archive('modern',{'mods/ModLoader/loader.gd':b'new','mods/MovementPlus/movement_plus.gd':b'move','mods/MovementPlus/mod.json':b'{"autoloads":[{"name":"MovementPlus","path":"res://mods/MovementPlus/movement_plus.gd"}]}','override.cfg':f'[autoload]\nModLoader="{MODERN_LOADER}"\n; >>> SP Mod Loader: managed, do not edit\nMovementPlus="*res://mods/MovementPlus/movement_plus.gd"\n; <<< SP Mod Loader\n'})
    def assert_dual(self):
        a=entries(self.cfg.read_bytes()); self.assertEqual(a['ModLoader'],MODERN_LOADER); self.assertEqual(a[LOADER_ALIAS],LEGACY_LOADER)
        self.assertLess(list(a).index('ModLoader'),list(a).index('MovementPlus'))
    def test_existing_manual_legacy_and_real_config_shape(self):
        orig=b'\xef\xbb\xbf; hello\r\n[autoload]\r\nModLoader="*res://mods/modloader.gd" ; old\r\n[rendering]\r\nfoo=2\r\n'
        self.cfg.write_bytes(orig); self.put('mods/modloader.gd',b'old'); self.put('mods/MeleeRevamped/mod.gd',b'melee')
        mid=self.m.install(self.modern()); self.assert_dual(); self.assertIn(b'LegacyModLoader="*res://mods/modloader.gd" ; old\r\n',self.cfg.read_bytes()); self.assertIn(b'[rendering]\r\nfoo=2\r\n',self.cfg.read_bytes()); self.assertTrue(self.cfg.read_bytes().startswith(b'\xef\xbb\xbf'))
        self.assertEqual(self.game.joinpath('mods/modloader.gd').read_bytes(),b'old'); self.assertNotIn(LOADER_ALIAS,self.m.state['owned'])
        self.m.restore(self.m.backups()[0].name); self.assertEqual(self.cfg.read_bytes(),orig); self.assertFalse(self.game.joinpath('mods/ModLoader/loader.gd').exists())
    def test_managed_legacy_first_toggle_and_remove(self):
        a=self.m.install(self.legacy()); b=self.m.install(self.modern()); self.assert_dual(); self.assertIn(LOADER_ALIAS,self.m.state['owned']); self.m.toggle(a,False)
        self.assertNotIn(LOADER_ALIAS,entries(self.cfg.read_bytes())); self.assertFalse(self.game.joinpath('mods/MeleeRevamped/mod.gd').exists()); self.m.toggle(a,True); self.assert_dual(); self.m.remove(b)
        self.assertNotIn('ModLoader',entries(self.cfg.read_bytes())); self.assertEqual(entries(self.cfg.read_bytes())[LOADER_ALIAS],LEGACY_LOADER)
    def test_modern_first(self):
        self.m.install(self.modern()); self.m.install(self.legacy()); self.assert_dual()
    def test_collection_on_clean_game(self):
        a=self.m.install(self.legacy()); b=self.m.install(self.modern()); c=self.m.save_collection('Friends','',[a,b]); out=self.root/'friends.spcollection'; self.m.export(c,out)
        g=self.root/'other'; g.mkdir(); (g/'game.pck').touch(); m=Manager(self.root/'otherhome'); m.set_game(g); m.import_collection(out); self.assertEqual(entries((g/'override.cfg').read_bytes())['ModLoader'],MODERN_LOADER); self.assertEqual(entries((g/'override.cfg').read_bytes())[LOADER_ALIAS],LEGACY_LOADER)
    def test_alias_collision_aborts(self):
        self.m.install(self.legacy()); self.cfg.write_bytes(self.cfg.read_bytes()+b'LegacyModLoader="*res://mods/unrelated.gd"\n'); orig=self.cfg.read_bytes()
        with self.assertRaisesRegex(ValueError,'Конфликт LegacyModLoader'): self.m.install(self.modern())
        self.assertEqual(self.cfg.read_bytes(),orig); self.assertFalse(self.game.joinpath('mods/ModLoader/loader.gd').exists())
    def test_dual_entrypoint_blocked(self):
        self.m.install(self.legacy()); self.put('mods/MeleeRevamped/mod.json',b'{}'); orig=self.cfg.read_bytes()
        with self.assertRaisesRegex(ValueError,'Риск двойного запуска'): self.m.install(self.modern())
        self.assertEqual(self.cfg.read_bytes(),orig)
    def test_duplicate_direct_autoload_blocked(self):
        self.m.install(self.legacy()); self.cfg.write_bytes(self.cfg.read_bytes()+b'Melee="*res://mods/MeleeRevamped/mod.gd"\n'); orig=self.cfg.read_bytes()
        with self.assertRaisesRegex(ValueError,'Риск двойного запуска'): self.m.install(self.modern())
        self.assertEqual(self.cfg.read_bytes(),orig)
    def test_existing_modern_manual(self):
        self.cfg.write_text(f'[autoload]\nModLoader="{MODERN_LOADER}"\n'); self.put('mods/ModLoader/loader.gd',b'new'); self.m.install(self.legacy()); self.assertEqual(entries(self.cfg.read_bytes())[LOADER_ALIAS],LEGACY_LOADER); self.assertNotIn('ModLoader',self.m.state['owned'])
    def test_select_collection_modern_only(self):
        a=self.m.install(self.legacy()); c=self.m.save_collection('Legacy','',[a]); b=self.m.install(self.modern()); c2=self.m.save_collection('Modern','',[b]); self.m.activate(c2); self.assertNotIn(LOADER_ALIAS,entries(self.cfg.read_bytes())); self.m.activate(c); self.assertEqual(entries(self.cfg.read_bytes())[LOADER_ALIAS],LEGACY_LOADER)

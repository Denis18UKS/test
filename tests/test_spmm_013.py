import json, tempfile, unittest, zipfile
from pathlib import Path
from unittest.mock import patch
from core import Manager, entries, prepare, sha, LEGACY_LOADER, LEGACY_ANCHOR, LEGACY_GUARD, guarded_legacy, legacy_original

SHARED='''; The same file comes with all of them.
; A line for a mod that you do not have does nothing.
[autoload]
SPModes="*res://sp_modes/loader.gd"
CantedAiming="*res://mods/CantedAiming/mod.gd"
VisorLift="*res://mods/VisorLift/mod.gd"
'''
# Synthetic loader for testing the same exact-hash patch mechanism, without third-party source.
LOADER=b'extends Node\nfunc _enter_tree():\n\tpass\n'+LEGACY_ANCHOR
class Test013(unittest.TestCase):
    def setUp(self):
        self.tmp=tempfile.TemporaryDirectory(); self.root=Path(self.tmp.name)
        self.game=self.root/'game'; self.game.mkdir(); (self.game/'game.pck').touch()
        self.m=Manager(self.root/'home'); self.m.set_game(self.game); self.cfg=self.game/'override.cfg'
    def tearDown(self): self.tmp.cleanup()
    def archive(self,name,files):
        p=self.root/(name+'.zip')
        with zipfile.ZipFile(p,'w') as z:
            for k,v in files.items(): z.writestr(k,v)
        return p
    def sweep(self, name): return self.archive(name,{'override.cfg':SHARED,f'mods/{name}/mod.gd':'extends Node'})
    def test_shared_optional(self):
        p=self.sweep('CantedAiming'); _,a,_,extra=prepare(p); self.assertEqual(list(a),['CantedAiming']); self.assertTrue(any('SPModes' in x for x in extra))
        self.m.install(p); self.m.install(self.sweep('VisorLift')); self.assertEqual(set(entries(self.cfg.read_bytes())),{'CantedAiming','VisorLift'})
    def test_real_missing_dependency_still_blocked(self):
        p=self.archive('missing',{'override.cfg':'[autoload]\nSPModes="*res://sp_modes/loader.gd"\n','mods/Foo/foo.gd':'extends Node'})
        with self.assertRaisesRegex(ValueError,'Отсутствует зависимость'): self.m.install(p)
        self.assertFalse(self.cfg.exists())
    def test_shared_cfg_preserves_other_entry(self):
        orig='[autoload]\nOther="*res://mods/Other/x.gd"\n'; self.cfg.write_text(orig); self.m.install(self.sweep('CantedAiming')); self.assertIn('Other',entries(self.cfg.read_bytes())); self.assertNotIn('SPModes',entries(self.cfg.read_bytes()))
    def test_guard_and_rollback(self):
        loader=self.game/'mods/modloader.gd'; loader.parent.mkdir(); loader.write_bytes(LOADER); self.cfg.write_text(f'[autoload]\nModLoader="{LEGACY_LOADER}"\n')
        with patch('core.LEGACY_SCRIPT_SHA',sha(LOADER.rstrip(b'\n'))):
            a=self.m.install(self.sweep('CantedAiming')); self.assertIn(LEGACY_GUARD,loader.read_bytes()); self.assertEqual(legacy_original(loader.read_bytes()),LOADER)
            b=self.m.install(self.sweep('VisorLift')); self.assertEqual(loader.read_bytes().count(LEGACY_GUARD),1)
            self.m.remove(a); self.assertIn(LEGACY_GUARD,loader.read_bytes()); self.m.remove(b); self.assertEqual(loader.read_bytes(),LOADER)
            self.m.restore(self.m.backups()[0].name); self.assertIn(LEGACY_GUARD,loader.read_bytes())
    def test_unknown_loader_requires_confirmation(self):
        loader=self.game/'mods/modloader.gd'; loader.parent.mkdir(); loader.write_bytes(b'unknown'); self.cfg.write_text(f'[autoload]\nModLoader="{LEGACY_LOADER}"\n')
        with self.assertRaisesRegex(ValueError,'Риск двойного запуска'): self.m.install(self.sweep('CantedAiming'))
        self.assertEqual(loader.read_bytes(),b'unknown')
    def test_safe_start_does_not_read_saved_state(self):
        self.m.statefile.write_text('broken JSON'); normal=Manager(self.root/'home'); self.assertIsNone(normal.game); self.assertTrue(normal.startup_error)
        safe=Manager(self.root/'home',autoload=False); self.assertIsNone(safe.game); self.assertIsNone(safe.startup_error); self.assertEqual(self.m.statefile.read_text(),'broken JSON')
    def test_guard_crlf_and_unknown(self):
        with patch('core.LEGACY_SCRIPT_SHA',sha(LOADER.rstrip(b'\n'))):
            raw=b'\xef\xbb\xbf'+LOADER.replace(b'\n',b'\r\n'); patched=guarded_legacy(raw); self.assertEqual(legacy_original(patched),raw); self.assertEqual(guarded_legacy(patched),patched)
            self.assertIsNone(guarded_legacy(b'unknown'))

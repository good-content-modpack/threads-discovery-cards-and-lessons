import json
from pathlib import Path
import runpy
import shutil
import sys
import tempfile
import unittest
from unittest.mock import patch


class PrepareArtTest(unittest.TestCase):
    def test_shared_portrait_is_prepared_once_and_both_predicates_survive(self):
        with tempfile.TemporaryDirectory() as scratch:
            root = Path(scratch)
            authoring = root / 'authoring'
            assets = root / 'src/main/resources/assets/threads'
            for directory in (authoring / 'gui_masters', authoring / 'masters', assets / 'loading_briefs', assets / 'models/item/thread_cards'):
                directory.mkdir(parents=True)
            script = authoring / 'prepare_art.py'
            shutil.copyfile(Path(__file__).with_name('prepare_art.py'), script)
            cards = [{'id': 'first_hand_axe', 'order': 1, 'art': 'threads:textures/gui/threads/first_hand_axe.png'},
                     {'id': 'sharp_edge', 'order': 2, 'art': 'threads:textures/gui/threads/first_hand_axe.png'}]
            (authoring / 'discoveries.json').write_text(json.dumps({'cards': cards}))
            (assets / 'loading_briefs/catalogue.json').write_text('{"briefs": []}')
            (authoring / 'gui_masters/crops.json').write_text(json.dumps({'threads/first_hand_axe': {'sheet': 'sheet.png', 'crop': [0,0,1,1]}}))
            (authoring / 'gui_masters/sheet.png').touch()
            (authoring / 'masters/first_hand_axe.png').touch()
            for options, count in [(['--gui-only'], 2), ([], 3), (['--check'], 3)]:
                with patch.object(sys, 'argv', [str(script), *options]), patch('subprocess.check_output', return_value=b'converted') as convert:
                    runpy.run_path(str(script), run_name='__main__')
                    self.assertEqual(count, convert.call_count)
            model = json.loads((assets / 'models/item/thread_facsimile.json').read_text())
            self.assertEqual([1, 2], [o['predicate']['threads:thread_index'] for o in model['overrides']])
            self.assertEqual({'threads:item/thread_cards/first_hand_axe'}, {o['model'] for o in model['overrides']})

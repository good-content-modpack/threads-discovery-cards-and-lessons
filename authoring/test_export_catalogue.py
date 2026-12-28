import copy
import json
from pathlib import Path
import tempfile
import unittest

from export_catalogue import export, generate

REPO = Path(__file__).resolve().parent.parent


class ExportCatalogueTest(unittest.TestCase):
    def setUp(self):
        self.cards = json.loads((REPO / 'authoring/discoveries.json').read_text())['cards']
        self.textures = REPO / 'src/main/resources/assets/threads/textures/gui/threads'

    def test_swapping_reviewed_slots_is_not_a_valid_export(self):
        duplicate = copy.deepcopy(self.cards)
        slots = {card['id']: card for card in duplicate}
        backpack, cultivar = slots['make_backpack'], slots['transplanted_cultivar']
        backpack['order'], cultivar['order'] = cultivar['order'], backpack['order']
        with self.assertRaises(ValueError):
            generate(duplicate, self.textures)

    def test_empty_catalogue_cannot_replace_output_even_under_optimization(self):
        with tempfile.TemporaryDirectory() as temporary:
            root = Path(temporary)
            authored = root / 'authoring/discoveries.json'
            authored.parent.mkdir()
            authored.write_text('{"cards": []}')
            output = root / 'src/main/resources/data/threads/threads/catalogue.json'
            output.parent.mkdir(parents=True)
            output.write_text('retained')
            with self.assertRaises(ValueError):
                export(root)
            self.assertEqual(output.read_text(), 'retained')

    def test_reviewed_overrides_match_artwork_at_different_slots(self):
        _, model = generate(self.cards, self.textures)
        overrides = model['overrides']
        self.assertEqual(overrides[0]['predicate']['threads:thread_index'], 1 / 64)
        self.assertEqual(overrides[-1]['predicate']['threads:thread_index'], 44 / 64)
        self.assertTrue(overrides[0]['model'].endswith('/choose_return_point'))
        self.assertTrue(overrides[-1]['model'].endswith('/find_dimensional_font'))

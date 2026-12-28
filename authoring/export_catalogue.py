#!/usr/bin/env python3
"""Export the fixed bundled definitions and the concordant facsimile model overrides."""
import json
from pathlib import Path

# These slots are persisted presentation identities, not editable sort positions.
REVIEWED_ORDER = {
    'choose_return_point': 1, 'sharp_edge': 2, 'first_hand_axe': 3, 'start_tinkers_tools': 4,
    'make_backpack': 5, 'transplanted_cultivar': 10, 'maintain_tinkers_tool': 23, 'find_dimensional_font': 44,
}
PREDICATE_SCALE = 64  # Match ThreadArt's exact binary fractions in the clamped register API.


def generate(cards, textures):
    if len(cards) != len(REVIEWED_ORDER) or {c['id']: c['order'] for c in cards} != REVIEWED_ORDER:
        raise ValueError('Discovery catalogue changed reviewed card slots')
    threads = []
    overrides = []
    for card in sorted(cards, key=lambda c: c['order']):
        if type(card['order']) is not int or not 0 < card['order'] <= PREDICATE_SCALE:
            raise ValueError(f"Invalid card order: {card['id']}")
        title = card.get('short_title')
        if not isinstance(title, str) or not title.strip() or len(title) > 24:
            raise ValueError(f"Invalid short title: {card['id']}")
        art = 'first_hand_axe' if card['id'] == 'sharp_edge' else card['id']
        if card['art'] != f'threads:textures/gui/threads/{art}.png' or not (textures / f'{art}.png').is_file():
            raise FileNotFoundError(f"Missing reviewed card art: {card['id']}")
        # evidence.adapter_sources and evidence.implementation stay out of the player copy.
        threads.append({k: v for k, v in card.items() if k not in {'scene', 'evidence'}})
        overrides.append({'predicate': {'threads:thread_index': card['order'] / PREDICATE_SCALE},
                          'model': f'threads:item/thread_cards/{art}'})
    return {'schema': 'bc.threads.cards.v4', 'threads': threads}, {
        'parent': 'minecraft:item/generated',
        'textures': {'layer0': 'minecraft:item/paper', 'particle': 'minecraft:item/paper'},
        'overrides': overrides,
    }


def export(repo):
    cards = json.loads((repo / 'authoring/discoveries.json').read_text(encoding='utf-8'))['cards']
    resources = repo / 'src/main/resources'
    assets = resources / 'assets/threads'
    catalogue, model = generate(cards, assets / 'textures/gui/threads')
    for path, payload in ((resources / 'data/threads/threads/catalogue.json', catalogue),
                          (assets / 'models/item/thread_facsimile.json', model)):
        path.write_text(json.dumps(payload, indent=2) + '\n', encoding='utf-8')


if __name__ == '__main__':
    export(Path(__file__).resolve().parent.parent)

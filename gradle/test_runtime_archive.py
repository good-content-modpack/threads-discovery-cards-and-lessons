import importlib.util
import json
from pathlib import Path
from tempfile import TemporaryDirectory
import unittest
import zipfile

spec = importlib.util.spec_from_file_location('runtime', Path(__file__).with_name('check-runtime-archive.py'))
runtime = importlib.util.module_from_spec(spec)
spec.loader.exec_module(runtime)


def mapping(owner=runtime.ACCESSOR, value=runtime.MAPPING):
    table = {owner: {'progressListener': value}}
    return json.dumps({'mappings': table, 'data': {'searge': table}}, separators=(',', ':')).encode()


class RuntimeArchiveTest(unittest.TestCase):
    def test_compact_valid_and_stale_copy(self):
        exact = mapping()
        with TemporaryDirectory() as temporary:
            path = Path(temporary) / 'fixture.zip'
            with zipfile.ZipFile(path, 'w') as archive:
                archive.writestr(runtime.REFMAP, exact)
                archive.writestr('threads.mixins.json', json.dumps({'refmap': runtime.REFMAP}))
            runtime.validate(path, exact)
            with self.assertRaisesRegex(ValueError, 'processor output'):
                runtime.validate(path, exact + b' ')
            with self.assertRaises(FileNotFoundError):
                runtime.validate(path.with_name('missing-producer.zip'), exact)

    def test_misplaced_wrong_descriptor_and_malformed_json(self):
        for invalid in (mapping(owner='other/mixin'), mapping(value=runtime.MAPPING + 'x'), b'{'):
            with self.subTest(invalid=invalid), TemporaryDirectory() as temporary:
                path = Path(temporary) / 'fixture.zip'
                with zipfile.ZipFile(path, 'w') as archive:
                    archive.writestr(runtime.REFMAP, invalid)
                    archive.writestr('threads.mixins.json', json.dumps({'refmap': runtime.REFMAP}))
                with self.assertRaises(ValueError):
                    runtime.validate(path, invalid)

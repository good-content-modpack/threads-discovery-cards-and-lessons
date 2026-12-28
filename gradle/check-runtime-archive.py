import json
from pathlib import Path
import sys
import zipfile

REFMAP = 'threads.refmap.json'
ACCESSOR = 'com/goodcontent/threads/mixin/LevelLoadingScreenAccessor'
MAPPING = 'f_96138_:Lnet/minecraft/server/level/progress/StoringChunkProgressListener;'


def validate(archive, compiled):
    with zipfile.ZipFile(archive) as jar:
        if jar.namelist().count(REFMAP) != 1:
            raise ValueError('Expected one Threads refmap')
        archived = jar.read(REFMAP)
        if archived != compiled:
            raise ValueError('Archived Threads refmap differs from the processor output')
        if json.loads(jar.read('threads.mixins.json')).get('refmap') != REFMAP:
            raise ValueError('Wrong Threads mixin config refmap')
    table = json.loads(archived)
    for namespace in (table.get('mappings', {}), table.get('data', {}).get('searge', {})):
        if namespace.get(ACCESSOR, {}).get('progressListener') != MAPPING:
            raise ValueError('Wrong production mapping for the level-loading accessor')


if __name__ == '__main__':
    archive, compiled = map(Path, sys.argv[1:])
    validate(archive, compiled.read_bytes())

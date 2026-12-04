import importlib.util
import io
from pathlib import Path
import sys
import tarfile
import tempfile
import unittest
from unittest.mock import patch

spec = importlib.util.spec_from_file_location('agent_bundle_builder', Path(__file__).parents[1] / 'build_agent_bundle.py')
builder = importlib.util.module_from_spec(spec)
sys.modules[spec.name] = builder
spec.loader.exec_module(builder)


class CoreCacheTest(unittest.TestCase):
    def cache_archive(self, work, tag, python, marker):
        archive = work / 'download' / tag / f'agent-core-{python}-arm64-v8a.tar.gz'
        archive.parent.mkdir(parents=True, exist_ok=True)
        data = marker.encode()
        with tarfile.open(archive, 'w:gz') as tar:
            entry = tarfile.TarInfo(f'arm64-v8a/bundle/{builder.CORE_MANIFEST}')
            entry.size = len(data)
            tar.addfile(entry, io.BytesIO(data))

    def test_cached_cores_are_isolated_by_framework_and_python(self):
        combinations = [('fw-old', '3.13.15'), ('fw-new', '3.13.15'), ('fw-new', '3.14.0')]
        with tempfile.TemporaryDirectory() as tmp, patch.object(builder.urllib.request, 'urlopen', side_effect=AssertionError('unexpected download')):
            work = Path(tmp)
            for tag, python in combinations:
                self.cache_archive(work, tag, python, f'{tag}/{python}')
            paths = []
            for tag, python in combinations:
                bundle = builder.fetch_core('arm64-v8a', 'test/core', tag, python, work)
                paths.append(bundle)
                self.assertEqual(f'{tag}/{python}', (bundle / builder.CORE_MANIFEST).read_text())
            self.assertEqual(3, len(set(paths)))
            for (tag, python), bundle in zip(combinations, paths):
                self.assertEqual(f'{tag}/{python}', (bundle / builder.CORE_MANIFEST).read_text())


if __name__ == '__main__':
    unittest.main()

"""Prepare verified third-party assets for the web preview or Android build."""
import argparse
import hashlib
import json
import os
from pathlib import Path
import runpy
import shutil
from urllib.request import urlopen
from zipfile import ZipFile

ROOT = Path(__file__).resolve().parent

def fetch(path, info):
    def valid(file):
        return file.is_file() and hashlib.sha256(file.read_bytes()).hexdigest() == info['sha256']
    if valid(path):
        return
    path.parent.mkdir(exist_ok=True)
    tmp = path.with_suffix(path.suffix + '.part')
    print('Downloading', path, flush=True)
    with urlopen(info['url'], timeout=120) as res, tmp.open('wb') as out:
        shutil.copyfileobj(res, out)
    if not valid(tmp):
        raise ValueError('SHA-256 mismatch: ' + str(path))
    tmp.replace(path)

def main():
    parser = argparse.ArgumentParser()
    parser.add_argument('--android', action='store_true')
    args = parser.parse_args()
    os.chdir(ROOT)
    for name, info in json.loads(Path('dependencies.json').read_text()).items():
        if args.android or name.startswith('coffee/'):
            fetch(Path(name), info)
    if args.android:
        with ZipFile('deps/tess.aar') as archive:
            Path('deps/classes.jar').write_bytes(archive.read('classes.jar'))
            for entry in archive.namelist():
                if entry.startswith('jni/') and entry.endswith('.so'):
                    target = Path('bundle/lib') / Path(entry).relative_to('jni')
                    target.parent.mkdir(parents=True, exist_ok=True)
                    target.write_bytes(archive.read(entry))
        for src,dst in [('legacy','eng'),('chi-legacy','chi_sim')]:
            shutil.copyfile(f'deps/{src}.traineddata',f'bundle/assets/{dst}.traineddata')
    runpy.run_path('coffee/build.py')
    if not args.android:
        runpy.run_path('preview.py')

if __name__ == '__main__':
    main()

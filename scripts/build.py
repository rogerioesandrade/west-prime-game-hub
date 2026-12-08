"""Build a standalone Pages site from the verified NR-13 release. Python 3.11+."""
from pathlib import Path, PurePosixPath
import os
from urllib.parse import urlsplit
import argparse
import hashlib
import json
import shutil
import zipfile

ROOT = Path(__file__).resolve().parents[1]

def sha256(path):
    with path.open('rb') as stream:
        return hashlib.file_digest(stream, 'sha256').hexdigest()

def verify_archive(archive, manifest):
    expected = {f['path']: f for f in manifest['files']}
    names = [f.filename for f in archive.infolist() if not f.is_dir()]
    if len(names) != len(set(names)) or set(names) != set(expected):
        raise ValueError('O conteúdo do ZIP difere da lista aprovada.')
    for name in names:
        path = PurePosixPath(name)
        if path.is_absolute() or '..' in path.parts or '\\' in name or ':' in name:
            raise ValueError('Caminho inválido dentro do pacote.')
        info, wanted = archive.getinfo(name), expected[name]
        if info.file_size != wanted['bytes']:
            raise ValueError('Tamanho divergente: ' + name)
        with archive.open(info) as stream:
            if hashlib.file_digest(stream, 'sha256').hexdigest() != wanted['sha256']:
                raise ValueError('SHA256 divergente: ' + name)

def unpack_super_west(package, dist, manifest_name):
    import gzip
    manifest = json.loads((ROOT / manifest_name).read_text(encoding='utf-8'))
    if package.stat().st_size != manifest['bytes'] or sha256(package) != manifest['sha256']:
        raise ValueError('Pacote Super West divergente.')
    game = dist / 'scorm/super-west' / ('v' + manifest['version'])
    with zipfile.ZipFile(package) as archive:
        verify_archive(archive, manifest)
        archive.extractall(game)
    # Pages serves static files without the Content-Encoding needed by Unity's gzip export.
    for packed in (game / 'Build').glob('*.gz'):
        with gzip.open(packed, 'rb') as source, packed.with_suffix('').open('wb') as target:
            shutil.copyfileobj(source, target)
        packed.unlink()
    variants = game / 'variants.js'
    variants.write_text(variants.read_text(encoding='utf-8').replace('.gz"', '"'), encoding='utf-8')

    for name in ('Desktop', 'Mobile'):
        with (game / 'Build' / (name + '.data')).open('rb') as data:
            if data.read(16) != b'UnityWebData1.0\0':
                raise ValueError('Arquivo Unity inválido: ' + name)
    return game

def build(package, compact_package, super_west_package, previous_package, archived_packages):
    manifest = json.loads((ROOT / 'game-release.json').read_text(encoding='utf-8'))
    package = package.resolve()
    if package.stat().st_size != manifest['bytes'] or sha256(package) != manifest['sha256']:
        raise ValueError('O pacote NR-13 não corresponde à versão aprovada.')
    dist = ROOT / 'dist'
    if dist.exists():
        raise ValueError('A pasta dist já existe. Mova a versão anterior antes de reconstruir.')
    with zipfile.ZipFile(package) as archive:
        verify_archive(archive, manifest)
        game = dist / 'scorm/nr13' / ('v' + manifest['version'])
        game.mkdir(parents=True)
        archive.extractall(game)
    compact = json.loads((ROOT / 'game-release-compact.json').read_text(encoding='utf-8'))
    if compact_package.stat().st_size != compact['bytes'] or sha256(compact_package) != compact['sha256']:
        raise ValueError('Pacote compacto divergente.')
    with zipfile.ZipFile(compact_package) as archive:
        verify_archive(archive, compact)
        compact_game = dist / 'scorm/nr13-compacto' / ('v' + compact['version'])
        compact_game.mkdir(parents=True)
        archive.extractall(compact_game)
    (dist / 'nr13-compacto-ready.json').write_text(json.dumps({'ready': True, 'version': compact['version'], 'sha256': compact['sha256']}) + '\n', encoding='utf-8')
    # The approved HUB wrapper adds the local demonstration runtime and exit copy.
    # Unity binary files are copied unchanged from the approved release.
    shutil.copytree(ROOT / 'public', dist, dirs_exist_ok=True)
    for info in manifest['files']:
        if '/Build/' in info['path'] and sha256(game / info['path']) != info['sha256']:
            raise ValueError('Um binário Unity foi alterado: ' + info['path'])
    (dist / 'nr13-ready.json').write_text(json.dumps({
        'ready': True, 'version': manifest['version'], 'sha256': manifest['sha256']
    }) + '\n', encoding='utf-8')
    current = unpack_super_west(super_west_package, dist, 'game-release-super-west.json')
    index = current / 'index.html'
    menu = index.read_text(encoding='utf-8')
    marker = '<img id="swipe-hint"'
    if menu.count(marker) != 1:
        raise ValueError('Ícone de gesto ausente do menu inicial.')
    controls = ('<div class="flight-controls"><div><strong>Computador</strong><br>'
                'Use ↑ e ↓ ou W e S, ou clique e arraste com o mouse.</div>'
                '<div><strong>Celular ou tablet</strong><br>'
                'Deslize o dedo para cima ou para baixo para guiar o Super West.</div></div>')
    menu = menu.replace(marker, controls + marker)
    style = ('<style>.panel #swipe-hint{position:static;width:clamp(54px,11vh,84px);'
             'flex:none;margin:0}.flight-controls{line-height:1.4}.flight-controls strong{color:#ffda6b}'
             '@media(max-height:480px){.panel:has(#swipe-hint:not([hidden])){padding-left:3vw}'
             '.panel:has(#swipe-hint:not([hidden])) .top-five{transform:none}}</style>')
    index.write_text(menu.replace('</head>', style + '</head>'), encoding='utf-8')
    previous = unpack_super_west(previous_package, dist, 'game-release-super-west-previous.json')
    # Cached drivers need their original binaries. Fresh visits use the current build.
    redirect = ('<!doctype html><meta charset="utf-8"><script>'
                'location.replace("../' + current.name + '/index.html"+location.search+location.hash)'
                '</script>')
    older = [previous]
    for manifest_name, package in archived_packages:
        older.append(unpack_super_west(Path(package), dist, manifest_name))
    for directory in older:
        (directory / 'index.html').write_text(redirect, encoding='utf-8')
    (current.parent / 'current.json').write_text(json.dumps({'directory': current.name}), encoding='utf-8')
    driver = current / 'driver.js'
    source = driver.read_text(encoding='utf-8')
    entry = 'await createUnityInstance(canvas,'
    if source.count(entry) != 1:
        raise ValueError('Entrada do player Unity desconhecida.')
    guard = (ROOT / 'scripts/verified-unity.js').read_text(encoding='utf-8')
    driver.write_text(source.replace(entry, 'await createVerifiedUnityInstance(canvas,') + '\n' + guard,
                      encoding='utf-8')
    endpoint = os.environ.get('SUPER_WEST_RANKING_URL', '').strip()
    if endpoint:
        parsed = urlsplit(endpoint)
        if parsed.scheme != 'https' or not parsed.hostname or parsed.username or parsed.password:
            raise ValueError('Configure um endereço HTTPS público para o ranking.')
        key = os.environ.get('SUPER_WEST_PUBLISHABLE_KEY', '').strip()
        if key and not key.startswith('sb_publishable_'):
            raise ValueError('O cliente aceita apenas chaves publicáveis do Supabase.')
        arcade = current / 'arcade.js'
        client = (ROOT / 'ranking/client.js').read_text(encoding='utf-8-sig')
        with arcade.open('a', encoding='utf-8') as output:
            output.write('\n' + client + '\nenableSharedRanking(' + json.dumps(endpoint) + ',' + json.dumps(key) + ');\n')
        index = current / 'index.html'
        index.write_text(index.read_text(encoding='utf-8').replace('src="arcade.js"', 'src="arcade.js?v=' + sha256(arcade)[:12] + '"'), encoding='utf-8')
    all_files = [p for p in dist.rglob('*') if p.is_file()]
    total = sum(p.stat().st_size for p in all_files)
    if total >= 1_000_000_000:
        raise ValueError('O site excede o orçamento de 1 GB para GitHub Pages.')
    print(json.dumps({'ready': True, 'files': len(all_files), 'bytes': total,
                      'version': manifest['version'], 'dist': str(dist)}, indent=2))

if __name__ == '__main__':
    parser = argparse.ArgumentParser()
    parser.add_argument('--game-zip', required=True, type=Path)
    parser.add_argument('--compact-zip', required=True, type=Path)
    parser.add_argument('--super-west-zip', required=True, type=Path)
    parser.add_argument('--previous-super-west-zip', required=True, type=Path)
    parser.add_argument('--archived-super-west', nargs=2, action='append', default=[],
                        metavar=('MANIFEST', 'ZIP'))
    args = parser.parse_args()
    build(args.game_zip, args.compact_zip, args.super_west_zip, args.previous_super_west_zip, args.archived_super_west)

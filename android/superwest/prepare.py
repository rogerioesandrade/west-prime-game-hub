"""Prepare the mobile WebGL player from the approved SCORM release for Android."""
import gzip
import hashlib
import json
from pathlib import Path
import sys
import zipfile

root = Path(__file__).resolve().parents[2]
archive, assets = map(Path, sys.argv[1:])
release = json.loads((root / "game-release-super-west.json").read_text(encoding="utf-8"))
if hashlib.sha256(archive.read_bytes()).hexdigest() != release["sha256"]:
    raise ValueError("O pacote não corresponde à versão aprovada.")
assets.mkdir(parents=True, exist_ok=True)
with zipfile.ZipFile(archive) as package:
    for entry in package.namelist():
        if entry == "Build/Desktop.data.gz" or entry == "imsmanifest.xml":
            continue
        path = assets / entry.removesuffix(".gz")
        path.parent.mkdir(parents=True, exist_ok=True)
        data = package.read(entry)
        path.write_bytes(gzip.decompress(data) if entry.endswith(".gz") else data)

def edit(name, old, new):
    path = assets / name
    source = path.read_text(encoding="utf-8")
    if old not in source:
        raise ValueError("Conteúdo inesperado em " + name)
    path.write_text(source.replace(old,new), encoding="utf-8")

edit("variants.js", '.gz"', '"')
runtime = (root / "public/scorm-runtime.mjs").read_text(encoding="utf-8").replace("export ", "")
runtime += """
const saveKey = 'super-west:progress';
let loaded = {};
try { loaded = JSON.parse(localStorage.getItem(saveKey) || '{}'); } catch {}
window.API = createScorm12Runtime(loaded, values => localStorage.setItem(saveKey, JSON.stringify(values))).api;
"""
(assets / "progress.js").write_text(runtime,encoding="utf-8")
edit("index.html", '<script src="variants.js">','<script src="progress.js"></script><script src="variants.js">')
edit("index.html", '<button id="back-hub">Voltar</button>', '')
edit("index.html", 'id="return-hub">Voltar ao HUB', 'id="return-hub">Abrir Game HUB')
edit("index.html", 'id="rank-return" hidden>Voltar ao HUB', 'id="rank-return" hidden>Voltar ao jogo')
edit("arcade.js", "$('#back-hub').onclick = leaveWithoutEnding;", "")
edit("arcade.js", "$('#return-hub').onclick=leaveWithoutEnding;", "$('#return-hub').onclick=()=>hostAction('hub');")
edit("arcade.js", "$('#rank-return').onclick=()=>hostAction('hub');", "$('#rank-return').onclick=()=>location.reload();")
client = (root / "ranking/client.js").read_text(encoding="utf-8-sig")
with (assets / "arcade.js").open("a", encoding="utf-8") as out:
    out.write("\n"+client)
    out.write("""
if (navigator.onLine) {
  const form = document.getElementById('entry-form');
  const saveLocally = form.onsubmit;
  enableSharedRanking('https://idecgmyapsbwcdsstrxc.supabase.co/rest/v1/rpc/super_west_ranking',
                      'sb_publishable_tQmTgRWlYM-Tt4xy9rTl7w_SNPspFJp');
  const saveOnline = form.onsubmit;
  form.onsubmit = async event => {
    if (navigator.onLine) return saveOnline(event);
    document.getElementById('rank-title').textContent = 'Ranking local';
    return saveLocally(event);
  };
}
""")

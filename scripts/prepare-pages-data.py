"""Split large NR-13 Unity archives in the generated Pages distribution."""
import hashlib
import json
from pathlib import Path
import sys

dist = Path(sys.argv[1])
helper = Path(__file__).with_name("pages-data.js").read_text(encoding="utf8")
for release in ("scorm/nr13/v2.0.0", "scorm/nr13-compacto/v2.1.6"):
    root = dist / release
    launcher = root / "release.js"
    source = launcher.read_text(encoding="utf8")
    call = "await createUnityInstance("
    if source.count(call) != 1:
        raise ValueError(f"Launcher inesperado em {release}")
    manifest = {}
    for profile in ("Desktop", "Mobile"):
        path = root / profile / "Build" / (profile + ".data.unityweb")
        parts = []
        verified = hashlib.sha256()
        with path.open("rb") as stream:
            expected = hashlib.file_digest(stream, "sha256").digest()
            stream.seek(0)
            while chunk := stream.read(8 * 1024 * 1024):
                part = path.with_name(f"{profile}.{len(parts):03}.{hashlib.sha256(chunk).hexdigest()[:16]}.bin")
                part.write_bytes(chunk)
                verified.update(part.read_bytes())
                parts.append((part.relative_to(root).as_posix(), len(chunk)))
        if verified.digest() != expected or not parts:
            raise ValueError(f"Falha de integridade em {path}")
        manifest[path.relative_to(root).as_posix()] = parts
        path.unlink()
    script = "const pagesDataParts = " + json.dumps(manifest) + ";\n" + helper
    launcher.write_text(source.replace(call, "await createPagesUnityInstance(") + "\n" + script, encoding="utf8")
    index = root / "index.html"
    revision = hashlib.sha256(launcher.read_bytes()).hexdigest()[:16]
    index.write_text(index.read_text(encoding="utf8").replace('src="release.js"', f'src="release.js?v={revision}"'), encoding="utf8")

"""Makes the old worlds the migration test starts from, each saved by a released BarelyStorage jar on a real server.

python scripts/testworlds/make_worlds.py [name ...]     no name makes every world; names are the keys of WORLDS

For each world it builds a small helper mod from WorldMaker.java in a scratch folder, puts the released jar in the server's mods folder,
starts the server without a window, and packs the saved world with its config into testworlds/<name>.zip next to this file. A zip that
exists is never overwritten: these worlds are only worth something as long as the released version made them. Needs `gh`.

python scripts/testworlds/make_worlds.py --check [name ...]     opens the zips with the jars in <layer>/build/libs instead, twice, with WorldChecker.java
BARELYCORE_JARS=<folder>     takes Barely Core for --check from this folder instead of the Maven, to test an unreleased one
"""
import hashlib, json, os, re, shutil, subprocess, sys, tempfile, threading, time, zipfile
from pathlib import Path
HERE = Path(__file__).resolve().parent; ROOT = HERE.parent.parent; OUT = HERE/"worlds"; SCRATCH = Path(tempfile.gettempdir())/"bs-worlds"
PORTS = {"neoforge-26.1.2": 8980, "forge-26.1.2": 8981, "neoforge-26.2": 8982, "forge-26.2": 8983, "neoforge-26.3": 8984, "forge-26.3": 8985}
# The block and item formats did not change between the releases. The first one is here for its old config file.
WORLDS = {f"{layer}-2026.11.5": (layer, "2026.11.5") for layer in PORTS} | {"neoforge-26.3-2026.11.1": ("neoforge-26.3", "2026.11.1")}
SETTINGS = {"power.buffer": 500000, "tier.gold.types": 65, "crafting.job_limit": 12, "nodes.items_per_move": 33}  # changed from their defaults
CLIENT = {"theme": 1, "height": 2, "sort": 1, "order": 1, "view": 2}
BASH = os.environ.get("GIT_BASH", "C:/Program Files/Git/bin/bash.exe")
NEO = """plugins { id 'java-library'; id 'net.neoforged.moddev' version '2.0.148' }
java.toolchain.languageVersion = JavaLanguageVersion.of(25)
neoForge {
    version = neo_version
    runs { server { server(); gameDirectory = layout.projectDirectory.dir('run'); programArgument '--nogui' } }
    mods { bsworldmaker { sourceSet(sourceSets.main) } }
}
dependencies { compileOnly fileTree('run/mods') }
"""
FORGE = """plugins { id 'java-library'; id 'net.minecraftforge.gradle' version '7.0.42' }
java.toolchain.languageVersion = JavaLanguageVersion.of(25)
minecraft { runs { register('server') { workingDir = layout.projectDirectory.dir('run'); args '--nogui' } } }
repositories { minecraft.mavenizer(it); maven fg.forgeMaven; maven fg.minecraftLibsMaven; mavenCentral() }
dependencies {
    implementation minecraft.dependency("net.minecraftforge:forge:${minecraft_version}-${forge_version}")
    compileOnly fileTree('run/mods')
}
"""
NEO_MAIN = """package com.itmecasey.bsworldmaker;
@net.neoforged.fml.common.Mod("bsworldmaker")
public final class Main {
    public Main() {
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.server.ServerStartedEvent e) -> WorldMaker.started(e.getServer()));
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.tick.ServerTickEvent.Post e) -> WorldMaker.tick(e.getServer()));
    }
}
"""
FORGE_MAIN = """package com.itmecasey.bsworldmaker;
@net.minecraftforge.fml.common.Mod("bsworldmaker")
public final class Main {
    public Main() {
        net.minecraftforge.event.server.ServerStartedEvent.BUS.addListener((net.minecraftforge.event.server.ServerStartedEvent e) -> WorldMaker.started(e.getServer()));
        net.minecraftforge.event.TickEvent.ServerTickEvent.Post.BUS.addListener((net.minecraftforge.event.TickEvent.ServerTickEvent.Post e) -> WorldMaker.tick(e.server()));
    }
}
"""
META = """modLoader="javafml"
loaderVersion="[0,)"
license="MIT"
[[mods]]
modId="bsworldmaker"
version="1"
displayName="World Maker"
[[dependencies.bsworldmaker]]
modId="barelystorage"
%s
versionRange="[0,)"
ordering="AFTER"
side="BOTH"
"""
def write(p, text): p.parent.mkdir(parents=True, exist_ok=True); p.write_text(text, encoding="utf-8", newline="\n")
def config(run, release):
    """The settings a player changed: the .toml files, or the one old .properties file of the first releases."""
    if release < "2026.11.5": write(run/"config/barelystorage.properties", "".join(f"{k}={v}\n" for k, v in SETTINGS.items())); return
    tables = {}
    for k, v in SETTINGS.items(): head, key = k.rsplit(".", 1); tables.setdefault(head, []).append(f"{key} = {v}\n")
    write(run/"config/barelystorage-common.toml", "".join(f"[{h}]\n{''.join(l)}" for h, l in tables.items()))
    write(run/"config/barelystorage-client.toml", "".join(f"{k} = {v}\n" for k, v in CLIENT.items()))
def serve(work, log, **env):
    """Runs the server until it stops by itself; returns what went wrong, or nothing."""
    slot = (Path.home()/".claude/tools/gradle-slot.sh").as_posix()
    with open(log, "w", encoding="utf-8") as f:
        proc = subprocess.Popen([BASH, slot, "./gradlew", "runServer", "--no-daemon"], cwd=work, env=dict(os.environ, BSWM_SETTINGS=",".join(SETTINGS), **env), stdin=subprocess.DEVNULL, stdout=f, stderr=subprocess.STDOUT)
        left = 280
        while proc.poll() is None and left > 0:
            time.sleep(1); lines = Path(log).read_text(encoding="utf-8", errors="replace").splitlines()
            left -= not (lines and "slots busy" in lines[-1])  # the wait for a free build slot does not count
        if proc.poll() is None: subprocess.run(["taskkill", "/T", "/F", "/PID", str(proc.pid)], capture_output=True); return f"no end after 280 s, see {log}"
def project(layer, work, jar, source="WorldMaker"):
    """The helper mod's project in the scratch folder, with a clean server folder that has the given BarelyStorage jar."""
    loader = layer.split("-")[0]; run = work/"run"
    if run.exists(): shutil.rmtree(run)
    work.mkdir(parents=True, exist_ok=True)
    for f in ("gradlew", "gradlew.bat", "settings.gradle", "gradle.properties"): shutil.copy(ROOT/layer/f, work/f)
    shutil.copytree(ROOT/layer/"gradle", work/"gradle", dirs_exist_ok=True); (run/"mods").mkdir(parents=True); shutil.copy(jar, run/"mods/barelystorage.jar")
    neo = loader == "neoforge"; src = work/"src/main"; write(work/"build.gradle", NEO if neo else FORGE)
    write(src/"java/com/itmecasey/bsworldmaker/Main.java", (NEO_MAIN if neo else FORGE_MAIN).replace("WorldMaker", source)); shutil.copy(HERE/f"{source}.java", src/f"java/com/itmecasey/bsworldmaker/{source}.java")
    [p.unlink() for p in (src/"java/com/itmecasey/bsworldmaker").glob("World*.java") if p.stem != source]
    write(src/"resources/META-INF"/("neoforge.mods.toml" if neo else "mods.toml"), META % ('type="required"' if neo else "mandatory=true"))
    if not neo: write(src/"resources/pack.mcmeta", '{"pack": {"description": "World Maker", "min_format": 1, "max_format": 999}}\n')
    write(run/"eula.txt", "eula=true\n")
    write(run/"server.properties", f"server-ip=127.0.0.1\nserver-port={PORTS[layer]}\nonline-mode=false\nlevel-type=minecraft\\:flat\nlevel-seed=1\ngenerate-structures=false\nspawn-monsters=false\nview-distance=4\nsimulation-distance=4\nmax-tick-time=-1\npause-when-empty-seconds=0\n")
    return run
def make(name):
    layer, release = WORLDS[name]; target = OUT/f"{name}.zip"
    if target.exists(): return f"KEPT {name}: {target.name} is already there"
    mc = layer.split("-")[1]; work = SCRATCH/"work"/name; jars = SCRATCH/"jars"; jar = jars/f"barelystorage-mc{mc}-{release}.jar"
    if not jar.exists(): jars.mkdir(parents=True, exist_ok=True); subprocess.run(["gh", "release", "download", f"v{release}", "-R", "ItMeCasey/BarelyStorage", "-p", jar.name, "-D", str(jars)], check=True)
    run = project(layer, work, jar); config(run, release)
    start = time.time(); log = work/"server.log"; fail = serve(work, log)
    if fail: return f"FAIL {name}: {fail}"
    text = log.read_text(encoding="utf-8", errors="replace"); world = run/"world"; manifest = world/"migration_manifest.json"
    if "WORLDMAKER DONE" not in text or "WORLDMAKER FAIL" in text or not manifest.exists():
        bad = [l for l in text.splitlines() if "WORLDMAKER" in l or "error:" in l or "Exception" in l]; return f"FAIL {name}: {bad[:4]} see {log}"
    m = json.loads(manifest.read_text(encoding="utf-8")); wrong = {k: m["settings"].get(k) for k, v in SETTINGS.items() if m["settings"].get(k) != v}
    if wrong: return f"FAIL {name}: the config was not read: {wrong}"
    m.update(layer=layer, release=release, jar_sha256=hashlib.sha256(jar.read_bytes()).hexdigest(), client=CLIENT if release >= "2026.11.5" else {})
    write(manifest, json.dumps(m, indent=1, ensure_ascii=False)+"\n"); OUT.mkdir(exist_ok=True)
    with zipfile.ZipFile(target, "w", zipfile.ZIP_DEFLATED, compresslevel=9) as z:
        for p in sorted(world.rglob("*")):
            if p.is_file() and p.name != "session.lock": z.write(p, "world/"+p.relative_to(world).as_posix())
        for p in sorted((run/"config").glob("barelystorage*")): z.write(p, "config/"+p.name)
    # Read the zip back with the same released jar: every block, stack and total must be what was counted while saving.
    shutil.rmtree(world)
    with zipfile.ZipFile(target) as z: z.extractall(run)
    check = work/"verify.log"; fail = serve(work, check, BSWM_VERIFY="1")
    if fail or "WORLDMAKER VERIFIED" not in check.read_text(encoding="utf-8", errors="replace"): target.rename(target.with_suffix(".bad")); return f"FAIL {name}: the saved world does not read back the same, see {check} {fail or ''}"
    return f"MADE AND VERIFIED {name}: {len(m['blocks'])} blocks, {len(m['totals'])} kinds of item, {target.stat().st_size//1024} KB, {int(time.time()-start)} s"
def check(name):
    """Opens a released world with this repository's own build: every item and setting is still there once the old blocks are converted,
    after the saved crafts finish, and when the world is opened again."""
    layer, release = WORLDS[name]; loader, mc = layer.split("-"); work = SCRATCH/"check"/name; start = time.time()
    props = dict(l.split("=", 1) for l in (ROOT/layer/"gradle.properties").read_text(encoding="utf-8").splitlines() if "=" in l and not l.startswith("#"))
    jar = ROOT/layer/"build/libs"/f"barelystorage-{loader}-mc{mc}-{props['mod_version']}.jar"
    if not jar.exists(): return f"FAIL {name}: {jar} is not built"
    run = project(layer, work, jar, "WorldChecker")
    if "barelycore_version" in props:
        v = f"{mc}-{loader}-{props['barelycore_version']}"; local = os.environ.get("BARELYCORE_JARS"); core = Path(local)/f"barelycore-{v}.jar" if local else SCRATCH/"jars"/f"barelycore-{v}.jar"; core.parent.mkdir(parents=True, exist_ok=True)
        if not core.exists(): subprocess.run(["curl", "-fsS", "-o", str(core), f"https://itmecasey.com/maven/com/itmecasey/barelycore/{v}/barelycore-{v}.jar"], check=True)
        shutil.copy(core, run/"mods/barelycore.jar")
    with zipfile.ZipFile(OUT/f"{name}.zip") as z: z.extractall(run)
    for log in (work/"check.log", work/"check2.log"):
        fail = serve(work, log); text = log.read_text(encoding="utf-8", errors="replace")
        if fail or "WORLDMAKER VERIFIED" not in text:
            bad = [l for l in text.splitlines() if "WORLDMAKER" in l or "error:" in l]; return f"FAIL {name}: {fail or bad[:6]} see {log}"
    client = (run/"config/barelystorage-common.toml").read_text(encoding="utf-8"); tables, head = {}, ""
    for l in client.splitlines():
        l = l.strip()
        if l.startswith("["): head = l.strip("[]")
        elif "=" in l and not l.startswith("#"): k, v = l.split("=", 1); tables[f"{head}.{k.strip()}"] = v.strip()
    wrong = {k: tables.get(k) for k, v in SETTINGS.items() if tables.get(k) != str(v)}
    if wrong: return f"FAIL {name}: settings lost: {wrong}"
    return f"OPENED, CONVERTED AND MATCHED {name}: settings kept, {int(time.time()-start)} s"
if __name__ == "__main__":
    checking = "--check" in sys.argv; names = [a for a in sys.argv[1:] if a != "--check"] or list(WORLDS); results = []; gate = threading.Semaphore(2)
    ports = {layer: threading.Lock() for layer, _ in WORLDS.values()}  # worlds of one layer share its port, so they take turns
    def one(n):
        with ports[WORLDS[n][0]], gate:
            try: r = (check if checking else make)(n)
            except Exception as e: r = f"FAIL {n}: {e!r}"
        results.append(r); print(r, flush=True)
    threads = [threading.Thread(target=one, args=(n,)) for n in names]; [t.start() for t in threads]; [t.join() for t in threads]
    sys.exit(any(r.startswith("FAIL") for r in results))

"""Headless dedicated-server load check for one layer.

Usage: python scripts/server_check.py <layer> [<layer> ...]      e.g. neoforge-1.21.1 forge-26.2
       python scripts/server_check.py all

Starts `gradlew runServer` with BARELYSTORAGE_SELFTEST set (so the mod's own generator self test runs once the server is up) in the layer with eula accepted and the layer's registered test port (8980-8985), waits for the
server's "Done" line, checks that the log names the mod and has no mod-loading errors, then stops the server. Prints
`SERVER PASS <layer>` or `SERVER FAIL <layer>: why`. Needs no display.
BARELYSTORAGE_GRADLE_ARGS adds arguments to the Gradle command, for example an init script that adds an unreleased Barely Core.
"""
import os
import re
import shutil
import subprocess
import sys
import threading
import time
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
PORTS = {
    "neoforge-26.1.2": 8980, "forge-26.1.2": 8981, "neoforge-26.2": 8982, "forge-26.2": 8983,
    "neoforge-26.3": 8984, "forge-26.3": 8985,
    "neoforge-26.4": 8667, "forge-26.4": 8668, "fabric-26.4": 8672,
    "fabric-26.3": 8669, "fabric-26.2": 8670, "fabric-26.1.2": 8671,
    "neoforge-1.21.1": 8673, "forge-1.21.1": 8674, "fabric-1.21.1": 8675,
    "neoforge-1.20.1": 8676, "forge-1.20.1": 8677, "fabric-1.20.1": 8678,
}
TIMEOUT = 1200
BASH = os.environ.get("GIT_BASH", "C:/Program Files/Git/bin/bash.exe")
# Real load problems: the loader could not load a mod, or an error names this mod. Netty and log4j probe lines about native
# transports on the wrong OS ("Only supported on Linux") are normal noise on Windows and are ignored.
ERROR_WORDS = re.compile(r"(ModLoadingException|Failed to load mod|Encountered an unexpected exception|FATAL)")
OWN_ERROR = re.compile(r"barelystorage.*(Exception|Error)|(Exception|Error).*com\.itmecasey\.barelystorage", re.IGNORECASE)


def check(layer):
    folder = ROOT / layer
    run = folder / "run"
    run.mkdir(exist_ok=True)
    (run / "eula.txt").write_text("eula=true\n")
    (run / "server.properties").write_text(
        f"server-port={PORTS[layer]}\nonline-mode=false\nlevel-type=minecraft\\:flat\nspawn-protection=0\n"
        "motd=BarelyStorage server check\nmax-tick-time=-1\n")
    log = []
    env = dict(os.environ, BARELYSTORAGE_SELFTEST="1")
    mods = run / "mods"
    for old in mods.glob("modjs*.jar") if mods.exists() else []:
        old.unlink()
    modjs = os.environ.get("BARELYSTORAGE_MODJS_JAR")
    if modjs:
        mods.mkdir(exist_ok=True)
        shutil.copy(modjs, mods / Path(modjs).name)
    slot = str(Path.home() / ".claude" / "tools" / "gradle-slot.sh").replace("\\", "/")
    proc = subprocess.Popen([BASH, slot, "./gradlew", "runServer", "--no-daemon", "-q", "-PdevTools", *os.environ.get("BARELYSTORAGE_GRADLE_ARGS", "").split()], cwd=folder, env=env,
                            stdout=subprocess.PIPE, stderr=subprocess.STDOUT, text=True, errors="replace")

    def pump():
        for line in proc.stdout:
            log.append(line.rstrip())

    t = threading.Thread(target=pump, daemon=True)
    t.start()
    start = time.time()
    done = False
    while time.time() - start < TIMEOUT and proc.poll() is None:
        if any(re.search(r"Done \(|For help, type", l) for l in log):
            done = True
            break
        # Forge does not exit when it fails to start; waiting longer would only leave a dead server behind.
        if any("Failed to start the minecraft server" in l or "This crash report has been saved to" in l for l in log):
            break
        time.sleep(1)
    for _ in range(40 if done else 0):
        if any('SELFTEST DONE' in l for l in log):
            break
        time.sleep(1)
    time.sleep(2)
    subprocess.run(["taskkill", "/T", "/F", "/PID", str(proc.pid)], capture_output=True)
    # The server runs as a grandchild of the wrapper; stop whatever still runs from this layer's folder (by pid, never by name).
    subprocess.run(["powershell", "-NoProfile", "-Command",
                    "Get-CimInstance Win32_Process | Where-Object { $_.CommandLine -like '*" + str(folder).replace("'", "''") + "*' -and $_.ProcessId -ne $PID } | ForEach-Object { Stop-Process -Id $_.ProcessId -Force }"],
                   capture_output=True)
    t.join(timeout=5)
    out = "\n".join(log)
    (run / "server_check.log").write_text(out, encoding="utf-8")
    mod_seen = bool(re.search(r"mod:barelystorage|- barelystorage \d|\(barelystorage\)|Loading mod barelystorage|\[BarelyStorage/\]", out))
    errors = [l for l in log if ERROR_WORDS.search(l) or OWN_ERROR.search(l)]
    if not done:
        return f"SERVER FAIL {layer}: server never reported Done (see {run / 'server_check.log'})"
    if not mod_seen:
        return f"SERVER FAIL {layer}: log never lists the barelystorage mod as loaded"
    if errors:
        return f"SERVER FAIL {layer}: {errors[0]}"
    passes = len(re.findall(r"SELFTEST PASS", out))
    if not re.search(r"SELFTEST DONE failures=0", out) or passes == 0:
        bad = [l for l in log if "SELFTEST FAIL" in l or "SELFTEST error" in l]
        return f"SERVER FAIL {layer}: self test did not finish clean (passes={passes}) {bad[:2]}"
    return f"SERVER PASS {layer} (port {PORTS[layer]}, {passes} self-test checks, {int(time.time() - start)}s)"


if __name__ == "__main__":
    layers = sys.argv[1:]
    if layers == ["all"] or not layers:
        layers = list(PORTS)
    bad = 0
    for layer in layers:
        result = check(layer)
        print(result, flush=True)
        bad += result.startswith("SERVER FAIL")
    sys.exit(1 if bad else 0)

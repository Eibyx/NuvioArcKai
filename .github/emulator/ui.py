"""Moves the app inside the emulator: finds a text on the screen and presses it, or sends keys."""
import re, subprocess, sys, time

def adb(*args, timeout=60):
    return subprocess.run(["adb", *args], capture_output=True, timeout=timeout)

def dump():
    adb("shell", "rm -f /sdcard/ui.xml")
    try:
        adb("shell", "uiautomator dump /sdcard/ui.xml", timeout=40)
    except subprocess.TimeoutExpired:
        return []
    xml = adb("exec-out", "cat /sdcard/ui.xml").stdout.decode("utf-8", "replace")
    found = []
    for node in re.findall(r"<node [^>]*>", xml):
        get = lambda key: (re.search(r'\b%s="([^"]*)"' % key, node) or [None, ""])[1]
        box = list(map(int, re.findall(r"\d+", get("bounds"))))
        found.append((get("text") or get("content-desc"), box, get("focused") == "true", get("class")))
    return found

def texts():
    return [n[0] for n in dump() if n[0]]

def wait(text, seconds):
    end = time.time() + seconds
    while time.time() < end:
        # The exact text first: "Instalar" is also the start of another button.
        seen = [(name.lower(), box) for name, box, _, _ in dump() if box[2] > box[0]]
        for name, box in seen:
            if name == text.lower():
                return box
        for name, box in seen:
            if text.lower() in name:
                return box
        time.sleep(1)
    return None

def frames():
    """Pictures per second that the video layer really showed, from the times the screen keeps."""
    sf = lambda *a: adb("shell", "dumpsys SurfaceFlinger " + " ".join(a)).stdout.decode("utf-8", "replace")
    for layer in [l.strip() for l in sf("--list").splitlines() if l.startswith("SurfaceView") and "nuviomodern" in l]:
        times = [int(l.split()[1]) for l in sf("--latency", f"'{layer}'").splitlines()[1:] if len(l.split()) == 3]
        times = [t for t in times if 0 < t < 2 ** 62]
        if len(times) > 2:
            gaps = [(b - a) / 1e6 for a, b in zip(times, times[1:])]
            print(f"PICTURES {(len(times) - 1) * 1e9 / (times[-1] - times[0]):.1f} per second, longest wait {max(gaps):.0f} ms, {len(times)} seen", flush=True)

def tap(text, seconds=30):
    box = wait(text, seconds)
    if not box:
        print("NOT FOUND:", text, "| on screen:", " / ".join(texts())[:900], flush=True)
        return False
    adb("shell", f"input tap {(box[0] + box[2]) // 2} {(box[1] + box[3]) // 2}")
    print("pressed:", text, flush=True)
    return True

def go(text, turns=16):
    """Moves the focus with the arrows, as with a remote, until it is on an option of the player."""
    middle = lambda box: ((box[0] + box[2]) // 2, (box[1] + box[3]) // 2)
    for _ in range(turns):
        nodes = [n for n in dump() if n[1][2] > n[1][0]]
        named = [n for n in nodes if n[0].lower().startswith(text.lower())]
        target = next(iter(named), None)
        focused = min((n for n in nodes if n[2]), key=lambda n: (n[1][2] - n[1][0]) * (n[1][3] - n[1][1]), default=None)
        # With the focus, a round button also has its name in a balloon over it: two boxes, one name.
        inside = lambda n: focused[1][0] <= middle(n[1])[0] <= focused[1][2] and focused[1][1] <= middle(n[1])[1] <= focused[1][3]
        if target is None:
            press = 20  # The bar is hidden: down brings it.
        elif focused is None:
            press = 22
        elif focused in named or (focused[1][2] - focused[1][0] < 900 and any(inside(n) for n in named)):
            print("focus on:", target[0], flush=True)
            return True
        else:
            (tx, ty), (fx, fy) = middle(target[1]), middle(focused[1])
            press = (20 if ty > fy else 19) if abs(ty - fy) > 60 else (22 if tx > fx else 21)
        adb("shell", f"input keyevent {press}")
        time.sleep(0.8)
    print("NO FOCUS ON:", text, "| on screen:", " / ".join(texts())[:600], flush=True)
    return False

if __name__ == "__main__":
    what, rest = sys.argv[1], sys.argv[2:]
    if what == "tap":
        sys.exit(0 if tap(rest[0], int(rest[1]) if len(rest) > 1 else 30) else 1)
    if what == "go":
        sys.exit(0 if go(rest[0]) else 1)
    if what == "wait":
        sys.exit(0 if wait(rest[0], int(rest[1])) else 1)
    if what == "frames":
        frames()
    if what == "texts":
        print(" / ".join(texts()))

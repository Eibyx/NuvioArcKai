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

def tap(text, seconds=30):
    box = wait(text, seconds)
    if not box:
        print("NOT FOUND:", text, "| on screen:", " / ".join(texts())[:900], flush=True)
        return False
    adb("shell", f"input tap {(box[0] + box[2]) // 2} {(box[1] + box[3]) // 2}")
    print("pressed:", text, flush=True)
    return True

if __name__ == "__main__":
    what, rest = sys.argv[1], sys.argv[2:]
    if what == "tap":
        sys.exit(0 if tap(rest[0], int(rest[1]) if len(rest) > 1 else 30) else 1)
    if what == "wait":
        sys.exit(0 if wait(rest[0], int(rest[1])) else 1)
    if what == "texts":
        print(" / ".join(texts()))

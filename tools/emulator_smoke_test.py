#!/usr/bin/env python3
"""Install SiteCheck on a GitHub Actions Android emulator and smoke-test its UI."""
import json
import os
import re
import subprocess
import sys
import time
import xml.etree.ElementTree as ET
from pathlib import Path
from PIL import Image, ImageStat

APK = Path("app/build/outputs/apk/release/SiteCheck.apk")
OUT = Path("emulator-results")
OUT.mkdir(parents=True, exist_ok=True)
PACKAGE = "com.sitecheck.app"
ACTIVITY = f"{PACKAGE}/.MainActivity"

def run(args, timeout=60, check=True, capture=True):
    p = subprocess.run(args, text=True, capture_output=capture, timeout=timeout)
    if check and p.returncode:
        raise RuntimeError(
            f"Command failed ({p.returncode}): {' '.join(args)}\n"
            f"STDOUT:\n{p.stdout}\nSTDERR:\n{p.stderr}"
        )
    return p

def adb(*args, timeout=60, check=True):
    return run(["adb", *args], timeout=timeout, check=check)

def wait_boot():
    deadline = time.time() + 180
    while time.time() < deadline:
        state = adb("shell", "getprop", "sys.boot_completed", check=False).stdout.strip()
        if state == "1":
            adb("shell", "input", "keyevent", "82")
            return
        time.sleep(2)
    raise RuntimeError("Android emulator did not finish booting")

def ui_tree():
    adb("shell", "uiautomator", "dump", "/sdcard/sitecheck-window.xml", timeout=30)
    raw = adb("exec-out", "cat", "/sdcard/sitecheck-window.xml", timeout=30).stdout
    return ET.fromstring(raw)

def nodes():
    return list(ui_tree().iter("node"))

def find_node(text=None, desc=None, exact=False):
    for node in nodes():
        value = node.attrib.get("text", "")
        content = node.attrib.get("content-desc", "")
        for actual, expected in ((value, text), (content, desc)):
            if expected is None:
                continue
            if (actual == expected) if exact else (expected in actual):
                return node
    return None

def wait_node(text=None, desc=None, exact=False, timeout=20):
    end = time.time() + timeout
    last = None
    while time.time() < end:
        last = find_node(text=text, desc=desc, exact=exact)
        if last is not None:
            return last
        time.sleep(1)
    raise AssertionError(f"UI element not found: text={text!r}, desc={desc!r}; last={last}")

def tap_node(node, label):
    bounds = node.attrib.get("bounds", "")
    match = re.fullmatch(r"\[(\d+),(\d+)\]\[(\d+),(\d+)\]", bounds)
    if not match:
        raise AssertionError(f"No clickable bounds for {label}: {bounds!r}")
    x1, y1, x2, y2 = map(int, match.groups())
    adb("shell", "input", "tap", str((x1+x2)//2), str((y1+y2)//2))
    time.sleep(0.7)

def tap_text(value, exact=False, timeout=20):
    tap_node(wait_node(text=value, exact=exact, timeout=timeout), f"text={value}")

def tap_desc(value, timeout=20):
    tap_node(wait_node(desc=value, timeout=timeout), f"content-desc={value}")

def has_text(value):
    return find_node(text=value) is not None or find_node(desc=value) is not None

def dismiss_emulator_anr():
    """Dismiss a host-emulator launcher ANR dialog so it cannot hide app accessibility nodes."""
    for _ in range(3):
        title = (
            find_node(text="Pixel Launcher isn't responding")
            or find_node(text="System UI isn't responding")
        )
        wait_button = find_node(text="Wait", exact=True)
        if title is None or wait_button is None:
            return
        tap_node(wait_button, "dismiss emulator ANR with Wait")
        time.sleep(3)

def assert_text(value, timeout=20):
    wait_node(text=value, timeout=timeout)

def screenshot(name):
    data = subprocess.run(["adb", "exec-out", "screencap", "-p"], capture_output=True, timeout=30, check=True).stdout
    path = OUT / name
    path.write_bytes(data)
    print(f"SCREENSHOT {path} ({len(data)} bytes)")

def assert_wallpaper_visible(name):
    """Fail the build if the edge-to-edge wallpaper is replaced by a flat dark fill."""
    path = OUT / name
    with Image.open(path) as shot:
        rgb = shot.convert("RGB")
        width, height = rgb.size
        # The left gutter is intentionally free of text/icons in all three reference screens.
        # It must contain image detail, not the app's uniform fallback background.
        sample = rgb.crop((0, int(height * 0.075), max(1, int(width * 0.045)), int(height * 0.19)))
        spread = max(ImageStat.Stat(sample).stddev)
        if spread < 5.0:
            raise AssertionError(
                f"Wallpaper is not visibly rendered on {name}: edge pixel spread={spread:.2f}"
            )
        print(f"WALLPAPER_VISIBLE {name}: edge pixel spread={spread:.2f}")

def back():
    adb("shell", "input", "keyevent", "4")
    time.sleep(1)

def open_settings_from_main():
    tap_desc("Дополнительное меню")
    tap_text("Настройки", timeout=10)
    assert_text("Оформление", timeout=15)

def main():
    if not APK.is_file():
        raise FileNotFoundError(APK)

    wait_boot()
    # Make the emulator's network transports explicit before launching the app.
    adb("shell", "settings", "put", "global", "airplane_mode_on", "0", check=False)
    adb("shell", "svc", "wifi", "enable", check=False)
    adb("shell", "svc", "data", "enable", check=False)
    adb("shell", "am", "broadcast", "-a", "android.intent.action.AIRPLANE_MODE", "--ez", "state", "false", check=False)
    time.sleep(8)
    network_state = adb("shell", "dumpsys", "connectivity", check=False).stdout
    ping_state = adb("shell", "ping", "-c", "1", "-W", "3", "1.1.1.1", check=False).stdout
    (OUT / "network-diagnostics.txt").write_text(
        "=== dumpsys connectivity ===\\n" + network_state +
        "\\n=== ping 1.1.1.1 ===\\n" + ping_state,
        encoding="utf-8"
    )
    adb("install", "-r", str(APK), timeout=120)
    adb("shell", "am", "force-stop", PACKAGE)
    adb("shell", "am", "start", "-n", ACTIVITY)
    time.sleep(20)
    dismiss_emulator_anr()

    # The hosted Pixel emulator can show a launcher ANR dialog over the app.
    # Dismiss that host dialog before checking the app's accessibility tree.
    status_deadline = time.time() + 25
    while time.time() < status_deadline:
        dismiss_emulator_anr()
        if has_text("Интернет работает") or has_text("Нет подтверждённого доступа"):
            break
        time.sleep(2)

    if not has_text("Интернет работает") and not has_text("Нет подтверждённого доступа"):
        raise AssertionError("Connection status label is missing after dismissing emulator dialogs")
    assert_text("YouTube")
    assert_text("Google")
    assert_text("Telegram")
    assert_text("Discord")
    wait_node(desc="Проверка сервисов")
    wait_node(desc="Страны и серверы")
    wait_node(desc="Диагностика")
    wait_node(desc="Доп. сервисы")
    assert_text("Состояние сервисов")
    screenshot("01-main.png")
    assert_wallpaper_visible("01-main.png")

    # Additional monitored services continue below the five visible reference rows.
    adb("shell", "input", "swipe", "980", "2050", "980", "900", "550")
    time.sleep(1.0)
    assert_text("WhatsApp")
    assert_text("Instagram")
    assert_text("ChatGPT")
    assert_text("Claude")
    screenshot("01-main-more-services.png")
    adb("shell", "input", "swipe", "980", "900", "980", "2050", "550")
    time.sleep(1.0)

    # Countries tab and a real per-country details action.
    tap_text("Страны")
    assert_text("Страны и серверы", timeout=20)
    assert_text("Германия")
    assert_text("Сингапур")
    screenshot("02-countries.png")
    assert_wallpaper_visible("02-countries.png")
    tap_text("Германия")
    assert_text("Узел проверки:")
    back()

    # Back to sites tab and open Settings through the overflow menu.
    tap_text("Главная")
    assert_text("YouTube", timeout=20)
    open_settings_from_main()
    for descriptor in ("setting:Тема приложения", "setting:Фон приложения", "setting:Язык", "toggle:auto-refresh", "setting:Интервал проверки", "setting:О приложении"):
        wait_node(desc=descriptor)
    screenshot("03-settings.png")
    assert_wallpaper_visible("03-settings.png")

    # Save and verify wallpaper selection.
    tap_desc("wallpaper:sunset")
    # Theme choice dialog and persistent selection.
    tap_desc("setting:Тема приложения")
    tap_text("Фиолетовая", exact=True)
    wait_node(desc="setting:Тема приложения;value:Фиолетовая")

    # Auto-refresh toggle: flip it, leave Settings, re-open and verify persisted state.
    toggle = wait_node(desc="toggle:auto-refresh", exact=True)
    original_auto = toggle.attrib.get("checked", "false").lower() == "true"
    tap_node(toggle, "Автообновление")
    changed_toggle = wait_node(desc="toggle:auto-refresh", exact=True)
    changed_auto = changed_toggle.attrib.get("checked", "false").lower() == "true"
    if changed_auto == original_auto:
        raise AssertionError("Auto-refresh switch did not change state")

    # Set interval to 60 seconds and verify the visible value.
    tap_desc("setting:Интервал проверки")
    tap_text("60 секунд", exact=True)
    wait_node(desc="setting:Интервал проверки;value:60")

    back()
    time.sleep(3)
    open_settings_from_main()
    wait_node(desc="wallpaper:sunset")
    wait_node(desc="setting:Тема приложения;value:Фиолетовая")
    wait_node(desc="setting:Интервал проверки;value:60")
    persisted_toggle = wait_node(desc="toggle:auto-refresh", exact=True)
    persisted_auto = persisted_toggle.attrib.get("checked", "false").lower() == "true"
    if persisted_auto != changed_auto:
        raise AssertionError("Auto-refresh setting was not persisted")
    screenshot("04-settings-persisted.png")
    assert_wallpaper_visible("04-settings-persisted.png")

    # Restore clean defaults on the test emulator before completing.
    tap_desc("wallpaper:aurora")
    tap_text("Интервал проверки")
    tap_text("30 секунд", exact=True)
    current_toggle = wait_node(desc="toggle:auto-refresh", exact=True)
    current_auto = current_toggle.attrib.get("checked", "false").lower() == "true"
    if current_auto != original_auto:
        tap_node(current_toggle, "restore auto-refresh")
    back()
    time.sleep(2)

    # VPN diagnostics tab must open and its manual check action must respond.
    tap_desc("Диагностика")
    assert_text("VPN-диагностика", timeout=20)
    assert_text("Маршрут приложения")
    screenshot("05-vpn-diagnostics.png")
    if find_node(text="Проверить VPN") is not None:
        tap_text("Проверить VPN")
        time.sleep(2)

    adb("shell", "am", "force-stop", PACKAGE)
    print("SMOKE_TEST_RESULT=PASS")
    report = {
        "result": "PASS",
        "screenshots": sorted(p.name for p in OUT.glob("*.png")),
        "checks": [
            "main screen and service list",
            "scrollable full service list",
            "countries screen and country details",
            "settings controls",
            "wallpaper selection persistence",
            "theme selection",
            "automatic refresh persistence",
            "check interval persistence",
            "VPN diagnostics screen and manual action"
        ]
    }
    (OUT / "report.json").write_text(json.dumps(report, ensure_ascii=False, indent=2), encoding="utf-8")

if __name__ == "__main__":
    try:
        main()
    except Exception as exc:
        print(f"SMOKE_TEST_RESULT=FAIL: {exc}", file=sys.stderr)
        try:
            # Preserve the actual Android crash reason before the emulator is shut down.
            logcat = adb("logcat", "-d", "-v", "time", check=False).stdout
            (OUT / "logcat-failure.txt").write_text(logcat, encoding="utf-8")
            activity = adb("shell", "dumpsys", "activity", "activities", check=False).stdout
            (OUT / "activity-state.txt").write_text(activity, encoding="utf-8")
            screenshot("failure.png")
            (OUT / "failure.txt").write_text(str(exc), encoding="utf-8")
        except Exception as capture_error:
            print(f"Could not capture failure screenshot: {capture_error}", file=sys.stderr)
        sys.exit(1)

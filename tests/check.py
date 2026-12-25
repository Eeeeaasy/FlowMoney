"""Offline checks. Run from any directory using python -X utf8 tests/check.py."""
from pathlib import Path
import subprocess
import sys

root = Path(__file__).resolve().parents[1]
out = root / "output" / "checks"
out.mkdir(parents=True, exist_ok=True)
sources = ["java/" + name + ".java" for name in ("Parse", "Product", "PaidAt", "Details", "ScanGate", "ScanTrace", "AmountImage")]
tests = ("ScanGateTest", "ScanTraceTest", "ReceiptTest", "AmountImageTest")
subprocess.run(["javac", "-encoding", "UTF-8", "--release", "8", "-d", str(out),
                *sources, *["tests/" + t + ".java" for t in tests]], cwd=root, check=True)
for test in tests:
    subprocess.run(["java", "-ea", "-Dfile.encoding=UTF-8", "-cp", str(out), "cn.flow.local." + test], check=True)
subprocess.run([sys.executable, "-X", "utf8", "tests/storage.py"], cwd=root, check=True)

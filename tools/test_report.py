#!/usr/bin/env python3
"""Builds a Markdown unit-test report from Gradle's JUnit XML results."""
import datetime
import glob
import os
import sys
import xml.etree.ElementTree as ET

sys.stdout.reconfigure(encoding="utf-8")

files = sorted(glob.glob("app/build/test-results/testDebugUnitTest/*.xml"))
rows, failed = [], []
tot = fail = err = skip = 0

for p in files:
    root = ET.parse(p).getroot()
    n = int(root.get("tests", 0))
    f = int(root.get("failures", 0))
    e = int(root.get("errors", 0))
    s = int(root.get("skipped", 0))
    rows.append((root.get("name", p), n, f, e, s))
    tot, fail, err, skip = tot + n, fail + f, err + e, skip + s
    for tc in root.findall("testcase"):
        if tc.find("failure") is not None or tc.find("error") is not None:
            failed.append(f"{tc.get('classname')}.{tc.get('name')}")

now = datetime.datetime.now(datetime.timezone.utc).strftime("%Y-%m-%d %H:%M UTC")
print("## گزارش تست واحد (Unit Test)")
print()
print(f"- زمان: {now}")
print(f"- Commit: `{os.environ.get('GITHUB_SHA', 'local')[:7]}`")
if not files:
    print("- **نتیجه‌ای پیدا نشد** (احتمالاً بیلد یا کامپایل پیش از اجرای تست‌ها شکست خورده است).")
    sys.exit(0)
print(f"- مجموع: **{tot}** تست | موفق: **{tot - fail - err - skip}** | ناموفق: **{fail + err}** | ردشده: {skip}")
print()
print("| کلاس تست | تعداد | ناموفق | خطا | ردشده |")
print("|---|---:|---:|---:|---:|")
for name, n, f, e, s in rows:
    print(f"| `{name}` | {n} | {f} | {e} | {s} |")
if failed:
    print()
    print("### تست‌های ناموفق")
    for name in failed:
        print(f"- `{name}`")
print()
print("> این گزارش فقط تست‌های واحد روی JVM را پوشش می‌دهد. تست روی گوشی واقعی جداگانه است (docs/TEST_REPORT.md).")

#!/usr/bin/env python3
"""Reduce one Maestro feature run to the enum-only summary accepted by maestro.ethansup.net.

The output never contains free text from the run: only the feature name and fixed enums.
"""
import argparse
import json
import math
import os
import re
import sys
import xml.etree.ElementTree as ET
from pathlib import Path

FEATURES = frozenset(
    "article auth_find_id auth_find_password auth_sign_in auth_sign_up banner bus callvan "
    "category chat club department dining home land lost_and_found notification "
    "operating_info profile recruitment settings store timetable".split()
)

# Labels shown in Android's "<app> isn't responding" dialog, mapped to the contract's packages.
ANR_LABELS = {
    "pixel launcher": "com.google.android.apps.nexuslauncher",
    "com.google.android.apps.nexuslauncher": "com.google.android.apps.nexuslauncher",
    "messages": "com.google.android.apps.messaging",
    "com.google.android.apps.messaging": "com.google.android.apps.messaging",
    "system ui": "com.android.systemui",
    "com.android.systemui": "com.android.systemui",
    "koin": "in.koreatech.koin.dev",
    "koin dev": "in.koreatech.koin.dev",
    "in.koreatech.koin.dev": "in.koreatech.koin.dev",
}
ANR_TEXT = re.compile(r"(.*?)\s*isn['\u2019]t responding", re.IGNORECASE)
ASSERTION_TEXT = re.compile(r"Assertion is false|Element not found", re.IGNORECASE)
RUN_OUTCOMES = frozenset({"success", "failure", "cancelled", "skipped"})


def hierarchy_strings(root):
    """Yield every string value from Maestro's commands-*.json debug files."""
    for path in sorted(root.rglob("commands-*.json")):
        try:
            stack = [json.loads(path.read_text(encoding="utf-8", errors="replace"))]
        except (OSError, ValueError):
            continue
        while stack:
            node = stack.pop()
            if isinstance(node, str):
                yield node
            elif isinstance(node, dict):
                stack.extend(node.values())
            elif isinstance(node, list):
                stack.extend(node)


def find_anr(root):
    """Return (found, package) for an Android "isn't responding" dialog in the UI hierarchy."""
    found = False
    for text in hierarchy_strings(root):
        match = ANR_TEXT.search(text)
        if not match:
            continue
        found = True
        package = ANR_LABELS.get(" ".join(match.group(1).split()).lower())
        if package:
            return True, package
    return found, None


def parse_result(path):
    """Return (passed, failure_message, seconds) from Maestro's JUnit report, or None."""
    try:
        tree = ET.parse(path)
    except (OSError, ET.ParseError):
        return None
    cases = list(tree.iter("testcase"))
    if not cases:
        return None
    messages = []
    seconds = 0.0
    timed = False
    for case in cases:
        try:
            seconds += float(case.get("time", ""))
            timed = True
        except ValueError:
            pass
        problems = [e for e in case if e.tag in ("failure", "error")]
        for problem in problems:
            messages.append(" ".join(filter(None, (problem.get("message"), problem.text))))
        if case.get("status", "").upper() in ("ERROR", "FAILURE", "FAILED") and not problems:
            messages.append("")
    seconds_value = int(math.ceil(seconds)) if timed and math.isfinite(seconds) and seconds >= 0 else None
    return not messages, "\n".join(messages), seconds_value


def classify(feature, directory, run_outcome):
    directory = Path(directory)
    summary = {"name": feature, "status": "failed", "reason": "unknown", "anr_package": None, "seconds": None}
    result = parse_result(directory / "result.xml")
    if result is not None:
        passed, message, summary["seconds"] = result
        if passed:
            summary.update(status="passed", reason="passed")
            return summary
    anr, package = find_anr(directory) if directory.is_dir() else (False, None)
    if anr:
        summary.update(reason="emulator_anr", anr_package=package)
    elif result is not None:
        summary["reason"] = "assertion" if ASSERTION_TEXT.search(message) else "unknown"
    elif run_outcome in ("cancelled", "skipped"):
        summary.update(status=run_outcome, reason="infra")
    elif not (directory / "screenrecord.log").is_file():
        # run_maestro_suite.sh starts the recorder only after sys.boot_completed=1.
        summary["reason"] = "emulator_boot"
    else:
        summary["reason"] = "infra"
    return summary


def main(argv=None):
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--feature", required=True, choices=sorted(FEATURES))
    parser.add_argument("--run-outcome", default="failure", help="steps.<emulator step>.outcome")
    args = parser.parse_args(argv)
    outcome = args.run_outcome if args.run_outcome in RUN_OUTCOMES else "failure"
    # Both paths come only from the fixed feature list: run_maestro_suite.sh's output
    # directory and the runner-temp file the workflow uploads.
    summary = classify(args.feature, Path("build/maestro", args.feature, "emulator-5554"), outcome)
    output = Path(os.environ["RUNNER_TEMP"], "maestro-reason", args.feature + ".json")
    output.parent.mkdir(parents=True, exist_ok=True)
    output.write_text(json.dumps(summary, separators=(",", ":")) + "\n", encoding="utf-8")
    print(json.dumps(summary))
    return 0


if __name__ == "__main__":
    sys.exit(main())

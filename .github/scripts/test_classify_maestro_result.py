#!/usr/bin/env python3
import json
import os
import sys
import tempfile
import unittest
from pathlib import Path
from unittest import mock

sys.path.insert(0, str(Path(__file__).resolve().parent))
import classify_maestro_result as classifier  # noqa: E402

FAILED_RESULT = """<?xml version='1.0' encoding='UTF-8'?>
<testsuites>
  <testsuite name="Test Suite" device="emulator-5554" tests="1" failures="1" time="41.2">
    <testcase id="banner" name="banner" classname="banner" time="41.2" status="ERROR">
      <failure>Assertion is false: "닫기|오늘의 식단" is visible</failure>
    </testcase>
  </testsuite>
</testsuites>
"""

PASSED_RESULT = """<?xml version='1.0' encoding='UTF-8'?>
<testsuites>
  <testsuite name="Test Suite" device="emulator-5554" tests="1" failures="0" time="37.4">
    <testcase id="home" name="home" classname="home" time="37.4" status="SUCCESS"/>
  </testsuite>
</testsuites>
"""


def node(text="", children=(), resource_id=""):
    return {
        "attributes": {"text": text, "resource-id": resource_id, "bounds": "[0,0][1080,1920]"},
        "children": list(children),
        "clickable": False,
        "enabled": True,
    }


def commands(hierarchy):
    return [
        {
            "command": {"launchAppCommand": {"appId": "in.koreatech.koin.dev"}},
            "metadata": {"status": "COMPLETED", "timestamp": 1765180000000, "duration": 2100},
        },
        {
            "command": {"assertConditionCommand": {"condition": {"visible": {"textRegex": "닫기|오늘의 식단"}}}},
            "metadata": {
                "status": "FAILED",
                "timestamp": 1765180010000,
                "duration": 17000,
                "error": {"message": 'Assertion is false: "닫기|오늘의 식단" is visible'},
                "hierarchy": hierarchy,
            },
        },
    ]


class ClassifyTest(unittest.TestCase):
    def setUp(self):
        self.tmp = tempfile.TemporaryDirectory()
        self.addCleanup(self.tmp.cleanup)
        self.root = Path(self.tmp.name)
        cwd = os.getcwd()
        os.chdir(self.root)
        self.addCleanup(os.chdir, cwd)
        env = mock.patch.dict(os.environ, {"RUNNER_TEMP": str(self.root / "runner")})
        env.start()
        self.addCleanup(env.stop)

    def write_run(self, feature, result, hierarchy=None):
        directory = self.root / "build/maestro" / feature / "emulator-5554"
        (directory / "debug").mkdir(parents=True)
        (directory / "screenrecord.log").write_text("")
        if result is not None:
            (directory / "result.xml").write_text(result, encoding="utf-8")
        if hierarchy is not None:
            (directory / "debug" / f"commands-({feature}).json").write_text(
                json.dumps(commands(hierarchy), ensure_ascii=False), encoding="utf-8"
            )

    def run_cli(self, feature, outcome):
        classifier.main(["--feature", feature, "--run-outcome", outcome])
        output = self.root / "runner" / "maestro-reason" / f"{feature}.json"
        return json.loads(output.read_text(encoding="utf-8"))

    def test_banner_assertion_under_launcher_anr_is_emulator_anr(self):
        anr_dialog = node(children=[
            node("Pixel Launcher isn't responding", resource_id="android:id/alertTitle"),
            node("Close app", resource_id="android:id/aerr_close"),
            node("Wait", resource_id="android:id/aerr_wait"),
        ])
        self.write_run("banner", FAILED_RESULT, node(children=[node(children=[anr_dialog])]))
        self.assertEqual(self.run_cli("banner", "failure"), {
            "name": "banner",
            "status": "failed",
            "reason": "emulator_anr",
            "anr_package": "com.google.android.apps.nexuslauncher",
            "seconds": 42,
        })

    def test_passed_flow(self):
        self.write_run("home", PASSED_RESULT)
        self.assertEqual(self.run_cli("home", "success"), {
            "name": "home", "status": "passed", "reason": "passed", "anr_package": None, "seconds": 38,
        })

    def test_plain_assertion_failure(self):
        self.write_run("banner", FAILED_RESULT, node(children=[node("KOIN"), node("배너")]))
        summary = self.run_cli("banner", "failure")
        self.assertEqual((summary["status"], summary["reason"], summary["anr_package"]), ("failed", "assertion", None))

    def test_missing_result_after_boot_is_infra(self):
        self.write_run("banner", None)
        summary = self.run_cli("banner", "failure")
        self.assertEqual((summary["status"], summary["reason"], summary["seconds"]), ("failed", "infra", None))

    def test_missing_result_without_boot_is_emulator_boot(self):
        self.assertEqual(self.run_cli("banner", "failure")["reason"], "emulator_boot")

    def test_missing_result_when_step_skipped(self):
        summary = self.run_cli("banner", "skipped")
        self.assertEqual((summary["status"], summary["reason"]), ("skipped", "infra"))


if __name__ == "__main__":
    unittest.main()

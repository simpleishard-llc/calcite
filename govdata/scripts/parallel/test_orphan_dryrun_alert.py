import collections
import json
import os
import tempfile
import unittest
from unittest import mock

import importlib.util

HERE = os.path.dirname(os.path.abspath(__file__))
spec = importlib.util.spec_from_file_location("alert", os.path.join(HERE, "orphan-dryrun-alert.py"))
alert = importlib.util.module_from_spec(spec)
spec.loader.exec_module(alert)

LOG = (
    "noise\n"
    "cftc/cftc_trades metadata: on disk 78207, reachable 293, orphans 77914, inside safety window 4, "
    "would delete 77910 (12377126761 bytes)\n"
    "econ/fred_indicators metadata: on disk 5941, reachable 5866, orphans 75, inside safety window 7, "
    "would delete 68 (548661 bytes)\n"
    "sec/filing_metadata metadata: skipped, commit lock held\n")


class ParseTest(unittest.TestCase):
    def test_parses_results_and_ignores_skipped(self):
        r = alert.parse(LOG)
        self.assertEqual(set(r), {"cftc/cftc_trades", "econ/fred_indicators"})
        self.assertEqual(r["cftc/cftc_trades"]["deletable"], 77910)
        self.assertEqual(r["cftc/cftc_trades"]["bytes"], 12377126761)


class ThresholdTest(unittest.TestCase):
    def res(self, n):
        return {"t": {"deletable": n}}

    def test_at_threshold_is_not_a_breach(self):
        self.assertEqual(alert.evaluate(self.res(1000), [], 1000), ([], []))

    def test_over_threshold_is_new_breach(self):
        self.assertEqual(alert.evaluate(self.res(1001), [], 1000), (["t"], ["t"]))

    def test_staying_over_is_not_reported_again(self):
        self.assertEqual(alert.evaluate(self.res(5000), ["t"], 1000), ([], ["t"]))

    def test_falling_back_rearms(self):
        self.assertEqual(alert.evaluate(self.res(10), ["t"], 1000), ([], []))
        self.assertEqual(alert.evaluate(self.res(5000), [], 1000), (["t"], ["t"]))

    def test_absent_table_keeps_state(self):
        self.assertEqual(alert.evaluate({}, ["t"], 1000), ([], ["t"]))


def line(key, n):
    return ("%s metadata: on disk %d, reachable 1, orphans %d, inside safety window 0, "
            "would delete %d (10 bytes)\n" % (key, n + 1, n, n))


class SharedNameTest(unittest.TestCase):
    def run_main(self, d, log_text):
        log = os.path.join(d, "dry.log")
        with open(log, "w") as f:
            f.write(log_text)
        return alert.main(["--log", log, "--state-dir", d, "--threshold", "1000"])

    def read(self, d, name):
        with open(os.path.join(d, name)) as f:
            return json.load(f)

    def test_same_name_in_two_schemas_stays_separate(self):
        with tempfile.TemporaryDirectory() as d, mock.patch.object(alert, "file_issue",
                                                                  return_value="#1") as fi:
            self.run_main(d, line("fec/committees", 5000) + line("officials/committees", 5))
            self.assertEqual(self.read(d, "breached.json"), ["fec/committees"])
            self.assertEqual(set(self.read(d, "latest.json")["tables"]),
                             {"fec/committees", "officials/committees"})
            self.run_main(d, line("officials/committees", 6000))
            self.assertEqual([c.args[0] for c in fi.call_args_list],
                             ["fec/committees", "officials/committees"])
            self.assertEqual(self.read(d, "breached.json"),
                             ["fec/committees", "officials/committees"])

    def test_bare_state_is_carried_over_without_refiling(self):
        with tempfile.TemporaryDirectory() as d, mock.patch.object(alert, "file_issue") as fi:
            with open(os.path.join(d, "breached.json"), "w") as f:
                json.dump(["comtrade_flows", "streamflow"], f)
            self.run_main(d, line("econ/comtrade_flows", 5000))
            fi.assert_not_called()
            # streamflow was not reached by this run, so its state waits under the old name
            self.assertEqual(self.read(d, "breached.json"), ["econ/comtrade_flows", "streamflow"])
            self.run_main(d, line("environment/streamflow", 5))
            self.assertEqual(self.read(d, "breached.json"), ["econ/comtrade_flows"])


class FileIssueTest(unittest.TestCase):
    OPEN = {alert.issue_title("streamflow"): 1277}

    def call(self, key, sole_name):
        made = mock.Mock(stdout="url\n")
        with mock.patch.object(alert, "open_issue", side_effect=lambda t, repo: self.OPEN.get(t)), \
                mock.patch.object(alert.subprocess, "run", return_value=made) as run:
            ref = alert.file_issue(key, collections.defaultdict(int), 1000, "d", "o/r", sole_name)
        return ref, run.call_count

    def test_open_bare_title_issue_covers_the_only_table_of_that_name(self):
        self.assertEqual(self.call("environment/streamflow", True), ("#1277 (already open)", 0))

    def test_open_bare_title_issue_does_not_cover_a_shared_name(self):
        self.assertEqual(self.call("environment/streamflow", False), ("url", 1))


class MainTest(unittest.TestCase):
    def run_main(self, d, log_text):
        log = os.path.join(d, "dry.log")
        with open(log, "w") as f:
            f.write(log_text)
        return alert.main(["--log", log, "--state-dir", d, "--threshold", "1000"])

    def test_one_issue_per_breach_and_state_persisted(self):
        with tempfile.TemporaryDirectory() as d, mock.patch.object(alert, "file_issue",
                                                                  return_value="#1") as fi:
            self.assertEqual(self.run_main(d, LOG), 0)
            self.assertEqual([c.args[0] for c in fi.call_args_list], ["cftc/cftc_trades"])
            self.assertEqual(self.run_main(d, LOG), 0)
            self.assertEqual(fi.call_count, 1)  # still over: not filed again
            with open(os.path.join(d, "breached.json")) as f:
                self.assertEqual(json.load(f), ["cftc/cftc_trades"])
            self.assertTrue(os.path.exists(os.path.join(d, "latest.json")))
            self.assertEqual(len(open(os.path.join(d, "history.tsv")).read().splitlines()), 4)

    def test_failed_filing_is_retried_next_run(self):
        import subprocess
        with tempfile.TemporaryDirectory() as d:
            with mock.patch.object(alert, "file_issue",
                                   side_effect=subprocess.CalledProcessError(1, "gh")):
                self.assertEqual(self.run_main(d, LOG), 1)
            with mock.patch.object(alert, "file_issue", return_value="#2") as fi:
                self.assertEqual(self.run_main(d, LOG), 0)
                self.assertEqual(fi.call_count, 1)

    def test_log_without_results_fails(self):
        with tempfile.TemporaryDirectory() as d:
            self.assertEqual(self.run_main(d, "timeout\n"), 1)


if __name__ == "__main__":
    unittest.main()

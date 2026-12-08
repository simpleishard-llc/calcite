"""The Windows bundle's pyvenv.cfg relocation (pgwire-calcite/packaging/windows/relocate_venv.py).

Run on Linux and on Windows. Only on Windows does the venv's python read ``home`` to find its
interpreter and does an open file refuse to be renamed over, so the concurrent-launch test is the
real case there.
"""

import os
import subprocess
import sys
import venv

import pytest

SCRIPT = os.path.join(os.path.dirname(__file__), "..", "..", "pgwire-calcite", "packaging",
                      "windows", "relocate_venv.py")
sys.path.insert(0, os.path.dirname(SCRIPT))

from relocate_venv import relocate, with_home  # noqa: E402

PLACEHOLDER = "__PGWIRE_PYTHON_HOME__"
BASE_HOME = os.path.dirname(getattr(sys, "_base_executable", sys.executable))


def write(path, text):
    with open(path, "w", encoding="utf-8", newline="") as handle:
        handle.write(text)


def read(path):
    with open(path, encoding="utf-8", newline="") as handle:
        return handle.read()


def test_only_the_home_line_changes():
    text = "home = __PGWIRE_PYTHON_HOME__\r\nversion_info = 3.12.4\r\n"
    assert with_home(text, "C:\\Users\\Zoë O'Brien\\python") == (
        "home = C:\\Users\\Zoë O'Brien\\python\r\nversion_info = 3.12.4\r\n")


def test_a_file_with_no_home_line_is_refused():
    with pytest.raises(ValueError):
        with_home("version_info = 3.12.4\n", "x")


def test_a_correct_file_is_not_written_again(tmp_path):
    cfg = str(tmp_path / "pyvenv.cfg")
    write(cfg, "home = " + PLACEHOLDER + "\n")
    relocate(cfg, "first")
    before = os.stat(cfg)
    os.remove(cfg + ".lock")
    relocate(cfg, "first")
    assert os.stat(cfg).st_mtime_ns == before.st_mtime_ns
    assert not os.path.exists(cfg + ".lock")


def test_a_moved_install_is_repointed(tmp_path):
    cfg = str(tmp_path / "pyvenv.cfg")
    write(cfg, "home = where-it-was\n")
    relocate(cfg, "where-it-is")
    assert read(cfg) == "home = where-it-is\n"


def test_launches_started_together_all_reach_a_working_interpreter(tmp_path):
    root = str(tmp_path / "cpython")
    venv.create(root, with_pip=False, symlinks=os.name != "nt")
    cfg = os.path.join(root, "pyvenv.cfg")
    python = os.path.join(root, "Scripts", "python.exe") if os.name == "nt" else os.path.join(
        root, "bin", "python")
    original = read(cfg)
    unresolved = with_home(original, PLACEHOLDER)
    # What the .bat does: relocate with the base interpreter, then start the venv's.
    launcher = ("import subprocess, sys\n"
                "subprocess.check_call([sys.executable, '-I', '-B', *sys.argv[1:4]])\n"
                "subprocess.check_call([sys.argv[4], '-c', 'pass'])\n")

    for _ in range(10):
        write(cfg, unresolved)
        launches = [
            subprocess.Popen([sys.executable, "-c", launcher, SCRIPT, cfg, BASE_HOME, python],
                             stdout=subprocess.PIPE, stderr=subprocess.PIPE)
            for _ in range(8)
        ]
        for launch in launches:
            _, error = launch.communicate(timeout=120)
            assert launch.returncode == 0, error.decode(errors="replace")
        assert read(cfg) == with_home(original, BASE_HOME)

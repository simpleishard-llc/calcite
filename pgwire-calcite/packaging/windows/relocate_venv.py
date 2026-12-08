"""Point the bundled venv at the interpreter shipped beside it (Windows bundles).

``cpython\\Scripts\\python.exe`` reads the ``home`` line of ``pyvenv.cfg`` each time it starts, and
that line has to name this install's directory. The bundle's Windows launcher
(``bin\\pgwire-<adapter>.bat``, ``bin\\pgwire-calcite.cmd``) runs this with the base interpreter, which needs no ``pyvenv.cfg``, before it starts the server.

Launches overlap, so the file is written only when its ``home`` line is wrong, by one process at a
time, and by renaming a complete file over it: once any launch has finished here, the file is not
touched again, and no launch ever sees part of it.

Usage: relocate_venv.py <pyvenv.cfg> <interpreter directory>
"""

import contextlib
import os
import sys
import time

TIMEOUT_SECONDS = 60


def with_home(text, home):
    """``text`` with its ``home`` line naming ``home``."""
    lines = text.splitlines(True)
    for index, line in enumerate(lines):
        key, separator, _ = line.partition("=")
        if separator and key.strip() == "home":
            ending = line[len(line.rstrip("\r\n")):]
            lines[index] = "home = " + home + ending
            return "".join(lines)
    raise ValueError("pyvenv.cfg has no home line")


def _read(path):
    with open(path, encoding="utf-8", newline="") as handle:
        return handle.read()


@contextlib.contextmanager
def _locked(path):
    """Holds ``path`` exclusively; raises at once if another process holds it."""
    with open(path, "a+b") as handle:
        if os.name == "nt":
            import msvcrt

            handle.seek(0)
            msvcrt.locking(handle.fileno(), msvcrt.LK_NBLCK, 1)
            try:
                yield
            finally:
                handle.seek(0)
                msvcrt.locking(handle.fileno(), msvcrt.LK_UNLCK, 1)
        else:
            import fcntl

            fcntl.flock(handle.fileno(), fcntl.LOCK_EX | fcntl.LOCK_NB)
            yield


def relocate(cfg, home):
    deadline = time.monotonic() + TIMEOUT_SECONDS
    while True:
        try:
            text = _read(cfg)
            if with_home(text, home) == text:
                return
            with _locked(cfg + ".lock"):
                text = _read(cfg)
                wanted = with_home(text, home)
                if wanted != text:
                    temporary = cfg + ".tmp"
                    with open(temporary, "w", encoding="utf-8", newline="") as handle:
                        handle.write(wanted)
                    os.replace(temporary, cfg)
            return
        except (PermissionError, BlockingIOError):
            # Another launch holds the lock, or has the file open while this one renames over it.
            if time.monotonic() > deadline:
                raise
            time.sleep(0.05)


if __name__ == "__main__":
    relocate(sys.argv[1], sys.argv[2])

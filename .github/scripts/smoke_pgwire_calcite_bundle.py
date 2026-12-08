"""Unpack a built pgwire-calcite bundle somewhere else, start it by its own launcher and query it.

The host's JAVA_HOME is removed, the bundle is unpacked into a directory whose name has a space,
and the server serves the example model the bundle ships.

Usage: smoke_pgwire_calcite_bundle.py <bundle.tar.gz> <empty work directory>
Needs psycopg.
"""

import glob
import os
import signal
import socket
import subprocess
import sys
import tarfile
import time

import psycopg

PORT = 5455
START_SECONDS = 180


def wait_for_port(server, log_path):
    deadline = time.monotonic() + START_SECONDS
    while time.monotonic() < deadline:
        if server.poll() is not None:
            raise SystemExit("the launcher exited with %s\n%s" % (server.returncode, read(log_path)))
        try:
            socket.create_connection(("127.0.0.1", PORT), timeout=1).close()
            return
        except OSError:
            time.sleep(0.5)
    raise SystemExit("port %d never opened\n%s" % (PORT, read(log_path)))


def read(path):
    with open(path, encoding="utf-8", errors="replace") as handle:
        return handle.read()


def stop(server):
    if os.name == "nt":
        subprocess.run(["taskkill", "/T", "/F", "/PID", str(server.pid)], check=False)
    elif server.poll() is None:
        os.killpg(server.pid, signal.SIGTERM)
    server.wait(timeout=60)


def main(archive, work):
    install = os.path.join(os.path.abspath(work), "unpacked here")
    with tarfile.open(archive) as tar:
        tar.extractall(install, filter="data")
    (bundle,) = glob.glob(os.path.join(glob.escape(install), "pgwire-calcite-*"))
    launcher = os.path.join(bundle, "bin", "pgwire-calcite.cmd" if os.name == "nt" else "pgwire-calcite")
    model = os.path.join(bundle, "model", "file-model.json")

    env = dict(os.environ, PGWIRE_CALCITE_STATE_DIR=os.path.join(os.path.abspath(work), "state"))
    env.pop("JAVA_HOME", None)
    log_path = os.path.join(work, "server.log")
    with open(log_path, "wb") as log:
        server = subprocess.Popen(
            [launcher, "--backend", "calcite", "--model", model, "--port", str(PORT), "--auth", "trust"],
            env=env, cwd=work, stdout=log, stderr=subprocess.STDOUT,
            start_new_session=os.name != "nt")
    try:
        wait_for_port(server, log_path)
        conninfo = "host=127.0.0.1 port=%d user=tester dbname=postgres" % PORT
        with psycopg.connect(conninfo, autocommit=True) as connection:
            (rows,) = connection.execute("SELECT count(*) FROM EMPS").fetchone()
        if rows != 10:
            raise SystemExit("expected 10 rows in EMPS, got %s\n%s" % (rows, read(log_path)))
        jvm = "JVM library: " + os.path.join(bundle, "jre") + os.sep
        if jvm not in read(log_path):
            raise SystemExit("the Calcite JVM did not start from the bundled runtime\n" + read(log_path))
        print("%s answered: %d rows in EMPS, from the bundled runtime" % (launcher, rows))
    finally:
        stop(server)


if __name__ == "__main__":
    main(sys.argv[1], sys.argv[2])

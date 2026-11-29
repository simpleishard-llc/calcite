# Copyright (c) 2026 Kenneth Stott
#
# This source code is licensed under the Business Source License 1.1
# found in the LICENSE file in the root directory of this source tree.
#
# NOTICE: Use of this software for training artificial intelligence or
# machine learning models is strictly prohibited without explicit written
# permission from the copyright holder.

"""A boolean column's DataRow bytes are PostgreSQL's: ``t``/``f`` in text format and one
0x01/0x00 byte in binary format. pgjdbc's ``getBoolean`` on a bool column reads a text value as
true only when it is exactly ``t``, so any other spelling of true reaches a JDBC client as
false."""

# Requirements: REQ-2255

from __future__ import annotations

import struct
import time

import pytest

from pgwire_calcite import launcher
from pgwire_calcite.types import QueryResult

from test_phase0_wire import MiniPgClient, _free_port
from test_phase9_wire_fixes import EchoParamsBackend


class BoolBackend(EchoParamsBackend):
    """Returns a true, a false and a NULL in one boolean column. A statement naming
    ``untyped`` carries no column type, so the wire type is inferred from the values."""

    def execute_sql(
        self, sql: str, role_id=None, params=None, stream: bool = False, session_key=None, timeout_ms=0,
        lane="user", client_gone=None,
    ):
        del role_id, params, stream, session_key, timeout_ms, lane, client_gone
        return QueryResult(
            rows=[(True,), (False,), (None,)],
            column_names=["flag"],
            column_types=None if "untyped" in sql else ["BOOLEAN"],
        )


@pytest.fixture()
def bool_server():
    port = _free_port()
    srv = launcher.serve(host="127.0.0.1", port=port, auth="none", backend=BoolBackend())
    time.sleep(0.1)
    yield "127.0.0.1", port
    srv.shutdown()


def _data_values(client: MiniPgClient) -> list:
    """The first field of every DataRow up to ReadyForQuery, as raw bytes."""
    values: list = []
    while True:
        mtype, payload = client._recv_msg()
        if mtype == "D":
            (length,) = struct.unpack("!i", payload[2:6])
            values.append(None if length == -1 else payload[6 : 6 + length])
        elif mtype == "E":
            raise AssertionError(payload.decode(errors="replace"))
        elif mtype == "Z":
            return values


@pytest.mark.parametrize("sql", ["SELECT flag FROM typed", "SELECT flag FROM untyped"])
def test_simple_query_sends_boolean_as_t_and_f(bool_server, sql):
    client = MiniPgClient(*bool_server)
    try:
        client._send(b"Q", sql.encode() + b"\x00")
        assert _data_values(client) == [b"t", b"f", None]
    finally:
        client.close()


@pytest.mark.parametrize(
    "result_format, expected",
    [(0, [b"t", b"f", None]), (1, [b"\x01", b"\x00", None])],
    ids=["text", "binary"],
)
def test_extended_query_sends_boolean_in_the_requested_format(bool_server, result_format, expected):
    client = MiniPgClient(*bool_server)
    try:
        client._send(b"P", b"\x00SELECT flag FROM typed\x00" + struct.pack("!h", 0))
        # unnamed portal and statement, no parameters, one result format code
        client._send(b"B", b"\x00\x00" + struct.pack("!hhhh", 0, 0, 1, result_format))
        client._send(b"D", b"P\x00")
        client._send(b"E", b"\x00" + struct.pack("!i", 0))
        client._send(b"S", b"")
        assert _data_values(client) == expected
    finally:
        client.close()

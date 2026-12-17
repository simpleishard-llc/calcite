# Copyright (c) 2026 Kenneth Stott
#
# This source code is licensed under the Business Source License 1.1
# found in the LICENSE file in the root directory of this source tree.
#
# NOTICE: Use of this software for training artificial intelligence or
# machine learning models is strictly prohibited without explicit written
# permission from the copyright holder.

"""An ARRAY column streams as a list: the element type comes from the column's type name.

arrow-jdbc builds a list vector only when its config maps the array column to an element type,
and reads the elements through ``Array.getResultSet`` column 2, which Calcite's Avatica arrays
do not have. ``law.scotus_slip_opinions.docket_numbers`` failed with "Configuration does not
provide a mapping for array column 2" for both reasons.
"""

from __future__ import annotations

import threading

from pgwire_calcite import arrow_bridge, normalize


def _read(conn, sql):
    _, labels, _typmods, batches = arrow_bridge.stream_ipc_batches(
        conn, threading.RLock(), sql
    )
    return labels, list(arrow_bridge.rows_from_ipc(batches))


def test_array_columns_stream_as_lists(calcite_backend):
    labels, rows = _read(
        calcite_backend._conn,
        "SELECT ARRAY['a','b'] AS t, ARRAY[1,2] AS n, ARRAY[1.5E0,2.5E0] AS d, "
        "ARRAY[TRUE,FALSE] AS b FROM (VALUES (1)) v(k)",
    )
    assert labels == ["VARCHAR[]", "INTEGER[]", "", ""]
    assert rows == [(["a", "b"], [1, 2], [1.5, 2.5], [True, False])]


def test_a_null_array_and_an_empty_array_and_a_null_element(calcite_backend):
    _, rows = _read(
        calcite_backend._conn,
        "SELECT CASE WHEN k = 1 THEN ARRAY['x', CAST(NULL AS VARCHAR)] "
        "WHEN k = 2 THEN ARRAY[CAST('q' AS VARCHAR)] ELSE CAST(NULL AS VARCHAR ARRAY) END AS t "
        "FROM (VALUES (1), (2), (3)) v(k) ORDER BY k",
    )
    assert rows == [(["x", None],), (["q"],), (None,)]


def test_array_labels():
    assert normalize.stream_type_label("VARCHAR ARRAY") == "VARCHAR[]"
    assert normalize.stream_type_label("CHAR(1) ARRAY NOT NULL") == "VARCHAR[]"
    assert normalize.stream_type_label("INTEGER ARRAY") == "INTEGER[]"
    assert normalize.stream_type_label("DATE ARRAY") == ""

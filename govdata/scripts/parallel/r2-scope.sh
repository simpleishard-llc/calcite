#!/usr/bin/env bash
# Which top-level prefixes of the parquet bucket belong to the R2 mirror.
#
# r2_published_schemas → filters a list of top-level prefix names (one per line, no trailing slash)
# down to the ones the whole-bucket walks visit. _backup/ holds byte copies of tables taken as
# evidence before a data change: they are not published data, and their Iceberg metadata still
# names the source table's paths, so no closure can be resolved for them.
r2_published_schemas() { sed '/^_backup$/d'; }

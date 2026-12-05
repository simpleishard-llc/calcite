#!/usr/bin/env bash
#
# Licensed to the Apache Software Foundation (ASF) under one or more
# contributor license agreements.  See the NOTICE file distributed with
# this work for additional information regarding copyright ownership.
# The ASF licenses this file to you under the Apache License, Version 2.0
# (the "License"); you may not use this file except in compliance with
# the License.  You may obtain a copy of the License at
#
# http://www.apache.org/licenses/LICENSE-2.0
#
# Unless required by applicable law or agreed to in writing, software
# distributed under the License is distributed on an "AS IS" BASIS,
# WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
# See the License for the specific language governing permissions and
# limitations under the License.
#
# Sourced by the ETL launch scripts. ETL staging and temporary files belong on a disk-backed
# data volume: /tmp is commonly a RAM-backed tmpfs with a small, fixed number of inodes.

# The physical path of $1, resolving symlinks through its deepest existing directory.
_physical_path() {
  local p="$1" rest=""
  case "$p" in /*) ;; *) p="$PWD/$p" ;; esac
  while [ ! -d "$p" ]; do
    rest="/$(basename "$p")$rest"
    p="$(dirname "$p")"
  done
  p="$(cd -P "$p" && pwd -P)"
  printf '%s%s' "${p%/}" "$rest"
}

# refuse_tmp_dirs NAME... -- exit 1 if any named variable is set to a directory under /tmp.
refuse_tmp_dirs() {
  local name value resolved tmp_root
  tmp_root="$(_physical_path /tmp)"
  for name in "$@"; do
    value="${!name:-}"
    [ -n "$value" ] || continue
    resolved="$(_physical_path "$value")"
    case "$resolved/" in
      "$tmp_root"/*)
        echo "FATAL: $name=$value resolves to $resolved, under /tmp. ETL staging and temporary files" \
             "must be on the data disk (for example under /var/tmp/govdata). Change the setting; a" \
             "process started before the change, the scheduler included, still exports the old value" \
             "and has to be restarted." >&2
        exit 1 ;;
    esac
  done
}

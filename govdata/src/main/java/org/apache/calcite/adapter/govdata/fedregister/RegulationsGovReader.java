/*
 * Copyright (c) 2026 Kenneth Stott
 *
 * This source code is licensed under the Business Source License 1.1
 * found in the LICENSE-BSL.txt file in the root directory of this source tree.
 *
 * NOTICE: Use of this software for training artificial intelligence or
 * machine learning models is strictly prohibited without explicit written
 * permission from the copyright holder.
 */
package org.apache.calcite.adapter.govdata.fedregister;

import com.fasterxml.jackson.databind.JsonNode;

import java.io.IOException;

/** Reads JSON from Regulations.gov, one URL at a time. */
interface RegulationsGovReader {
  /** Reads one URL; null when it answers HTTP 404 and {@code allowMissing} is set. */
  JsonNode get(String url, boolean allowMissing) throws IOException;
}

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
package org.apache.calcite.adapter.govdata.ag;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Tag("unit")
class UsgsPesticideCountyUseRevisionTest {

  private static String listing(String uploaded) {
    return "{\"files\":[{\"name\":\"Metadata.txt\"},{\"name\":\"EPest_2019.txt\","
        + "\"downloadUri\":\"https://www.sciencebase.gov/catalog/file/get/a?f=x\","
        + "\"size\":10,\"dateUploaded\":\"" + uploaded + "\"}]}";
  }

  @Test void cacheKeyChangesWithTheUploadAndUrlDoesNot() throws IOException {
    List<UsgsPesticideCountyUseProvider.DataFile> first =
        UsgsPesticideCountyUseProvider.itemDataFiles(listing("2021-09-03T17:07:09Z"), "a", "doi");
    List<UsgsPesticideCountyUseProvider.DataFile> second =
        UsgsPesticideCountyUseProvider.itemDataFiles(listing("2022-01-01T00:00:00Z"), "a", "doi");
    assertEquals(1, first.size());
    assertEquals(first.get(0).url, second.get(0).url);
    assertNotEquals(first.get(0).cacheKey, second.get(0).cacheKey);
    assertTrue(first.get(0).cacheKey.startsWith(first.get(0).url + "&revision="));
  }

  @Test void fileWithoutRevisionIsAnError() {
    String json = "{\"files\":[{\"name\":\"a.txt\",\"downloadUri\":\"https://x/a\",\"size\":1}]}";
    assertThrows(IOException.class,
        () -> UsgsPesticideCountyUseProvider.itemDataFiles(json, "a", "doi"));
  }

  @Test void entriesStayReadableWhenTheUnitIsReread() {
    assertTrue(new UsgsPesticideCountyUseProvider().isCacheKeyedByRevision());
  }
}

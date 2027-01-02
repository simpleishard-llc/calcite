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
package org.apache.calcite.adapter.govdata.edu;

import org.apache.calcite.adapter.file.etl.PartitionChangeDetector;

import java.io.IOException;
import java.util.Collections;
import java.util.Map;

/**
 * Change detector for {@code district_special_ed_counts}: a school year has changed when the
 * data.ed.gov catalog lists a different file for it.
 *
 * <p>A school year newer than every year in the catalog is reported as unpublished, which leaves
 * it out of the run, or fails the run when the table already holds it. Any other missing year is
 * an error.
 */
public class IdeaChildCountChangeDetector implements PartitionChangeDetector {

  private static final String FILE = "file";

  /** The catalog read a check makes. */
  interface Source {
    /** School year to file URL. */
    Map<Integer, String> catalog() throws IOException;
  }

  @Override public Result check(Request request) throws IOException {
    return check(request, IdeaChildCountProvider::catalog);
  }

  Result check(Request request, Source source) throws IOException {
    // The request's year is the run's year; the school year trails it by the data lag.
    String effectiveYear = request.units().get(0).get("effective_year");
    if (effectiveYear == null) {
      throw new IllegalStateException(
          "district_special_ed_counts change detection needs the effective_year variable");
    }
    Integer schoolYear = Integer.valueOf(effectiveYear);
    Map<Integer, String> catalog = source.catalog();
    String url = catalog.get(schoolYear);
    if (url == null) {
      int newest = Collections.max(catalog.keySet());
      if (schoolYear > newest) {
        return Result.unpublished("the data.ed.gov catalog has no file for school year "
            + schoolYear + "; the newest is " + newest);
      }
      throw new IOException("district_special_ed_counts: no file for school year " + schoolYear
          + " in the data.ed.gov catalog, which lists up to " + newest);
    }
    Map<String, String> tokens = Collections.singletonMap(FILE, url);
    if (!request.reloading() && url.equals(request.token(FILE))) {
      return Result.unchanged("the same file is listed for school year " + schoolYear, tokens);
    }
    return Result.changed("the file listed for school year " + schoolYear + " differs", tokens);
  }
}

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
package org.apache.calcite.adapter.govdata.census;

import org.apache.calcite.adapter.file.etl.RequestContext;

/**
 * Congressional-district variant of {@link AcsAsianGroupsTransformer}: drops the "not defined"
 * placeholder districts as {@link AcsCongressionalDistrictTransformer} does, then rewrites the
 * 2024 Afghan line shift.
 */
public class AcsAsianGroupsCdTransformer extends AcsCongressionalDistrictTransformer {

  @Override public String transform(String response, RequestContext context) {
    return AcsAsianGroupsTransformer.remap(super.transform(response, context), context.getUrl());
  }
}

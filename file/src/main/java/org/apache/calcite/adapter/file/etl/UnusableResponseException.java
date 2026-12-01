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
package org.apache.calcite.adapter.file.etl;

/**
 * Thrown by a {@link ResponseTransformer} when the body it was given is not the dataset it was
 * asked for (for example a redirect to a site home page for a period not yet published), as
 * opposed to a body that is the dataset but cannot be read.
 *
 * <p>The raw cache is immutable, so a body of this kind would otherwise be replayed on every
 * later run, even after the source starts serving the real data. {@link HttpSource} removes the
 * cached body when it sees this exception so the next run downloads the source again.
 */
public class UnusableResponseException extends IllegalStateException {

  private static final long serialVersionUID = 1L;

  public UnusableResponseException(String message) {
    super(message);
  }
}

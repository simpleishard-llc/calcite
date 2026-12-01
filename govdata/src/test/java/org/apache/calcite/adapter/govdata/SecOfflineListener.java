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
package org.apache.calcite.adapter.govdata;

import org.junit.platform.launcher.TestExecutionListener;
import org.junit.platform.launcher.TestPlan;

import java.io.IOException;
import java.net.Proxy;
import java.net.ProxySelector;
import java.net.SocketAddress;
import java.net.URI;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * Refuses every sec.gov connection in a unit-test JVM. The build sets
 * {@code govdata.test.secOffline} for unit-only runs; runs that include other tags reach sec.gov
 * as usual.
 *
 * <p>The refusal is raised while the connection picks its proxy, so no request leaves the host.
 * A test that needs EDGAR content supplies it through a
 * {@code DocumentSource.LocalContentResolver} or a local HTTP server.
 */
public class SecOfflineListener implements TestExecutionListener {

  static final String PROPERTY = "govdata.test.secOffline";

  @Override public void testPlanExecutionStarted(TestPlan testPlan) {
    if (Boolean.getBoolean(PROPERTY) && !(ProxySelector.getDefault() instanceof Refusing)) {
      ProxySelector.setDefault(new Refusing(Objects.requireNonNull(ProxySelector.getDefault())));
    }
  }

  /** Delegates every host except sec.gov and its subdomains, which it refuses. */
  static final class Refusing extends ProxySelector {
    private final ProxySelector delegate;

    Refusing(ProxySelector delegate) {
      this.delegate = delegate;
    }

    @Override public List<Proxy> select(URI uri) {
      String host = uri.getHost();
      if (host != null) {
        String h = host.toLowerCase(Locale.ROOT);
        if ("sec.gov".equals(h) || h.endsWith(".sec.gov")) {
          throw new IllegalStateException("A unit test tried to connect to " + uri
              + "; unit tests make no sec.gov requests");
        }
      }
      return delegate.select(uri);
    }

    @Override public void connectFailed(URI uri, SocketAddress address, IOException e) {
      delegate.connectFailed(uri, address, e);
    }
  }
}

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
package org.apache.calcite.adapter.file;

import net.bytebuddy.ByteBuddy;
import net.bytebuddy.dynamic.DynamicType;
import net.bytebuddy.dynamic.loading.ClassLoadingStrategy;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.parallel.ResourceLock;
import org.junit.platform.launcher.Launcher;
import org.junit.platform.launcher.LauncherDiscoveryRequest;
import org.junit.platform.launcher.core.LauncherConfig;
import org.junit.platform.launcher.core.LauncherDiscoveryRequestBuilder;
import org.junit.platform.launcher.core.LauncherFactory;
import org.junit.platform.launcher.listeners.SummaryGeneratingListener;
import org.junit.platform.launcher.listeners.TestExecutionSummary;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.platform.engine.discovery.DiscoverySelectors.selectClass;

/**
 * Runs, in a nested launcher, more test classes contending for one resource lock than the
 * built-in {@code fixed} strategy's pool can hold.
 */
@Tag("unit")
public class LockTolerantParallelStrategyTest {
  private static final int CONTENDING_CLASSES = 400;

  /** Copied once per contending class; {@code @ResourceLock} is inherited. */
  @ResourceLock("LockTolerantParallelStrategyTest")
  public static class Contender {
    @Test void holdsTheLock() throws InterruptedException {
      Thread.sleep(5);
    }
  }

  @Test void poolOutlastsMoreLockWaitersThanTheFixedStrategyAllows() {
    final LauncherDiscoveryRequest request = LauncherDiscoveryRequestBuilder.request()
        .selectors(contenders().stream()
            .map(c -> selectClass(c))
            .toArray(org.junit.platform.engine.DiscoverySelector[]::new))
        .configurationParameter("junit.jupiter.execution.parallel.enabled", "true")
        .configurationParameter("junit.jupiter.execution.parallel.mode.classes.default",
            "concurrent")
        .configurationParameter("junit.jupiter.execution.parallel.config.strategy", "custom")
        .configurationParameter("junit.jupiter.execution.parallel.config.custom.class",
            LockTolerantParallelStrategy.class.getName())
        .configurationParameter("junit.jupiter.execution.parallel.config."
            + LockTolerantParallelStrategy.PARALLELISM, "2")
        .build();
    final Launcher launcher = LauncherFactory.create(LauncherConfig.builder()
        .enableTestExecutionListenerAutoRegistration(false)
        .build());
    final SummaryGeneratingListener listener = new SummaryGeneratingListener();

    launcher.execute(request, listener);

    final TestExecutionSummary summary = listener.getSummary();
    assertEquals(new ArrayList<String>(),
        summary.getFailures().stream()
            .map(f -> f.getException().toString())
            .distinct()
            .collect(Collectors.toList()));
    assertEquals(CONTENDING_CLASSES, summary.getTestsSucceededCount());
  }

  private static List<Class<?>> contenders() {
    final List<DynamicType.Unloaded<Contender>> types = new ArrayList<>();
    for (int i = 0; i < CONTENDING_CLASSES; i++) {
      types.add(new ByteBuddy()
          .subclass(Contender.class)
          .name(Contender.class.getName() + "$Copy" + i)
          .make());
    }
    final List<Class<?>> classes = new ArrayList<>();
    for (DynamicType.Unloaded<Contender> type : types) {
      classes.add(type
          .load(Contender.class.getClassLoader(), ClassLoadingStrategy.Default.WRAPPER)
          .getLoaded());
    }
    return classes;
  }
}

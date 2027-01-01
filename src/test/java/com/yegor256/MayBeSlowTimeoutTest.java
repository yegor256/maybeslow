/*
 * SPDX-FileCopyrightText: Copyright (c) 2024-2026 Yegor Bugayenko
 * SPDX-License-Identifier: MIT
 */
package com.yegor256;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;
import org.apache.log4j.Logger;
import org.apache.log4j.WriterAppender;
import org.apache.log4j.spi.LoggingEvent;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestFactory;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * Warnings during ordinary and preemptively timed test methods.
 *
 * @since 0.2.0
 */
@ExtendWith(MayBeSlow.class)
final class MayBeSlowTimeoutTest {

    @Test
    void runsOnCaller() throws Exception {
        MayBeSlowTimeoutTest.check("runsOnCaller", true);
    }

    @Test
    @Timeout(value = 20, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
    void runsOnWorker() throws Exception {
        MayBeSlowTimeoutTest.check("runsOnWorker", true);
    }

    @Test
    @Timeout(value = 20, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
    void waitsOnWorker() throws Exception {
        MayBeSlowTimeoutTest.check("waitsOnWorker", false);
    }

    @ParameterizedTest
    @ValueSource(strings = "runsParameterized")
    @Timeout(value = 20, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
    void runsParameterized(final String name) throws Exception {
        MayBeSlowTimeoutTest.check(name, true);
    }

    @RepeatedTest(1)
    @Timeout(value = 20, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
    void runsRepeated() throws Exception {
        MayBeSlowTimeoutTest.check("runsRepeated", true);
    }

    @TestFactory
    @Timeout(value = 20, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
    Stream<DynamicTest> runsFactory() throws Exception {
        MayBeSlowTimeoutTest.check("runsFactory", true);
        return Stream.empty();
    }

    private static void check(final String method, final boolean busy) throws Exception {
        final CompletableFuture<String> warning = new CompletableFuture<>();
        final Logger logger = Logger.getLogger(MayBeSlow.class);
        final WriterAppender appender = new WriterAppender() {
            @Override
            public void append(final LoggingEvent event) {
                final String message = event.getRenderedMessage();
                if (message.contains(method)) {
                    warning.complete(message);
                }
            }
        };
        logger.addAppender(appender);
        try {
            warning.orTimeout(12L, TimeUnit.SECONDS);
            while (busy && !warning.isDone() && !Thread.currentThread().isInterrupted()) {
                Thread.onSpinWait();
            }
            final String report = warning.get();
            final String prefix;
            if (busy) {
                prefix = "We're still running ";
            } else {
                prefix = "We're waiting at ";
            }
            Assertions.assertTrue(report.contains(prefix + method), report);
        } finally {
            logger.removeAppender(appender);
        }
    }
}

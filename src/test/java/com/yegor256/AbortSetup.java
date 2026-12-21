/*
 * SPDX-FileCopyrightText: Copyright (c) 2024-2026 Yegor Bugayenko
 * SPDX-License-Identifier: MIT
 */
package com.yegor256;

import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.extension.BeforeEachCallback;
import org.junit.jupiter.api.extension.ExtensionContext;

/**
 * Callback that aborts setup before {@link MayBeSlow} starts its watcher.
 *
 * @since 0.74.0
 */
final class AbortSetup implements BeforeEachCallback {

    @Override
    public void beforeEach(final ExtensionContext ctx) {
        Assumptions.assumeTrue(false, "required service unavailable");
    }
}

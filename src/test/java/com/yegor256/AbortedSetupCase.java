/*
 * SPDX-FileCopyrightText: Copyright (c) 2024-2026 Yegor Bugayenko
 * SPDX-License-Identifier: MIT
 */
package com.yegor256;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

/**
 * Fixture with an aborted setup, used by {@link MayBeSlowTest}.
 *
 * @since 0.74.0
 */
@ExtendWith({AbortSetup.class, MayBeSlow.class})
final class AbortedSetupCase {

    /**
     * Test method that must be reported as aborted.
     */
    @Test
    void needsService() {
        Assertions.assertDoesNotThrow(() -> this.hashCode());
    }
}

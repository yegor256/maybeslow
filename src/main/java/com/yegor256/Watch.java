/*
 * SPDX-FileCopyrightText: Copyright (c) 2024-2026 Yegor Bugayenko
 * SPDX-License-Identifier: MIT
 */
package com.yegor256;

import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.extension.InvocationInterceptor.Invocation;

/**
 * Active invocation thread, shared with the watcher.
 *
 * @since 0.2.0
 */
final class Watch {

    /**
     * Thread to sample.
     */
    private final AtomicReference<Thread> active;

    /**
     * Ctor.
     *
     * @param thread Initial callback thread
     */
    Watch(final Thread thread) {
        this.active = new AtomicReference<>(thread);
    }

    /**
     * Current thread to sample.
     *
     * @return Active thread
     */
    Thread current() {
        return this.active.get();
    }

    /**
     * Track the thread executing this invocation.
     *
     * @param invocation Test invocation
     * @param <T> Result type
     * @return Wrapped invocation
     */
    <T> Invocation<T> track(final Invocation<T> invocation) {
        return () -> {
            final Thread previous = this.active.get();
            this.active.set(Thread.currentThread());
            try {
                return invocation.proceed();
            } finally {
                this.active.set(previous);
            }
        };
    }
}

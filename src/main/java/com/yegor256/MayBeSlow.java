/*
 * SPDX-FileCopyrightText: Copyright (c) 2024-2026 Yegor Bugayenko
 * SPDX-License-Identifier: MIT
 */
package com.yegor256;

import com.jcabi.log.Logger;
import java.lang.reflect.Method;
import java.util.EnumMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.extension.AfterEachCallback;
import org.junit.jupiter.api.extension.BeforeEachCallback;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.api.extension.InvocationInterceptor;
import org.junit.jupiter.api.extension.ReflectiveInvocationContext;

/**
 * This class helps mark potentially slow test methods,
 * printing warning messages to the console.
 *
 * <p>An instance of this class is created by JUnit5 for
 * every unit-test method.</p>
 *
 * @since 0.1.0
 */
public final class MayBeSlow implements BeforeEachCallback, AfterEachCallback,
    InvocationInterceptor {

    /**
     * Verbs for each thread state.
     */
    private static final Map<Thread.State, String> VERBS = new EnumMap<>(Thread.State.class);

    static {
        MayBeSlow.VERBS.put(Thread.State.NEW, "We just started %s");
        MayBeSlow.VERBS.put(Thread.State.RUNNABLE, "We're still running %s");
        MayBeSlow.VERBS.put(Thread.State.BLOCKED, "We're blocked at %s");
        MayBeSlow.VERBS.put(Thread.State.WAITING, "We're waiting at %s");
        MayBeSlow.VERBS.put(Thread.State.TIMED_WAITING, "We're waiting at %s");
        MayBeSlow.VERBS.put(Thread.State.TERMINATED, "The test %s is terminated");
    }

    /**
     * Store namespace.
     */
    private static final ExtensionContext.Namespace NAMESPACE =
        ExtensionContext.Namespace.create(MayBeSlow.class);

    /**
     * Matches the test-template-invocation segment of a unique test ID.
     */
    private static final Pattern INVOCATION = Pattern.compile(
        "\\[test-template-invocation:#([0-9]+)]$"
    );

    /**
     * Constructor.
     */
    public MayBeSlow() {
        // Nothing to initialize.
    }

    @Override
    public void beforeEach(final ExtensionContext ctx) {
        final long start = System.currentTimeMillis();
        final String test = MayBeSlow.testOf(ctx);
        final Watch watched = new Watch(Thread.currentThread());
        ctx.getStore(MayBeSlow.NAMESPACE).put("watched", watched);
        final Thread watcher = new Thread(
            () -> {
                long cycle = 1L;
                while (true) {
                    try {
                        Thread.sleep(Math.min(2_000L * cycle, 60_000L));
                    } catch (final InterruptedException ex) {
                        Thread.currentThread().interrupt();
                        break;
                    }
                    Logger.warn(
                        MayBeSlow.class,
                        "%s (%[ms]s), please wait...",
                        MayBeSlow.stateOf(watched.current(), test),
                        System.currentTimeMillis() - start
                    );
                    ++cycle;
                }
            }
        );
        ctx.getStore(MayBeSlow.NAMESPACE).put("watch", watcher);
        watcher.start();
    }

    @Override
    public void interceptTestMethod(
        final Invocation<Void> invocation,
        final ReflectiveInvocationContext<Method> method,
        final ExtensionContext ctx
    ) throws Throwable {
        MayBeSlow.track(invocation, ctx).proceed();
    }

    @Override
    public void interceptTestTemplateMethod(
        final Invocation<Void> invocation,
        final ReflectiveInvocationContext<Method> method,
        final ExtensionContext ctx
    ) throws Throwable {
        MayBeSlow.track(invocation, ctx).proceed();
    }

    @Override
    public <T> T interceptTestFactoryMethod(
        final Invocation<T> invocation,
        final ReflectiveInvocationContext<Method> method,
        final ExtensionContext ctx
    ) throws Throwable {
        return MayBeSlow.track(invocation, ctx).proceed();
    }

    @Override
    public void afterEach(final ExtensionContext ctx) {
        final Thread watcher = ctx.getStore(MayBeSlow.NAMESPACE).get("watch", Thread.class);
        if (watcher != null) {
            watcher.interrupt();
        }
    }

    private static String stateOf(final Thread thread, final String test) {
        return String.format(
            MayBeSlow.VERBS.getOrDefault(thread.getState(), "We're lost at %s"),
            test
        );
    }

    private static String testOf(final ExtensionContext ctx) {
        String test = ctx.getTestMethod().get().getName();
        final Matcher mtc = MayBeSlow.INVOCATION.matcher(ctx.getUniqueId());
        if (mtc.find()) {
            test = String.format("%s[#%d]", test, Integer.parseInt(mtc.group(1)));
        }
        return test;
    }

    private static <T> Invocation<T> track(
        final Invocation<T> invocation, final ExtensionContext ctx
    ) {
        return ctx.getStore(MayBeSlow.NAMESPACE).get("watched", Watch.class).track(invocation);
    }
}

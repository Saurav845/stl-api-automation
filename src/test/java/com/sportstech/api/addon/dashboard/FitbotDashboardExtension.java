package com.sportstech.api.addon.dashboard;

import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestFactory;
import org.junit.jupiter.api.TestTemplate;
import org.junit.jupiter.api.extension.BeforeAllCallback;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.api.extension.InvocationInterceptor;
import org.junit.jupiter.api.extension.ReflectiveInvocationContext;
import org.junit.jupiter.api.extension.TestWatcher;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.platform.suite.api.SelectClasses;

import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.Optional;
import java.util.Set;

public class FitbotDashboardExtension implements TestWatcher, BeforeAllCallback, InvocationInterceptor {

    private static final ExtensionContext.Namespace NAMESPACE =
            ExtensionContext.Namespace.create(FitbotDashboardExtension.class);

    @Override
    public void beforeAll(ExtensionContext context) {
        if (!FitbotDashboardManager.isEnabled()) {
            return;
        }

        for (Class<?> discoveredClass : discoverRelevantTestClasses(context.getRequiredTestClass())) {
            FitbotDashboardManager.getInstance().registerDiscoveredTests(
                    discoveredClass.getName(),
                    countTestMethods(discoveredClass)
            );
        }

        ExtensionContext root = context.getRoot();
        root.getStore(NAMESPACE).getOrComputeIfAbsent(
                DashboardSuiteResource.class,
                key -> new DashboardSuiteResource(resolveSuiteName(context)),
                DashboardSuiteResource.class
        );
    }

    @Override
    public void interceptTestMethod(Invocation<Void> invocation,
                                    ReflectiveInvocationContext<Method> invocationContext,
                                    ExtensionContext extensionContext) throws Throwable {
        if (!FitbotDashboardManager.isEnabled()) {
            invocation.proceed();
            return;
        }

        FitbotDashboardManager.getInstance().testStarted(
                extensionContext.getUniqueId(),
                resolveTestName(extensionContext)
        );

        invocation.proceed();
    }

    @Override
    public void testSuccessful(ExtensionContext context) {
        FitbotDashboardManager.getInstance().testPassed(context.getUniqueId(), resolveTestName(context));
    }

    @Override
    public void testFailed(ExtensionContext context, Throwable cause) {
        FitbotDashboardManager.getInstance().testFailed(context.getUniqueId(), resolveTestName(context), cause);
    }

    @Override
    public void testDisabled(ExtensionContext context, Optional<String> reason) {
        FitbotDashboardManager.getInstance().testSkipped(
                context.getUniqueId(),
                resolveTestName(context),
                reason.orElse("Test disabled")
        );
    }

    @Override
    public void testAborted(ExtensionContext context, Throwable cause) {
        String reason = cause == null ? "Test aborted" : cause.getMessage();
        FitbotDashboardManager.getInstance().testSkipped(context.getUniqueId(), resolveTestName(context), reason);
    }

    private String resolveSuiteName(ExtensionContext context) {
        return System.getProperty("test", context.getRequiredTestClass().getSimpleName());
    }

    private static String resolveTestName(ExtensionContext context) {
        String className = context.getTestClass().map(Class::getSimpleName).orElse("UnknownClass");
        String methodName = context.getTestMethod().map(Method::getName).orElse(context.getDisplayName());
        return className + "." + methodName;
    }

    private Set<Class<?>> discoverRelevantTestClasses(Class<?> rootClass) {
        Set<Class<?>> classes = new LinkedHashSet<>();
        SelectClasses selectClasses = rootClass.getAnnotation(SelectClasses.class);
        if (selectClasses != null && selectClasses.value().length > 0) {
            classes.addAll(Arrays.asList(selectClasses.value()));
        } else {
            classes.add(rootClass);
        }
        return classes;
    }

    private int countTestMethods(Class<?> testClass) {
        int count = 0;
        for (Method method : testClass.getDeclaredMethods()) {
            if (method.isAnnotationPresent(Test.class)
                    || method.isAnnotationPresent(ParameterizedTest.class)
                    || method.isAnnotationPresent(RepeatedTest.class)
                    || method.isAnnotationPresent(TestFactory.class)
                    || method.isAnnotationPresent(TestTemplate.class)) {
                count++;
            }
        }
        return count;
    }

    private static final class DashboardSuiteResource implements ExtensionContext.Store.CloseableResource {
        private DashboardSuiteResource(String suiteName) {
            FitbotDashboardManager.getInstance().suiteStarted(suiteName);
        }

        @Override
        public void close() {
            FitbotDashboardManager.getInstance().suiteFinished();
        }
    }
}

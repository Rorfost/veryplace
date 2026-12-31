package com.veryplace;

import java.util.Comparator;
import org.junit.jupiter.api.ClassDescriptor;
import org.junit.jupiter.api.ClassOrderer;
import org.junit.jupiter.api.ClassOrdererContext;

/**
 * Runs the classes that share an app one after the other. Only a few apps stay open at the same time, so in a mixed
 * order the same app would start again and again.
 */
public class AppTestsFirst implements ClassOrderer {

    @Override
    public void orderClasses(ClassOrdererContext context) {
        context.getClassDescriptors().sort(Comparator.comparingInt(AppTestsFirst::group));
    }

    private static int group(ClassDescriptor testClass) {
        if (testClass.isAnnotated(AppTest.class)) {
            return 1;
        }

        return testClass.isAnnotated(ServerTest.class) ? 2 : 3;
    }
}

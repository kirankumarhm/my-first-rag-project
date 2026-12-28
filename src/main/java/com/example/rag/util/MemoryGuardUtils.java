package com.example.rag.util;

import com.example.rag.exception.BusinessRuleViolationException;
import java.lang.management.ManagementFactory;
import java.lang.management.MemoryUsage;

/**
 * Guard utility verifying JVM heap headroom prior to memory-intensive PDF parsing
 * and batch embedding operations.
 */
public final class MemoryGuardUtils {

    private MemoryGuardUtils() {
        throw new UnsupportedOperationException("Utility class cannot be instantiated");
    }

    /**
     * Checks that available JVM heap memory exceeds the minimum safety threshold.
     *
     * @param operationName human-readable label for diagnostics
     * @throws BusinessRuleViolationException if heap headroom is critically low
     */
    public static void ensureSufficientHeap(String operationName) {
        MemoryUsage heap = ManagementFactory.getMemoryMXBean().getHeapMemoryUsage();
        long max = heap.getMax();
        if (max <= 0) {
            return;
        }
        long available = max - heap.getUsed();
        double freeRatio = (double) available / (double) max;
        if (freeRatio < RagConstants.MIN_FREE_MEMORY_RATIO) {
            throw new BusinessRuleViolationException(
                    "Insufficient JVM heap memory to safely execute operation: " + operationName);
        }
    }
}

package com.campusresolve.model;

/**
 * Aggregated statistics displayed on Student and Administrator dashboards.
 */
public class DashboardStats {
    private final long totalCount;
    private final long pendingCount;
    private final long inProgressCount;
    private final long resolvedCount;
    private final long highPriorityCount;
    private final double averageRating;

    public DashboardStats(long totalCount, long pendingCount, long inProgressCount,
                          long resolvedCount, long highPriorityCount, double averageRating) {
        this.totalCount = totalCount;
        this.pendingCount = pendingCount;
        this.inProgressCount = inProgressCount;
        this.resolvedCount = resolvedCount;
        this.highPriorityCount = highPriorityCount;
        this.averageRating = averageRating;
    }

    public long getTotalCount() {
        return totalCount;
    }

    public long getPendingCount() {
        return pendingCount;
    }

    public long getInProgressCount() {
        return inProgressCount;
    }

    public long getResolvedCount() {
        return resolvedCount;
    }

    public long getHighPriorityCount() {
        return highPriorityCount;
    }

    public double getAverageRating() {
        return averageRating;
    }
}

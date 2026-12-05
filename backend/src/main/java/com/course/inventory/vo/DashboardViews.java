package com.course.inventory.vo;

import java.time.LocalDate;

public final class DashboardViews {

    private DashboardViews() {}

    public record Summary(long productKinds, long totalStock, long todayIn, long todayOut, long warningCount) {}

    public record Daily(LocalDate date, long inQuantity, long outQuantity) {}

    public record CategorySlice(String categoryId, String categoryName, long productCount) {}
}

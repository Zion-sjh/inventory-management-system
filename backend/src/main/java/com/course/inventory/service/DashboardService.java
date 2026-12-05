package com.course.inventory.service;

import com.course.inventory.common.Queries;
import com.course.inventory.mapper.DashboardMapper;
import com.course.inventory.vo.DashboardViews.CategorySlice;
import com.course.inventory.vo.DashboardViews.Daily;
import com.course.inventory.vo.DashboardViews.Summary;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;

@Service
@Profile("!bootstrap")
public class DashboardService {

    private final DashboardMapper dashboard;

    public DashboardService(DashboardMapper dashboard) {
        this.dashboard = dashboard;
    }

    public Summary summary() {
        LocalDate today = LocalDate.now(Queries.SHANGHAI);
        return dashboard.summary(today.atStartOfDay(), today.plusDays(1).atStartOfDay());
    }

    public List<Daily> trends() {
        LocalDate today = LocalDate.now(Queries.SHANGHAI);
        LocalDate first = today.minusDays(6);
        LocalDate end = today.plusDays(1);
        var rows = new HashMap<LocalDate, Daily>();
        dashboard.trends(first.atStartOfDay(), end.atStartOfDay()).forEach(day -> rows.put(day.date(), day));
        return first.datesUntil(end).map(day -> rows.getOrDefault(day, new Daily(day, 0, 0))).toList();
    }

    public List<CategorySlice> categories() {
        return dashboard.categories();
    }
}

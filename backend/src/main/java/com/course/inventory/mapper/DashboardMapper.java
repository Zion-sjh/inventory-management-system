package com.course.inventory.mapper;

import com.course.inventory.vo.DashboardViews.CategorySlice;
import com.course.inventory.vo.DashboardViews.Daily;
import com.course.inventory.vo.DashboardViews.Summary;
import java.time.LocalDateTime;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface DashboardMapper {

    Summary summary(@Param("from") LocalDateTime from, @Param("until") LocalDateTime until);

    List<Daily> trends(@Param("from") LocalDateTime from, @Param("until") LocalDateTime until);

    List<CategorySlice> categories();
}

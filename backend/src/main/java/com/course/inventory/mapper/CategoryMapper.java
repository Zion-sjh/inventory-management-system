package com.course.inventory.mapper;

import com.course.inventory.common.GeneratedId;
import com.course.inventory.common.Queries.Paging;
import com.course.inventory.dto.CategoryRequests;
import com.course.inventory.vo.CategoryView;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface CategoryMapper {

    CategoryView find(@Param("id") long id);

    Integer lockStatus(@Param("id") long id);

    List<CategoryView> list(@Param("keyword") String keyword, @Param("status") Integer status, @Param("paging") Paging paging);

    long count(@Param("keyword") String keyword, @Param("status") Integer status);

    int insert(@Param("key") GeneratedId key, @Param("row") CategoryRequests.Write row);

    int update(@Param("id") long id, @Param("row") CategoryRequests.Write row, @Param("status") int status);

    int delete(@Param("id") long id);
}

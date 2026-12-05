package com.course.inventory.mapper;

import com.course.inventory.common.GeneratedId;
import com.course.inventory.common.Queries.Paging;
import com.course.inventory.dto.SupplierRequests;
import com.course.inventory.vo.SupplierView;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface SupplierMapper {

    SupplierView find(@Param("id") long id);

    Integer lockStatus(@Param("id") long id);

    List<SupplierView> list(@Param("keyword") String keyword, @Param("status") Integer status, @Param("paging") Paging paging);

    long count(@Param("keyword") String keyword, @Param("status") Integer status);

    int insert(@Param("key") GeneratedId key, @Param("row") SupplierRequests.Write row);

    int update(@Param("id") long id, @Param("row") SupplierRequests.Write row);

    int updateStatus(@Param("id") long id, @Param("status") int status);
}

package com.course.inventory.mapper;

import com.course.inventory.common.GeneratedId;
import com.course.inventory.common.Queries.Paging;
import com.course.inventory.dto.ProductWrite;
import com.course.inventory.entity.ProductStock;
import com.course.inventory.vo.InventoryView;
import com.course.inventory.vo.ProductView;
import java.math.BigDecimal;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface ProductMapper {

    record Search(String keyword, String productCode, Long categoryId, Integer status,
                  String stockStatus, boolean warnings) {}

    ProductView find(@Param("id") long id);

    ProductStock lock(@Param("id") long id);

    List<ProductView> list(@Param("filter") Search filter, @Param("paging") Paging paging);

    List<InventoryView> inventory(@Param("filter") Search filter, @Param("paging") Paging paging);

    long count(@Param("filter") Search filter);

    int insert(@Param("key") GeneratedId key, @Param("row") ProductWrite row, @Param("categoryId") long categoryId,
        @Param("supplierId") Long supplierId, @Param("purchasePrice") BigDecimal purchasePrice,
        @Param("salePrice") BigDecimal salePrice);

    int update(@Param("id") long id, @Param("row") ProductWrite row, @Param("categoryId") long categoryId,
        @Param("supplierId") Long supplierId, @Param("purchasePrice") BigDecimal purchasePrice,
        @Param("salePrice") BigDecimal salePrice);

    int updateStatus(@Param("id") long id, @Param("status") int status);

    int increase(@Param("id") long id, @Param("quantity") int quantity);

    int decrease(@Param("id") long id, @Param("quantity") int quantity);
}

package com.course.inventory.mapper;

import com.course.inventory.common.Queries.Dates;
import com.course.inventory.common.Queries.Paging;
import com.course.inventory.vo.StockRecordView;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface StockMapper {

    record History(Long productId, String recordNo, Dates dates, String type) {}

    List<StockRecordView> history(@Param("filter") History filter, @Param("paging") Paging paging);

    long count(@Param("filter") History filter);

    boolean exists(@Param("recordNo") String recordNo, @Param("incoming") boolean incoming);

    String existingNumberForShare(@Param("recordNo") String recordNo, @Param("incoming") boolean incoming);

    StockRecordView find(@Param("recordNo") String recordNo, @Param("incoming") boolean incoming);

    int insertIn(@Param("recordNo") String recordNo, @Param("productId") long productId,
        @Param("supplierId") long supplierId, @Param("quantity") int quantity,
        @Param("operatorId") long operatorId, @Param("remark") String remark);

    int insertOut(@Param("recordNo") String recordNo, @Param("productId") long productId,
        @Param("quantity") int quantity, @Param("operatorId") long operatorId,
        @Param("reason") String reason, @Param("remark") String remark);
}

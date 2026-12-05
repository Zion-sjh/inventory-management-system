package com.course.inventory.service;

import com.course.inventory.common.ApiResponse.Page;
import com.course.inventory.common.Queries;
import com.course.inventory.mapper.ProductMapper;
import com.course.inventory.vo.InventoryView;
import java.util.Map;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Profile("!bootstrap")
public class InventoryService {

    private final ProductMapper products;

    public InventoryService(ProductMapper products) {
        this.products = products;
    }

    @Transactional(readOnly = true)
    public Page<InventoryView> list(Map<String, String> query, boolean warnings) {
        var paging = Queries.paging(query);
        var wanted = query.get("stockStatus");
        var state = warnings ? Queries.choice(wanted, "LOW", "OUT_OF_STOCK")
            : Queries.choice(wanted, "NORMAL", "LOW", "OUT_OF_STOCK");
        var filter = new ProductMapper.Search(Queries.keyword(query), null, Queries.optionalId(query.get("categoryId")),
            warnings ? null : Queries.status(query), state, warnings);
        return new Page<>(products.inventory(filter, paging), paging.page(), paging.pageSize(), products.count(filter));
    }
}

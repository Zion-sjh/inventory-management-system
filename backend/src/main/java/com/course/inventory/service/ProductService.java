package com.course.inventory.service;

import com.course.inventory.common.ApiResponse.Page;
import com.course.inventory.common.GeneratedId;
import com.course.inventory.common.Queries;
import com.course.inventory.dto.ProductWrite;
import com.course.inventory.exception.ApiProblem;
import com.course.inventory.mapper.CategoryMapper;
import com.course.inventory.mapper.ProductMapper;
import com.course.inventory.mapper.SupplierMapper;
import com.course.inventory.vo.ProductView;
import java.math.BigDecimal;
import java.util.Map;
import java.util.Objects;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Profile("!bootstrap")
public class ProductService {

    private final ProductMapper products;
    private final CategoryMapper categories;
    private final SupplierMapper suppliers;

    public ProductService(ProductMapper products, CategoryMapper categories, SupplierMapper suppliers) {
        this.products = products;
        this.categories = categories;
        this.suppliers = suppliers;
    }

    @Transactional(readOnly = true)
    public Page<ProductView> list(Map<String, String> query) {
        var paging = Queries.paging(query);
        String code = ProductWrite.normalizeCode(query.get("productCode"));
        if (code != null && !code.matches("[A-Z0-9_-]{1,32}")) throw ApiProblem.invalid("商品编号格式不合法");
        var filter = new ProductMapper.Search(Queries.keyword(query), code, Queries.optionalId(query.get("categoryId")),
            Queries.status(query), null, false);
        return new Page<>(products.list(filter, paging), paging.page(), paging.pageSize(), products.count(filter));
    }

    public ProductView find(long id) {
        return ApiProblem.found(products.find(id), "商品不存在");
    }

    @Transactional
    public ProductView create(ProductWrite request) {
        long categoryId = Queries.id(request.categoryId());
        Long supplierId = Queries.optionalId(request.supplierId());
        requireCategory(categoryId);
        requireSupplier(supplierId);
        var key = new GeneratedId();
        products.insert(key, request, categoryId, supplierId,
            new BigDecimal(request.purchasePrice()), new BigDecimal(request.salePrice()));
        return find(key.getId());
    }

    @Transactional
    public ProductView update(long id, ProductWrite request) {
        long categoryId = Queries.id(request.categoryId());
        Long supplierId = Queries.optionalId(request.supplierId());
        var before = ApiProblem.found(products.lock(id), "商品不存在");
        if (before.categoryId() != categoryId) requireCategory(categoryId);
        if (!Objects.equals(before.supplierId(), supplierId)) requireSupplier(supplierId);
        products.update(id, request, categoryId, supplierId,
            new BigDecimal(request.purchasePrice()), new BigDecimal(request.salePrice()));
        return find(id);
    }

    @Transactional
    public ProductView setStatus(long id, int status) {
        var row = ApiProblem.found(products.lock(id), "商品不存在");
        if (status == 1 && row.status() == 0) {
            requireCategory(row.categoryId());
            requireSupplier(row.supplierId());
        }
        products.updateStatus(id, status);
        return find(id);
    }

    private void requireCategory(long id) {
        if (!Objects.equals(categories.lockStatus(id), 1)) {
            throw ApiProblem.conflict("INVALID_ASSOCIATION", "分类不存在或已停用");
        }
    }

    private void requireSupplier(Long id) {
        if (id != null && !Objects.equals(suppliers.lockStatus(id), 1)) {
            throw ApiProblem.conflict("INVALID_ASSOCIATION", "默认供应商不存在或已停用");
        }
    }
}

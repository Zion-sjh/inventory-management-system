package com.course.inventory.service;

import com.course.inventory.common.ApiResponse.Page;
import com.course.inventory.common.Queries;
import com.course.inventory.dto.StockRequests;
import com.course.inventory.exception.ApiProblem;
import com.course.inventory.mapper.ProductMapper;
import com.course.inventory.mapper.StockMapper;
import com.course.inventory.mapper.SupplierMapper;
import com.course.inventory.vo.StockRecordView;
import java.util.Locale;
import java.util.Map;
import org.springframework.context.annotation.Profile;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Profile("!bootstrap")
public class StockService {

    private final StockMapper records;
    private final ProductMapper products;
    private final SupplierMapper suppliers;

    public StockService(StockMapper records, ProductMapper products, SupplierMapper suppliers) {
        this.records = records;
        this.products = products;
        this.suppliers = suppliers;
    }

    @Transactional
    public StockRecordView receive(StockRequests.In request, long operatorId) {
        long productId = Queries.id(request.productId());
        long supplierId = Queries.id(request.supplierId());
        String number = recordNo("IN", request.requestId());
        checkDuplicate(number, true);
        int supplierStatus = ApiProblem.found(suppliers.lockStatus(supplierId), "供应商不存在");
        if (supplierStatus == 0) throw ApiProblem.conflict("SUPPLIER_DISABLED", "本次入库供应商已停用");
        int affected = products.increase(productId, request.quantity());
        verifyChange(affected, productId, number, true);
        try {
            requireInsert(records.insertIn(number, productId, supplierId, request.quantity(), operatorId, request.remark()));
        } catch (DuplicateKeyException exception) {
            throw duplicate();
        }
        return recorded(number, productId, true);
    }

    @Transactional
    public StockRecordView issue(StockRequests.Out request, long operatorId) {
        long productId = Queries.id(request.productId());
        String number = recordNo("OUT", request.requestId());
        checkDuplicate(number, false);
        int affected = products.decrease(productId, request.quantity());
        verifyChange(affected, productId, number, false);
        try {
            requireInsert(records.insertOut(number, productId, request.quantity(), operatorId, request.reason(), request.remark()));
        } catch (DuplicateKeyException exception) {
            throw duplicate();
        }
        return recorded(number, productId, false);
    }

    @Transactional(readOnly = true)
    public Page<StockRecordView> list(String type, Map<String, String> query) {
        String no = Queries.trimmed(query.get("recordNo"));
        if (no != null && !no.matches("(?i)(IN|OUT)-[0-9a-f]{32}")) {
            throw ApiProblem.invalid("流水编号格式不合法");
        }
        return page(new StockMapper.History(Queries.optionalId(query.get("productId")), no, Queries.dates(query), type), query);
    }

    @Transactional(readOnly = true)
    public Page<StockRecordView> productHistory(long productId, Map<String, String> query) {
        ApiProblem.found(products.find(productId), "商品不存在");
        var type = Queries.choice(query.get("type"), "IN", "OUT");
        return page(new StockMapper.History(productId, null, Queries.dates(query), type), query);
    }

    private Page<StockRecordView> page(StockMapper.History filter, Map<String, String> query) {
        var paging = Queries.paging(query);
        return new Page<>(records.history(filter, paging), paging.page(), paging.pageSize(), records.count(filter));
    }

    private void verifyChange(int affected, long productId, String number, boolean incoming) {
        if (affected == 1) return;
        if (records.existingNumberForShare(number, incoming) != null) throw duplicate();
        var current = ApiProblem.found(products.lock(productId), "商品不存在");
        if (current.status() != 1) throw ApiProblem.conflict("PRODUCT_DISABLED", "商品已停用");
        throw incoming ? ApiProblem.conflict("STOCK_LIMIT", "超过库存上限")
                       : ApiProblem.conflict("INSUFFICIENT_STOCK", "库存不足");
    }

    private StockRecordView recorded(String number, long productId, boolean incoming) {
        // 商品写锁直到事务提交才释放，因此这里读取的余额是本笔业务的余额。
        var row = records.find(number, incoming);
        return row.withStock(products.lock(productId).stock());
    }

    private void checkDuplicate(String number, boolean incoming) {
        if (records.exists(number, incoming)) throw duplicate();
    }

    private static void requireInsert(int count) {
        if (count != 1) throw new ApiProblem(500, "INTERNAL_ERROR", "流水写入失败");
    }

    private static ApiProblem duplicate() {
        return ApiProblem.conflict("DUPLICATE_SUBMISSION", "该请求已经记账");
    }

    private static String recordNo(String prefix, String requestId) {
        return prefix + "-" + requestId.replace("-", "").toLowerCase(Locale.ROOT);
    }
}

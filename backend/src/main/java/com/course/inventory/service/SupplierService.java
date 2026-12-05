package com.course.inventory.service;

import com.course.inventory.common.ApiResponse.Page;
import com.course.inventory.common.GeneratedId;
import com.course.inventory.common.Queries;
import com.course.inventory.dto.SupplierRequests;
import com.course.inventory.exception.ApiProblem;
import com.course.inventory.mapper.SupplierMapper;
import com.course.inventory.vo.SupplierView;
import java.util.Map;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Profile("!bootstrap")
public class SupplierService {

    private final SupplierMapper mapper;

    public SupplierService(SupplierMapper mapper) {
        this.mapper = mapper;
    }

    @Transactional(readOnly = true)
    public Page<SupplierView> list(Map<String, String> query) {
        var paging = Queries.paging(query);
        var keyword = Queries.keyword(query);
        var status = Queries.status(query);
        return new Page<>(mapper.list(keyword, status, paging), paging.page(), paging.pageSize(), mapper.count(keyword, status));
    }

    @Transactional
    public SupplierView create(SupplierRequests.Write request) {
        var key = new GeneratedId();
        mapper.insert(key, request);
        return mapper.find(key.getId());
    }

    @Transactional
    public SupplierView update(long id, SupplierRequests.Write request) {
        ApiProblem.found(mapper.lockStatus(id), "供应商不存在");
        mapper.update(id, request);
        return mapper.find(id);
    }

    @Transactional
    public SupplierView setStatus(long id, int status) {
        ApiProblem.found(mapper.lockStatus(id), "供应商不存在");
        mapper.updateStatus(id, status);
        return mapper.find(id);
    }
}

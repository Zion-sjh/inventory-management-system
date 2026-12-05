package com.course.inventory.service;

import com.course.inventory.common.ApiResponse.Page;
import com.course.inventory.common.GeneratedId;
import com.course.inventory.common.Queries;
import com.course.inventory.dto.CategoryRequests;
import com.course.inventory.exception.ApiProblem;
import com.course.inventory.mapper.CategoryMapper;
import com.course.inventory.vo.CategoryView;
import java.util.Map;
import org.springframework.context.annotation.Profile;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Profile("!bootstrap")
public class CategoryService {

    private final CategoryMapper mapper;

    public CategoryService(CategoryMapper mapper) {
        this.mapper = mapper;
    }

    @Transactional(readOnly = true)
    public Page<CategoryView> list(Map<String, String> query) {
        var paging = Queries.paging(query);
        var keyword = Queries.keyword(query);
        var status = Queries.status(query);
        return new Page<>(mapper.list(keyword, status, paging), paging.page(), paging.pageSize(), mapper.count(keyword, status));
    }

    @Transactional
    public CategoryView create(CategoryRequests.Write request) {
        var key = new GeneratedId();
        mapper.insert(key, request);
        return mapper.find(key.getId());
    }

    @Transactional
    public CategoryView update(long id, CategoryRequests.Update request) {
        ApiProblem.found(mapper.lockStatus(id), "分类不存在");
        mapper.update(id, request.fields(), request.status());
        return mapper.find(id);
    }

    @Transactional
    public void delete(long id) {
        try {
            if (mapper.delete(id) == 0) throw ApiProblem.missing("分类不存在");
        } catch (DataIntegrityViolationException exception) {
            // MySQL 外键在同一次删除中拦截关联商品，包括并发新增的关联。
            throw ApiProblem.conflict("RELATED_DATA", "分类仍被商品引用");
        }
    }
}

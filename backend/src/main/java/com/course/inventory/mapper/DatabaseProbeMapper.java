package com.course.inventory.mapper;

import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface DatabaseProbeMapper {

    int ping();

    CategorySample firstCategory();

    ProductSample firstProduct();

    UserSample firstUser();

    record CategorySample(long id, String name) {}

    record ProductSample(long id, String productCode, String name, int stock) {}

    record UserSample(long id, String username, String realName, String role) {}
}

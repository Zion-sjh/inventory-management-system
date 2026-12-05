package com.course.inventory.common;

/** 接收 MyBatis 从 JDBC 返回的自增主键。 */
public class GeneratedId {

    private long id;

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }
}

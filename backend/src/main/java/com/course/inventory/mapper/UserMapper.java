package com.course.inventory.mapper;

import com.course.inventory.common.GeneratedId;
import com.course.inventory.common.Queries.Paging;
import com.course.inventory.entity.UserCredential;
import com.course.inventory.vo.UserView;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface UserMapper {

    UserCredential credentialByUsername(@Param("username") String username);

    UserCredential credentialById(@Param("id") long id);

    UserView find(@Param("id") long id);

    UserView lock(@Param("id") long id);

    List<UserView> lockAdmins();

    List<UserView> list(@Param("keyword") String keyword, @Param("role") String role,
        @Param("status") Integer status, @Param("paging") Paging paging);

    long count(@Param("keyword") String keyword, @Param("role") String role, @Param("status") Integer status);

    int insert(@Param("key") GeneratedId key, @Param("username") String username, @Param("realName") String realName,
        @Param("role") String role, @Param("password") String password);

    int update(@Param("id") long id, @Param("realName") String realName, @Param("role") String role);

    int updateStatus(@Param("id") long id, @Param("status") int status);

    int updatePassword(@Param("id") long id, @Param("password") String password);
}

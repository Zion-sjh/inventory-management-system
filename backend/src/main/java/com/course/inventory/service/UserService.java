package com.course.inventory.service;

import com.course.inventory.common.ApiResponse.Page;
import com.course.inventory.common.GeneratedId;
import com.course.inventory.common.Queries;
import com.course.inventory.dto.UserRequests;
import com.course.inventory.exception.ApiProblem;
import com.course.inventory.mapper.UserMapper;
import com.course.inventory.vo.UserView;
import java.util.List;
import java.util.Map;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Profile("!bootstrap")
public class UserService {

    private final UserMapper users;
    private final PasswordEncoder passwords;

    public UserService(UserMapper users, PasswordEncoder passwords) {
        this.users = users;
        this.passwords = passwords;
    }

    @Transactional(readOnly = true)
    public Page<UserView> list(Map<String, String> query) {
        var paging = Queries.paging(query);
        var keyword = Queries.keyword(query);
        var role = Queries.choice(query.get("role"), "ADMIN", "STAFF");
        var status = Queries.status(query);
        return new Page<>(users.list(keyword, role, status, paging), paging.page(), paging.pageSize(),
            users.count(keyword, role, status));
    }

    @Transactional
    public UserView create(UserRequests.Create request) {
        UserRequests.checkPasswordBytes(request.password());
        var key = new GeneratedId();
        users.insert(key, request.username(), request.realName(), request.role(), passwords.encode(request.password()));
        return users.find(key.getId());
    }

    @Transactional
    public UserView update(long id, UserRequests.Update request) {
        var administrators = users.lockAdmins();
        var before = ApiProblem.found(users.lock(id), "用户不存在");
        if (!request.role().equals("ADMIN")) requireRemainingAdmin(before, administrators);
        users.update(id, request.realName(), request.role());
        return users.find(id);
    }

    @Transactional
    public UserView setStatus(long id, int status) {
        var administrators = users.lockAdmins();
        var before = ApiProblem.found(users.lock(id), "用户不存在");
        if (status == 0) requireRemainingAdmin(before, administrators);
        users.updateStatus(id, status);
        return users.find(id);
    }

    @Transactional
    public void resetPassword(long id, UserRequests.Password request) {
        UserRequests.checkPasswordBytes(request.password());
        ApiProblem.found(users.lock(id), "用户不存在");
        users.updatePassword(id, passwords.encode(request.password()));
    }

    private void requireRemainingAdmin(UserView before, List<UserView> administrators) {
        if (before.role().equals("ADMIN") && before.status() == 1
                && administrators.stream().noneMatch(user -> user.status() == 1 && !user.id().equals(before.id()))) {
            throw ApiProblem.conflict("LAST_ADMIN", "必须保留至少一个启用的管理员");
        }
    }
}

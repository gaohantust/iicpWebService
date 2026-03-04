package com.tjpd.platform.system.service;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.tjpd.platform.core.BaseDao;
import com.tjpd.platform.core.BaseService;
import com.tjpd.platform.system.dao.UserRoleDao;
import com.tjpd.platform.system.domain.Role;
import com.tjpd.platform.system.domain.User;
import com.tjpd.platform.system.domain.UserRole;

@Service
public class UserRoleService extends BaseService<UserRole> {
    @Autowired
    private UserRoleDao userRoleDao;

    @Override
    public BaseDao<UserRole> getDao() {
        return userRoleDao;
    }

    public List<UserRole> getRoleByUser(String userId) {
        return userRoleDao.getByUser(userId);
    }

    public List<UserRole> getByRole(Role role) {
        return userRoleDao.getByRole(role);
    }

    public int deleteUserRoleByUser(User user) {
        return userRoleDao.deleteUserRoleByUser(user);
    }

    public List<String> getRoleCode(String userId) {
        return userRoleDao.getRoleCode(userId);
    }

}

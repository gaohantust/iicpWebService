package com.tjpd.platform.system.service;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.tjpd.platform.core.BaseDao;
import com.tjpd.platform.core.BaseService;
import com.tjpd.platform.system.dao.UserAuthorityDao;
import com.tjpd.platform.system.domain.Authority;
import com.tjpd.platform.system.domain.Role;
import com.tjpd.platform.system.domain.RoleAuthority;
import com.tjpd.platform.system.domain.User;
import com.tjpd.platform.system.domain.UserAuthority;
import com.tjpd.platform.system.domain.UserRole;

@Service
public class UserAuthorityService extends BaseService<UserAuthority> {
    @Autowired
    private UserAuthorityDao userAuthorityDao;
    @Autowired
    private RoleAuthorityService roleAuthorityService;
    @Autowired
    private UserRoleService userRoleService;

    @Override
    public BaseDao<UserAuthority> getDao() {
        return userAuthorityDao;
    }

    public void refreshByUser(User user) {
        userAuthorityDao.deleteRoleAuthByUser(user);
        List<UserRole> roles = userRoleService.getRoleByUser(user.getId());
        Role role;
        UserAuthority ua;
        for (UserRole ur : roles) {
            role = ur.getRole();
            List<RoleAuthority> auths = roleAuthorityService.findByRole(role);
            for (RoleAuthority ra : auths) {
                ua = new UserAuthority();
                ua.setFrom_role_id(role.getId());
                ua.setFrom_type("role");
                ua.setUser(user);
                ua.setAuthority(ra.getAuthority());
                create(ua);
            }
        }
    }

    public void refreshByRole(Role role) {
        userAuthorityDao.deleteByRoleId(role.getId());
        List<UserRole> roles = userRoleService.getByRole(role);
        List<RoleAuthority> auths = roleAuthorityService.findByRole(role);
        UserAuthority ua;
        User user;
        for (UserRole ur : roles) {
            user = ur.getUser();
            for (RoleAuthority ra : auths) {
                ua = new UserAuthority();
                ua.setFrom_role_id(role.getId());
                ua.setFrom_type("role");
                ua.setUser(user);
                ua.setAuthority(ra.getAuthority());
                create(ua);
            }
        }
    }

    public List<Authority> getAuthsByUser(User user) {
        return userAuthorityDao.getAuthsByUser(user);
    }
}

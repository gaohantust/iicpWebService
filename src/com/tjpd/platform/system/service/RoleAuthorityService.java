package com.tjpd.platform.system.service;

import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.tjpd.platform.core.BaseDao;
import com.tjpd.platform.core.BaseService;
import com.tjpd.platform.system.dao.RoleAuthorityDao;
import com.tjpd.platform.system.domain.Role;
import com.tjpd.platform.system.domain.RoleAuthority;

@Service
public class RoleAuthorityService extends BaseService<RoleAuthority> {
    @Autowired
    private RoleAuthorityDao roleAuthorityDao;

    @Override
    public BaseDao<RoleAuthority> getDao() {
        return roleAuthorityDao;
    }

    public List<Map<String, Object>> findByRoleMap(String roleId) {
        return roleAuthorityDao.findByRoleMap(roleId);
    }

    public List<RoleAuthority> findByRole(Role role) {
        return roleAuthorityDao.findByRole(role);
    }

    @Transactional(propagation = Propagation.REQUIRED)
    public void savaRoleAuth(List<RoleAuthority> list, Role role) {
        roleAuthorityDao.deleteRoleAuthorithByRole(role);
        for (RoleAuthority ra : list) {
            roleAuthorityDao.create(ra);
        }
        flush();
    }

}

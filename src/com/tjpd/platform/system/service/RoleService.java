package com.tjpd.platform.system.service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.tjpd.platform.core.ArchiveEntity;
import com.tjpd.platform.core.BaseDao;
import com.tjpd.platform.core.BaseService;
import com.tjpd.platform.exception.BusinessException;
import com.tjpd.platform.system.dao.RoleDao;
import com.tjpd.platform.system.domain.Role;
import com.tjpd.platform.system.domain.User;
import com.tjpd.platform.system.domain.UserRole;

@Service
public class RoleService extends BaseService<Role> {
    @Autowired
    private UserRoleService userRoleService;
    @Autowired
    private UserAuthorityService userAuthorityService;
    @Autowired
    private RoleDao roleDao;

    @Override
    public BaseDao<Role> getDao() {
        return roleDao;
    }

    @Override
    protected void validateCode(ArchiveEntity entity) {
        ArchiveEntity other = null;
        if (entity.isNew()) {
            other = findByCode(entity.getCode());
        } else {
            other = findByCode(entity.getCode(), entity.getId());
        }
        if (other != null) {
            throw new BusinessException("code", "角色编码重复，请重新填写！");
        }
    }

    @Override
    protected void validateName(ArchiveEntity entity) {
        ArchiveEntity other = null;
        if (entity.isNew()) {
            other = findByField("name", entity.getName());
        } else {
            other = findByField("name", entity.getName(), entity.getId());
        }
        if (other != null) {
            throw new BusinessException("code", "角色名称重复，请重新填写！");
        }
    }

    @Transactional(propagation = Propagation.SUPPORTS)
    public Map<String, Object> getUserRoleInfo(String userId) {
        Map<String, Object> map = new HashMap<String, Object>();
        List<UserRole> list = userRoleService.getRoleByUser(userId);
        List<String> rids = new ArrayList<String>();
        for (UserRole ur : list)
            rids.add(ur.getRole().getId());
        map.put("roles", roleDao.findRoleList());
        map.put("userRole", rids);
        return map;
    }

    public void saveUserRole(String userId, String[] roles) {
        User user = new User();
        user.setId(userId);
        userRoleService.deleteUserRoleByUser(user);
        Role r;
        UserRole ur;
        for (String rid : roles) {
            r = new Role();
            r.setId(rid);
            ur = new UserRole();
            ur.setRole(r);
            ur.setUser(user);
            userRoleService.create(ur);
        }
        flush();
        userAuthorityService.refreshByUser(user);
    }

    @Override
    public void save(Role entity) {
        super.save(entity);
        super.flush();
    }

    @Override
    public void delete(String id) {
        super.delete(id);
    }

    /**
     * 获取角色是否进行菜单权限分配
     *
     * @param roleid
     * @return
     * @author hexj
     * @date 2019年11月6日
     */
    public String getRoleAuthority(String roleid) {
        return roleDao.getRoleAuthority(roleid);
    }

    /**
     * 获取角色是否有用户使用
     *
     * @param roleid
     * @return
     * @author hexj
     * @date 2019年11月6日
     */
    public String getUserRole(String roleid) {
        return roleDao.getUserRole(roleid);
    }

    @Transactional(propagation = Propagation.SUPPORTS)
    public List<Role> getRoleList(String userId) {
        List<Role> rolelist = new ArrayList<>();
        List<UserRole> list = userRoleService.getRoleByUser(userId);
        for (UserRole ur : list)
            rolelist.add(ur.getRole());
        return rolelist;
    }
}

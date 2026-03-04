package com.tjpd.platform.system.dao;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Repository;

import com.tjpd.platform.core.BaseDao;
import com.tjpd.platform.system.domain.Role;
import com.tjpd.platform.system.domain.User;
import com.tjpd.platform.system.domain.UserRole;

@Repository
public class UserRoleDao extends BaseDao<UserRole> {
    public List<UserRole> getByUser(String userId) {
        String jpql = "SELECT ur FROM UserRole ur where ur.user=:user";
        Map<String, Object> paraMap = new HashMap<String, Object>();
        User user = new User();
        user.setId(userId);
        paraMap.put("user", user);
        return super.findAll(jpql, paraMap);
    }

    public int deleteUserRoleByUser(User user) {
        String jpql = "delete from UserRole ra where ra.user=:user ";
        Map<String, Object> map = new HashMap<String, Object>();
        map.put("user", user);
        return batchDelete(jpql, map);
    }

    public List<String> getRoleCode(String userId) {
        List<String> ret = new ArrayList<String>();
        String sql = "SELECT b.CODE FROM pl_userrole a LEFT JOIN pl_role b ON a.role = b.id WHERE a.pl_user = '" + userId + "'";
        List<Map<String, Object>> list = this.findBySql(sql);
        for (Map<String, Object> map : list) {
            String code = map.get("code").toString();
            ret.add(code);
        }
        return ret;
    }

    public List<UserRole> getByRole(Role role) {
        String jpql = "SELECT ur FROM UserRole ur where ur.role=:role";
        Map<String, Object> paraMap = new HashMap<String, Object>();
        paraMap.put("role", role);
        return super.findAll(jpql, paraMap);
    }
}

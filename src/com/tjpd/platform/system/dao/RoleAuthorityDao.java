package com.tjpd.platform.system.dao;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Repository;

import com.tjpd.platform.core.BaseDao;
import com.tjpd.platform.system.domain.Role;
import com.tjpd.platform.system.domain.RoleAuthority;

@Repository
public class RoleAuthorityDao extends BaseDao<RoleAuthority> {

    public List<Map<String, Object>> findByRoleMap(String roleId) {
        String sql = "select id,authority,role from pl_roleAuthority where role=:role";
        Map<String, Object> param = new HashMap<String, Object>();
        param.put("role", roleId);
        return super.findBySql(sql, param);
    }

    public List<RoleAuthority> findByRole(Role role) {
        String jpql = "from RoleAuthority r where r.role=:role";
        Map<String, Object> param = new HashMap<String, Object>();
        param.put("role", role);
        return super.findAll(jpql, param);
    }

    public int deleteRoleAuthorithByRole(Role role) {
        String jpql = "delete from RoleAuthority ra where ra.role=:role ";
        Map<String, Object> map = new HashMap<String, Object>();
        map.put("role", role);
        return batchDelete(jpql, map);
    }

}

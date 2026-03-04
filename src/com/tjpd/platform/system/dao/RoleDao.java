package com.tjpd.platform.system.dao;

import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Repository;

import com.tjpd.platform.core.BaseDao;
import com.tjpd.platform.page.Page;
import com.tjpd.platform.page.QueryCondition;
import com.tjpd.platform.system.domain.Role;

@Repository
public class RoleDao extends BaseDao<Role> {
    @Override
    public Page<Map<String, Object>> findPage(QueryCondition condition) {
        String sql = "select id,code,name from pl_role order by entity_createdate";
        condition.setSQL(sql);
        return super.findPage(condition);
    }

    /**
     * @param
     * @return List<Map < String, Object>>
     * @throws
     * @Title: findRoleList
     * @Description:查询所有
     * @author CST-TONGLZ
     */
    public List<Map<String, Object>> findRoleList() {
        String sql = "SELECT code,name,id FROM pl_role order by entity_createdate";
        return super.findBySql(sql);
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
        String sql = "select count(*) cou from pl_roleauthority where role='" + roleid + "'";
        return super.findBySql(sql, null).get(0).get("cou") + "";
    }

    /**
     * 获取角色是否有用户使用
     *
     * @param roleid
     * @return
     * @author hexj
     * @date 2019年12月5日
     */
    public String getUserRole(String roleid) {
        String sql = "select count(*) cou from pl_userRole  where role='" + roleid + "'";
        return super.findBySql(sql, null).get(0).get("cou") + "";
    }
}

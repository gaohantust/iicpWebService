package com.tjpd.platform.system.dao;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Repository;

import com.tjpd.platform.core.BaseDao;
import com.tjpd.platform.page.QueryCondition;
import com.tjpd.platform.system.domain.Authority;

@Repository
public class AuthorityDao extends BaseDao<Authority> {
    public List<Map<String, Object>> load() {
        QueryCondition condition = new QueryCondition();
        String sql = "select id,code,name,parent,levels,type,route,icon,sort_no from pl_authority order by sort_no ";
        condition.setSQL(sql);
        condition.setPageSize(-1);
        condition.addDicReplace("auth_type", "type", "typeStr");
        List<Map<String, Object>> list = super.findPage(condition).getData();
        List<Map<String, Object>> retList = new ArrayList<Map<String, Object>>();
        for (Map<String, Object> row : list) {
            Object parent = row.get("parent");
            if (parent == null || "".equals(parent)) {
                retList.add(row);
                _addNext(list, row, retList);
            }
        }
        return retList;
    }

    private void _addNext(List<Map<String, Object>> list, Map<String, Object> row, List<Map<String, Object>> retList) {
        String id = row.get("id").toString();
        for (Map<String, Object> temp : list) {
            Object parent = temp.get("parent");
            if (id.equals(parent)) {
                retList.add(temp);
                _addNext(list, temp, retList);
            }
        }
    }

    public List<Map<String, Object>> findNext(String id) {
        StringBuffer sql = new StringBuffer("select id,code,name,parent from pl_authority ");
        Map<String, Object> para = new HashMap<String, Object>();
        if (id == null) {
            sql.append(" where parent is null");
        } else {
            sql.append(" where parent=:id ");
            para.put("id", id);
        }
        sql.append(" order by sort_no");
        return super.findBySql(sql.toString(), para);

    }

    /**
     * 获取删除菜单是否有子菜单
     *
     * @param menuid
     * @return
     * @author hexj
     * @date 2019年10月14日
     */
    public String getSubmenu(String menuid) {
        String sql = "select count(*) cou from pl_authority where parent='" + menuid + "'";
        return super.findBySql(sql, null).get(0).get("cou") + "";
    }

    /**
     * @param @param  userId
     * @param @return
     * @return List<Map < String, Object>>
     * @throws
     * @Title: loadAuthMenu
     * @Description: TODO 根据用户获取拥有权限的菜单
     * @author LZ.T
     */
    public List<Map<String, Object>> loadAuthMenu(String userId) {
        String sql = "select a.id,a.code,a.name,a.parent,a.levels,a.type,a.route,a.icon,a.sort_no from pl_authority a , (select distinct code from pl_authority a ,pl_userauthority u where a.type<>3 and a.id=u.authority and u.pl_user=:userId)b where a.code=b.code order by a.sort_no";
        Map<String, Object> param = new HashMap<String, Object>();
        param.put("userId", userId);
        return super.findBySql(sql, param);
    }
}

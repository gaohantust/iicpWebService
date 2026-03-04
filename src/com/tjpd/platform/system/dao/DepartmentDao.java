package com.tjpd.platform.system.dao;

import com.tjpd.platform.core.BaseDao;
import com.tjpd.platform.system.domain.Department;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Repository
public class DepartmentDao extends BaseDao<Department> {
    //key:标记1 value:通道1.设备1.标记1
    public static Map<String, String> idPMap = new HashMap<>();
    //key:通道1.设备1.标记1 value:对相的值
    public static Map<String, String> kvMap = new HashMap<>();
    //key:通道1.设备1.标记1 value:标记1
    public static Map<String, String> nameMap = new HashMap<>();

    public List<Map<String, Object>> load() {
        String sql = "select a.id,a.code,a.name,a.parent,a.icon,a.levels from pl_department a LEFT JOIN  pl_department b on (a.parent=b.id) order by CAST(ifnull(b.sort_no,a.sort_no) as char(10))+CAST(a.sort_no as char(10))";
        List<Map<String, Object>> list = super.findBySql(sql);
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
        StringBuffer sql = new StringBuffer("select id,code,name,parent from pl_department ");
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

    public int getMaxSortNo() {
        String sql = "select ifnull(MAX(sort_no),0)+1 from pl_department";
        Object result = super.findSingleResultBySql(sql);
        if (result instanceof BigDecimal)
            return ((BigDecimal) result).intValue();
        if (result instanceof BigInteger)
            return ((BigInteger) result).intValue();
        return (Integer) result;
    }

    /**
     * 获取部门下是否有子部门
     *
     * @param depeid
     * @return
     * @author hexj
     * @date 2019年11月5日
     */
    public String getSubDept(String depeid) {
        String sql = "select count(*) cou from pl_department where parent='" + depeid + "'";
        return super.findBySql(sql, null).get(0).get("cou") + "";
    }

    public String getCode(String name) {
        String sql = "select code  from pl_department where name='" + name + "'";
        List<Map<String, Object>> list = this.findBySql(sql, null);
        if (list != null && list.size() > 0) {
            return list.get(0).get("code").toString();
        }
        return "";
    }

    public Map<String, Object> getCodes(List<String> names) {
        Map<String, Object> ret = new HashMap<String, Object>();
        String sql = "select  ";
        String name = "";
        int i = 0;
        for (String key : names) {
            if (i == names.size() - 1) {
                sql += "(select code from pl_department where name = '" + key + "') as " + key.split("-")[2] + " ";
            } else {
                sql += "(select code from pl_department where name = '" + key + "') as " + key.split("-")[2] + ", ";
            }
            i++;
        }

        List<Map<String, Object>> list = this.findBySql(sql, null);
        if (list != null && list.size() > 0) {
            for (Map<String, Object> temp : list) {
                ret.putAll(temp);
            }
        }
        return ret;
    }


    public List<String> getMonitoringObject(int level) {
        List<String> retList = new ArrayList<>();
        String sql = "select a.id,a.code,a.name,a.parent,a.icon,a.levels from pl_department a LEFT JOIN  pl_department b on (a.parent=b.id) order by CAST(ifnull(b.sort_no,a.sort_no) as char(10))+CAST(a.sort_no as char(10))";
        List<Map<String, Object>> list = super.findBySql(sql);
        Map<String, Object> idNameMap = new HashMap<>();
        for (Map<String, Object> map : list) {
            String id = map.get("id").toString();
            //全部的标记值
            String name = map.get("name").toString();
            //标记值
            String tempName = map.get("name").toString();
//            String code = map.get("code").toString();
            String code = map.get("code")+"";
            int levels = Integer.parseInt(map.get("levels").toString());
            if (!idNameMap.containsKey(id)) {
                Object parent = map.get("parent");
                if (parent != null && !"".equals(parent)) {
                    String idName = idNameMap.get(parent.toString()).toString();
                    name = idName + "." + name;
                    if (levels == level) {
                        retList.add(name);
                        idPMap.put(tempName, name);
                        nameMap.put(name, tempName);
                        kvMap.put(name, code);
                    }
                }
                idNameMap.put(id, name);
            }
        }

        return retList;
    }
}

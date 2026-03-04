package com.tjpd.setting.param.system.dao;

import com.tjpd.platform.core.BaseDao;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.setting.param.system.domain.Params;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * @ClassName ParamsDao
 * @Description 参数Dao层
 * @date 2021/4/14 10:24
 * @Version 1.0
 */
@Repository
public class ParamsDao extends BaseDao<Params> {
    /**
     * 获取图纸解析参数列表
     *
     * @return List<Params>
     */
    public List<Params> getParams(String group) {
        String sql = " from Params where group = '";
        sql = sql + group + "' order by (case when display_control = 6 then 10090090 else id end) asc,id asc ";
        return findAll(sql, null);
    }

    public Params getParams(String group, String key) {
        String sql = " from Params where group = '" + group + "' and paramKey = ' " + key + "'";
        return find(sql);
    }

    /*
     * 保存码盘策略优先级
     * */
    public void palletStrategyPriority(List<String> obj) {

        String sql = "select `code` from pl_dictionary where parent in (select id from pl_dictionary where `code` = 'pallet_strategy')";
        List<Map<String, Object>> bySql = findBySql(sql, null);
        List<String> codeList= new ArrayList<>();
        for (Map<String, Object> map : bySql) {
            codeList.add(StringUtils.getStringValue(map.get("code")));
        }
        //先将排序全部置为3
        sql = "update `pl_dictionary` set sort_no = 3 where parent in " +
                "(select id from  (select id from pl_dictionary where `code` = 'pallet_strategy') as sid)";
        execteSql(sql, null);

        //将前端传来的选中的分拣策略保存到sortList中
        List<String> palletList = new ArrayList<>();
        for (String s : obj) {
            if (codeList.contains(s)) {
                palletList.add(s);
            }
        }

        for (int i = 0; i < palletList.size(); i++) {
            //然后根据前端传来的code值为sort_no重新赋值
            sql = "update `pl_dictionary` set sort_no = "+i+" where parent in " +
                    "(select id from  (select id from pl_dictionary where `code` = 'pallet_strategy') as sid) " +
                    "and `code` = '"+palletList.get(i)+"'";
            execteSql(sql, null);
        }

    }

    /*
    * 保存分拣策略优先级
    * */
    public void sortDisorderingGrab(List<String> obj) {
        String sql = "select `code` from pl_dictionary where parent in (select id from pl_dictionary where `code` = 'sort_disordering_grab')";
        List<Map<String, Object>> bySql = findBySql(sql, null);
        List<String> codeList= new ArrayList<>();
        for (Map<String, Object> map : bySql) {
            codeList.add(StringUtils.getStringValue(map.get("code")));
        }
        //先将排序全部置为4
        sql = "update `pl_dictionary` set sort_no = 4 where parent in " +
                "(select id from (select id from pl_dictionary where `code` = 'sort_disordering_grab') as sid)" ;
        execteSql(sql, null);

        //将前端传来的选中的分拣策略保存到sortList中
        List<String> sortList = new ArrayList<>();
        for (String s : obj) {
            if (codeList.contains(s)) {
                sortList.add(s);
            }
        }
        //然后根据前端传来的code值为sort_no重新赋值
        for (int i = 0; i < sortList.size(); i++) {
            sql = "update `pl_dictionary` set sort_no =" + i + " where parent in " +
                    " (select id from (select id from pl_dictionary where `code` = 'sort_disordering_grab') as sid) " +
                    " and `code` = '" + sortList.get(i) + "'";
            execteSql(sql, null);
        }
    }
}
    
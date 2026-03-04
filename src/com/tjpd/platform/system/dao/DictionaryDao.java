package com.tjpd.platform.system.dao;

import com.tjpd.platform.core.BaseDao;
import com.tjpd.platform.page.Page;
import com.tjpd.platform.page.QueryCondition;
import com.tjpd.platform.system.domain.Dictionary;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Component
public class DictionaryDao extends BaseDao<Dictionary> {
    @Override
    public Page<Map<String, Object>> findPage(QueryCondition condition) {
        String sql = "select id,code,name from pl_dictionary where parent is null order by sort_no";
        condition.setSQL(sql);
        return super.findPage(condition);
    }

    public List<Map<String, Object>> findNext(String id) {
        StringBuffer sql = new StringBuffer("select id,code,name,parent,dic_describe,valid from pl_dictionary ");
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
     * 根据code与parent获取字典数据
     * @return
     */
    public List<Map<String, Object>> findDicByCodeAndParent(String code, String parent){
        StringBuffer sb =new StringBuffer();
        sb.append("select dic_describe from pl_dictionary where code = '");
        sb.append(code);
        sb.append("' and parent = '");
        sb.append(parent);
        sb.append("'");
        return findBySql(sb.toString(),null);
    }

    @Override
    public List<Dictionary> findAll() {
        String jpql = "from Dictionary order by sort_no";
        return findAll(jpql);
    }

    /**
     * 获取删除数据字典是否有子信息
     *
     * @param dicid
     * @return
     * @author hexj
     * @date 2019年10月14日
     */
    public String getSubDic(String dicid) {
        String sql = "select count(*) cou from pl_dictionary where parent='" + dicid + "'";
        return super.findBySql(sql, null).get(0).get("cou") + "";
    }

    /**
     * 根据夫编码和子表code获取数据字典内容
     * @param code
     * @param parent
     * @return
     */
    public List<Map<String, Object>> findDicSub(String code, String parent){
        String sql = "select * from pl_dictionary where `code`='"+code+"' and parent in(select id from pl_dictionary where `code`='"+parent+"')";
        return findBySql(sql,null);
    }

    public List<Map<String, Object>> replace(String code, String parent){
        String sql = "select * from pl_dictionary where `code`='"+parent+"' and parent in(select id from pl_dictionary where `code`='"+code+"')";
        return findBySql(sql,null);
    }
}

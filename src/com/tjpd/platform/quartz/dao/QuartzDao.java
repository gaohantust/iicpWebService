package com.tjpd.platform.quartz.dao;

import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Repository;

import com.tjpd.platform.core.BaseDao;
import com.tjpd.platform.page.Page;
import com.tjpd.platform.page.QueryCondition;
import com.tjpd.platform.quartz.domain.Quartz;

@Repository
public class QuartzDao extends BaseDao<Quartz> {
    @Override
    public Page<Map<String, Object>> findPage(QueryCondition condition) {
        String sql = "select id,code,name,freq,target,valid,type from pl_quartz where 1=1 order by name";
        condition.setSQL(sql);
        return super.findPage(condition);
    }


    public Page<Map<String, Object>> findPageExtend(QueryCondition condition) {
        String sql = "select id,code,name,freq,target,valid from pl_quartz where type ='1' ";
        condition.setSQL(sql);
        return super.findPage(condition);
    }

    public List<Quartz> findUsedQuartz() {
        String jpql = "from Quartz where valid=true";
        return findAll(jpql);
    }

}

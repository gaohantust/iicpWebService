package com.tjpd.pulish.polisher.dao;

import com.tjpd.platform.core.BaseDao;
import com.tjpd.platform.page.Page;
import com.tjpd.platform.page.QueryCondition;
import com.tjpd.pulish.polisher.domain.Polisher;
import org.springframework.stereotype.Repository;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Repository
public class PolisherDao  extends BaseDao<Polisher> {

    @Override
    public Page<Map<String, Object>> findPage(QueryCondition condition) {
        String sql = "select * from polishers where status !=-1 order by polisher_type,polisher_name";
        condition.addDicReplace("polisher_type", "polisher_type", "polisher_type_str");//磨具类型
        condition.setSQL(sql);
        return super.findPage(condition);
    }

    public List<Polisher> getByTypeAndStatus(Integer polisherType, Integer polisherStatus){
        Map<String, Object> param = new HashMap<String, Object>();
        String jpql = "FROM Polisher WHERE 1=1";
        if(polisherType != null){
            jpql += " AND polisher_type=:polisher_type";
            param.put("polisher_type",polisherType);
        }
        if(polisherStatus != null){
            jpql += " AND status=:status";
            param.put("status",polisherStatus);
        }
        jpql += " order by polisher_no asc";
        return findAll(jpql,param);
    }
}

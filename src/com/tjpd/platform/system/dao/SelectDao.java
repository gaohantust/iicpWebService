package com.tjpd.platform.system.dao;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.persistence.Query;

import org.hibernate.SQLQuery;
import org.springframework.stereotype.Component;

import com.tjpd.platform.core.ArchiveEntity;
import com.tjpd.platform.core.BaseDao;
import com.tjpd.platform.page.Filter;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.platform.util.system.QueryConditionTransformTuple;

@Component
public class SelectDao extends BaseDao<ArchiveEntity> {

    @SuppressWarnings("unchecked")
    public List<Map<String, Object>> query(String query, String table,
                                           List<Filter> filters, String orderby) {
        StringBuffer buffer = new StringBuffer("select id,code,name from ");
        buffer.append(table);
        buffer.append(" where 1=1 ");
        Map<String, Object> map = new HashMap<String, Object>();
        for (Filter f : filters) {
            buffer.append(f.getExpression(map));
        }
        if (StringUtils.isNotEmpty(query)) {
            query = query.toLowerCase();
            buffer.append(" and ");
            buffer.append(" lower((code+name)) like :codeName");
            map.put("codeName", "%" + query + "%");
        }
        if (orderby != null)
            buffer.append(" ").append(orderby).append(" ");
        Query emQuery = em.createNativeQuery(buffer.toString());
        for (String key : map.keySet())
            emQuery.setParameter(key, map.get(key));
        emQuery.unwrap(SQLQuery.class).setResultTransformer(QueryConditionTransformTuple.INSTANCE);
        emQuery.setFirstResult(0).setMaxResults(30);
        return emQuery.getResultList();
    }
}

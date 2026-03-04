package com.tjpd.matching.structureparts.dao;

import com.tjpd.matching.structureparts.domain.StructureParts;
import com.tjpd.platform.core.BaseDao;
import com.tjpd.platform.page.Filter;
import com.tjpd.platform.page.Page;
import com.tjpd.platform.page.QueryCondition;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Map;

/**
 * @author maohaiyang
 * @date 2023/10/23
 */
@Repository
public class StructurePartsDao extends BaseDao<StructureParts> {

    public String queryStructureParts(QueryCondition queryCondition) {
        List<Filter> filters = queryCondition.getFilters();
        String sql = "select * from  structure_parts";
        sql += "order by structure_model asc";
        queryCondition.setSQL(sql);
        queryCondition.addDicReplace("casing_drawing_form", "casing_form", "casingForm");
        Page<Map<String, Object>> page = super.findPage(queryCondition);
        return page.toJson();
    }
}

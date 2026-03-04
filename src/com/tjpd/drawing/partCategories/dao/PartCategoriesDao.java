package com.tjpd.drawing.partCategories.dao;

import com.tjpd.drawing.partCategories.domain.PartCategories;
import com.tjpd.platform.core.BaseDao;
import com.tjpd.platform.page.Page;
import com.tjpd.platform.page.QueryCondition;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Map;

@Repository
public class PartCategoriesDao extends BaseDao<PartCategories> {

    @Override
    public Page<Map<String, Object>> findPage(QueryCondition condition) {
        String sql = "select * from part_categories";
        condition.setSQL(sql);
        condition.addDicReplace("mirror_type", "mirror_type", "mirror_type_name");
        condition.addDicReplace("grab_position", "grab_x_position", "grab_x_position_name");
        condition.addDicReplace("grab_position", "grab_y_position", "grab_y_position_name");
        condition.addDicReplace("standard_status", "status", "status_str");
        return super.findPage(condition);
    }

    public List<PartCategories> getMirrorType(){
        String sql = "from PartCategories where status = 1";
        return findAll(sql);
    }
}

package com.tjpd.setting.partSizeType.dao;

import com.tjpd.platform.core.BaseDao;
import com.tjpd.platform.page.Filter;
import com.tjpd.platform.page.Page;
import com.tjpd.platform.page.QueryCondition;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.setting.partSizeType.domain.PartSizeType;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Repository
public class PartSizeTypeDao extends BaseDao<PartSizeType> {
    @Override
    public Page<Map<String, Object>> findPage(QueryCondition condition) {
        String sql = "select * from part_size_types order by status desc,sort_number ASC ,size_type_no";
        //默认查询已启用的工件尺寸类型
        if (condition.getFilters().isEmpty()) {
            List<Filter> filters = new ArrayList<>();
            Filter filter = new Filter("status", Filter.Operator.eq, "1");
            filters.add(filter);
            condition.setFilters(filters);
        }
        condition.addDicReplace("coding_form", "coding_form", "coding_form");//解析状态
        condition.setSQL(sql);
        return super.findPage(condition);
    }

    public List<PartSizeType> selectPartSizeTypeByStatus(int status) {
        Map<String, Object> paramMap = new HashMap<String, Object>();
        paramMap.put("status", status);
        String hql = "from PartSizeType where status=:status order by sortNumber asc";
        return findAll(hql, paramMap);
    }

    /**
     * 获取去重后的工件尺寸类型
     * @param status
     * @return
     */
    public List<Map<String,Object>> getPartSizeType(int status){
        String sql = " SELECT DISTINCT\n" +
                "\tsize_type_no,size_type_name\n" +
                "FROM\n" +
                "PART_SIZE_TYPES  WHERE 1 = 1 and status="+status +" ORDER BY sort_number";
        return findBySql(sql);
    }

    public int findByPartSizeTypeNo(Integer size_type_no) {
        String sql = "select id from part_size_types where size_type_no = " + size_type_no + " and status = 1";
        List<Map<String, Object>> bySql = findBySql(sql, null);
        return bySql.size();
    }

    public List<Map<String, Object>> findByPartSizeTypeNos(String size_type_nos) {
        String sql = "select DISTINCT size_type_name from part_size_types where size_type_no in(" + size_type_nos + ") and status = 1";
        return findBySql(sql, null);
    }

    public List<PartSizeType> getByPartSizeTypeNos(String size_type_nos) {
        String sql = "  from PartSizeType where sizeTypeNo in(" + size_type_nos + ") and status = 1";
        return findAll(sql);
    }

    public PartSizeType findBySizetTypeNoAndStatus(int sizeTypeNo, int status) {
        Map<String, Object> paramMap = new HashMap<String, Object>();
        paramMap.put("status", status);
        paramMap.put("sizeTypeNo", sizeTypeNo);
        String hql = "from PartSizeType where status=:status and sizeTypeNo =:sizeTypeNo  order by sortNumber asc";
        return find(hql, paramMap);
    }
}

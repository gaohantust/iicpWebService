package com.tjpd.drawing.standardParts.dao;

import com.tjpd.drawing.standardParts.domain.StandardParts;
import com.tjpd.platform.core.BaseDao;
import com.tjpd.platform.page.Filter;
import com.tjpd.platform.page.Page;
import com.tjpd.platform.page.QueryCondition;
import com.tjpd.platform.util.StringUtils;
import org.springframework.stereotype.Repository;

import java.util.Iterator;
import java.util.List;
import java.util.Map;

@Repository
public class StandardPartsDao extends BaseDao<StandardParts> {
    @Override
    public Page<Map<String, Object>> findPage(QueryCondition condition) {
        List<Filter> filters = condition.getFilters();
        String casing_id = null;
        String configured_sucker = null;
        String partModelStr = null;
        if (filters.size() != 0) {
            Iterator<Filter> iterator = filters.iterator();
            while (iterator.hasNext()) {
                Filter filter = iterator.next();
                String property = filter.getProperty();
                Object value = filter.getValue();

                if ("part_model".equals(property) && value != null) {
                    String valueStr = value.toString();
                    if (valueStr.indexOf(",") >= 0 || valueStr.indexOf("，") >= 0) {
                        partModelStr = StringUtils.getModelStr(valueStr, true);
                        iterator.remove();
                    } else {
                        filter.setProperty("m.part_model");
                    }
                }
                if ("size_type_no".equals(property)) {
                    filter.setProperty("m.size_type_no");
                }
                if ("status".equals(property)) {
                    filter.setProperty("m.status");
                }
                if ("sucker_status".equals(property)) {
                    filter.setProperty("m.sucker_status");
                }
                if ("feature_status".equals(property)) {
                    filter.setProperty("m.feature_status");
                }
                if ("coding_status".equals(property)) {
                    filter.setProperty("m.coding_status");
                }
                if ("configured_sucker".equals(property)) {
                    configured_sucker = StringUtils.getStringValue(value);
                    iterator.remove();
                }
                if ("casing_id".equals(property)) {
                    casing_id = StringUtils.getStringValue(value);
                    iterator.remove();
                }
            }
        }

        String sql = "SELECT * FROM (SELECT" +
                " DISTINCT sp.id," +
                " sp.entity_createdate,sp.rotation_angle," +
                " sp.part_model," +
                " ifnull ( spa.configured_sucker, 0 ) AS configured_sucker," +
                " sp.part_thickness," +
                " sp.part_weight," +
                " sp.size_type_no," +
                " COALESCE(pst.size_type_name, '未配置') AS size_type_name,  " +
                " sp.`status`," +
                " sp.sucker_status," +
                " sp.feature_status," +
                " sp.start_time," +
                " sp.end_time," +
                " sp.issue_time," +
                " sps.id as standard_part_sucker_id," +
                " COALESCE(spa.noneed_sorting, 0) AS noneed_sorting," +
                " sp.coding_status" +
//                " pss.sucker_type" +
                " FROM" +
                " standard_parts sp" +
                " LEFT JOIN part_size_types pst ON sp.size_type_no = pst.size_type_no" +
                " LEFT JOIN casing_parts cp ON cp.part_model = sp.part_model" +
                " LEFT JOIN casings c ON cp.casing_id = c.id" +
                " LEFT JOIN part_size_sucker pss ON sp.size_type_no = pss.size_type_no" +
                " LEFT JOIN standard_part_sucker sps ON sp.id = sps.standard_part_id" +
                " left JOIN standard_part_attributes spa ON sp.id = spa.id where 1=1";
        if (StringUtils.isNotEmpty(casing_id)) {
            sql += " and cp.casing_id = '" + casing_id + "' ";
        }
        if (StringUtils.isNotEmpty(configured_sucker)) {
            sql += " and ifnull ( spa.configured_sucker, 0 ) = " + configured_sucker;
        }
        sql += "  ) m where 1=1 ";

        if (StringUtils.isNotEmpty(partModelStr)) {
            sql += " and m.part_model in (" + partModelStr + ")";
        }

        sql += " GROUP BY m.id ORDER BY m.entity_createdate DESC";

        condition.setSQL(sql);
        condition.addDicReplace("part_status", "status");
        condition.addDicReplace("part_sucker_status", "sucker_status");
        condition.addDicReplace("part_feature_status", "feature_status");
        condition.addDicReplace("part_coding_status", "coding_status");
        Page<Map<String, Object>> page = super.findPage(condition);
        return page;
    }

    public boolean deleteByIds(List<String> standardPartIdList) {
        if (standardPartIdList != null && standardPartIdList.size() > 0) {
            String sql = "";
            if (standardPartIdList.size() == 1) {
                sql = "delete from standard_parts where id = '" + standardPartIdList.get(0) + "'";
            } else {
                String params = "";
                for (String s : standardPartIdList) {
                    params += "'" + s + "',";
                }
                if (params.endsWith(",")) {
                    params = params.substring(0, params.length() - 1);
                }
                sql = "delete from standard_parts where id in (" + params + ")";
            }
            int result = execteSql(sql, null);
            if (result > 0) {
                return true;
            } else {
                return false;
            }
        }
        return false;
    }

    public List<Map<String, Object>> selectStandardPartsInfo(String standardPartId) {
        String sql = "SELECT" +
                " sp.id," +
                " sp.part_model," +
                " sp.size_type_id," +
                " sp.size_type_id size_type_no," +
                " pst.size_type_name," +
                " sp.part_length," +
                " sp.part_width," +
                " sp.core_x_base_part," +
                " sp.core_y_base_part," +
                " sp.part_thickness," +
                " sp.part_weight " +
                " FROM" +
                " standard_parts sp" +
                " LEFT JOIN part_size_types pst ON sp.size_type_id = pst.id " +
                " WHERE" +
                " sp.id = '" + standardPartId + "' ";
        return findBySql(sql);
    }

    /**
     * @author maohaiyang
     * @date 2023/10/23
     */
    public List<Map<String, Object>> findByPartModel(String part_model) {
        String sql = "SELECT a.*  FROM " +
                "standard_parts a " +
                " LEFT JOIN standard_part_codings b " +
                " on a.part_model = b.standard_part_id" +
                "  where a.part_model= '" + part_model + "'";
        List<Map<String, Object>> bySql = findBySql(sql);
        return bySql;
    }

    public List<StandardParts> getByCasingId(String casingId) {
        String sql = "SELECT " +
                " sp.*  " +
                " FROM " +
                " standard_parts sp " +
                " LEFT JOIN casing_parts cp ON cp.part_model = sp.id  " +
                " WHERE " +
                " cp.casing_id = '" + casingId + "'  " +
                " GROUP BY sp.id";
        List<StandardParts> result = findBeanListBySql(StandardParts.class, sql);
        return result;
    }
}

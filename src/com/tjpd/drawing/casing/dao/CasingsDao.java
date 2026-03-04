package com.tjpd.drawing.casing.dao;

import com.tjpd.drawing.casing.domain.Casings;
import com.tjpd.platform.core.BaseDao;
import com.tjpd.platform.page.Filter;
import com.tjpd.platform.page.Page;
import com.tjpd.platform.page.QueryCondition;
import com.tjpd.platform.util.StringUtils;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Map;

@Repository
public class CasingsDao extends BaseDao<Casings> {
    @Override
    public Page<Map<String, Object>> findPage(QueryCondition condition) {
        List<Filter> filters = condition.getFilters();
        StringBuilder sql = new StringBuilder();
        //   String steel_size = String.format("%.2f",steel_length/1000)+"m*"+
        //                                String.format("%.2f",steel_width/1000)+"m*"+
        //                                steel_thickness+"mm";
        sql.append("SELECT c.id ,c.casing_model,c.issue_time,c.start_time,c.end_time,c.qty,c.steel_width,c.steel_length,c.steel_thickness," +
                "c.duration,c.`status`,c.feature_status,c.sucker_status,c.coding_status,c.parse_status," +
                "CONCAT(FORMAT(c.steel_length/1000,2),'m*',FORMAT(c.steel_width/1000,2),'m*',FORMAT(c.steel_thickness,2),'mm') steel_size FROM casings c WHERE 1 = 1 ");
//        sql.append("SELECT c.* FROM casings c WHERE 1 = 1 ");
        if (filters.size() != 0) {
            for (int i = 0; i < filters.size(); i++) {
                Filter filter = filters.get(i);
                String property = filter.getProperty();
                Object value = filter.getValue();
                if ("casing_model".equals(property) && value != null) {
                    String valueStr = value.toString();
                    if(valueStr.indexOf(",") >= 0 || valueStr.indexOf("，") >= 0 ){
                        String casingModelStr = StringUtils.getModelStr(valueStr,true);
                        sql.append(" AND c.casing_model IN (").append(casingModelStr).append(") ");
                        filters.remove(i);
                        i--;
                    }
                }
                if ("displayStatus".equals(property)) {
                    if ("1".equals(StringUtils.getStringValue(value))) {
                        //查询已解析
                        sql.append(" and c.`status` IN (1,2,3) ");

                    }
                    filters.remove(i);
                    i--;
                }
                if ("part_model".equals(property)) {
                    sql.append(" and c.id in (SELECT cp.casing_id FROM casing_parts  cp WHERE  cp.part_model = '").append(value).append("') ");
                    filters.remove(i);
                    i--;
                }
            }
        }
        sql.append(" and casing_model!='DUMMY' ORDER BY start_time DESC ");
        condition.setSQL(sql.toString());
        condition.addDicReplace("casing_status", "status", "status_str");
        condition.addDicReplace("parse_status", "parse_status", "parse_status_str");
        condition.addDicReplace("sucker_status", "sucker_status", "sucker_status_str");
        condition.addDicReplace("feature_status", "feature_status", "feature_status_str");
        condition.addDicReplace("coding_status", "coding_status", "coding_status_str");
        return super.findPage(condition);
    }

    public List<Map<String, Object>> getCasingNeedPrePartInfo(String casing_model, String task_no, String stationNoL1) {
        //获取套料图状态为2或3、 套料图工件状态为2，是否自动分拣工件为1，工件尺寸类型与端拾器关系表状态为1、工位表状态为1钢板工件列表。（磁吸配置状态也要是成功的）
        String sql = "SELECT DISTINCTROW" +
                " pss.coding_failed_demand,  " +
                " sp.coding_status as standard_parts_coding_status,  " +
                " tp.part_no as part_sn,  " +
                " tp.graph_code_content as graph_code_content1,  " +
                " tp.plain_code_content as plain_code_content1,  " +
                " cp.*, " +
                " tp.auto_sorting as autoSorting " +
//                " c.id as casing_id  " +
                "FROM " +
                " casings c  " +
                " INNER JOIN casing_parts cp ON cp.casing_id = c.id " +
                " INNER JOIN part_size_sucker pss ON cp.size_type_no = pss.size_type_no " +
                " INNER JOIN stations s ON pss.station_no = s.station_no " +
                " INNER JOIN standard_parts sp ON sp.part_model = cp.part_model " +
                " INNER JOIN task_parts tp ON tp.part_model = cp.part_model and tp.sort_number = cp.sort_number " +
                "WHERE " +
                "  (c.`status` =  2 OR c.`status` = 3 ) " +
                " AND c.auto_sorting = 1 " +
                " AND cp.`status` = 2  " +
                " AND cp.auto_sorting = 1 " +
                " AND pss.`status` = 1 " +
                " AND s.`status` = 1 " +
                " AND tp.task_id = '" + task_no + "' " +
                " AND  c.casing_model = '" + casing_model + "'";

         if (StringUtils.isNotEmpty(stationNoL1)) {
             sql += " and pss.station_no = '" + stationNoL1 + "'";
         }
        sql+=" GROUP BY sort_number ";
        return findBySql(sql, null);
    }
    /**
     * @author maohaiyang
     * @date 2023/10/23
     */
    public List<Map<String, Object>> findListByCasingModels(String casingModels) {
        String sql = "SELECT * FROM casings  WHERE casing_model IN (" + casingModels + ")";
        return findBySql(sql);
    }

    public List<Map<String, Object>> findSizeTypeNoByCasingModel(String casing_model) {
        String sql = "SELECT DISTINCT " +
                "casing_parts.size_type_no FROM casings " +
                "INNER JOIN casing_parts " +
                "ON casings.casing_model = casing_parts.casing_id " +
                "where casings.casing_model=" + "'" + casing_model + "'";
        return super.findBySql(sql);
    }

    public void updateQty(String casingId, int new_sort_number) {
        String sql = "update casings set qty="+new_sort_number+" where id = '"+casingId+"'";
        execteSql(sql,null);
    }
}

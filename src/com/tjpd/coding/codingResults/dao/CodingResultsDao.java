package com.tjpd.coding.codingResults.dao;

import com.tjpd.coding.codingResults.domain.CodingResults;
import com.tjpd.platform.core.BaseDao;
import com.tjpd.platform.page.Filter;
import com.tjpd.platform.page.Page;
import com.tjpd.platform.page.QueryCondition;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.setting.station.service.StationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Map;

@Repository
public class CodingResultsDao extends BaseDao<CodingResults> {

    @Autowired
    private StationService stationService;

    public Page<Map<String, Object>> getPartCodingList(QueryCondition condition,boolean needPage) {
        String sql = "select b.start_time,b.end_time,a.task_no,b.station_no,s.station_name,b.station_no2,b.station_no3,a.casing_model," +
                "b.sort_number,b.part_no,b.part_model,b.coding_result," +
                "b.graph_code_content,b.plain_code_content,b.failed_message  " +
                "from coding_results a " +
                " INNER JOIN coding_result_parts b on b.coding_result_id=a.id " +
                " left join stations s on s.station_no = b.station_no "+
                " where 1=1";
        List<Filter> filters = condition.getFilters();
        if (filters.size() != 0) {
            for (int i = 0; i < filters.size(); i++) {
                Filter filter = filters.get(i);
                String property = filter.getProperty();
                Object value = filter.getValue();
                if ("start_time".equals(property)) {
                    sql+=" and b.start_time >='"+value+"'";
                    filters.remove(i);
                    i--;
                }
                if ("end_time".equals(property)) {
                    sql += "and(( b.end_time IS NULL AND '" + value + "'  IS NOT NULL AND b.start_time <= '" + value + "') OR ('" + value + "' IS NOT NULL AND b.end_time <= '" + value + "' AND b.end_time IS NULL <='" + value + "'))";
                    filters.remove(i);
                    i--;
                }
                if ("station_no".equals(property)) {
                    filters.remove(i);
                    i--;
                    String stationNoStr = StringUtils.getStringValue(value);
                    if (StringUtils.isNotEmpty(stationNoStr)) {
                        Station stationByNo = stationService.getStationByNo(stationNoStr);
                        int stationLevel = stationByNo.getStationLevel();
                        if (stationLevel == 1) {
                            sql += " and b.station_no = '" + stationNoStr + "'";
                        } else if (stationLevel == 2) {
                            sql += " and b.station_no2 = '" + stationNoStr + "'";
                        } else if (stationLevel == 3) {
                            sql += " and b.station_no3 = '" + stationNoStr + "'";
                        }

                    }
                }
                if ("task_no".equals(property) && StringUtils.isNotEmpty(StringUtils.getStringValue(value))) {
                    filters.remove(i);
                    i--;
                    sql += " and a.task_no like '%" + StringUtils.getStringValue(value) + "%'";
                }
                if ("casing_model".equals(property)&&  StringUtils.isNotEmpty(StringUtils.getStringValue(value))) {
                    filters.remove(i);
                    i--;
                    sql += " and a.casing_model like '%" + StringUtils.getStringValue(value) + "%'";
                }
                /*if ("station_no".equals(property)&& StringUtils.isNotEmpty(StringUtils.getStringValue(value))) {
                    sql += " and a.station_no like '%" + StringUtils.getStringValue(value) + "%'";
                }*/
                if ("coding_result".equals(property)&&  StringUtils.isNotEmpty(StringUtils.getStringValue(value))) {
                    filters.remove(i);
                    i--;
                    sql += " and b.coding_result like '%" + StringUtils.getStringValue(value) + "%'";
                }
                if (property.equals("status") && StringUtils.isNotEmpty(StringUtils.getStringValue(value))) {
                    sql += " and b.coding_result = '" + StringUtils.getIntegerValue(value) + "'";
                    if (i < filters.size()) {
                        filters.remove(i);
                        i--;
                    }
                 /*   if (StringUtils.getIntegerValue(value) == 0) {
                        sql += " and b.coding_result =1";
                        if (i < filters.size()) {
                            filters.remove(i);
                            i--;
                        }
                    }else if (StringUtils.getIntegerValue(value) == 1){
                        sql += " and b.coding_result in (-1,0,2)";
                        if (i < filters.size()) {
                            filters.remove(i);
                            i--;
                        }
                    }*/
                }
            }
        }
        sql += " order by start_time desc";
        condition.setSQL(sql);
        condition.addDicReplace("coding_result", "coding_result", "codeResultStr");
        /*List<Map<String, Object>> listByCondition = findListByCondition(condition);
        List<Map<String, Object>> mapList = findBySql(sql);
        long total = listByCondition.size();
        int totalPages;
        totalPages = (int) (total + condition.getPageSize() - 1) / condition.getPageSize();
        if (totalPages < condition.getCurrentPage()) {
            condition.setCurrentPage(totalPages);
        }
        condition.setCurrentPage(totalPages);
        Page<Map<String, Object>> mapPage = new Page<>(listByCondition, total, condition);*/
        if (!needPage) {
            condition.setPageSize(-1);
        }
        Page<Map<String, Object>> mapPage = findPage(condition);
        return mapPage;
    }

    public void clearCodingResults(String taskNo, String stationNo) {
        //删除基础表
        String sql1 = "delete from coding_results where task_no = '" + taskNo + "' and station_no2 = '" + stationNo + "'";
        //删除工件表
        String sql2 = "delete FROM coding_result_parts crp WHERE crp.coding_result_id in (SELECT cr.id from coding_results cr where cr.task_no = '" + taskNo + "' and cr.station_no2 = '" + stationNo + "')";
        execteSql(sql2,null);
        execteSql(sql1,null);
    }

    public void updateEndTime(String taskNo, String stationId) {
        String sql = "update coding_results set end_time = now() where task_no = '" + taskNo + "' and station_no2 = '" + stationId + "'";
        execteSql(sql,null);
    }
}

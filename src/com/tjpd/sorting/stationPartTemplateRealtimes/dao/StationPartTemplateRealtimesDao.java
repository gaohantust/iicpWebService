package com.tjpd.sorting.stationPartTemplateRealtimes.dao;

import com.tjpd.platform.page.Page;
import com.tjpd.platform.page.QueryCondition;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.sorting.stationPartTemplateRealtimes.damain.StationPartTemplateRealtimes;
import com.tjpd.platform.core.BaseDao;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Repository
public class StationPartTemplateRealtimesDao extends BaseDao<StationPartTemplateRealtimes> {
    @Override
    public Page<Map<String, Object>> findPage(QueryCondition condition) {

        String sql = " SELECT m.id, m.task_no, m.casing_model, m.station_id, m.part_model,m.send_url, m.send_status" +
                " FROM station_part_template_realtimes m order by m.entity_createdate, m.station_id,m.part_model";

        condition.addDicReplace("send_status", "send_status", "send_status_str");
        condition.setSQL(sql);
        return super.findPage(condition);
    }

    public List<Map<String, Object>> findData() {
        String sql = "select spt.*,s.vision_templates_share_folders from `station_part_template_realtimes` spt " +
                " left join stations s on spt.station_id = s.id where s.vision_templates_share_folders is not null " +
                "order by spt.entity_createdate, spt.station_id, spt.part_model";
        return findBySql(sql, null);
    }

    public Integer getTemplateInfoQuantity(String task_no, String stationNoL1) {

        String sql = "SELECT count( DISTINCT task_no ) AS quantity " +
                "FROM STATION_PART_TEMPLATE_REALTIMES where task_no != '" + task_no + "' and station_id = '" + stationNoL1 + "' " +
                "ORDER BY entity_createdate ASC";

        List<Map<String, Object>> bySql = findBySql(sql, null);
        if (bySql.size() > 0) {

            return StringUtils.getIntegerValue(bySql.get(0).get("quantity"));
        } else {
            return 0;
        }
    }

    public List<String> getOldestTemplateMissionNo(int limit, String stationNoL1) {
        List<String> list = new ArrayList<>();

        String sql = "SELECT DISTINCT task_no FROM STATION_PART_TEMPLATE_REALTIMES where station_id = '" + stationNoL1 + "'  ORDER BY entity_createdate ASC LIMIT " + limit + "";

        List<Map<String, Object>> bySql = findBySql(sql, null);
        if (bySql.size() > 0) {
            for (int i = 0; i < bySql.size(); i++) {

                list.add(StringUtils.getStringValue(bySql.get(i).get("task_no")));
            }

        }

        return list;
    }

    /**
     * 任务号的那批模板数据
     *
     * @param
     * @return
     */
    public List<StationPartTemplateRealtimes> getTemplateInfoByMission(List<String> task_no, String stationNoL1) {
        List<StationPartTemplateRealtimes> list = new ArrayList<>();
        for (int i = 0; i < task_no.size(); i++) {
            Map<String, Object> map = new HashMap<>();
            map.put("task_no", task_no.get(i));
            map.put("station_id", stationNoL1);

            String jpql = " FROM StationPartTemplateRealtimes  s WHERE s.task_no = :task_no and station_id=:station_id ";
            List<StationPartTemplateRealtimes> all = findAll(jpql, map);
            list.addAll(all);
        }

        return list;

    }


    public List<Map<String, Object>> getOtherTemplateInfoByMission(List<String> task_no, String stationNoL1) {


        String task_nos = task_no.stream().map(s -> "'" + s + "'").collect(Collectors.joining(", "));

        String sql = "SELECT * FROM STATION_PART_TEMPLATE_REALTIMES WHERE task_no NOT IN (" + task_nos + ")";


        return findBySql(sql, null);

    }

    public void deleteTemplateInfo(List<String> task_nos) {
        for (String task_no : task_nos) {
            String sql = "DELETE FROM STATION_PART_TEMPLATE_REALTIMES WHERE task_no = '" + task_no + "'";
            execteSql(sql, null);
        }
    }

    public StationPartTemplateRealtimes findByStationIdAndPartModel(String stationNoL1, String part_model) {
        Map<String, Object> map = new HashMap<>();
        map.put("part_model", part_model);
        map.put("station_id", stationNoL1);

        String jpql = " FROM StationPartTemplateRealtimes  s WHERE s.task_no = :task_no and station_id=:station_id ";
        return find(jpql, map);
    }

    public void deleteRealTimesData(){
        String sql = "delete from STATION_PART_TEMPLATE_REALTIMES";
        execteSql(sql,null);
    }

    public void deleteByStationIdAndPartModel(String stationNo, String part_model) {
        String sql = "delete from station_part_template_realtimes where (station_id = '" + stationNo +"' or station_no2 = '"+stationNo+"')  and part_model = '" + part_model +"'";
        execteSql(sql,null);
    }
}

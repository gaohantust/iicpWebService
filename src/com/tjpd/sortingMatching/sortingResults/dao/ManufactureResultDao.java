package com.tjpd.sortingMatching.sortingResults.dao;

import com.tjpd.platform.core.BaseDao;
import com.tjpd.platform.page.Filter;
import com.tjpd.platform.page.Page;
import com.tjpd.platform.page.QueryCondition;
import com.tjpd.sortingMatching.sortingResults.domain.SortingResultParts;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Map;

@Repository
public class ManufactureResultDao extends BaseDao<SortingResultParts> {
    @Override
    public Page<Map<String, Object>> findPage(QueryCondition condition) {
        List<Filter> filters = condition.getFilters();
        if (filters.size() != 0) {
            for (int i = 0; i < filters.size(); i++) {
                Filter filter = filters.get(i);
                String property = filter.getProperty();
                Object value = filter.getValue();
                if("part_no".equals(property)){
                    filter.setProperty("srp.part_no");
                }
                if("part_model".equals(property)){
                    filter.setProperty("srp.part_model");
                }
                if("station_no".equals(property)){
                    filter.setProperty("srp.station_no");
                }
                if("process_name".equals(property)){
                    filter.setProperty("srp.process_name");
                }
                if("sorted_state".equals(property)){
                    filter.setProperty("srp.sorted_state");
                }
                if("start_time".equals(property)){
                    filter.setProperty("srp.start_time");
                }
                if("end_time".equals(property)){
                    filter.setProperty("srp.end_time");
                }
            }
        }
        String sql ="SELECT" +
                " srp.id," +
                " srp.task_no," +
                " srp.entity_modifydate," +
                " srp.part_no," +
                " srp.part_model," +
                " srp.station_no," +
                " s.station_name," +
                " srp.process_name," +
                " srp.size_type_no," +
                " pst.size_type_name," +
                " srp.sorted_state," +
                " CASE sorted_state WHEN 81 THEN '成功' ELSE '失败' END AS sorted_state_str,"+
                " srp.start_time," +
                " srp.end_time " +
                " FROM" +
                " sorting_result_parts srp" +
                " LEFT JOIN part_size_types pst ON srp.size_type_no = pst.size_type_no" +
                " LEFT JOIN stations s ON srp.station_no = s.station_no " +
                " WHERE" +
                " srp.sorting_result_station_id = 'OTHER' " +
                " AND srp.data_type = 4 " +
                " ORDER BY srp.end_time DESC";

        condition.setSQL(sql);
        Page<Map<String, Object>> page = super.findPage(condition);
        return page;
    }
}

package com.tjpd.setting.station.dao;

import com.tjpd.platform.core.BaseDao;
import com.tjpd.setting.station.domain.StationRunStatus;
import org.springframework.stereotype.Repository;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Repository
public class StationRunStatusDao extends BaseDao<StationRunStatus> {

    public List<StationRunStatus> getByParentIdAndStatus(String parent_id, Integer safety_mark_status){
        String jpql = "from StationRunStatus  where parent_id=:parent_id " ;
        Map<String, Object> param = new HashMap<String, Object>();
        if(safety_mark_status!=null){
            jpql += " and safety_mark_status =:safety_mark_status";
            param.put("safety_mark_status", safety_mark_status);
        }
        param.put("parent_id", parent_id);
        return findAll(jpql, param);
    }

    public void updateSafetyMarkByParentId(String parent_id, Integer safety_mark_status){
        String sql = "update station_running_status set safety_mark_status = "
                + safety_mark_status + " where parent_id = '" + parent_id + "'";
        execteSql(sql, null);
    }

    public StationRunStatus findByStationL2AndL3(String station_no2, String station_no3) {
        String jpql = "from StationRunStatus  where parent_id=:parent_id " +
                " and station_no =:station_no";
        Map<String, Object> param = new HashMap<String, Object>();
        param.put("parent_id", station_no2);
        param.put("station_no", station_no3);
        return find(jpql, param);
    }
}

package com.tjpd.setting.station.dao;

import com.tjpd.platform.core.BaseDao;
import com.tjpd.platform.util.Global;
import com.tjpd.setting.station.domain.Station;
import org.springframework.stereotype.Repository;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Repository
public class StationDao extends BaseDao<Station> {

    public List<Map<String, Object>> findLevelOneStation() {
        String sql = "select * from stations where station_level = 1 and status = 1 order by sort_number";
        return findBySql(sql,null);
    }

    public List<Map<String, Object>> findRealStations(String levelOneStation) {
        String sql="";
        if (levelOneStation.equals("HJFJ01")){
            sql = "select * from stations where station_type = 3 and `status` = 1" +
                    " and steel_part_type = 34  order by station_sn";
        }else if (levelOneStation.equals("JQRFJ01")){
            sql = "select * from stations where station_type = 3 and `status` = 1" +
                    " and steel_part_type = 2  order by station_sn";
        }else if (levelOneStation.equals("HJMP01")){
            sql = "select * from stations where station_type = 7 and `status` = 1" +
                    " and use_type = 4 " +
                    " and steel_part_type = 34  order by station_sn";
        }else {
            return null;
        }
        return findBySql(sql,null);
    }

    /**
     * 查询全部停靠位
     */
    public List<Map<String, Object>> findStationType(){
        String sql = "select s.station_no,p.station_name from stations s left join stations p on s.parent_id = p.id where s.status = 1 and s.station_type = "+ Global.stationType_2101 ;
        return findBySql(sql, null);
    }

    public List<Station> getNeedTemplate() {
        String jpql = "FROM Stations WHERE vision_templates_share_folders != null";
        return findAll(jpql);
    }

    public List<Station> findByStationType(Integer station_type) {
        Map<String, Object> param = new HashMap<String, Object>();
        param.put("station_type", station_type);
        String jpql = "FROM Station WHERE stationType =:station_type ";
        return findAll(jpql,param);
    }

    public List<Map<String, Object>> findByStationTypes(List<Integer> stationTypeList) {
        StringBuilder sql = new StringBuilder();
        sql.append(" select * from stations where station_type in ( ");
        for (Integer stationType : stationTypeList) {
            sql.append(stationType).append(",");
        }
        sql.deleteCharAt(sql.length()-1).append(")");

        return findBySql(new String(sql),null);
    }

    public void updateStatusByStationTypes(List<Integer> stationTypeList, int status) {
        StringBuilder sql = new StringBuilder();
        sql.append(" update stations set status = ").append(status).append(" where station_type in ( ");
        for (Integer stationType : stationTypeList) {
            sql.append(stationType).append(", ");
        }
        sql.deleteCharAt(sql.length()-2).append(")");
        execteSql(new String(sql),null);
    }
}

package com.tjpd.matching.matchingresults.service;

import com.tjpd.matching.matchingresults.dao.MatchingResultsDao;
import com.tjpd.matching.matchingresults.domain.MatchingResults;
import com.tjpd.platform.core.BaseDao;
import com.tjpd.platform.core.BaseService;
import com.tjpd.platform.page.Page;
import com.tjpd.platform.page.QueryCondition;
import com.tjpd.setting.station.domain.Station;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * @author hanyubao
 */
@Service
public class MatchingResultsService extends BaseService<MatchingResults> {

    @Autowired
    private MatchingResultsDao matchingResultsDao;


    @Override
    public BaseDao<MatchingResults> getDao() {
        return matchingResultsDao;
    }


    @Override
    public String findPage(QueryCondition condition) {
        List<Station> stations3 = super.cloudStations(1, null,null, 3);
        //ArrayList<Object> stationList1MatchingList = new ArrayList<>();//一级工位名称
        ArrayList<Map<String,Object>> stationList = new ArrayList<>();//一级工位名称与上极id
        for (Station station : stations3) {
            HashMap<String, Object> map = new HashMap<>();
            if (station.getStationType()==3101){
                String stationNameL1 = station.getStationNameL1();
                String parentId = station.getParentId();
                //stationList1MatchingList.add(station1Name);
                map.put("stationNameL1",stationNameL1);
                map.put("parentId",parentId);
                map.put("stationType",station.getStationType());
                stationList.add(map);
            }
        }
        Page<Map<String, Object>> page = matchingResultsDao.findPage2(condition,stationList);
        page.getData();
        return page.toJson();
    }


    public List<Map<String, Object>> queryStationName() {
      /*  List<Station> stations3 = super.cloudStations(1, null, 3);
        ArrayList<Object> stations = new ArrayList<>();
        for (Station station : stations3) {
            if (station.getStationType()==3101){//判断是否为配盘
                String station1Name = station.getStationNameL1();
                stations.add(station1Name+"_"+station.getStationName()+"|"+station.getStationNo());//工位：一级工位名称_三级工位名称|三级工位编号
            }
        }
        return stations;*/
        List<Station> stations = super.cloudStations(-3, null,null, 3);
        ArrayList<Map<String, Object>> mapList = new ArrayList<>();
        for (Station station : stations) {
            String stationNo3 = station.getStationNo();
            String stationNo1 = station.getStationNoL1();
            String stationName3 = station.getStationName();
            String stationNameL1 = station.getStationNameL1();
            HashMap<String, Object> map = new HashMap<>();
            map.put("station_name", stationNameL1 + "_" + stationName3 + "_" + stationNo3);
            map.put("station_no", stationNo3);
            mapList.add(map);
        }
        return mapList;
    }
}

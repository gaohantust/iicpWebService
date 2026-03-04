package com.tjpd.sortingMatching.sortingResults.controller;

import com.tjpd.platform.core.BaseController;
import com.tjpd.platform.core.BaseService;
import com.tjpd.platform.page.QueryCondition;
import com.tjpd.platform.util.json.JSONUtil;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.setting.station.service.StationService;
import com.tjpd.sortingMatching.sortingResults.domain.SortingResultParts;
import com.tjpd.sortingMatching.sortingResults.service.ManufactureResultService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;

import javax.servlet.http.HttpServletResponse;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/stat/manufactureResult")
public class ManufactureResultController extends BaseController<SortingResultParts> {
    @Autowired
    private ManufactureResultService manufactureResultService;
    @Override
    public BaseService<SortingResultParts> getService() {
        return manufactureResultService;
    }

    @Autowired
    private StationService stationService;

    @RequestMapping("/initStationTree.do")
    @ResponseBody
    public String initStationTree() {
        ArrayList<Map<String, Object>> sort_stationList = new ArrayList<>();
        //获取一级工位
        List<Station> stationsList1 = stationService.cloudStations(-3, null, null, 1);
        //遍历一级工位
        for (Station station1 : stationsList1) {
            String stationNo1 = station1.getStationNo();
            String stationName1 = station1.getStationName();
            int stationType = station1.getStationType();
            //过滤工位类型大于1900，小于1999的工位
            if(stationType < 1900 || stationType > 1999){
                continue;
            }
            LinkedHashMap<String, Object> hashMap1 = new LinkedHashMap<>();
            hashMap1.put("stationNo", stationNo1);
            hashMap1.put("stationName", stationName1 + "(" + stationNo1 + ")");
            hashMap1.put("level", 1);
            hashMap1.put("stationType", stationType);
            sort_stationList.add(hashMap1);
            //获取二级工位
            List<Station> stationsList2 = stationService.cloudStations(-3, stationNo1, null, 2);
            //遍历二级工位
            for (Station station2 : stationsList2) {
                String stationNo2 = station2.getStationNo();
                String stationName2 = station2.getStationName();
                LinkedHashMap<String, Object> hashMap2 = new LinkedHashMap<>();
                hashMap2.put("stationNo", stationNo2);
                hashMap2.put("stationName", stationName2 + "(" + stationNo2 + ")");
                hashMap2.put("level", 2);
                hashMap2.put("stationType", station2.getStationType());
                sort_stationList.add(hashMap2);
                //获取三级工位
                List<Station> stationsList3 = stationService.cloudStations(-3, stationNo2, null, 3);
                //遍历三级工位
                for (Station station3 : stationsList3) {
                    String stationNo3 = station3.getStationNo();
                    String stationName3 = station3.getStationName();
                    LinkedHashMap<String, Object> hashMap3 = new LinkedHashMap<>();
                    hashMap3.put("stationNo", stationNo3);
                    hashMap3.put("stationName", stationName3 + "(" + stationNo3 + ")");
                    hashMap3.put("level", 3);
                    hashMap3.put("stationType", station3.getStationType());
                    sort_stationList.add(hashMap3);
                }
            }
        }
        return JSONUtil.getJson(sort_stationList);
    }

    @RequestMapping(value = "/export.do")
    public void exportCode(@RequestBody QueryCondition queryCondition, HttpServletResponse response) {
        manufactureResultService.exportManufactureResult(queryCondition, response);
    }

}

package com.tjpd.matching.matchingresults.controller;

import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson.serializer.SerializerFeature;
import com.tjpd.platform.page.QueryCondition;
import com.tjpd.platform.util.json.JSONUtil;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.setting.station.service.StationService;
import com.tjpd.sortingMatching.vision.codeResult.CodeResultService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletResponse;
import java.util.*;

@RestController
@RequestMapping("/partCodeResult")
public class PartCodingController {
    @Autowired
    private CodeResultService codeResultService;
    @Autowired
    private StationService stationService;
    @RequestMapping("/query.do")
    public String getPartCodingList(@RequestBody QueryCondition condition) {
        return codeResultService.getPartCodingList(condition, true);
    }
    @RequestMapping(value = "/exportCode.do")
    public void exportCode(@RequestBody QueryCondition queryCondition, HttpServletResponse response) {
        codeResultService.exportCode(queryCondition, response);
    }
    @RequestMapping("/initStationTree.do")
    @ResponseBody
    public String initStationTree(){
        List<Station> all = stationService.getFirstStations();
        ArrayList<Map<String, Object>> stationAll = new ArrayList<>();
        boolean isExistManualSorting = false;//是否存在人工分拣工位
        for (Station station : all) {
            if (null != station) {
                if (station.getIsCodingType()) {
                    String stationNo = station.getStationNoL1();//一级工位
                    int stationType = station.getStationType();
                    //一级工位
                    LinkedHashMap<String, Object> hashMap = new LinkedHashMap<>();
                    if (!hashMap.containsKey(stationNo)) {
                        hashMap.put("stationNo", stationNo);
                        if (stationType == 1301){
                            isExistManualSorting = true;
                        }
                        hashMap.put("stationName", station.getStationNameL1() + "(" + stationNo + ")");
                        hashMap.put("parent", -1);
                        hashMap.put("level", 1);
                        stationAll.add(hashMap);
                        //二级工位
                        List<Station> stations = stationService.cloudStations(null, stationNo,null, 2);
                        for (Station station2 : stations) {
                            LinkedHashMap<String, Object> hashMap2 = new LinkedHashMap<>();
                            if (null != station2) {
                                hashMap2.put("stationNo", station2.getStationNo());
                                hashMap2.put("stationName", station2.getStationName() + "(" + station2.getStationNo() + ")");
                                hashMap2.put("level", 2);
                                hashMap2.put("parent", stationNo);
                                stationAll.add(hashMap2);
                                String stationNo2 = station2.getStationNo();
                                List<Station> stations3 = stationService.cloudStations(null, stationNo2, null,3);
                                for (Station station3 : stations3) {
                                    LinkedHashMap<String, Object> hashMap3 = new LinkedHashMap<>();
                                    if (null != station3) {
                                        hashMap3.put("stationNo", station3.getStationNo());
                                        hashMap3.put("stationName", station3.getStationName() + "(" + station3.getStationNo() + ")");
                                        hashMap3.put("level", 3);
                                        hashMap3.put("parent", station3.getStationNo());
                                        stationAll.add(hashMap3);
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        if (!isExistManualSorting){
            List<Station> stationList = stationService.findListByField("stationType", 1301);
            if (stationList.size()>0){
                for (Station station : stationList) {
                    int stationLevel = station.getStationLevel();
                    if (stationLevel == 1){
                        String stationNo1 = station.getStationNo();
                        Map<String, Object> linkedHashMap1 = new LinkedHashMap<>();
                        Map<String, Object> linkedHashMap2 = new LinkedHashMap<>();
                        Map<String, Object> linkedHashMap3 = new LinkedHashMap<>();
                        linkedHashMap1.put("stationNo",stationNo1);
                        linkedHashMap1.put("stationName",station.getStationName() + "(" + stationNo1 + ")");
                        linkedHashMap1.put("level",1);
                        linkedHashMap1.put("parent", -1);
                        stationAll.add(linkedHashMap1);
                        List<Station> station2List = stationService.cloudStations(-2, stationNo1,null, 2);
                        for (Station station2 : station2List) {
                            String stationNo2 = station2.getStationNo();
                            linkedHashMap2.put("stationNo", stationNo2);
                            linkedHashMap2.put("stationName",station2.getStationName() + "(" + stationNo2 + ")");
                            linkedHashMap2.put("level",2);
                            linkedHashMap2.put("parent", stationNo1);
                            stationAll.add(linkedHashMap2);
                            List<Station> station3List = stationService.cloudStations(-2, stationNo2,null, 3);
                            for (Station station3 : station3List) {
                                linkedHashMap3.put("stationNo",station3.getStationNo());
                                linkedHashMap3.put("stationName",station3.getStationName() + "(" + station3.getStationNo() + ")");
                                linkedHashMap3.put("level",3);
                                linkedHashMap3.put("parent", stationNo2);
                                stationAll.add(linkedHashMap3);
                            }
                        }
                    }
                }
            }
        }
        return JSONUtil.getJson(stationAll);
    }

}

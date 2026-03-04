package com.tjpd.sortingMatching.casingPartSucker.controller;

import com.alibaba.fastjson.JSON;
import com.tjpd.platform.core.BaseController;
import com.tjpd.platform.core.BaseService;
import com.tjpd.platform.util.Global;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.platform.util.UUIDGenerator;
import com.tjpd.platform.util.json.JSONUtil;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.sortingMatching.casingPartSucker.domain.CasingPartSucker;
import com.tjpd.sortingMatching.casingPartSucker.service.CasingPartSuckerService;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/sortingMatching/casingPartSucker")
public class CasingPartSuckerController extends BaseController<CasingPartSucker> {

    @Autowired
    private CasingPartSuckerService casingPartSuckerService;


    @Override
    public BaseService<CasingPartSucker> getService() {
        return casingPartSuckerService;
    }

    @RequestMapping("/getCasingPartSucker.do")
    @ResponseBody
    public String getCasingPartSucker(@RequestBody String casing_part_id) {
        List<Map<String,Object>> mapList = casingPartSuckerService.getCasingPartSucker(casing_part_id);
        List<Map<String,Object>> casingPartSuckersList = new ArrayList<>();
        Map<String,List<Map<String,Object>>> casingPartSuckers = new LinkedHashMap<>();
        if(mapList != null && mapList.size() > 0) {
            for (Map<String, Object> map : mapList) {
                String station_no = StringUtils.getStringValue(map.get("station_no"));
                String sub_sucker_id = StringUtils.getStringValue(map.get("sub_sucker_id"));
                if (StringUtils.isNotEmpty(sub_sucker_id)){
                    String sql = "select " +
                            " s.screw_direction, " +
                            " s.min_screw_length, " +
                            " s.max_screw_length, " +
                            // " s.max_screw_ratio, " +
                            " s.clearance, " +
                            " s.min_rotation, " +
                            " s.max_rotation "+
                            " from suckers s where id = '"+sub_sucker_id+"'";
                    List<Map<String, Object>> suckerList = casingPartSuckerService.findListBySql(sql, null);
                    if (suckerList!=null&&suckerList.size()>0){
                        Map<String, Object> objectMap = suckerList.get(0);
                        map.put("screw_direction",objectMap.get("screw_direction"));
                        map.put("min_screw_length",objectMap.get("min_screw_length"));
                        map.put("max_screw_length",objectMap.get("max_screw_length"));
                        // map.put("max_screw_ratio",objectMap.get("max_screw_ratio"));
                        map.put("clearance",objectMap.get("clearance"));
                        map.put("min_rotation",objectMap.get("min_rotation"));
                        map.put("max_rotation",objectMap.get("max_rotation"));
                    }
                }

                if (casingPartSuckers.containsKey(station_no)) {
                    List<Map<String, Object>> maps = casingPartSuckers.get(station_no);
                    maps.add(map);
                } else {
                    List<Map<String, Object>> maps = new ArrayList<>();
                    maps.add(map);
                    casingPartSuckers.put(station_no, maps);
                }
            }
        }

        casingPartSuckers.forEach((key,value)->{
            LinkedHashMap<String, Object> linkedHashMap = new LinkedHashMap<>();
            linkedHashMap.put("station_no", key);
            String showPage = value.size()>1?
                    "app/sortingMatching/casingPartSucker/configureSucker1.html":
                    "app/sortingMatching/casingPartSucker/configureSucker.html";
            linkedHashMap.put("showPage", showPage);
            linkedHashMap.put("sucker_info",value);
            String show_name = StringUtils.getStringValue(value.get(0).get("show_name"));
            linkedHashMap.put("show_name",show_name);
            casingPartSuckersList.add(linkedHashMap);

        });

        return JSONUtil.getJson(casingPartSuckersList);
//                int station_type = StringUtils.getIntegerValue(map.get("station_type"));
//                if(Global.stationType_1101 == station_type || Global.stationType_1102 == station_type || Global.stationType_1201==station_type ||
//                        Global.stationType_1202 == station_type || Global.stationType_1203 ==station_type || Global.stationType_1301 == station_type ||
//                        Global.stationType_2201 == station_type ){
//                    map.put("part_sucker_type","0");//粗分拣，分拣用
//                    Map<String, Object> hashMap = new LinkedHashMap<>(map);
////                    BeanUtils.copyProperties(map,hashMap);
//                    casingPartSuckers1.add(hashMap);
//                }else {
//                    map.put("part_sucker_type","1");//细分拣，码盘用
//                    Map<String, Object> hashMap = new LinkedHashMap<>(map);
//                    BeanUtils.copyProperties(map,hashMap);
//                    casingPartSuckers2.add(hashMap);
//                }
//            }

//            Map<String, Object> casingPartSuckerMap1 = new LinkedHashMap<>();
//            String showPageId1 = UUIDGenerator.getUUID();
//            String showPageId2 = UUIDGenerator.getUUID();
//            casingPartSuckers1.forEach(map -> {
//                String sucker_name = StringUtils.getStringValue(map.get("sucker_name"));
//                String show_name = StringUtils.getStringValue(map.get("show_name"));
//
//                map.put("showPageId",showPageId1);
//                casingPartSuckerMap1.put("sucker_name",sucker_name);
//                casingPartSuckerMap1.put("showPageId",showPageId1 );
//                casingPartSuckerMap1.put("show_name",show_name);
//
//            });
//            if (!casingPartSuckers1.isEmpty()){
//                casingPartSuckerMap1.put("sucker_info",casingPartSuckers1);
//            }
//
//
//            Map<String, Object> casingPartSuckerMap2 = new LinkedHashMap<>();
//            casingPartSuckers2.forEach(map -> {
//                String sucker_name = StringUtils.getStringValue(map.get("sucker_name"));
//                String show_name = StringUtils.getStringValue(map.get("show_name"));
//                map.put("showPageId",showPageId2);
//                casingPartSuckerMap2.put("sucker_name",sucker_name);
//                casingPartSuckerMap2.put("showPageId",showPageId2 );
//                casingPartSuckerMap2.put("show_name",show_name);
//            });
//            if (!casingPartSuckers2.isEmpty()){
//                casingPartSuckerMap2.put("sucker_info",casingPartSuckers2);
//            }
//            if (!casingPartSuckerMap1.isEmpty()){
//                casingPartSuckers.add(casingPartSuckerMap1);
//            }
//            if (!casingPartSuckerMap2.isEmpty()){
//                casingPartSuckers.add(casingPartSuckerMap2);
//            }
//
//        }


    }

    @RequestMapping("/getSuckerType.do")
    @ResponseBody
    public String getSuckerType(@RequestBody String sucker_id) {
        List<Map<String, Object>> result = casingPartSuckerService.getSuckerType(sucker_id);
        String suckerType = result.get(0).get("sucker_type").toString();
        return suckerType;
    }
}

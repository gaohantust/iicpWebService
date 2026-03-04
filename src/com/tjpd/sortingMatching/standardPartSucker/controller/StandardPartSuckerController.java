package com.tjpd.sortingMatching.standardPartSucker.controller;

import com.alibaba.fastjson.JSON;
import com.tjpd.platform.core.BaseController;
import com.tjpd.platform.core.BaseService;
import com.tjpd.platform.util.Global;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.platform.util.json.JSONUtil;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.setting.station.service.StationService;
import com.tjpd.sortingMatching.standardPartSucker.domain.StandardPartSucker;
import com.tjpd.sortingMatching.standardPartSucker.service.StandardPartSuckerService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;

import java.util.*;

@Controller
@RequestMapping("/standardPartSucker")
public class StandardPartSuckerController extends BaseController<StandardPartSucker> {
    @Autowired
    private StandardPartSuckerService standardPartSuckerService;
    @Override
    public BaseService<StandardPartSucker> getService() {
        return standardPartSuckerService;
    }

    @RequestMapping(value = "/getSuckers.do")
    @ResponseBody
    public String getStandardPartsInfo(@RequestBody String standardPartId){
        List<Map<String,Object>> mapList = standardPartSuckerService.getByStandardPartId(standardPartId);
        List<Map<String,Object>> partSuckerList = new ArrayList<>();
        Map<String,List<Map<String,Object>>> partSuckers = new LinkedHashMap<>();
        int sorting_strategy = 0;//分拣策略
        if(mapList != null && mapList.size() > 0) {
            Station station = getService().getStationByNo(StringUtils.getStringValue(mapList.get(0).get("station_no")));
            if(station!=null)sorting_strategy= station.getSortingStrategy();
            for (Map<String, Object> map : mapList) {
                String station_no = StringUtils.getStringValue(map.get("station_no"));
                String sub_sucker_id = StringUtils.getStringValue(map.get("sub_sucker_id"));
                if (StringUtils.isNotEmpty(sub_sucker_id)){
                    String sql = "select " +
                            " s.min_screw_length, " +
                            " s.max_screw_length, " +
                            " s.min_rotation, " +
                            " s.max_rotation " +
                            " from suckers s where id = '"+sub_sucker_id+"'";
                    List<Map<String, Object>> suckerList = standardPartSuckerService.findListBySql(sql, null);
                    if (suckerList!=null&&suckerList.size()>0){
                        Map<String, Object> objectMap = suckerList.get(0);
                        map.put("min_screw_length",objectMap.get("min_screw_length"));
                        map.put("max_screw_length",objectMap.get("max_screw_length"));
                        map.put("max_screw_ratio",objectMap.get("max_screw_ratio"));
                        map.put("min_rotation",objectMap.get("min_rotation"));
                        map.put("max_rotation",objectMap.get("max_rotation"));
                    }
                }
                if (partSuckers.containsKey(station_no)) {
                    List<Map<String, Object>> maps = partSuckers.get(station_no);
                    maps.add(map);
                } else {
                    List<Map<String, Object>> maps = new ArrayList<>();
                    maps.add(map);
                    partSuckers.put(station_no, maps);
                }
            }
        }
        final int sorting_strategy_new = sorting_strategy;
        partSuckers.forEach((key,value)->{
            if(12 == sorting_strategy_new){//嘉强多抓多放的策略
                for(Map<String, Object> mapV:value){
                    LinkedHashMap<String, Object> linkedHashMap = new LinkedHashMap<>();
                    int sub_sucker_sort_number = StringUtils.getIntegerValue(mapV.get("sub_sucker_sort_number"));
                    linkedHashMap.put("station_no", key+"-"+sub_sucker_sort_number);
                    linkedHashMap.put("sorting_strategy",sorting_strategy_new);
                    String show_name = StringUtils.getStringValue(mapV.get("show_name"))+getShowName(sub_sucker_sort_number);
                    linkedHashMap.put("showPage", "app/sortingMatching/standardPartSucker/suckerConfig3.html");
                    List<Map<String, Object>> nowV = new ArrayList<>();
                    mapV.put("station_no",key+"-"+sub_sucker_sort_number);
                    mapV.put("show_name",show_name);
                    nowV.add(mapV);
                    linkedHashMap.put("sucker_info",nowV);
                    linkedHashMap.put("show_name",show_name);
                    partSuckerList.add(linkedHashMap);
                }
            }else{
                LinkedHashMap<String, Object> linkedHashMap = new LinkedHashMap<>();
                linkedHashMap.put("station_no", key);
                String showPage = value.size()>1? "app/sortingMatching/standardPartSucker/suckerConfig2.html": "app/sortingMatching/standardPartSucker/suckerConfig1.html";
                linkedHashMap.put("showPage", showPage);
                linkedHashMap.put("sucker_info",value);
                String show_name = StringUtils.getStringValue(value.get(0).get("show_name"));
                linkedHashMap.put("show_name",show_name);
                partSuckerList.add(linkedHashMap);
            }

        });

        return JSONUtil.getJson(partSuckerList);
    }

    public String getShowName(int sub_sucker_sort_number){
        if(0==sub_sucker_sort_number){
            return "-整个区域";
        } else if (1==sub_sucker_sort_number) {
            return "-上半部分";
        } else if (2==sub_sucker_sort_number) {
            return "-下半部分";
        } else if (3==sub_sucker_sort_number) {
            return "-左上区域";
        } else if (4==sub_sucker_sort_number) {
            return "-右上区域";
        } else if (5==sub_sucker_sort_number) {
            return "-左下区域";
        }else if (6==sub_sucker_sort_number) {
            return "-右下区域";
        }
        return "";
    }

    @RequestMapping(value = "/queryChildType.do")
    @ResponseBody
    public String queryChildType(@RequestBody String sub_sucker_id){
        //select sucker_type from suckers where id = :sub_sucker_id
        String sql = "select sucker_type from suckers where id = "+"'"+sub_sucker_id+"'";
        List<Map<String, Object>> suckerList = standardPartSuckerService.findListBySql(sql, null);
        String sucker_type = suckerList.get(0).get("sucker_type").toString();
        return sucker_type;
    }
}

package com.tjpd.sortingMatching.sortingResults.controller;

import com.tjpd.platform.core.BaseController;
import com.tjpd.platform.core.BaseService;
import com.tjpd.platform.page.Page;
import com.tjpd.platform.page.QueryCondition;
import com.tjpd.platform.system.service.DictionaryService;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.platform.util.json.JSONUtil;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.setting.station.service.StationService;
import com.tjpd.sortingMatching.sortingResults.domain.SortingResultStations;
import com.tjpd.sortingMatching.sortingResults.domain.SortingResults;
import com.tjpd.sortingMatching.sortingResults.service.SortingResultPartsService;
import com.tjpd.sortingMatching.sortingResults.service.SortingResultStationsService;
import com.tjpd.sortingMatching.sortingResults.service.SortingResultsService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;

import java.util.*;

@Controller
@RequestMapping("/sortingResults")
public class sortingResultsController extends BaseController<SortingResults> {
    @Autowired
    private SortingResultsService sortingResultsService;
    @Autowired
    private SortingResultStationsService sortingResultStationsService;
    @Autowired
    private SortingResultPartsService sortingResultPartsService;
    @Autowired
    private DictionaryService dictionaryService;
    @Autowired
    private StationService stationService;

    @Override
    public BaseService<SortingResults> getService() {
        return sortingResultsService;
    }

    @RequestMapping("/initStationTree.do")
    @ResponseBody
    /**
     * type 1 返回 分拣的工位查询条件，2，返回码盘的工位查询条件,3,返回分拣的工位查询条件并且新加两条数据
     * 注：返回的工位查询条件，必须是“工件分拣/码盘结果记录表”中存在的
     */
    public String initStationTree(@RequestBody String type) {
        // List<SortingResultStations> sortingResultStations = sortingResultStationsService.findAll();
        ArrayList<Map<String, Object>> sort_stationL2 = new ArrayList<>();
        ArrayList<Map<String, Object>> stack_stationL2 = new ArrayList<>();
//        ArrayList<String> strings = new ArrayList<>();
        ArrayList<String> arrayList = new ArrayList<>();
        boolean isExistManualSorting = false;//是否存在人工分拣工位
        if ("2".equals(type)) {
            /*List<SortingResultParts> sortingResultPartsList = sortingResultPartsService.findListByField("sorting_result_station_id", "STOCK");
            for (SortingResultParts sortingResultParts : sortingResultPartsList) {
                Map<String, Object> stationL2Map = new LinkedHashMap<>();
                String station_no = sortingResultParts.getStation_no();
                Station stationByNo = sortingResultsService.getStationByNo(station_no);
                String station_no2 = sortingResultParts.getStation_no2();
                String station_no3 = sortingResultParts.getStation_no3();
                if (!arrayList.contains(station_no)) {
                    LinkedHashMap<String, Object> hashMap = new LinkedHashMap<>();
                    hashMap.put("stationNo", station_no);
                    hashMap.put("stationName", stationByNo.getStationNameL1() + "(" + stationByNo.getStationNoL1() + ")");
                    hashMap.put("level", 1);
                    stack_stationL2.add(hashMap);
                    arrayList.add(station_no);
                }

                if(!arrayList.contains(station_no2)){
                    arrayList.add(station_no2);
                    Station stationByNo2 = sortingResultsService.getStationByNo(station_no2);
                    if (null != stationByNo2) {
                        stationL2Map.put("stationNo",station_no2);
                        stationL2Map.put("stationName",stationByNo2.getStationName()+"("+stationByNo2.getStationNo()+")");
                        stationL2Map.put("level",2);
                        stack_stationL2.add(stationL2Map);
                        //获取二级工位对应的三级工位
                        List<Station> stations = sortingResultStationsService.cloudStations(null, station_no2, null);
                        for (Station station : stations) {
                            Map<String, Object> linkedHashMap = new LinkedHashMap<>();
                            linkedHashMap.put("stationNo",station.getStationNo());
                            linkedHashMap.put("stationName",""+station.getStationName()+"("+station.getStationNo()+")");
                            linkedHashMap.put("level",3);
                            stack_stationL2.add(linkedHashMap);
                        }
                    }
                }
            }*/
            List<Station> stationsList1 = stationService.cloudStations(-3, null, null, 1);
            for (Station station1 : stationsList1) {
                boolean isStackType = station1.getIsStackType();//自动码盘工位R
                if (isStackType) {
                    String stationNo1 = station1.getStationNo();
                    String stationName1 = station1.getStationName();
                    LinkedHashMap<String, Object> hashMap1 = new LinkedHashMap<>();
                    hashMap1.put("stationNo", stationNo1);
                    hashMap1.put("stationName", stationName1 + "(" + stationNo1 + ")");
                    hashMap1.put("level", 1);
                    stack_stationL2.add(hashMap1);
                    List<Station> stationsList2 = stationService.cloudStations(-3, stationNo1, null, 2);
                    for (Station station2 : stationsList2) {
                        String stationNo2 = station2.getStationNo();
                        String stationName2 = station2.getStationName();
                        LinkedHashMap<String, Object> hashMap2 = new LinkedHashMap<>();
                        hashMap2.put("stationNo", stationNo2);
                        hashMap2.put("stationName", stationName2 + "(" + stationNo2 + ")");
                        hashMap2.put("level", 2);
                        stack_stationL2.add(hashMap2);
                        List<Station> stationsList3 = stationService.cloudStations(-3, stationNo2, null, 3);
                        for (Station station3 : stationsList3) {
                            String stationNo3 = station3.getStationNo();
                            String stationName3 = station3.getStationName();
                            LinkedHashMap<String, Object> hashMap3 = new LinkedHashMap<>();
                            hashMap3.put("stationNo", stationNo3);
                            hashMap3.put("stationName", stationName3 + "(" + stationNo3 + ")");
                            hashMap3.put("level", 3);
                            stack_stationL2.add(hashMap3);
                        }
                    }
                }
            }
        } else if ("1".equals(type) || "3".equals(type)) {
            /*for (SortingResultStations resultStations : sortingResultStations) {
            //List<SortingResultParts> sortingResultPartsList = sortingResultPartsService.findAllByStation();
            //for (SortingResultParts sortingResultParts : sortingResultPartsList) {
                Map<String, Object> stationL2Map = new LinkedHashMap<>();
                String stationNo = resultStations.getStation_no();
                Station stationByNo1 = sortingResultsService.getStationByNo(stationNo);
                boolean isSortingType = false;
                if (null != stationByNo1) {
                    isSortingType = stationByNo1.getIsSortingType();
                }
                if (isSortingType){
                    String stationNo2 = resultStations.getStation_no2();
                    Station stationByNo2 = sortingResultsService.getStationByNo(stationNo2);
                    if (!arrayList.contains(stationByNo2.getStationNoL1())){
                        LinkedHashMap<String, Object> hashMap = new LinkedHashMap<>();
                        hashMap.put("stationNo",stationByNo2.getStationNoL1());
                        hashMap.put("stationName",stationByNo2.getStationNameL1()+"("+stationByNo2.getStationNoL1()+")");
                        hashMap.put("level",1);
                        sort_stationL2.add(hashMap);
                        arrayList.add(stationByNo2.getStationNoL1());
                    }

                    if(!arrayList.contains(stationNo2)){
                        arrayList.add(stationNo2);
                        Station stationByNo = sortingResultsService.getStationByNo(stationNo2);
                        stationL2Map.put("stationNo",stationNo2);
                        stationL2Map.put("stationName",stationByNo.getStationName()+"("+stationByNo.getStationNo()+")");
                        stationL2Map.put("level",2);
                        sort_stationL2.add(stationL2Map);
                        //获取二级工位对应的三级工位
                        List<Station> stations = sortingResultStationsService.cloudStations(null, stationNo2, null);
                        for (Station station : stations) {
                            Map<String, Object> linkedHashMap = new LinkedHashMap<>();
                            linkedHashMap.put("stationNo",station.getStationNo());
                            linkedHashMap.put("stationName",""+station.getStationName()+"("+station.getStationNo()+")");
                            linkedHashMap.put("level",3);
                            sort_stationL2.add(linkedHashMap);
                        }
                    }
                }else {
                    String stationNo2 = resultStations.getStation_no2();
                    Station stationByNo2 = sortingResultsService.getStationByNo(stationNo2);
                    if (null != stationByNo2) {
                        if (!arrayList.contains(stationByNo2.getStationNoL1())){
                            LinkedHashMap<String, Object> hashMap = new LinkedHashMap<>();
                            hashMap.put("stationNo",stationByNo2.getStationNoL1());
                            hashMap.put("stationName",stationByNo2.getStationNameL1()+"("+stationByNo2.getStationNoL1()+")");
                            hashMap.put("level",1);
                            stack_stationL2.add(hashMap);
                            arrayList.add(stationByNo2.getStationNoL1());
                        }
                    }
                    if(!arrayList.contains(stationNo2)){
                        arrayList.add(stationNo2);
                        Station stationByNo = sortingResultsService.getStationByNo(stationNo2);
                        if (null != stationByNo) {
                            stationL2Map.put("stationNo",stationNo2);
                            stationL2Map.put("stationName",stationByNo.getStationName()+"("+stationByNo.getStationNo()+")");
                            stationL2Map.put("level",2);
                            stack_stationL2.add(stationL2Map);
                            //获取二级工位对应的三级工位
                            List<Station> stations = sortingResultStationsService.cloudStations(null, stationNo2, null);
                            for (Station station : stations) {
                                Map<String, Object> linkedHashMap = new LinkedHashMap<>();
                                linkedHashMap.put("stationNo",station.getStationNo());
                                linkedHashMap.put("stationName",""+station.getStationName()+"("+station.getStationNo()+")");
                                linkedHashMap.put("level",3);
                                stack_stationL2.add(linkedHashMap);
                            }
                        }
                    }
                }
            }*/
            //}
            List<Station> stationsList1 = stationService.cloudStations(-3, null, null, 1);
            for (Station station1 : stationsList1) {
                boolean isSortingType = station1.getIsSortingType();//自动分拣工位
                boolean isManualSortingType = station1.getIsManualSortingType();//人工分拣工位
                if (isSortingType || isManualSortingType) {
                    String stationNo1 = station1.getStationNo();
                    String stationName1 = station1.getStationName();
                    int stationType = station1.getStationType();
                    LinkedHashMap<String, Object> hashMap1 = new LinkedHashMap<>();
                    hashMap1.put("stationNo", stationNo1);
                    if (stationType == 1301) {
                        isExistManualSorting = true;
                    }
                    hashMap1.put("stationName", stationName1 + "(" + stationNo1 + ")");
                    hashMap1.put("level", 1);
                    hashMap1.put("stationType", stationType);
                    sort_stationL2.add(hashMap1);
                    List<Station> stationsList2 = stationService.cloudStations(-3, stationNo1, null, 2);
                    for (Station station2 : stationsList2) {
                        String stationNo2 = station2.getStationNo();
                        String stationName2 = station2.getStationName();
                        LinkedHashMap<String, Object> hashMap2 = new LinkedHashMap<>();
                        hashMap2.put("stationNo", stationNo2);
                        hashMap2.put("stationName", stationName2 + "(" + stationNo2 + ")");
                        hashMap2.put("level", 2);
                        hashMap2.put("stationType", station2.getStationType());
                        sort_stationL2.add(hashMap2);
                        List<Station> stationsList3 = stationService.cloudStations(-3, stationNo2, null, 3);
                        for (Station station3 : stationsList3) {
                            String stationNo3 = station3.getStationNo();
                            String stationName3 = station3.getStationName();
                            LinkedHashMap<String, Object> hashMap3 = new LinkedHashMap<>();
                            hashMap3.put("stationNo", stationNo3);
                            hashMap3.put("stationName", stationName3 + "(" + stationNo3 + ")");
                            hashMap3.put("level", 3);
                            hashMap3.put("stationType", station3.getStationType());
                            sort_stationL2.add(hashMap3);
                        }
                    }
                }
            }
            if (type.equals("3")) {
                LinkedHashMap<String, Object> Map1 = new LinkedHashMap<>();
                Map1.put("stationNo", 1);
                Map1.put("stationName", "机器人分拣工位" + "(" + 1 + ")");
                Map1.put("level", 1);
                sort_stationL2.add(Map1);
                LinkedHashMap<String, Object> Map2 = new LinkedHashMap<>();
                Map2.put("stationNo", 2);
                Map2.put("stationName", "桁架分拣工位" + "(" + 2 + ")");
                Map2.put("level", 1);
                sort_stationL2.add(Map2);
            }
        }
        if ("1".equals(type) || "3".equals(type)) {
            if (!isExistManualSorting) {
                addElement(sort_stationL2);
            }
            return JSONUtil.getJson(sort_stationL2);
        } else {
            addElement(stack_stationL2);
            return JSONUtil.getJson(stack_stationL2);
        }

    }

    public void addElement(ArrayList<Map<String, Object>> list) {
        List<Station> stationList = stationService.findAll("from Station where stationType = 1301 and status != -1 ");//stationService.findListByField("stationType", 1301);
        if (stationList.size() > 0) {
            for (Station station : stationList) {
                boolean is_exsit = false;
                for (Map<String, Object> map : list) {
                    String stationNo = StringUtils.getStringValue(map.get("stationNo"));
                    if (stationNo.equals(station.getStationNo())){
                        is_exsit = true;
                        break;
                    }
                }
                if (is_exsit)continue;

                int stationLevel = station.getStationLevel();
                if (stationLevel == 1) {
                    String stationNo1 = station.getStationNo();
                    Map<String, Object> linkedHashMap1 = new LinkedHashMap<>();
                    Map<String, Object> linkedHashMap2 = new LinkedHashMap<>();
                    Map<String, Object> linkedHashMap3 = new LinkedHashMap<>();
                    linkedHashMap1.put("stationNo", stationNo1);
                    linkedHashMap1.put("stationName", station.getStationName() + "(" + stationNo1 + ")");
                    linkedHashMap1.put("level", 1);
                    linkedHashMap1.put("stationType", station.getStationType());
                    list.add(linkedHashMap1);
                    List<Station> station2List = stationService.cloudStations(-2, stationNo1, null, 2);
                    for (Station station2 : station2List) {
                        String stationNo2 = station2.getStationNo();
                        linkedHashMap2.put("stationNo", stationNo2);
                        linkedHashMap2.put("stationName", station2.getStationName() + "(" + stationNo2 + ")");
                        linkedHashMap2.put("level", 2);
                        linkedHashMap2.put("stationType", station2.getStationType());
                        list.add(linkedHashMap2);
                        List<Station> station3List = stationService.cloudStations(-2, stationNo2, null, 3);
                        for (Station station3 : station3List) {
                            linkedHashMap3.put("stationNo", station3.getStationNo());
                            linkedHashMap3.put("stationName", station3.getStationName() + "(" + station3.getStationNo() + ")");
                            linkedHashMap3.put("level", 3);
                            linkedHashMap3.put("stationType", station3.getStationType());
                            list.add(linkedHashMap3);
                        }
                    }
                }
            }
        }
    }

    @RequestMapping("/initSortingResultTree.do")
    @ResponseBody
    /**
     * type 1 返回分拣状态树形查询条件 type 2 返回码盘状态树形查询条件
     */
    public String initSortingResultTree(@RequestBody String type) {

        if ("1".equals(type)) {
            LinkedList<LinkedHashMap<String, Object>> linkedList = new LinkedList();
            LinkedHashMap<String, Object> map1 = new LinkedHashMap<>();
            map1.put("level", 1);
            map1.put("name", "10_配置失败");
            map1.put("code", "10");
            LinkedHashMap<String, Object> map2 = new LinkedHashMap<>();
            map2.put("level", 1);
            map2.put("name", "11_无需分拣");
            map2.put("code", "11");
            LinkedHashMap<String, Object> map3 = new LinkedHashMap<>();
            map3.put("level", 1);
            map3.put("name", "分拣成功");
            map3.put("code", "5,8");
            LinkedHashMap<String, Object> map4 = new LinkedHashMap<>();
            map4.put("level", 2);
            map4.put("name", "5_自动分拣成功");
            map4.put("code", "5");
            LinkedHashMap<String, Object> map5 = new LinkedHashMap<>();
            map5.put("level", 2);
            map5.put("name", "8_人工分拣成功");
            map5.put("code", "8");
            LinkedHashMap<String, Object> map6 = new LinkedHashMap<>();
            map6.put("level", 1);
            map6.put("name", "分拣失败");
            map6.put("code", "3,9,1,2,4,6,7,20,12");
            LinkedHashMap<String, Object> map7 = new LinkedHashMap<>();
            map7.put("level", 2);
            map7.put("name", "3_抓取失败");
            map7.put("code", "3");
            LinkedHashMap<String, Object> map8 = new LinkedHashMap<>();
            map8.put("level", 2);
            map8.put("name", "9_人工分拣失败");
            map8.put("code", "9");
            LinkedHashMap<String, Object> map9 = new LinkedHashMap<>();
            map9.put("level", 2);
            map9.put("name", "1_无工件");
            map9.put("code", "1");
            LinkedHashMap<String, Object> map10 = new LinkedHashMap<>();
            map10.put("level", 2);
            map10.put("name", "2_未识别");
            map10.put("code", "2");
            LinkedHashMap<String, Object> map11 = new LinkedHashMap<>();
            map11.put("level", 2);
            map11.put("name", "4_无法分拣（超出托盘）");
            map11.put("code", "4");
            LinkedHashMap<String, Object> map12 = new LinkedHashMap<>();
            map12.put("level", 2);
            map12.put("name", "6_托盘无法放置该工件（虚拟托盘剩余空间不足）");
            map12.put("code", "6");
            LinkedHashMap<String, Object> map13 = new LinkedHashMap<>();
            map13.put("level", 2);
            map13.put("name", "7_行程受限无法抓取");
            map13.put("code", "7");
            LinkedHashMap<String, Object> map19 = new LinkedHashMap<>();
            map19.put("level", 2);
            map19.put("name", "20_叠件无法抓取");
            map19.put("code", "20");
            LinkedHashMap<String, Object> map20 = new LinkedHashMap<>();
            map20.put("level", 2);
            map20.put("name", "12_码盘失败");
            map20.put("code", "12");
            LinkedHashMap<String, Object> map14 = new LinkedHashMap<>();
            map14.put("level", 1);
            map14.put("name", "强制结束");
            map14.put("code", "98,99");
            LinkedHashMap<String, Object> map15 = new LinkedHashMap<>();
            map15.put("level", 2);
            map15.put("name", "98_自动强制结束");
            map15.put("code", "98");
            LinkedHashMap<String, Object> map16 = new LinkedHashMap<>();
            map16.put("level", 2);
            map16.put("name", "99_手动强制结束");
            map16.put("code", "99");
            LinkedHashMap<String, Object> map17 = new LinkedHashMap<>();
            map17.put("level", 1);
            map17.put("name", "-1_未分拣");
            map17.put("code", "-1");
            linkedList.add(map1);
            linkedList.add(map2);
            linkedList.add(map3);
            linkedList.add(map4);
            linkedList.add(map5);
            linkedList.add(map6);
            linkedList.add(map7);
            linkedList.add(map8);
            linkedList.add(map9);
            linkedList.add(map10);
            linkedList.add(map11);
            linkedList.add(map12);
            linkedList.add(map13);
            linkedList.add(map19);
            linkedList.add(map20);
            linkedList.add(map14);
            linkedList.add(map15);
            linkedList.add(map16);
            linkedList.add(map17);
            return JSONUtil.getJson(linkedList);
        } else {
            LinkedList<LinkedHashMap<String, Object>> linkedList = new LinkedList();
            LinkedHashMap<String, Object> map1 = new LinkedHashMap<>();
            map1.put("level", 1);
            map1.put("name", "码盘成功");
            map1.put("code", "5,8");
            LinkedHashMap<String, Object> map2 = new LinkedHashMap<>();
            map2.put("level", 2);
            map2.put("name", "5_自动码盘成功");
            map2.put("code", "5");
            LinkedHashMap<String, Object> map3 = new LinkedHashMap<>();
            map3.put("level", 2);
            map3.put("name", "8_人工码盘成功");
            map3.put("code", "8");
            LinkedHashMap<String, Object> map4 = new LinkedHashMap<>();
            map4.put("level", 1);
            map4.put("name", "码盘失败");
            map4.put("code", "3,9,1,2,4,6,7,20,12,12,30,9");
            LinkedHashMap<String, Object> map5 = new LinkedHashMap<>();
            map5.put("level", 2);
            map5.put("name", "3_抓取失败");
            map5.put("code", "3");
            LinkedHashMap<String, Object> map6 = new LinkedHashMap<>();
            map6.put("level", 2);
            map6.put("name", "9_人工码盘失败");
            map6.put("code", "9");
            LinkedHashMap<String, Object> map7 = new LinkedHashMap<>();
            map7.put("level", 2);
            map7.put("name", "1_无工件");
            map7.put("code", "1");
            LinkedHashMap<String, Object> map8 = new LinkedHashMap<>();
            map8.put("level", 2);
            map8.put("name", "2_未识别");
            map8.put("code", "2");
            LinkedHashMap<String, Object> map9 = new LinkedHashMap<>();
            map9.put("level", 2);
            map9.put("name", "4_无法码盘（超出托盘）");
            map9.put("code", "4");
            LinkedHashMap<String, Object> map10 = new LinkedHashMap<>();
            map10.put("level", 2);
            map10.put("name", "6_托盘无法放置该工件（虚拟托盘剩余空间不足）");
            map10.put("code", "6");
            LinkedHashMap<String, Object> map11 = new LinkedHashMap<>();
            map11.put("level", 2);
            map11.put("name", "7_行程受限无法抓取");
            map11.put("code", "7");
            LinkedHashMap<String, Object> map14 = new LinkedHashMap<>();
            map14.put("level", 2);
            map14.put("name", "20_叠件无法抓取");
            map14.put("code", "20");
            LinkedHashMap<String, Object> map12 = new LinkedHashMap<>();
            map12.put("level", 2);
            map12.put("name", "12_码盘失败");
            map12.put("code", "12");
            LinkedHashMap<String, Object> map13 = new LinkedHashMap<>();
            map13.put("level", 2);
            map13.put("name", "30_流件");
            map13.put("code", "30");
            linkedList.add(map1);
            linkedList.add(map2);
            linkedList.add(map3);
            linkedList.add(map4);
            linkedList.add(map5);
            linkedList.add(map6);
            linkedList.add(map7);
            linkedList.add(map8);
            linkedList.add(map9);
            linkedList.add(map10);
            linkedList.add(map11);
            linkedList.add(map12);
            linkedList.add(map13);
            linkedList.add(map14);
            return JSONUtil.getJson(linkedList);
        }
    }

    @ResponseBody
    @RequestMapping("/initSortingResultData.do")
    public String initSortingResultData(@RequestBody QueryCondition condition) {
//        Page<Map<String, Object>> mapPage = palletBasicHistoryService.queryAll(condition);
        Page<Map<String, Object>> mapPage = sortingResultsService.queryAll(condition);
        return mapPage.toJson();
    }

    @ResponseBody
    @RequestMapping("/updateSortState.do")
    public void updateSortState(@RequestBody Map<String, Object> map) {

        String sortState = com.tjpd.platform.util.StringUtils.getStringValue(map.get("sort_state"));
        ArrayList<String> ids = (ArrayList<String>) map.get("ids");
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < ids.size(); i++) {
            sb.append("'").append(ids.get(i)).append("',");
        }
        if (ids.size() == 0) {
            return;
        }
        sb.deleteCharAt(sb.length() - 1);
        String sql = "update sorting_result_parts set sorted_state = '" + sortState + "' where id in (" + sb.toString() + ")";
        sortingResultsService.execteSql(sql, null);
    }

    @RequestMapping("/initStationTree2.do")
    @ResponseBody
    /**
     * 已更换托盘查询中工位数据来源
     */
    public String initStationTree() {
        ArrayList<Map<String, Object>> stationL2 = new ArrayList<>();


        List<Station> stationsList1 = stationService.cloudStations(-3, null, null, 1);
        for (Station station1 : stationsList1) {
            boolean isStackType = station1.getIsStackType();//自动码盘工位
            boolean isSortingWithPalletsType = station1.getIsSortingWithPalletsType();//是否带实物托盘的（自动）分拣工位
            boolean isManualSortingType = station1.getIsManualSortingType();//人工分拣工位
            if (isSortingWithPalletsType || isManualSortingType || isStackType) {
                String stationNo1 = station1.getStationNo();
                String stationName1 = station1.getStationName();
                int stationType = station1.getStationType();
                LinkedHashMap<String, Object> hashMap1 = new LinkedHashMap<>();
                hashMap1.put("stationNo", stationNo1);
                hashMap1.put("stationName", stationName1 + "(" + stationNo1 + ")");
                hashMap1.put("level", 1);
                hashMap1.put("stationType", stationType);
                stationL2.add(hashMap1);
                List<Station> stationsList2 = stationService.cloudStations(-3, stationNo1, null, 2);
                for (Station station2 : stationsList2) {
                    String stationNo2 = station2.getStationNo();
                    String stationName2 = station2.getStationName();
                    LinkedHashMap<String, Object> hashMap2 = new LinkedHashMap<>();
                    hashMap2.put("stationNo", stationNo2);
                    hashMap2.put("stationName", stationName2 + "(" + stationNo2 + ")");
                    hashMap2.put("level", 2);
                    hashMap2.put("stationType", station2.getStationType());
                    stationL2.add(hashMap2);
                    List<Station> stationsList3 = stationService.cloudStations(-3, stationNo2, null, 3);
                    for (Station station3 : stationsList3) {
                        String stationNo3 = station3.getStationNo();
                        String stationName3 = station3.getStationName();
                        LinkedHashMap<String, Object> hashMap3 = new LinkedHashMap<>();
                        hashMap3.put("stationNo", stationNo3);
                        hashMap3.put("stationName", stationName3 + "(" + stationNo3 + ")");
                        hashMap3.put("level", 3);
                        hashMap3.put("stationType", station3.getStationType());
                        stationL2.add(hashMap3);
                    }
                }
            }
        }
        addElement(stationL2);
        return JSONUtil.getJson(stationL2);
    }

}

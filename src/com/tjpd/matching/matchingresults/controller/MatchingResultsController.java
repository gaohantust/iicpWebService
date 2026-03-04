package com.tjpd.matching.matchingresults.controller;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson.serializer.SerializerFeature;
import com.tjpd.iicp.log.LogService;
import com.tjpd.matching.matchingresults.dao.MatchingResultsDao;
import com.tjpd.matching.matchingresults.domain.MatchingResults;
import com.tjpd.matching.matchingresults.service.MatchingResultsService;
import com.tjpd.platform.core.BaseController;
import com.tjpd.platform.core.BaseService;
import com.tjpd.platform.page.Page;
import com.tjpd.platform.page.QueryCondition;
import com.tjpd.platform.system.service.DictionaryService;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.platform.util.json.JSONUtil;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.setting.station.service.StationService;
import com.tjpd.sortingMatching.ccs.tasks.controller.SortingTasksController;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * @author hanyubao
 */
@Controller
@RequestMapping("/matchingPalletResult")
public class MatchingResultsController extends BaseController<MatchingResults> {


    private final static org.slf4j.Logger log = LoggerFactory.getLogger(MatchingResultsController.class);//新增
    private final LogService logService = new LogService();

    @Autowired
    private MatchingResultsService matchingResultsService;
    @Autowired
    private DictionaryService dictionaryService;
    @Autowired
    private MatchingResultsDao matchingResultsDao;
    @Autowired
    private StationService stationService;


    @Override
    public BaseService<MatchingResults> getService() {
        return matchingResultsService;
    }

    @RequestMapping("/queryStationName.do")
    @ResponseBody
    public List<Map<String, Object>> queryStationName() {
        // return JSONUtil.getJson(trayTasksService.queryCountBy(id));
        List<Map<String, Object>> stationName = matchingResultsService.queryStationName();
        return stationName;
    }

    @Override
    @RequestMapping("/query.do")
    @ResponseBody
    public String findPage(@RequestBody QueryCondition condition) {
        Page<Map<String, Object>> page = matchingResultsDao.findPage(condition);
        List<Map<String, Object>> data = page.getData();
        for (Map<String, Object> datum : data) {
            String station_no3 = StringUtils.getStringValue(datum.get("station_no3"));
            Station stationByNo = stationService.getStationByNo(station_no3);
            String stationNameNo1 = "";
            if (stationByNo != null){
                Station station1 = stationService.getStationByNo(stationByNo.getStationNoL1());
                stationNameNo1 = station1.getStationName();
            }
            datum.put("station_name",stationNameNo1);
        }
        JSONObject jsonObject = new JSONObject();
        jsonObject.put("rows",data);
        jsonObject.put("total",page.getTotal());
        jsonObject.put("totalPage",1);
        jsonObject.put("pageSize",20);
        jsonObject.put("currentPage",1);
        return JSONUtil.getJson(jsonObject);
    }

    @RequestMapping("/combiningPalletResult.do")
    @ResponseBody
    public String combiningPalletResult(@RequestBody QueryCondition condition) {
        Page<Map<String, Object>> page = matchingResultsDao.combiningPalletResult(condition);
        List<Map<String, Object>> data = page.getData();
        for (Map<String, Object> datum : data) {
            String station_no3 = StringUtils.getStringValue(datum.get("station_no3"));
            Station stationByNo = stationService.getStationByNo(station_no3);
            String stationNameNo1 = "";
            if (stationByNo != null){
                Station station1 = stationService.getStationByNo(stationByNo.getStationNoL1());
                stationNameNo1 = station1.getStationName();
            }
            datum.put("station_name",stationNameNo1);
        }
        JSONObject jsonObject = new JSONObject();
        jsonObject.put("rows",data);
        jsonObject.put("total",page.getTotal());
        jsonObject.put("totalPage",1);
        jsonObject.put("pageSize",20);
        jsonObject.put("currentPage",1);
        return JSONUtil.getJson(jsonObject);
    }
}

package com.tjpd.sorting.stationPartTemplateRealtimes.controller;

import com.tjpd.platform.core.BaseController;
import com.tjpd.platform.core.BaseService;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.platform.util.json.JSONUtil;
import com.tjpd.sorting.stationPartTemplateRealtimes.damain.StationPartTemplateRealtimes;
import com.tjpd.sorting.stationPartTemplateRealtimes.service.StationPartTemplateRealtimesService;
import com.tjpd.sortingMatching.vision.template.TemplateService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;

import java.util.Map;

@Controller
@RequestMapping("/stationPartTemplateRealtimes")
public class StationPartTemplateRealtimesController extends BaseController<StationPartTemplateRealtimes> {
    @Autowired
    private StationPartTemplateRealtimesService stationPartTemplateRealtimesService;
    @Autowired
    private TemplateService templateService;
    /*@Autowired
    private SortingStatService sortingStatService;*/
    @Override
    public BaseService<StationPartTemplateRealtimes> getService() {
        return stationPartTemplateRealtimesService;
    }

    /**
     * 一键同步
     */
    @RequestMapping("/synchronize.do")
    @ResponseBody
    public void synchronize() {
        templateService.handSendPartTemplate();
    }

    /**
     * 工件匹配模版
     * @return
     */
    @RequestMapping(value = "/getPartTemplates.do")
    @ResponseBody
    public String getPartTemplates(@RequestBody Map map) {
        String stationNoL1 = StringUtils.getStringValue(map.get("station_no_l1"));
        String partModel = StringUtils.getStringValue(map.get("part_model"));
        return JSONUtil.getJson(stationPartTemplateRealtimesService.getPartTemplates(stationNoL1,partModel));
    }

    /**
     * 未生成模版的工件
     * @return
     */
    @RequestMapping(value = "/getUnParts.do")
    @ResponseBody
    public String getUnParts(@RequestBody Map map) {
        String stationNoL1 = StringUtils.getStringValue(map.get("station_no_l1"));
        String partModel = StringUtils.getStringValue(map.get("part_model"));
        return JSONUtil.getJson(stationPartTemplateRealtimesService.getUnParts(stationNoL1,partModel));
    }

    /*@RequestMapping("/test.do")
    @ResponseBody
    public void test() {
        long timeMillis = System.currentTimeMillis();
        sortingStatService.executeSortingDetailsPreprocessSQL(new Date(timeMillis),new Date(timeMillis));
        sortingStatService.executeDailySortingTasksPreprocessSQL();
    }*/
}

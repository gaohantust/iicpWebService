package com.tjpd.sortingMatching.palletToBeChanged.controller;

import com.alibaba.fastjson.JSONObject;
import com.tjpd.platform.page.Page;
import com.tjpd.platform.page.QueryCondition;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.sortingMatching.ccs.changePallet.ChangePalletPrintService;
import com.tjpd.sortingMatching.palletBasicHistory.service.PalletBasicHistoryService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/matching/result/print")
public class PrintPalletPartsController {
    @Autowired
    private PalletBasicHistoryService palletBasicHistoryService;
    @Autowired
    private ChangePalletPrintService changePalletPrintService;

    @ResponseBody
    @RequestMapping("/getPrintPalletParts.do")
    public String getPrintPalletContent(@RequestBody QueryCondition condition){
        Page<Map<String, Object>> mapPage = palletBasicHistoryService.queryAll(condition);
        return mapPage.toJson();
    }


    @RequestMapping("/printPalletParts.do")
    @ResponseBody
    public String printPalletParts(@RequestBody Map<String,Object> map) {
        String palletNo = StringUtils.getStringValue(map.get("palletNo"));
        String palletPositionNo = StringUtils.getStringValue(map.get("palletPositionNo"));
        String stationNo = StringUtils.getStringValue(map.get("stationNo"));

        //①　获取三级工位实体。根据三级工位编号调用“BaseService”中的“getStationByNo”方法。
        Station station = palletBasicHistoryService.getStationByNo(stationNo);
        JSONObject object = changePalletPrintService.printPalletParts(palletNo,palletPositionNo,station);
        String responseString = JSONObject.toJSONString(object);
        return responseString;
    }

    /**
     * @desc 已更换托盘预览界面获得数据
     * @param palletNo
     * @return
     */
    @RequestMapping("/getRelativedData.do")
    @ResponseBody
    public Map<String, List<Map<String, Object>>> getRelativedData(@RequestBody String palletNo){
        return palletBasicHistoryService.getRelativedDataZG(palletNo);
    }

}

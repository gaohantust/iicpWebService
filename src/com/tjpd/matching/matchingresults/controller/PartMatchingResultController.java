package com.tjpd.matching.matchingresults.controller;

import com.alibaba.fastjson.JSONObject;
import com.tjpd.platform.exception.BusinessException;
import com.tjpd.platform.page.QueryCondition;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.sortingMatching.sortingResults.domain.SortingResultParts;
import com.tjpd.sortingMatching.sortingResults.service.SortingResultPartsService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletResponse;

@RestController
@RequestMapping("/partMatchResult")
public class PartMatchingResultController {
    @Autowired
    private SortingResultPartsService sortingResultPartsService;
    @RequestMapping("/query.do")
    public String getPartCodingList(@RequestBody QueryCondition condition) {
        return sortingResultPartsService.getPartMatchList(condition, true);
    }
    @RequestMapping(value = "/exportCode.do")
    public void exportCode(@RequestBody JSONObject jsonObject, HttpServletResponse response) {
        sortingResultPartsService.exportCode(jsonObject, response);
    }
    @RequestMapping(value = "/updateSortedStatus.do")
    public void updateSortedStatus(@RequestBody JSONObject jsonObject) {
        String idsArray = jsonObject.getString("ids").replace(" ","");
        String[] split = idsArray.substring(1,idsArray.length()-1).split(",");
        StringBuilder stringBuilder = new StringBuilder();
        for (String s : split) {
            stringBuilder.append("'"+s+"',");
        }
        String ids = stringBuilder.substring(0,stringBuilder.length()-1);
        Integer sorted_state = jsonObject.getInteger("sort_state");
        String sortId = split[0];
        SortingResultParts sortingResultParts = sortingResultPartsService.findByID(sortId);
        String stationNo = sortingResultParts.getStation_no();
        Station stationByNo = sortingResultPartsService.getStationByNo(stationNo);
        int sortingStrategy = stationByNo.getSortingStrategy();
        int sortingStrategyOfSortingType = stationByNo.getSortingStrategyOfSortingType();
        if (sortingStrategyOfSortingType>=50||sortingStrategy>=50){
            //
            throw new BusinessException("error","当前分拣工位为按需分拣策略,不支持该功能操作");
        }
        sortingResultPartsService.updateSortedStatus(ids,sorted_state,split);
    }
}

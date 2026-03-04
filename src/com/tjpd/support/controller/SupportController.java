package com.tjpd.support.controller;

import com.tjpd.platform.util.json.JSONUtil;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.setting.station.service.StationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;

import java.util.ArrayList;
import java.util.List;

/**
 * @className:
 * @description:
 * @createTime: 2023-03-29 11:19
 **/
@Controller
@RequestMapping("/supportController")
public class SupportController {

    @Autowired
    private StationService stationsService;


    @RequestMapping("/findLevelOneStation.do")
    @ResponseBody
    public String findLevelOneStation(){
        List<Station> firstStations = stationsService.cloudStations(1,null,null,1);
        return JSONUtil.getJson(firstStations);
    }

    @RequestMapping("/findLevelTwoStations.do")
    @ResponseBody
    public String findLevelTwoStations(@RequestBody String levelOneStation){
        return JSONUtil.getJson(stationsService.cloudStations(null,levelOneStation,null,2));
    }
}

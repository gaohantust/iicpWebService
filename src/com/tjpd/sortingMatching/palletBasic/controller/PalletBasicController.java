package com.tjpd.sortingMatching.palletBasic.controller;

import com.alibaba.fastjson.JSON;
import com.tjpd.platform.core.BaseController;
import com.tjpd.platform.core.BaseService;
import com.tjpd.platform.util.json.JSONUtil;
import com.tjpd.setting.station.service.StationService;
import com.tjpd.sortingMatching.palletBasic.domain.PalletBasic;
import com.tjpd.sortingMatching.palletBasic.service.PalletBasicService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;

import java.util.Map;


@Controller
@RequestMapping("/palletBasicController")
public class PalletBasicController extends BaseController<PalletBasic> {

    @Autowired
    private PalletBasicService palletBasicService;

    @Override
    public BaseService<PalletBasic> getService() {
        return palletBasicService;
    }

    @Autowired
    private StationService stationService;

    /**
     * 托盘位置管理页面 获取码盘工位
     * @return
     */
    @RequestMapping("/findStation.do")
    @ResponseBody
    public String findStation(){
        return JSONUtil.getJson(palletBasicService.findStation());
    }

    @RequestMapping("/findPalletInformation.do")
    @ResponseBody
    public String findPalletInformation(@RequestBody Map<String,String> map){
        String station_id = map.get("station_id");
        String pallet_position_no = map.get("pallet_position_no");
        return JSONUtil.getJson(palletBasicService.findPalletInformation(station_id,pallet_position_no));
    }

    @RequestMapping("/initPallet.do")
    @ResponseBody
    public String initPallet(@RequestBody String id){
        // 获取当前系统时间
        long currentTime = System.currentTimeMillis();
        stationService.clearPallet(id,1,currentTime);
        return "";
    }
}

package com.tjpd.setting.palletPosition.controller;

import com.tjpd.platform.core.BaseController;
import com.tjpd.platform.core.BaseService;
import com.tjpd.platform.util.json.JSONUtil;
import com.tjpd.setting.palletPosition.domain.PalletPosition;
import com.tjpd.setting.palletPosition.service.PalletPositionService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;

import java.util.List;

@Controller
@RequestMapping("/palletPosition")
public class PalletPositionController extends BaseController<PalletPosition> {
    @Autowired
    private PalletPositionService palletPositionService;
    @Override
    public BaseService<PalletPosition> getService() {
        return palletPositionService;
    }

    //根据托盘类型id查询托盘位置配置表中该托盘类型的托盘
    //修改托盘类型
    @RequestMapping("/findByPalletTypeId.do")
    @ResponseBody
    public String findByPalletTypeId(@RequestBody String palletTypeId) {
       List<PalletPosition> palletPositionList =  palletPositionService.findByPalletTypeId(palletTypeId);
       return JSONUtil.getJson(palletPositionList);
    }
}

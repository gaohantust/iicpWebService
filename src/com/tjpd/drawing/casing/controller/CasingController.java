package com.tjpd.drawing.casing.controller;

import com.tjpd.drawing.casing.domain.Casings;
import com.tjpd.drawing.casing.service.CasingService;
import com.tjpd.platform.core.BaseController;
import com.tjpd.platform.core.BaseService;
import com.tjpd.platform.page.QueryCondition;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;

import java.util.Map;

@Controller
@RequestMapping("/drawing/casing")
public class CasingController extends BaseController<Casings> {

    @Autowired
    private CasingService casingService;

    @Override
    public BaseService<Casings> getService() {
        return casingService;
    }

    /**
     * 页面条件查询
     * @param queryCondition
     * @return
     */
    @RequestMapping("/pageQuery.do")
    @ResponseBody
    public String pageQuery(@RequestBody QueryCondition queryCondition) {

        return casingService.findPage(queryCondition);
    }

    @RequestMapping("/deleteSteelInfo.do")
    @ResponseBody
    public void deleteSteelInfo(@RequestBody String steelId) {
        //TODO 目前只是简单删除了套料图表的 信息 后续根据设计进行完善
        casingService.delete(steelId);
    }

}

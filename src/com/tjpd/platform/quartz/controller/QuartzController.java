package com.tjpd.platform.quartz.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;

import com.tjpd.platform.core.BaseController;
import com.tjpd.platform.core.BaseService;
import com.tjpd.platform.page.QueryCondition;
import com.tjpd.platform.quartz.domain.Quartz;
import com.tjpd.platform.quartz.service.QuartzService;
import com.tjpd.platform.util.json.request.RequestJsonNode;

@Controller
@RequestMapping("/quartz")
public class QuartzController extends BaseController<Quartz> {
    @Autowired
    private QuartzService quartzService;

    @Override
    public BaseService<Quartz> getService() {
        return quartzService;
    }

    @RequestMapping("/findPageExtend.do")
    @ResponseBody
    public String findPageExtend(@RequestBody QueryCondition condition) {
        return quartzService.findPageExtend(condition);
    }

    @RequestMapping("/changeValidate.do")
    @ResponseBody
    public String changeValidate(@RequestJsonNode("id") String id, @RequestJsonNode("state") boolean state) {
        quartzService.updateState(id, state);
        return "";
    }

}

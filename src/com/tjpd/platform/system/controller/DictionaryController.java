package com.tjpd.platform.system.controller;

import com.tjpd.platform.core.BaseController;
import com.tjpd.platform.core.BaseService;
import com.tjpd.platform.system.domain.Dictionary;
import com.tjpd.platform.system.service.DictionaryCacheService;
import com.tjpd.platform.system.service.DictionaryService;
import com.tjpd.platform.util.json.JSONUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;

import java.util.Map;

@Controller
@RequestMapping("/dic")
public class DictionaryController extends BaseController<Dictionary> {
    @Autowired
    private DictionaryService dictionaryService;

    @Override
    public BaseService<Dictionary> getService() {
        return dictionaryService;
    }

    @RequestMapping("/findNext.do")
    @ResponseBody
    public String findNext(@RequestBody String id) {
        return JSONUtil.getJson(dictionaryService.findNext(id));
    }

    @RequestMapping("/enabled.do")
    @ResponseBody
    public String enabled(@RequestBody Map map) {
        dictionaryService.enabled(map);
        DictionaryCacheService.loadDicMap();
        return "";
    }

    @RequestMapping("/findByParentCode.do")
    @ResponseBody
    public String findByParentCode(String code) {
        return JSONUtil.getJson(dictionaryService.findByParentCode(code));
    }

    /**
     * 获取删除数据字典是否有子信息
     *
     * @param id
     * @return
     * @author hexj
     * @date 2019年10月14日
     */
    @RequestMapping("/getSubDic.do")
    @ResponseBody
    public String getSubDic(@RequestBody String id) {
        return dictionaryService.getSubDic(id);
    }

    @RequestMapping("/findByCodeSub.do")
    @ResponseBody
    public String findByCodeSub(@RequestBody String code) {
        return JSONUtil.getJson(dictionaryService.findByCodeSub(code));
    }
}

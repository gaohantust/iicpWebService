package com.tjpd.extension.synxfj;

import com.alibaba.fastjson.JSONObject;
import com.tjpd.platform.core.BaseController;
import com.tjpd.platform.core.BaseService;
import com.tjpd.platform.page.Page;
import com.tjpd.platform.page.QueryCondition;
import com.tjpd.sortingMatching.palletBasicHistory.service.PalletBasicHistoryService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * @author maohaiyang
 * @date 2023/11/3
 */
@Controller
@RequestMapping("/extension/synxfj/print")
public class PrintPalletContentController {
    private static Logger log = LoggerFactory.getLogger(PrintPalletContentController.class);
    @Autowired
    private PalletBasicHistoryService palletBasicHistoryService;
    @Autowired
    private PrintPalletContentService printPalletContentService;


    @ResponseBody
    @RequestMapping("/getPrintPalletContent.do")
    public String getPrintPalletContent(@RequestBody QueryCondition condition){
        Page<Map<String, Object>> mapPage = palletBasicHistoryService.queryAllNx(condition);
        return mapPage.toJson();
    }
  /*  @RequestMapping("/getHistoryPalletByPalletId.do")
    @ResponseBody
    public List<Map<String,Object>> getHistoryPalletByPalletId(@RequestBody String palletNo){
        return palletBasicHistoryService.getHistoryPalletByPalletId(palletNo);
    }*/

    /**
     * @desc 已更换托盘预览界面获得数据
     * @param palletNo
     * @return
     */
    @RequestMapping("/getRelativedData.do")
    @ResponseBody
    public HashMap<String, List<Map<String, Object>>> getRelativedData(@RequestBody String palletNo){
        return palletBasicHistoryService.getRelativedData(palletNo);
    }
    /**
     * @author maohaiyang
     * @date 2023/11/06
     * @param palletNo 托盘编号
     * @desc 重新打印
     * @return String 包含code（0正常，1异常）和message
     */
    @RequestMapping("/printPalletContent.do")
    @ResponseBody
    public String printPalletContent(@RequestBody String palletNo) {
        JSONObject object = printPalletContentService.printPalletContent(palletNo);
        String responseString = JSONObject.toJSONString(object);
        return responseString;
    }
}

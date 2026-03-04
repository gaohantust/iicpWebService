package com.tjpd.sorting.report.controller;

import com.alibaba.fastjson.JSONObject;
import com.tjpd.platform.page.QueryCondition;
import com.tjpd.platform.util.json.JSONUtil;
import com.tjpd.sorting.report.SortingStatService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;

import javax.persistence.EntityManager;
import javax.persistence.PersistenceContext;
import javax.servlet.http.HttpServletResponse;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * @author hanyubao
 */
@Controller
@RequestMapping("/stationSortingResult")
public class SortingStatController {

    @Autowired
    private SortingStatService sortingStatService;
    @PersistenceContext(unitName = "entityManagerFactory")
    protected EntityManager em;


    @RequestMapping("/queryList.do")
    @ResponseBody
    @Transactional(propagation = Propagation.REQUIRED)
    public String queryList(@RequestBody JSONObject jsonObject) {
        List<Map<String, Object>> resultList = new ArrayList<>();
        List<Map<String, Object>> mapList = sortingStatService.executeSortingDetailsPreprocessSQL(jsonObject);//执行分拣明细记录预处理SQL的方法,此方法中会调用其他方法
        resultList.addAll(mapList);
        JSONObject resultJsonObj = new JSONObject();
        resultJsonObj.put("currentPage",1);
        resultJsonObj.put("totalPage",1);
        resultJsonObj.put("total",mapList.size());
        resultJsonObj.put("pageSize",mapList.size());
        resultJsonObj.put("rows",mapList);
        return JSONUtil.getJson(resultJsonObj);
    }

    @RequestMapping("/partCodingDiskStatistics.do")
    @ResponseBody
    public List<Map<String, Object>> partCodingDiskStatistics(@RequestBody QueryCondition condition) {
        List<Map<String, Object>> mapList = sortingStatService.partCodingDiskStatistics(condition);//执行分拣明细记录预处理SQL的方法,此方法中会调用其他方法
        return mapList;
    }

    @RequestMapping(value = "/export.do")
    public void export(@RequestBody JSONObject jsonObject, HttpServletResponse response) {
        //JSONArray jsonArray = jsonObject.getJSONArray("data");
        //type  0工件分拣结果按任务统计  1工件分拣结果按套料图统计 2工件分拣产量统计  3钢板分拣产量统计  4钢板分拣产量按工位统计 5.工件分拣结果查询统计 6工件码盘产量统计
        Integer type = jsonObject.getInteger("type");
        //String successRateAll = jsonObject.getString("successRateAll");//总分拣成功率
        sortingStatService.export(jsonObject, response,type);

    }
}

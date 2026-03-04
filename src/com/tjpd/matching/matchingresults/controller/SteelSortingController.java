package com.tjpd.matching.matchingresults.controller;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.tjpd.platform.page.Filter;
import com.tjpd.platform.page.Page;
import com.tjpd.platform.page.QueryCondition;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.platform.util.excel.Column;
import com.tjpd.platform.util.excel.ExportExcel;
import com.tjpd.sorting.report.SortingStatService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.persistence.EntityManager;
import javax.persistence.PersistenceContext;
import javax.persistence.Query;
import javax.servlet.http.HttpServletResponse;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/steelSorting")
public class SteelSortingController {
    @Autowired
    private SortingStatService sortingStatService;
    @PersistenceContext(unitName = "entityManagerFactory")
    protected EntityManager em;

    @RequestMapping("/doExport.do")
    private void doExport(@RequestBody List<Map<String,Object>> maps,HttpServletResponse response){
        String title = "测试";
        ArrayList<Column> th = new ArrayList<>();
        List<Map<String, Object>> data = new ArrayList<Map<String, Object>>();// 实际使用从DAO中获取
        for (Map<String, Object> map : maps) {
            Map<String, Object> dataMap = new HashMap<>();
            th.add(new Column(StringUtils.getStringValue(map.get("key")), StringUtils.getStringValue(map.get("name"))));
            dataMap.put(StringUtils.getStringValue(map.get("key")), StringUtils.getStringValue(map.get("value")));
            data.add(dataMap);
        }
        ExportExcel ex = new ExportExcel(title, th, data);
        try {
            ex.export(response);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
    @RequestMapping(value = "/exportCode.do")
    public void exportCode(@RequestBody QueryCondition condition, HttpServletResponse response) {

    }
}

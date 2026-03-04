package com.tjpd.sortingMatching.loadplates.service;

import com.tjpd.sortingMatching.loadplates.dao.SynxLoadPlatesDao;
import com.tjpd.sortingMatching.loadplates.domain.SynxLoadPlates;
import com.tjpd.platform.core.BaseDao;
import com.tjpd.platform.core.BaseService;
import com.tjpd.platform.page.Filter;
import com.tjpd.platform.page.QueryCondition;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.platform.util.excel.Column;
import com.tjpd.platform.util.excel.ExportExcel;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import javax.servlet.http.HttpServletResponse;
import java.util.*;

@Service
public class SynxLoadPlatesService extends BaseService<SynxLoadPlates> {
    @Autowired
    private SynxLoadPlatesDao synxLoadPlatesDao;
    @Override
    public BaseDao<SynxLoadPlates> getDao() {
        return synxLoadPlatesDao;
    }

    public List<Map<String,Object>> getByCondition(QueryCondition condition){

        List<Map<String,Object>> loadPlatesList = synxLoadPlatesDao.getByCondition(condition);
        String viewType = "1";
        List<Filter> filters = condition.getFilters();
        Iterator<Filter> iterator = filters.iterator();
        while(iterator.hasNext()){
            Filter filter = iterator.next();
            String property = filter.getProperty();
            Object value = filter.getValue();
            if("viewType".equals(property)){
                viewType = StringUtils.getStringValue(value);
            }
        }

        int bTotal = 0;
        int cTotal = 0;
        int dTotal = 0;
        if(loadPlatesList != null && loadPlatesList.size() > 0){
            for(Map<String,Object> map : loadPlatesList){
                String loadYear = StringUtils.getStringValue(map.get("loadyear"));
                String loadMonth = StringUtils.getStringValue(map.get("loadmonth"));
                String loadWeek = StringUtils.getStringValue(map.get("loadweek"));
                String loadDay = StringUtils.getStringValue(map.get("loadday"));
                String loadStartTimeStr = "";
                if("1".equals(viewType)){
                    loadStartTimeStr = loadYear + "-" + loadMonth + "-" + loadDay;
                }else if("2".equals(viewType)){
                    loadStartTimeStr = loadYear + "-" + loadMonth + "(第" + loadWeek + "周)";
                }else if("3".equals(viewType)){
                    loadStartTimeStr = loadYear + "-" + loadMonth;
                }
                map.put("loadStartTimeStr",loadStartTimeStr);
                int bQty = StringUtils.getIntegerValue(map.get("bqty"));
                int cQty = StringUtils.getIntegerValue(map.get("cqty"));
                int dQty = StringUtils.getIntegerValue(map.get("dqty"));
                int per = StringUtils.getIntegerValue(map.get("per"));
                map.put("qty",bQty+cQty+dQty);
                bTotal += bQty;
                cTotal += cQty;
                dTotal += dQty;
            }
        }
        Map<String,Object> totalMap = new HashMap<>();
        totalMap.put("loadStartTimeStr","总计");
        totalMap.put("bqty",bTotal);
        totalMap.put("cqty",cTotal);
        totalMap.put("dqty",dTotal);
        totalMap.put("qty",bTotal+cTotal+dTotal);
        int total = bTotal + cTotal + dTotal;
        int perTotal = 0;
        if(total != 0){
            perTotal = Math.round((float) (dTotal * 100) / total);
        }
        totalMap.put("per",perTotal);
        loadPlatesList.add(totalMap);

        return loadPlatesList;
    }

    public void export(QueryCondition condition, HttpServletResponse response) {
        try {
            List<Map<String, Object>> rowsList = getByCondition(condition);
            if(rowsList != null && rowsList.size() > 0){
                for(Map<String, Object> map : rowsList){
                    String perStr = StringUtils.getStringValue(map.get("per"));
                    map.put("per",perStr + "%");
                }
            }

            String title ="上料钢板数量统计表";
            List<com.tjpd.platform.util.excel.Column> column = new ArrayList<>();
            column.add(new Column("no", "序号"));
            column.add(new Column("loadStartTimeStr","上料时间"));
            column.add(new Column("bqty","无钢板数量"));
            column.add(new Column("cqty","叠料钢板数量"));
            column.add(new Column("dqty","正常钢板数量"));
            column.add(new Column("qty","上料钢板总数"));
            column.add(new Column("per","正常上料率"));

            ExportExcel excel = new ExportExcel(title, column, rowsList);
            excel.export(response);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}

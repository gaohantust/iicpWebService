package com.tjpd.sortingMatching.sortingResults.service;

import com.tjpd.platform.core.BaseDao;
import com.tjpd.platform.core.BaseService;
import com.tjpd.platform.page.Page;
import com.tjpd.platform.page.QueryCondition;
import com.tjpd.platform.util.excel.Column;
import com.tjpd.platform.util.excel.ExportExcel;
import com.tjpd.sortingMatching.sortingResults.dao.ManufactureResultDao;
import com.tjpd.sortingMatching.sortingResults.domain.SortingResultParts;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import javax.servlet.http.HttpServletResponse;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;

@Service
public class ManufactureResultService  extends BaseService<SortingResultParts> {
    @Autowired
    private ManufactureResultDao manufactureResultDao;
    @Override
    public BaseDao<SortingResultParts> getDao() {
        return manufactureResultDao;
    }

    public void exportManufactureResult(QueryCondition queryCondition, HttpServletResponse response) {
        queryCondition.setPageSize(-1);
        Page<Map<String, Object>> manufactureResultList = manufactureResultDao.findPage(queryCondition);
        List<Map<String, Object>> data = manufactureResultList.getData();
        List<Map<String, Object>> datas = new ArrayList<>();
        SimpleDateFormat simpleDateFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        if (null != data && data.size() > 0) {
            for (int i = 0; i < data.size(); i++) {
                Map<String, Object> objectMap = data.get(i);
                Date start_timeStr = (Date) objectMap.get("start_time");
                Date end_timeStr = (Date) objectMap.get("end_time");
                if (start_timeStr != null) {
                    String formattedStartTime = simpleDateFormat.format(start_timeStr);
                    objectMap.put("start_time", formattedStartTime);
                }
                if (end_timeStr != null) {
                    String formattedStartTime = simpleDateFormat.format(end_timeStr);
                    objectMap.put("end_time", formattedStartTime);
                }
                datas.add(objectMap);
            }
        }
        String title = "工件生产结果查询详情";
        List<Column> cs = new ArrayList<>();
        cs.add(new Column("no", "序号"));
        cs.add(new Column("part_no", "工件编号"));
        cs.add(new Column("part_model", "工件型号"));
        cs.add(new Column("station_name", "工位名称"));
        cs.add(new Column("station_no", "一级工位编号"));
        cs.add(new Column("process_name", "工序名称"));
        cs.add(new Column("size_type_name", "尺寸类型"));
        cs.add(new Column("sorted_state_str", "生产结果"));
        cs.add(new Column("start_time", "开始时间"));
        cs.add(new Column("end_time", "结束时间"));
        ExportExcel excel = new ExportExcel(title, cs, datas);
        try {
            excel.export(response);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}

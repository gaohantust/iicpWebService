package com.tjpd.sorting.stationPartTemplateRealtimes.service;

import com.tjpd.drawing.standardParts.domain.StandardParts;
import com.tjpd.drawing.standardParts.service.StandardPartsService;
import com.tjpd.iicp.log.LogService;
import com.tjpd.platform.core.BaseDao;
import com.tjpd.platform.core.BaseService;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.platform.util.json.JSONUtil;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.setting.station.service.StationService;
import com.tjpd.sorting.stationPartTemplateRealtimes.damain.StationPartTemplateRealtimes;
import com.tjpd.sorting.stationPartTemplateRealtimes.dao.StationPartTemplateRealtimesDao;
import com.tjpd.sortingMatching.vision.template.TemplateService;
import net.sf.json.JSONArray;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class StationPartTemplateRealtimesService extends BaseService<StationPartTemplateRealtimes> {

    protected final static org.slf4j.Logger log = LoggerFactory.getLogger(StationPartTemplateRealtimesService.class);
    private final LogService logService = new LogService();

    @Autowired
    private StationPartTemplateRealtimesDao stationPartTemplateRealtimesDao;
    @Autowired
    private StationService stationsService;
    @Autowired
    private StandardPartsService standardPartsService;
    @Autowired
    private TemplateService templateService;

    @Override
    public BaseDao<StationPartTemplateRealtimes> getDao() {
        return stationPartTemplateRealtimesDao;
    }

    //连表查询，工位工件模板实时表”中在工位表配置了“视觉模板共享文件夹根目录的数据
    private List<Map<String, Object>> findData() {
        return stationPartTemplateRealtimesDao.findData();
    }


    public List<Map<String, Object>> getFile(File f) {
        List<Map<String, Object>> allList = new ArrayList<>();
        File[] fList = f.listFiles();

        for (int i = 0; i < fList.length; i++) {
            if (fList[i].isDirectory() == true) {
                List<Map<String, Object>> allList1 = getFile(fList[i]);
                allList.addAll(allList1);
            } else {
                List<Station> sanyStationsList = stationsService.getNeedTemplate();
                List<String> stringList = new ArrayList<>();
                for (Station stations : sanyStationsList) {
                    String station_no = stations.getStationNo();
                    stringList.add(station_no);
                }
                Map<String, Object> a = new HashMap<>();
                String[] pathList = fList[i].getAbsolutePath().split("\\\\");
                String station_id = pathList.length < 5 ? "" : pathList[4];
                a.put("station_id", station_id);
                a.put("part_model", pathList.length < 6 ? "" : pathList[5].contains(".") ? pathList[5].substring(0, pathList[5].lastIndexOf(".")) : pathList[5]);

                if (stringList.contains(station_id)) {
                    allList.add(a);
                }
            }
        }
        return allList;
    }


    public Integer getTemplateInfoQuantity(String task_no, String stationNoL1) {
        return stationPartTemplateRealtimesDao.getTemplateInfoQuantity(task_no, stationNoL1);
    }

    public List<String> getOldestTemplateMissionNo(int limit, String stationNoL1) {
        return stationPartTemplateRealtimesDao.getOldestTemplateMissionNo(limit, stationNoL1);
    }

    public List<StationPartTemplateRealtimes> getTemplateInfoByMission(List<String> task_no, String stationNoL1) {
        return stationPartTemplateRealtimesDao.getTemplateInfoByMission(task_no, stationNoL1);
    }

    public List<Map<String, Object>> getOtherTemplateInfoByMission(List<String> task_no, String stationNoL1) {
        return stationPartTemplateRealtimesDao.getOtherTemplateInfoByMission(task_no, stationNoL1);
    }

    public void deleteTemplateInfo(List<String> task_nos) {
        stationPartTemplateRealtimesDao.deleteTemplateInfo(task_nos);
    }


    public StationPartTemplateRealtimes findByStationIdAndPartModel(String stationNoL1, String part_model) {
        return stationPartTemplateRealtimesDao.findByStationIdAndPartModel(stationNoL1,part_model);
    }

    public void deleteRealTimesData(){
        stationPartTemplateRealtimesDao.deleteRealTimesData();
    }

    // 主页 获取工件匹配模版数据列表
    public List<Map<String, Object>>  getPartTemplates(String stationNoL1,String partModel) {
        String sql = "select pt.id,sp.id part_model,-1 selected,sp.status from station_part_template_realtimes pt left join standard_parts sp on pt.part_model = sp.id" +
                " where pt.station_id =:station_id and sp.parse_status = 2 ";
        Map<String, Object> queryMap = new HashMap<String,Object>();
        queryMap.put("station_id",stationNoL1);
        if (StringUtils.isNotEmpty(partModel)){
            sql += " and pt.part_model like '%"+partModel+"%'  ";
        }
        sql += " order by pt.entity_createdate desc  ";
        return findListBySql(sql, queryMap);
    }

    // 主页 获取未生成模版的工件
    public List<Map<String, Object>> getUnParts(String stationNoL1,String partModel) {
        String  sql = "select sp.id,-1 selected,part_model,status from standard_parts sp " +
                " where  sp.parse_status = 2 and sp.id not in (select pt.part_model from station_part_template_realtimes pt left join standard_parts sp on pt.part_model = sp.id " +
                " where pt.station_id =:station_id and sp.parse_status = 2 ) ";
        Map<String, Object> queryMap = new HashMap<String,Object>();
        queryMap.put("station_id",stationNoL1);
        if (StringUtils.isNotEmpty(partModel)){
            sql += " and sp.id like '%"+partModel+"%'  ";
        }
        sql += " order by status desc  ";
        return findListBySql(sql, queryMap);
    }
    public void deleteByStationIdAndPartModel(String stationNo, String part_model) {
        stationPartTemplateRealtimesDao.deleteByStationIdAndPartModel(stationNo,part_model);
    }
}

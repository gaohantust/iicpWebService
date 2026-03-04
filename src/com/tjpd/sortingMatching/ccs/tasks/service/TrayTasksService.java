package com.tjpd.sortingMatching.ccs.tasks.service;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.tjpd.iicp.log.LogService;
import com.tjpd.matching.matchingpartrealtimes.service.MatchingPartRealtimesService;
import com.tjpd.matching.sourcepalletpartmodeldetail.dao.SourcePalletPartModelDetailDao;
import com.tjpd.matching.sourcepallet.SourcePalletPartModelDetailService;
import com.tjpd.matching.taskLayers.service.TaskLayersService;
import com.tjpd.matching.tasksourcepallets.domain.TaskSourcePallets;
import com.tjpd.matching.tasksourcepallets.service.TaskSourcePalletsService;
import com.tjpd.matching.tasktargetpallets.service.TaskTargetPalletsService;
import com.tjpd.platform.core.BaseDao;
import com.tjpd.platform.core.BaseService;
import com.tjpd.platform.exception.BusinessException;
import com.tjpd.platform.page.Page;
import com.tjpd.platform.page.QueryCondition;
import com.tjpd.platform.system.service.DictionaryService;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.setting.station.service.StationService;
import com.tjpd.setting.stationPalletRelations.service.StationPalletRelationService;
import com.tjpd.sortingMatching.ccs.receiveTask.domain.Tasks;
import com.tjpd.sortingMatching.ccs.tasks.dao.SortingTasksDao;
import com.tjpd.sortingMatching.ccs.tasks.dao.TrayTasksDao;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class TrayTasksService extends BaseService<Tasks> {
    private final static org.slf4j.Logger log = LoggerFactory.getLogger(TrayTasksService.class);//新增
    private final LogService logService = new LogService();
    @Autowired
    private TrayTasksDao trayTasksDao;//生产任务表

    @Autowired
    private TaskSourcePalletsService taskSourcePalletsService;

    @Autowired
    private TaskTargetPalletsService taskTargetPalletsService;

    @Autowired
    private SourcePalletPartModelDetailService sourcePalletPartModelDetailService;

    @Autowired
    private MatchingPartRealtimesService matchingPartRealtimesService;
    @Autowired
    private TaskLayersService taskLayersService;
    @Autowired
    private StationService stationService;
    @Autowired
    private StationPalletRelationService stationPalletRelationService;
    @Autowired
    private DictionaryService dictionaryService;

    @Override
    public BaseDao<Tasks> getDao() {
        return trayTasksDao;
    }

    public List<Map<String, Object>> queryCountBy(JSONObject data) {
        List<Map<String, Object>> mapPage = trayTasksDao.queryCountBy(data);
        return mapPage;
    }

    public Page<Map<String, Object>> queryList(JSONObject jsonObject) {
        Page<Map<String, Object>> mapPage = trayTasksDao.queryList(jsonObject);
        return mapPage;
    }

    public void finish(String taskNo) {
        trayTasksDao.finish(taskNo);
    }

    public List<Map<String, Object>> queryStationName() {
        List<Station> stations = stationService.cloudStations(1, null,null, 3);
        ArrayList<Map<String, Object>> mapList = new ArrayList<>();
        for (Station station : stations) {
            String stationNo3 = station.getStationNo();
            String stationNo1 = station.getStationNoL1();
            String stationName3 = station.getStationName();
            String stationNameL1 = station.getStationNameL1();
            HashMap<String, Object> map = new HashMap<>();
            map.put("station_name", stationNameL1 + "," + stationName3 + "," + stationNo3);
            map.put("station_no", stationNo3);
            mapList.add(map);
        }
        /*List<Map<String, Object>> maps = trayTasksDao.queryStationName();
        for (Map<String, Object> map : maps) {
            String station_name3 = map.get("station_name").toString();
            String station_no3 = map.get("station_no").toString();
            Station station = stationService.getStationByNo(station_no3);
            String stationNameL1 = station.getStationNameL1();
            map.remove("station_name");
            map.put("station_name",stationNameL1+","+station_name3);
        }*/
        return mapList;
    }

    public List<Map<String, Object>> queryInfo(String stationNo3) {
        //List<List<Map<String, Object>>> mapArrayList = new ArrayList<>();
        List<Map<String, Object>> boxList = new ArrayList<>();
        //查的是task_no  source_pallet_position_no   source_pallet_no   target_pallet_no  source_pallet_status
        List<Map<String, Object>> mapList = stationPalletRelationService.queryInfo(stationNo3);
        //List<Map<String, Object>> queryList = taskSourcePalletsService.queryInfo(task_no);//托盘位置、托盘编号的集合
        //每个来料托盘
        for (Map<String, Object> map : mapList) {
            //spr.source_pallet_position_no,spr.source_pallet_no,spr.task_no,spr.target_pallet_no,spr.source_pallet_status
            HashMap<String, Object> queryMap = new HashMap<>();//托盘位置、托盘编号、表格数据的map集合
            Integer totalCount = 0;//当前工件数量（总的该托盘的工件数量）
            String pallet_execute_status = StringUtils.getStringValue(map.get("source_pallet_status"));
            String status = StringUtils.getStringValue(map.get("status"));
            //String ccsPalletNo = StringUtils.getStringValue(map.get("ccs_pallet_no"));
            String palletState = StringUtils.getStringValue(map.get("pallet_state"));
            String ccs_pallet_no = StringUtils.getStringValue(map.get("ccs_pallet_no"));
            String source_pallet_status = dictionaryService.replace("pallet_execute_status",pallet_execute_status);
            String pallet_state = dictionaryService.replace("pallet_state",status);//就绪状态
            String standard_status = dictionaryService.replace("standard_status",palletState);//托盘位置状态
            String task_no = StringUtils.getStringValue(map.get("task_no"));

            if (task_no == null || "".equals(task_no)){
                task_no = "";
            }
            //pb.status,pb.ccs_pallet_no,pp.pallet_state
            queryMap.put("task_no", task_no);//任务编号
            queryMap.put("source_pallet_status", pallet_execute_status);//托盘执行状态
            queryMap.put("source_pallet_statusStr", source_pallet_status);//托盘执行状态
            queryMap.put("pallet_state", pallet_state);//就绪状态
            queryMap.put("pallet_state_code", status);//就绪状态
            queryMap.put("standard_status", standard_status);//托盘位置状态
            queryMap.put("ccs_pallet_no", ccs_pallet_no);//中控托盘编号
            queryMap.put("source_pallet_no", StringUtils.getStringValue(map.get("source_pallet_no")));//托盘编号
            queryMap.put("target_pallet_no", StringUtils.getStringValue(map.get("target_pallet_no")));//目标托盘编号
            queryMap.put("source_pallet_position_no", StringUtils.getStringValue(map.get("source_pallet_position_no")));//托盘位置
            queryMap.put("isShowData",map.get("isShowData"));


            String source_pallet_no = StringUtils.getStringValue(map.get("source_pallet_no"));
            // 获取来料托盘剩余工件信息
           //：0上次任务结束后来料托盘剩余数量,1待分拣数量,2已分拣数量,3托盘中剩余工件数量
            Map<String, Integer[]> currentSourcePalletData = sourcePalletPartModelDetailService.getSourcePalletRemainingPartQty(source_pallet_no);
            if (currentSourcePalletData != null) {
                List<Map<String, String>> formDataList = new ArrayList<>();
                for (String partModel : currentSourcePalletData.keySet()) {
                    //该来料托盘每个工件型号的（0上次任务结束后来料托盘剩余数量,1待分拣数量,2已分拣数量,3托盘中剩余工件数量）
                    HashMap<String, String> formDataMap = new HashMap<>();//表格数据
                    Integer total = currentSourcePalletData.get(partModel)[0];
                    totalCount += total;
                    Integer unsortedNum = currentSourcePalletData.get(partModel)[1];
                    //Integer sortedNum = currentSourcePalletData.get(partModel)[2];
                    Integer successNum = currentSourcePalletData.get(partModel)[4];
                    Integer failNum = currentSourcePalletData.get(partModel)[5];

                    formDataMap.put("partModel", partModel);//工件型号
                    formDataMap.put("total", String.valueOf(total));//总数量
                    formDataMap.put("unsortedNum", String.valueOf(unsortedNum));//待分拣数量
                    formDataMap.put("successNum", String.valueOf(successNum));//成功分拣数量
                    formDataMap.put("failNum", String.valueOf(failNum));//失败分拣数量
                    formDataList.add(formDataMap);
                }
                queryMap.put("formDataList", formDataList);
                queryMap.put("totalCount", totalCount);//当前工件数量
            } else {
                List<Map<String, String>> formDataList = new ArrayList<>();//表格数据（空表）
                queryMap.put("totalCount", totalCount);//当前工件数量
                queryMap.put("formDataList", formDataList);
            }
            boxList.add(queryMap);
        }
        //mapArrayList.add(boxList);
        return boxList;
    }

    public List<Map<String, Object>> queryInfo2(String stationNo3) {
        // List<List<Map<String, Object>>> mapArrayList = new ArrayList<>();
        List<Map<String, Object>> boxList = new ArrayList<>();
        //Tasks station_no3 = trayTasksDao.findByField("station_no3", stationNo3);
        List<Map<String, Object>> taskListMap = trayTasksDao.getTaskNoAndTaskStatusByStationno3(stationNo3);
        if (null != taskListMap && 0 != taskListMap.size()) {
            for (Map<String, Object> map : taskListMap) {
                String task_no = StringUtils.getStringValue(map.get("task_no"));
                List<Map<String, Object>> queryList = taskTargetPalletsService.queryInfo(task_no);//托盘位置、托盘编号,状态的集合
                for (Map<String, Object> map2 : queryList) {
                    //target_ccs_pallet_no" +
                    //                "pp.pallet_state,status
                    HashMap<String, Object> queryMap = new HashMap<>();//托盘位置、托盘编号、表格数据的map集合
                    queryMap.put("task_no", task_no);//任务编号
                    String standard_status = dictionaryService.replace("standard_status", StringUtils.getStringValue(map2.get("pallet_state")));
                    queryMap.put("standard_status",standard_status );//托盘位置状态
                    queryMap.put("target_ccs_pallet_no", StringUtils.getStringValue(map2.get("target_ccs_pallet_no")));//中控托盘
                    queryMap.put("target_pallet_position_no", StringUtils.getStringValue(map2.get("target_pallet_position_no")));//托盘位置
                    queryMap.put("target_pallet_status", map2.get("target_pallet_status"));//托盘执行状态
                    String pallet_state = dictionaryService.replace("pallet_state", StringUtils.getStringValue(map2.get("status")));
                    queryMap.put("pallet_state", pallet_state);//托盘就绪状态
                    String target_pallet_no = StringUtils.getStringValue(map2.get("target_pallet_no"));
                    queryMap.put("target_pallet_no", target_pallet_no);//托盘编号
                    Object count = matchingPartRealtimesService.queryInfo(task_no, StringUtils.getStringValue(map2.get("target_pallet_no")));//当前工件数量
                    queryMap.put("count",StringUtils.getIntegerValue(count));
                    List<Map<String, Object>> formData = matchingPartRealtimesService.queryFormData(task_no,target_pallet_no);//表格数据集合
                    queryMap.put("formData", formData);
                    boxList.add(queryMap);
                }
            }
        }
        /*if (station_no3 != null) {
            String task_no = station_no3.getTask_no();
            List<Map<String, Object>> queryList = taskTargetPalletsService.queryInfo(task_no);//托盘位置、托盘编号,状态的集合
            for (Map<String, Object> map : queryList) {
                //target_ccs_pallet_no" +
                //                "pp.pallet_state,status
                HashMap<String, Object> queryMap = new HashMap<>();//托盘位置、托盘编号、表格数据的map集合
                queryMap.put("task_no", task_no);//任务编号
                String standard_status = dictionaryService.replace("standard_status", StringUtils.getStringValue(map.get("pallet_state")));
                queryMap.put("standard_status",standard_status );//托盘位置状态
                queryMap.put("target_ccs_pallet_no", StringUtils.getStringValue(map.get("target_ccs_pallet_no")));//中控托盘
                queryMap.put("target_pallet_position_no", StringUtils.getStringValue(map.get("target_pallet_position_no")));//托盘位置
                queryMap.put("target_pallet_status", map.get("target_pallet_status"));//托盘执行状态
                String pallet_state = dictionaryService.replace("pallet_state", StringUtils.getStringValue(map.get("status")));
                queryMap.put("pallet_state", pallet_state);//托盘就绪状态
                queryMap.put("target_pallet_no", StringUtils.getStringValue(map.get("target_pallet_no")));//托盘编号
                Object count = matchingPartRealtimesService.queryInfo(task_no, StringUtils.getStringValue(map.get("target_pallet_no")));//当前工件数量
                queryMap.put("count",StringUtils.getIntegerValue(count));
                List<Map<String, Object>> formData = matchingPartRealtimesService.queryFormData(task_no);//表格数据集合
                queryMap.put("formData", formData);

                boxList.add(queryMap);
            }
            // mapArrayList.add(boxList);
        }*/
        return boxList;
    }

    public void updateStatusByTaskNo(String taskNo,int status) {
        trayTasksDao.updateStatusByTaskNo(taskNo,status);
    }

    public JSONObject queryCombiningLayerInfo(JSONObject data) {
        return trayTasksDao.queryCombiningLayerInfo(data);
    }

    public String deleteTask(String taskNo){
        //查询生产任务表目标托盘表中是否存在不为2已完成的托盘信息
        boolean taskTargetPallets = taskTargetPalletsService.findTaskTargetPallets(taskNo);
        if (taskTargetPallets){
            return "配盘系统未接收到安全标志信号，任务不可删除。";
        }
        //先删除任务表中数据
        this.delete(taskNo);
        //在删除任务层数表中的数据
        taskLayersService.deleteByTaskNo(taskNo);
        //删除实时表中对应的数据
        matchingPartRealtimesService.deleteByTaskNo(taskNo);
        return "删除成功！";
    }
}

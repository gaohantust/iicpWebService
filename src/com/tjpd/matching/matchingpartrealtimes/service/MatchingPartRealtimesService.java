package com.tjpd.matching.matchingpartrealtimes.service;

import com.tjpd.matching.matchingpartrealtimes.dao.MatchingPartRealtimesDao;
import com.tjpd.matching.matchingpartrealtimes.domain.MatchingPartRealtimes;
import com.tjpd.matching.sourcepalletpreplan.domain.SourcePalletPreplan;
import com.tjpd.matching.tasktargetpallets.domain.TaskTargetPallets;
import com.tjpd.platform.core.BaseDao;
import com.tjpd.platform.core.BaseService;
import com.tjpd.platform.page.Page;
import com.tjpd.platform.page.QueryCondition;
import com.tjpd.platform.util.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * @author zhangyong
 * @date 2023/9/26 16:25
 */
@Service
public class MatchingPartRealtimesService  extends BaseService<MatchingPartRealtimes> {
    @Autowired
    private MatchingPartRealtimesDao matchingPartRealtimesDao;
    @Override
    public BaseDao<MatchingPartRealtimes> getDao() {
        return matchingPartRealtimesDao;
    }

    public List<MatchingPartRealtimes> getMatchingPartRealtimes(String partModel,Integer sortNo,
                                                                String taskNo,String stationNo3,String sourcePalletNo,
                                                                String targetPalletNo,Integer status,boolean isEqualsStatus){
        return matchingPartRealtimesDao.getMatchingPartRealtimes(partModel,sortNo,taskNo,stationNo3,sourcePalletNo,
                targetPalletNo,status,isEqualsStatus);
    }

    /**
     * 任务剩余工件数量
     * @param layer_number 层数
     * @param task_no 任务编号
     */
    public Map<String, Integer> findUpFollowPartModel(int layer_number, String task_no){
        HashMap<String, Integer> map = new HashMap<>();
        List<Map<String, Object>> upFollowPartModel = matchingPartRealtimesDao.findUpFollowPartModel(layer_number, task_no);
        for (Map<String, Object> stringObjectMap : upFollowPartModel) {
            String partModel = StringUtils.getStringValue(stringObjectMap.get("part_model"));
            Integer number = StringUtils.getIntegerValue(stringObjectMap.get("number"));
            map.put(partModel,number);
        }
        return map;
    }

    public Object queryInfo(String task_no, String target_pallet_no) {
        Object result = matchingPartRealtimesDao.queryInfo(task_no, target_pallet_no);
        return result;
    }

    public List<Map<String, Object>> queryFormData(String task_no,String target_pallet_no) {
        List<Map<String, Object>> mapList = matchingPartRealtimesDao.queryFormData(task_no,target_pallet_no);
        return mapList;
    }
    /**
     * @author maohaiyang
     * @date 2023/10/24
     */
    public void deleteByTaskNo(String taskNo) {
        matchingPartRealtimesDao.deleteByTaskNo(taskNo);
    }

    public MatchingPartRealtimes queryMatchingPartRealTime(String stationNo,String sort_number) {
        MatchingPartRealtimes matchingPartRealtimes = matchingPartRealtimesDao.queryMatchingPartRealTime(stationNo, sort_number);
        return matchingPartRealtimes;
    }

    public List<Map<String, Object>> queryPartModel(String palletNo, String taskNo) {
        List<Map<String, Object>> mapList = matchingPartRealtimesDao.queryPartModel(palletNo,taskNo);
        return mapList;
    }

    public List<Map<String, Object>> queryListByStatus(String task_no,String station_no3) {
        return matchingPartRealtimesDao.queryListByStatus(task_no,station_no3);
    }
    public List<Map<String, Object>> queryListByStatus(String task_no) {
        return matchingPartRealtimesDao.queryListByStatus(task_no);
    }
    public List<Map<String, Object>> queryGrabType(String task_no) {
        return matchingPartRealtimesDao.queryGrabType(task_no);
    }

    public void updByPalletNo(String no,String name) {
        matchingPartRealtimesDao.updByPalletNo(no,name);
    }

    public List<Map<String, Object>> querySortingData(String task_no,Integer status) {
        List<Map<String, Object>> mapList = matchingPartRealtimesDao.querySortingData(task_no, status);
        return mapList;
    }

    public void updByTaskNoAndStatus(String task_no, Integer task_status) {
        matchingPartRealtimesDao.updByTaskNoAndStatus(task_no,task_status);
    }

    public void updateIsUsedByTaskNoAndSourcePalletNo(String task_no, String sourcePalletNo, String oldUsedStatus, String newUsedStatus) {
        matchingPartRealtimesDao.updateIsUsedByTaskNoAndSourcePalletNo(task_no,sourcePalletNo,oldUsedStatus,newUsedStatus);
    }

    public List<Map<String, Object>> findByTPNAndMatchStatus(String pallet_no, int status) {
        return matchingPartRealtimesDao.findByTPNAndMatchStatus(pallet_no, status);
    }

    public List<Map<String,Object>> queryPartList(String task_no,String station_no,Integer status) {
        return matchingPartRealtimesDao.queryPartList(task_no,station_no,status);
    }

    /**
     *
     * @param basicPalletNo “托盘基础信息实体”的托盘编号
     * @param targetPalletNo 目标托盘基础信息实体”的托盘编号
     * @param task_no  生产任务实体的任务编号。
     * @return
     */
    public List<Map<String, Object>> getPartsList(String basicPalletNo, String targetPalletNo, String task_no) {
        return matchingPartRealtimesDao.getPartsList(basicPalletNo, targetPalletNo, task_no);
    }

    public List<Map<String, Object>> queryByCondition(String task_no, String partType, int status) {
        return matchingPartRealtimesDao.queryByCondition(task_no,partType,status);
    }

    public void updateByCondition(String parentId, String id, int status1,String task_no,int grabType,String partSizeTypes,int status2) {
        matchingPartRealtimesDao.updateByCondition(parentId,id,status1,task_no,grabType,partSizeTypes,status2);
    }

    public List<Map<String, Object>> findByCondition(String task_no, String source_pallet_no) {
        return matchingPartRealtimesDao.findByCondition(task_no,source_pallet_no);
    }

    public List<Map<String, Object>> getMarchSuccCount(String task_no,String stationNo, String source_pallet_no, int i,String isUsed) {
        return matchingPartRealtimesDao.getMarchSuccCount(task_no,stationNo, source_pallet_no, i,isUsed);
    }

    public List<Map<String, Object>> getPartsSizeListMap(String task_no, String partSizeTypeNos, int matchingStatus) {
        return matchingPartRealtimesDao.getPartsSizeListMap(task_no, partSizeTypeNos, matchingStatus);
    }

    public List<Map<String, Object>> queryByLayerNumberAndPartType(String task_no, String partSizeTypeNos) {
        return matchingPartRealtimesDao.queryByLayerNumberAndPartType(task_no,partSizeTypeNos);
    }

    public void updateMatchingPartRealtime(ArrayList<String> updateMatchingPartRealtimeIDList) {
        matchingPartRealtimesDao.updateMatchingPartRealtime(updateMatchingPartRealtimeIDList);
    }

    public List<Map<String, Object>> queryByPartModel(String task_no, String station_no3, int status) {
        return matchingPartRealtimesDao.queryByPartModel(task_no,station_no3,status);
    }

    public void updByCondition(int preplan_sortable, String source_pallet_no, String source_pallet_position_no, String source_ccs_pallet_no, String target_pallet_no, String target_pallet_position_no, String target_ccs_pallet_no, String task_no, String station_no3, String part_model,int qty) {
        matchingPartRealtimesDao.updByCondition(preplan_sortable,source_pallet_no,source_pallet_position_no,source_ccs_pallet_no,target_pallet_no,target_pallet_position_no,target_ccs_pallet_no,task_no,station_no3,part_model,qty);
    }

    public void updateDataByextErnalPartModel(Map<String, Object> map) {
        matchingPartRealtimesDao.updateDataByextErnalPartModel(map);
    }

    public List<SourcePalletPreplan> queryByTaskNoAndStationNoAndPreplanStatus(String task_no, String station_no3, int preplan_sortable) {
        List<Map<String, Object>> mapList = matchingPartRealtimesDao.queryByTaskNoAndStationNoAndPreplanStatus(task_no,station_no3,preplan_sortable);
        List<SourcePalletPreplan> palletPreplanArrayList = new ArrayList<>();
        Map<String,Integer> partModelQtyMap = new HashMap<>();
        Map<String,Integer> partModelSizeTypeMap = new HashMap<>();
        for(Map<String, Object> map : mapList){
            String part_model = StringUtils.getStringValue(map.get("part_model"));
            Integer partModelQty = StringUtils.getIntegerValue(map.get("qty"));
            int size_type_no = StringUtils.getIntegerValue(map.get("size_type_no"));
            if (part_model.contains("$$")){
                part_model = part_model.split("\\$\\$")[0];
            }
            if(partModelQtyMap.containsKey(part_model)){
                partModelQty += partModelQtyMap.get(part_model);
            }
            partModelQtyMap.put(part_model,partModelQty);
            partModelSizeTypeMap.put(part_model,size_type_no);
        }

        for(Map.Entry<String,Integer> entry : partModelQtyMap.entrySet()){
            SourcePalletPreplan sourcePalletPreplan = new SourcePalletPreplan();
            String part_model = entry.getKey();
            int size_type_no = partModelSizeTypeMap.get(part_model);
            int qty = entry.getValue();

            sourcePalletPreplan.setPart_model(part_model);
            sourcePalletPreplan.setSize_type_no(size_type_no);
            sourcePalletPreplan.setPalletized_qty(qty);
            sourcePalletPreplan.setTask_no(task_no);

            palletPreplanArrayList.add(sourcePalletPreplan);
        }
        return palletPreplanArrayList;
    }

    public  List<Map<String, Object>> getTargetPalletRemainPartQty(String pallet_no, int status) {
        return matchingPartRealtimesDao.getTargetPalletRemainPartQty(pallet_no, status);
    }

    public void updateByTaskNoAndSourcePalletNo(String task_no, String sourcePalletNo) {
        matchingPartRealtimesDao.updateByTaskNoAndSourcePalletNo(task_no,sourcePalletNo);
    }
    public void updateTargetInfoBySourcePalletNo(TaskTargetPallets taskTargetPallets, String sourcePalletNo) {
        matchingPartRealtimesDao.updateTargetInfoBySourcePalletNo(taskTargetPallets,sourcePalletNo);
    }


    public MatchingPartRealtimes queryByTaskNoAndStationNo3(String task_no, String station_no3) {
        return matchingPartRealtimesDao.queryByTaskNoAndStationNo3(task_no,station_no3);
    }

    public Page<Map<String, Object>> queryCodingPart(QueryCondition condition) {
        return matchingPartRealtimesDao.queryCodingPart(condition);
    }

    public List<MatchingPartRealtimes> queryListByTaskNoAndStationNoAndStatus(String taskNo, String stationNo3, String sourcePalletNo,Integer status) {
        return matchingPartRealtimesDao.queryListByTaskNoAndStationNoAndStatus(taskNo,stationNo3,sourcePalletNo,status);
    }

    public Map<String, Object> findByTimeDesc(String taskNo) {
        return matchingPartRealtimesDao.findByTimeDesc(taskNo);
    }

    public MatchingPartRealtimes queryStationNo3AndTaskNo(String taskNo, String stationNo3) {
        return matchingPartRealtimesDao.queryStationNo3AndTaskNo(taskNo,stationNo3);
    }

    public  List<Map<String, Object>> getPartByTargetPalletNo(String targetPalletNo) {
        return matchingPartRealtimesDao.getPartByTargetPalletNo(targetPalletNo);
    }

    public List<Map<String,Object>> getPartsByPalletNo(String palletNo,String casingModel){
        return  matchingPartRealtimesDao.getPartsByPalletNo(palletNo,casingModel);
    }

    public List<String> findTaskNo(String task_no){
        List<String> arrayList = new ArrayList<>();
        List<Map<String, Object>> list = matchingPartRealtimesDao.findTaskNo(task_no);
        for (int i = 0; i < list.size(); i++) {
            Map<String, Object> map = list.get(i);
            String size_type_no = StringUtils.getStringValue(map.get("size_type_no"));
            arrayList.add(size_type_no);
        }
        return arrayList;
    }
    public List<Integer> findGrabType(String task_no){
        List<Integer> arrayList = new ArrayList<>();
        List<Map<String, Object>> list = matchingPartRealtimesDao.findGrabType(task_no);
        for (int i = 0; i < list.size(); i++) {
            Map<String, Object> map = list.get(i);
            int size_type_no = StringUtils.getIntegerValue(map.get("grab_type"));
            arrayList.add(size_type_no);
        }
        return arrayList;
    }

    public List<Map<String, Object>> findTaskNoAndPalletNo(String task_no, String pallet_no) {
        return matchingPartRealtimesDao.findTaskNoAndPalletNo(task_no, pallet_no);
    }
}

package com.tjpd.sortingMatching.virtualPallets.service;

import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.tjpd.iicp.log.LogService;
import com.tjpd.platform.core.BaseDao;
import com.tjpd.platform.core.BaseService;
import com.tjpd.platform.exception.BusinessException;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.setting.station.service.StationService;
import com.tjpd.sortingMatching.palletBasic.domain.PalletBasic;
import com.tjpd.sortingMatching.palletBasic.service.PalletBasicService;
import com.tjpd.sortingMatching.virtualPalletParts.service.VirtualPalletPartsService;
import com.tjpd.sortingMatching.virtualPallets.dao.VirtualPalletsDao;
import com.tjpd.sortingMatching.virtualPallets.domain.VirtualPallets;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
public class VirtualPalletsService extends BaseService<VirtualPallets> {
    private final static org.slf4j.Logger log = LoggerFactory.getLogger(VirtualPalletsService.class);//新增
    private final LogService logService = new LogService();
    @Autowired
    private VirtualPalletsDao virtualPalletsDao;//虚拟托盘基础信息表
    @Autowired
    private VirtualPalletPartsService virtualPalletPartsService;//虚拟托盘工件表
    @Autowired
    private StationService stationService;
    @Autowired
    private PalletBasicService palletBasicService;

    @Override
    public BaseDao<VirtualPallets> getDao() {
        return virtualPalletsDao;
    }

    /**
     * 根据任务编号删除虚拟托盘基础表信息与虚拟托盘工件表信息
     * @param task_no
     */
    public void deleteTaskNo(String task_no,String station_no){
        //1查询虚拟托盘基础信息表
        List<Map<String, Object>> taskNo = virtualPalletsDao.findTaskNo(task_no,station_no);
        for (Map<String, Object> map : taskNo) {
            String id = StringUtils.getStringValue(map.get("id"));
            //2.根据虚拟托盘基础信息表id删除虚拟托盘工件表
            virtualPalletPartsService.deleteVirtualPalletId(id);
            //3.删除虚拟托盘基础信息表
            delete(id);
        }
    }

    /**
     * 批量跳过将“VIRTUAL_PALLET_PARTS”中的该工件信息删除。
     * 如果选择的工件是该批次最后一个工件，需要将“VIRTUAL_PALLETS”和“VIRTUAL_PALLET_PARTS”数数据删除
     * @param virtualPalletPartIds
     */
    public String batchSkip(JSONObject jsonObject, String log_station) {
        String stationNo2 = jsonObject.getString("stationNo2");
        List<String> virtualPalletPartIds = (List<String>)jsonObject.get("selectItems");
        JSONArray jsonArray = jsonObject.getJSONArray("jsonData");
        Map<String, Object> keyFieldsMap = new LinkedHashMap<>();
        String VIRTUAL_STEEL_NO = "";
        StringBuilder DETAIL = new StringBuilder();
        for (int i = 0; i < jsonArray.size(); i++) {
            JSONObject data = jsonArray.getJSONObject(i);
            VIRTUAL_STEEL_NO = data.getString("parent_id");
            String newSortNumber = data.getString("new_sort_number");
            String partModel = data.getString("part_model");
            DETAIL.append("[工件码盘序号："+ newSortNumber+",工件型号："+partModel+"],");
        }
        String detailStr = DETAIL.substring(0, DETAIL.length() - 1);

        String virtual_pallet_id = "";
        Station station2 = stationService.getStationByNo(stationNo2);
        String STATION_NO2 ="";
        if (station2 != null){
            STATION_NO2 = station2.getStationNo()+","+station2.getStationShortName();
        }
        Set<String> virtualPalletIdSet = new HashSet<>();
        for(String virtualPalletPartId:virtualPalletPartIds){
            String sql = "select station_no2,sort_number,part_model,virtual_pallet_id from virtual_pallet_parts where id = '"+virtualPalletPartId+"'";
            List<Map<String, Object>> mapList =  findListBySql(sql, null);
            String str = "";
            if(!mapList.isEmpty()){
                Map<String, Object> map = mapList.get(0);
                virtual_pallet_id = StringUtils.getStringValue(map.get("virtual_pallet_id"));
                str = StringUtils.getStringValue(map.get("sort_number")) + "-" + StringUtils.getStringValue(map.get("part_model"));
            }
            /*if (DETAIL.toString().isEmpty()){
                DETAIL.append("[").append(str).append("]");
            }else {
                DETAIL.append(" ,").append("[").append(str).append("]");
            }*/
            virtualPalletIdSet.add(virtual_pallet_id);
            virtualPalletPartsService.execteSql("delete from virtual_pallet_parts where id = '"+virtualPalletPartId+"'",null);
        }
        keyFieldsMap.put("STATION_NO2",STATION_NO2);
        keyFieldsMap.put("VIRTUAL_STEEL_NO",VIRTUAL_STEEL_NO);
        keyFieldsMap.put("DETAIL",detailStr);
        //去重
        Iterator<String> iterator = virtualPalletIdSet.iterator();
        while(iterator.hasNext()){
            String virtualPalletId = iterator.next();
            boolean existSub = virtualPalletPartsService.isExistSub(virtualPalletId);
            if(!existSub){
                virtualPalletsDao.execteSql("delete from virtual_pallets where id = '"+virtualPalletId+"'",null);
            }else{
                log.info(logService.formatMap("人工点击【删除无需码盘工件】按钮", log_station, keyFieldsMap));
                return virtualPalletId;
            }
        }
        log.info(logService.formatMap("人工点击【删除无需码盘工件】按钮", log_station, keyFieldsMap));
        return "";
    }

    /**
     * @param virtualPalletPartIds
     */
    public String batchSkipCoding(JSONObject jsonObject,String log_station) {
        String stationNo2 = jsonObject.getString("stationNo2");
        JSONArray jsonArray = jsonObject.getJSONArray("jsonData");
        List<String> virtualPalletPartIds = (List<String>)jsonObject.get("selectItems");
        Map<String, Object> keyFieldsMap = new LinkedHashMap<>();
        String VIRTUAL_STEEL_NO = "";
        StringBuilder DETAIL = new StringBuilder();
        for (int i = 0; i < jsonArray.size(); i++) {
            JSONObject data = jsonArray.getJSONObject(i);
            VIRTUAL_STEEL_NO = data.getString("parent_id");
            String newSortNumber = data.getString("new_sort_number");
            String partModel = data.getString("part_model");
            DETAIL.append("[工件码盘序号："+ newSortNumber+",工件型号："+partModel+"],");
        }
        String detailStr = DETAIL.substring(0, DETAIL.length() - 1);
        Station station2 = stationService.getStationByNo(stationNo2);
        String STATION_NO2 ="";
        if (station2 != null){
            STATION_NO2 = station2.getStationNo()+","+station2.getStationShortName();
        }
        //StringBuilder DETAIL = new StringBuilder();
        for(String virtualPalletPartId:virtualPalletPartIds){
            String sql = "select station_no2,sort_number,part_model,virtual_pallet_id from virtual_pallet_parts where id = '"+virtualPalletPartId+"'";
            List<Map<String, Object>> mapList =  findListBySql(sql, null);
            String str = "";
            if(!mapList.isEmpty()){
                Map<String, Object> map = mapList.get(0);
                str = StringUtils.getStringValue(map.get("sort_number")) + "-" + StringUtils.getStringValue(map.get("part_model"));
            }
            /*if (DETAIL.toString().isEmpty()){
                DETAIL.append("[").append(str).append("]");
            }else {
                DETAIL.append(" ,").append("[").append(str).append("]");
            }*/
            virtualPalletPartsService.execteSql("update virtual_pallet_parts set coding_status = 99 where id = '"+virtualPalletPartId+"'",null);
        }
        keyFieldsMap.put("STATION_NO2",STATION_NO2);
        keyFieldsMap.put("VIRTUAL_STEEL_NO",VIRTUAL_STEEL_NO);
        keyFieldsMap.put("DETAIL",detailStr);
        log.info(logService.formatMap("人工点击【删除无需打码工件】按钮", log_station, keyFieldsMap));
        return "";
    }

    public void skipCurrent(String station_no) {
        String log_station = getStationByNo(station_no).getStationNoL1();
        List<VirtualPallets> virtualPallets = findAll("from VirtualPallets where sort_station_no = '" + station_no + "' and status = 5 ");
        if (virtualPallets.size() == 0){
            throw new BusinessException("code","当前没有可跳过的批次");
        }
        Map<String, Object> keyFieldsMap = new LinkedHashMap<>();
        String id = virtualPallets.get(0).getId();
        keyFieldsMap.put("STATION_NO2",station_no);
        keyFieldsMap.put("VIRTUAL_STEEL_NO",id);

        virtualPalletPartsService.deleteVirtualPalletId(id);
        virtualPalletsDao.delete(id);
        //TODO:调用视觉“发送结束分拣钢板信号”接口方法
        log.info(logService.formatMap("人工点击【跳过当前批次】按钮", log_station, keyFieldsMap));
    }

    public VirtualPallets findByStationNoAndStatus(String station_no, int status) {
        return virtualPalletsDao.findBySortStationNoAndStatus(station_no,status);
    }

    public List<VirtualPallets> findByTaskNoAndStationNo(String taskNo ,String stationNo,String casingModel,String pallet_position_no ,Integer status) {
        Station stationByNo = getStationByNo(stationNo);
        return virtualPalletsDao.findByTaskNoAndStationNo(taskNo,stationByNo,casingModel,pallet_position_no,status);
    }

    /**
     * @param taskNo             任务编号
     * @param stationNo          分拣停靠位
     * @param pallet_position_no 虚拟托盘编号
     * @param status             托盘状态
     * @return
     */
    public List<VirtualPallets> getVirtualPallets(String taskNo , String stationNo, String pallet_position_no, Integer status) {
        return virtualPalletsDao.getVirtualPallets(taskNo,stationNo,pallet_position_no,status);
    }

    public VirtualPallets getVirtualPalletsStack(String taskNo ,String stationNo,String pallet_position_no,Integer status) {
        return virtualPalletsDao.getVirtualPalletsStack(taskNo,stationNo,pallet_position_no,status);
    }

    public VirtualPallets getVirtualPallets(String pallet_position_no , Date end_time, Integer status) {
        return virtualPalletsDao.getVirtualPallets(pallet_position_no,end_time,status);
    }

    public VirtualPallets findByStackStationNoAndStatus(String stack_station_no,Integer status) {
        return virtualPalletsDao.findByStackStationNoAndStatus(stack_station_no,status);
    }

    public VirtualPallets findByTaskNoAndStationNoAndStatus(String task_no, String station2, Integer status) {
        return virtualPalletsDao.findByTaskNoAndStationNoAndStatus(task_no,station2,status);
    }

    public VirtualPallets findByPalletPositionNoAndStatus(String pallet_position_no,Integer status) {
        return virtualPalletsDao.findByPalletPositionNoAndStatus(pallet_position_no,status);
    }

    public void updateStartSortingFilename(String task_no, String station_no, String fileName) {
        virtualPalletsDao.updateStartSortingFilename(task_no,station_no,fileName);
    }
    public void updateStartSortingFilenameById(String id,String fileName) {
        virtualPalletsDao.updateStartSortingFilenameById(id,fileName);
    }

    public List<Map<String, Object>> queryByTaskNoAndSortNumber(String taskNo, Integer sortNumber) {
        return virtualPalletsDao.queryByTaskNoAndSortNumber(taskNo,sortNumber);
    }

    public void deleteByTaskNo(String taskNo) {
        virtualPalletsDao.deleteByTaskNo(taskNo);
    }

    public void updateStatusByStationNoAndStatus(String parentId, int status) {
        List<Map<String, Object>>  virNoByStationNoAndStatus = virtualPalletsDao.findVirNumberByStationNoAndStatus(parentId, status);
        if (!virNoByStationNoAndStatus.isEmpty()) {
            for (Map<String, Object> noByStationNoAndStatus : virNoByStationNoAndStatus) {
                String pallet_position_no = StringUtils.getStringValue(noByStationNoAndStatus.get("pallet_position_no"));
                String virtualPalletId = StringUtils.getStringValue(noByStationNoAndStatus.get("id"));
                PalletBasic palletBasic = palletBasicService.findByField("pallet_position_id", pallet_position_no);
                if (palletBasic != null && palletBasic.getStatus() == 9){
                    continue;
                }else {
                    virtualPalletsDao.updateStatusById(virtualPalletId, 2);
                }
            }
        }
    }

    public void updateStatusById(String id, int status) {
        virtualPalletsDao.updateStatusById(id,status);
    }

    public List<Map<String, Object>> findByStationNoAndStatusAndPartModel(String parentStation, String part_model, int status) {
        return virtualPalletsDao.findByStationNoAndStatusAndPartModel(parentStation,part_model,status);
    }

    public Map<String,String> delBatchs(List<String> batchNoList,String stationNo2){
        Map<String,String> result = new HashMap<>();
        Map<String, Object> keyFieldsMap = new LinkedHashMap<>();
        keyFieldsMap.put("VIRTUAL_STEEL_NO",batchNoList.toArray(new String[batchNoList.size()]));
        keyFieldsMap.put("STATION_NO2",stationNo2);
        String logStationNo = "XTJK";
        if(StringUtils.isNotEmpty(stationNo2)){
            Station station2 = virtualPalletPartsService.getStationByNo(stationNo2);
            if(station2 != null){
                logStationNo = station2.getStationNoL1();
            }
        }
        if(batchNoList == null || batchNoList.size() == 0){
            result.put("code","1");
            result.put("msg","请选择批次");
            return result;
        }
        List<Map<String, Object>> runningBatchNoList = virtualPalletsDao.getRunningById(batchNoList);
        if(runningBatchNoList != null && runningBatchNoList.size() > 0){
            result.put("code","2");
            result.put("msg","选择的批次中包含打码中或码盘中的批次，请重新选择");
            return result;
        }
        for(String s : batchNoList){
            virtualPalletsDao.delete(s);
            virtualPalletPartsService.deleteVirtualPalletId(s);
        }
        result.put("code","0");
        result.put("msg","成功删除批次");
        log.info(logService.formatMap("人工点击【删除批次】按钮", logStationNo, keyFieldsMap));
        return result;
    }
}

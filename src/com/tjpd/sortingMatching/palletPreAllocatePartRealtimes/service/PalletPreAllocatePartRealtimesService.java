package com.tjpd.sortingMatching.palletPreAllocatePartRealtimes.service;

import com.tjpd.extension.plugin.palletizerStrategy.PalletizerStrategy1;
import com.tjpd.extension.plugin.sortingStrategy.bean.MultiGrabPart;
import com.tjpd.iicp.log.LogService;
import com.tjpd.platform.core.BaseDao;
import com.tjpd.platform.core.BaseService;
import com.tjpd.platform.util.IicpLock;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.setting.station.service.StationService;
import com.tjpd.sortingMatching.PalletPreAllocatePartHistories.dao.PalletPreAllocatePartHistoriesDao;
import com.tjpd.sortingMatching.PalletPreAllocatePartHistories.domain.PalletPreAllocatePartHistories;
import com.tjpd.sortingMatching.ccs.receiveTask.service.ReceiveTaskPartsService;
import com.tjpd.sortingMatching.palletPreAllocatePartRealtimes.dao.PalletPreAllocatePartRealtimesDao;
import com.tjpd.sortingMatching.palletPreAllocatePartRealtimes.domain.PalletPreAllocatePartRealtimes;
import com.tjpd.sortingMatching.virtualPalletParts.domain.VirtualPalletParts;
import com.tjpd.sortingMatching.virtualPalletParts.service.VirtualPalletPartsService;
import com.tjpd.sortingMatching.vision.detectionResult.DetectionResultService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class PalletPreAllocatePartRealtimesService extends BaseService<PalletPreAllocatePartRealtimes> {

    protected final static Logger log = LoggerFactory.getLogger(PalletPreAllocatePartRealtimesService.class);

    private LogService logService = new LogService();

    @Autowired
    private PalletPreAllocatePartRealtimesDao palletPreAllocatePartRealtimesDao;
    @Autowired
    private DetectionResultService detectionResultService;
    @Autowired
    private StationService stationService;//工位表
    @Autowired
    private VirtualPalletPartsService virtualPalletPartsService;
    @Autowired
    private PalletPreAllocatePartHistoriesDao palletPreAllocatePartHistoriesDao;
    @Autowired
    private IicpLock iicpLock;
    @Autowired
    private PalletizerStrategy1 palletizerStrategy1;
    @Autowired
    private ReceiveTaskPartsService receiveTaskPartsService;


    @Override
    public BaseDao<PalletPreAllocatePartRealtimes> getDao() {
        return palletPreAllocatePartRealtimesDao;
    }

    public Map<String, Object> findNextPartModel(String task_no) {
        List<Map<String, Object>> nextPartModel = palletPreAllocatePartRealtimesDao.findNextPartModel(task_no);
        if (nextPartModel != null && nextPartModel.size() > 0) {
            return nextPartModel.get(0);
        }
        return null;
    }

    /**
     * 未分配托盘位置的工件信息
     *
     * @return
     */
    public List<Map<String, Object>> unassignedPalletWorkpiece(String task_no) {
        return palletPreAllocatePartRealtimesDao.unassignedPalletWorkpiece(task_no);
    }

    /**
     * 分拣工位 码盘结果反馈需要组装的信息查询
     *
     * @param sort_station       机器人或桁架工位
     * @param part_model         工件型号
     * @param part_no            工件序号
     * @param pallet_position_no 分配托盘位置编号
     * @param pallet_no          分配托盘id
     * @return
     */
    public List<Map<String, Object>> getPartPalletizingResultInfo(
            String sort_station, String part_model, String part_no, String pallet_position_no, String pallet_no) {

        return palletPreAllocatePartRealtimesDao.getPartPalletizingResult(sort_station, part_model, part_no, pallet_position_no, pallet_no);
    }

    /**
     * 码盘工位 码盘结果反馈需要组装的信息查询
     *
     * @param sort_station       机器人或桁架工位
     * @param part_model         工件型号
     * @param part_no            工件序号
     * @param pallet_position_no 分配托盘位置编号
     * @return
     */
    public List<Map<String, Object>> getPartPalletizingResultInfo(
            String sort_station, String part_model, String part_no, String pallet_position_no) {

        return palletPreAllocatePartRealtimesDao.getPartPalletizingResult(sort_station, part_model, part_no, pallet_position_no);
    }

    public PalletPreAllocatePartRealtimes findByParams(String task_no, String sort_number, String part_model) {
        return palletPreAllocatePartRealtimesDao.findByParams(task_no, sort_number, part_model);
    }

    public PalletPreAllocatePartRealtimes findByQRCode(String task_no, String part_model, String qrCode) {
        return palletPreAllocatePartRealtimesDao.findByQRCode(task_no, part_model, qrCode);
    }

    public PalletPreAllocatePartRealtimes findByParams(String task_no, String sort_number, String part_model, String sort_station) {
        return palletPreAllocatePartRealtimesDao.findByParams(task_no, sort_number, part_model, sort_station);
    }

    public PalletPreAllocatePartRealtimes getByParams(String task_no, String sort_number, String part_model, String sort_station, int status) {
        return palletPreAllocatePartRealtimesDao.findByParams(task_no, sort_number, part_model, sort_station, status);
    }

    public List<PalletPreAllocatePartRealtimes> findByTaskNo(String task_no) {
        return palletPreAllocatePartRealtimesDao.findByTaskNo(task_no);
    }

    /**
     * 码盘工位 码盘结果反馈需要组装的信息查询
     *
     * @param taskNo      任务编号
     * @param stationNo   工位号(停靠位)
     * @param sortStation 机器人/桁架分拣工位号(三级工位号)
     * @param allocated   是否已分配(0：未分配，1：已分配，2：无法分配)
     * @param status      状态(0：未分拣，1：已分拣)
     * @return
     */
    public List<Map<String, Object>> getBytaskNoAndStationNo(String taskGroupNo, String stationNo, String sortStation,
                                                             Integer allocated, Integer status) {
        return palletPreAllocatePartRealtimesDao.getBytaskNoAndStationNo(taskGroupNo, stationNo, sortStation, allocated, status);
    }

    /**
     * 码盘工位 码盘结果反馈需要组装的信息查询
     *
     * @param taskNo      任务编号
     * @param stationNo   工位号(停靠位)
     * @param sortStation 机器人/桁架分拣工位号(三级工位号)
     * @param allocated   是否已分配(0：未分配，1：已分配，2：无法分配)
     * @param status      多个状态
     * @return
     */
    public List<Map<String, Object>> getBytaskNoAndStationNo2(String taskGroupNo, String stationNo, String sortStation,
                                                              Integer allocated, String status,int sortingStrategy) {
        return palletPreAllocatePartRealtimesDao.getBytaskNoAndStationNo2(taskGroupNo, stationNo, sortStation, allocated, status,sortingStrategy);
    }

    public List<Map<String, Object>> getBytaskNoAndStationNo(String taskNo, String stationNo) {
        return palletPreAllocatePartRealtimesDao.getBytaskNoAndStationNo(taskNo, stationNo);
    }

    public List<Map<String, Object>> getBytaskNoAndStationNo(String taskNo, String station2No, Integer status) {
        return palletPreAllocatePartRealtimesDao.getBytaskNoAndStationNo(taskNo, station2No, status);
    }

    /**
     * @param taskNo
     * @param casingModel
     * @param station
     * @param allocated
     * @param status
     * @return
     */
    public List<PalletPreAllocatePartRealtimes> getAllocatedPartList(String taskNo, String casingModel, String station,
                                                                     Integer allocated, Integer status) {
        return palletPreAllocatePartRealtimesDao.getAllocatedPartList(taskNo, casingModel, station, allocated, status);
    }

    /**
     * 码盘工位 码盘结果反馈需要组装的信息查询
     *
     * @param taskNo      任务编号
     * @param stationNo   工位号(停靠位)
     * @param sortStation 机器人/桁架分拣工位号(三级工位号)
     * @param allocated   是否已分配(0：未分配，1：已分配，2：无法分配)
     * @param sort_number 工件序号
     * @return
     */
    public void updateAllocated(String taskNo, String stationNo, String sortStation, Integer sort_number,
                                Integer allocated) {
        palletPreAllocatePartRealtimesDao.updateAllocated(taskNo, stationNo, sortStation, sort_number, allocated);
    }

    public void updateJointGrabNo(String jointGrabNo, Integer sortOrderNum, String taskNo, MultiGrabPart multiGrabPart ) {
        palletPreAllocatePartRealtimesDao.updateJointGrabNo(jointGrabNo, sortOrderNum, taskNo, multiGrabPart);
    }

    public void updateSortOrderNum(String palletPreAllocatePartRealtimesId, Integer sort_order_num) {
        palletPreAllocatePartRealtimesDao.updateSortOrderNum(palletPreAllocatePartRealtimesId, sort_order_num);
    }

    //根据打码内容和工件型号从“托盘预分配工件实时表”获取状态为1（已分拣）的按分拣顺序号正序排序的第一条工件信息。
    public PalletPreAllocatePartRealtimes findByCodeContentAndStatus(String qr_code,String plain_code_content, Integer status,String part_model) {
        return palletPreAllocatePartRealtimesDao.findByCodeContentAndStatus(qr_code,plain_code_content, status,part_model);
    }

    //根据工件型号获取状态为1（已分拣）的按分拣顺序号正序排序的第一条工件信息。
    public PalletPreAllocatePartRealtimes findByPartModel(String part_model, Integer status) {
        return palletPreAllocatePartRealtimesDao.findByPartModel(part_model, status);
    }

    /**
     * 根据任务编号、停靠位从“托盘预分配工件实时表”中查询状态为“0（未分拣）”的工件列表
     *
     * @param task_no    任务编号
     * @param station_no 停靠位
     * @return
     */
    public List<Map<String, Object>> getUnsortedPartList(String task_no, String station_no) {
        return palletPreAllocatePartRealtimesDao.getUnsortedPartList(task_no, station_no);
    }


    public List<PalletPreAllocatePartRealtimes> getpalletPreAllocatePartInfo(String pallet_position_no, String pallet_no) {
        return palletPreAllocatePartRealtimesDao.getpalletPreAllocatePartInfo(pallet_position_no, pallet_no);
    }

    public List<PalletPreAllocatePartRealtimes> getpalletPreAllocatePartInfo(String pallet_position_no, String pallet_no, int stack_status) {
        return palletPreAllocatePartRealtimesDao.getpalletPreAllocatePartInfo(pallet_position_no, pallet_no, stack_status);
    }

    public List<PalletPreAllocatePartRealtimes> findByStatus(Integer status) {
        return palletPreAllocatePartRealtimesDao.findByStatus(status);
    }

    public void deleteByTaskNoAndAllocated(String taskNo, Integer allocated) {
        palletPreAllocatePartRealtimesDao.deleteByTaskNoAndAllocated(taskNo, allocated);
    }

    public List<Map<String, Object>> findListByParams(String task_no, String stationNo, Integer status, Integer allocated) {
        return palletPreAllocatePartRealtimesDao.findListByParams(task_no, stationNo, status, allocated);
    }

    public void deleteByParams(String task_no, String stationNo, Integer status, Integer allocated) {
        palletPreAllocatePartRealtimesDao.deleteByParams(task_no, stationNo, status, allocated);
    }

    public List<Map<String, Object>> findByStationL2AndStatus(List<String> stationL2, Integer status) {
        return palletPreAllocatePartRealtimesDao.findByStationL2AndStatus(stationL2, status);
    }

    public void deleteByPartModel(String part_model, Integer sort_no, String steel_no) {
        palletPreAllocatePartRealtimesDao.deleteByPartModel(part_model, sort_no, steel_no);
    }

    public void updateStatus(String steel_no, String part_model, Integer sort_no, Integer status) {
        palletPreAllocatePartRealtimesDao.updateStatus(steel_no, part_model, sort_no, status);
    }

    public void updateStatusTo4(String station_no2, String taskNo, Integer status) {
        palletPreAllocatePartRealtimesDao.updateStatusTo4(station_no2, taskNo, status);
    }

    public List<Map<String,Object>> getNoReturnSavePart(String task_no, String station_no){
        return palletPreAllocatePartRealtimesDao.getNoReturnSavePart(task_no, station_no);
    }

    /**
     * 回退方法
     *
     * @param task_no
     * @param station_no
     */
    public void backspace(String task_no, String station_no) {
        //根据务编号和停靠位将“托盘预分配工件实时表”获取所有是否已分配为未分配，分拣状态为未分拣的工件列表，遍历工件列表
        List<PalletPreAllocatePartRealtimes> allocatePart = palletPreAllocatePartRealtimesDao.findAllocatePart(task_no, station_no);
        //调用单个工件托盘数据回退
        //分拣策略工位类型
        Station station = stationService.findByID(station_no);
        for (PalletPreAllocatePartRealtimes palletPreAllocatePartRealtimes : allocatePart) {
            String palletPositionNo = palletPreAllocatePartRealtimes.getPallet_position_no();
            try{
                iicpLock.palletLock(palletPositionNo);
                palletizerStrategy1.singlePartPredistributionRollback(task_no, station_no, palletPreAllocatePartRealtimes.getPart_model(),
                    palletPreAllocatePartRealtimes.getSort_number(), station.getSortingStrategy(), station.getStationType(), palletPositionNo, palletPreAllocatePartRealtimes.getPallet_no(), 0, null,null,null,null);
            }finally {
                iicpLock.unPalletLock(palletPositionNo);
            }
        }
    }

    public void deleteAllocatePart(String task_no, String station_no) {
        //根据任务编号和停靠位从"托盘预分配工件实时表"删除是否已分配为未分配的数据
        palletPreAllocatePartRealtimesDao.deleteAllocatePart(task_no, station_no);
    }

    public void deleteAllPart(String task_no, String station_no) {
        //根据任务编号和停靠位从"托盘预分配工件实时表"删除是否已分配为未分配的数据
        palletPreAllocatePartRealtimesDao.deleteAllPart(task_no, station_no);
    }

    public List<Map<String, Object>> findMaxSortNo(String task_no) {
        return palletPreAllocatePartRealtimesDao.findMaxSortNo(task_no);
    }

    public List<Map<String, Object>> findArriveStationParts(String sortingStationNo, String task_no, Integer allocated, String part_types) {
        return palletPreAllocatePartRealtimesDao.findArriveStationParts(sortingStationNo, task_no, allocated, part_types);
    }

    public List<Map<String, Object>> findNotArriveStationParts(String part_types) {
        return palletPreAllocatePartRealtimesDao.findNotArriveStationParts(part_types);
    }

    public void updateStackStation(String task_no, Integer sort_number, String stack_station) {
        palletPreAllocatePartRealtimesDao.updateStackStation(task_no, sort_number, stack_station);
    }

    /**
     * 获取已分配未分拣工件列表
     *
     * @param sortingType
     * @param stationNo
     * @return
     */
    public List<Map<String, Object>> selectPreAllocatePart(boolean sortingType, boolean stackType, String stationNo) {
        return palletPreAllocatePartRealtimesDao.selectPreAllocatePart(sortingType, stackType, stationNo);
    }

    /**
     * 更新“托盘预分配工件实时表”。
     *
     * @param task_no
     * @param sortingType
     * @param stackType
     * @param stationNo
     */
    public void updatePreAllocate(String task_no, boolean sortingType, boolean stackType, String stationNo) {
        palletPreAllocatePartRealtimesDao.updatePreAllocate(task_no, sortingType, stackType, stationNo);
    }

    public void updatePreAllocate(String taskNo, String stationNo, int status1, int status2) {
        palletPreAllocatePartRealtimesDao.updatePreAllocate(taskNo, stationNo, status1, status2);
    }

    //根据任务编号和停靠位从“托盘预分配工件实时表”获取最小工件码盘顺序号。
    public List<Map<String, Object>> findByTaskNoAndStationLevel2(String task_no, String station_no) {
        return palletPreAllocatePartRealtimesDao.findByTaskNoAndStationLevel2(task_no, station_no);
    }

    /**
     * 根据任务编号，当前停靠位从“托盘预分配工件实时表”查询“分拣状态”为“未分拣（0）”数据列表。
     *
     * @param task_no
     * @param station_no
     * @return
     */
    public List<Map<String, Object>> findByTaskNoAndStationNo2(String task_no, String station_no) {
        return palletPreAllocatePartRealtimesDao.findByTaskNoAndStationNo2(task_no, station_no);
    }

    public List<Map<String, Object>> findByTaskNoAndStationNo2(String task_no, String station_no, Integer status) {
        return palletPreAllocatePartRealtimesDao.findByTaskNoAndStationNo2(task_no, station_no, status);
    }

    public void updateStatusByTaskNoAndSortNo(String task_no, int sort_number, int status, Integer allocated) {
        palletPreAllocatePartRealtimesDao.updateStatusByTaskNoAndSortNo(task_no, sort_number, status, allocated);
    }

    /*
     * 查询“托盘预分配工件实时表”中当前入参三级工位实体中二级工位编号的，当前任务编号的，分拣状态为未分拣的数据。
     * */
    public List<PalletPreAllocatePartRealtimes> findNoSortingPart(String task_no, String parentId, int status) {
        return palletPreAllocatePartRealtimesDao.findNoSortingPart(task_no, parentId, status);
    }

    /**
     * 根据任务编号，套料图型号和工件序号从“托盘预分配工件实时表”查询该工件信息
     *
     * @param task_no
     * @param casing_model
     * @param sort_number
     * @return
     */
    public PalletPreAllocatePartRealtimes findByTaskNoAndCasingModelAndSortNo(String task_no, String casing_model, int sort_number, int status) {
        return palletPreAllocatePartRealtimesDao.findByTaskNoAndCasingModelAndSortNo(task_no, casing_model, sort_number, status);
    }

    /**
     * 搜索“托盘预分配工件实时表”中“分配托盘位置编号”，状态为未分拣，是否已分配为1已分配数据
     *
     * @param pallet_position_no
     * @return
     */
    public List<Map<String, Object>> findByPallet(String pallet_position_no) {
        return palletPreAllocatePartRealtimesDao.findByPallet(pallet_position_no);
    }

    /**
     * 根据任务编号和分配托盘位置编号更新“托盘预分配工件实时表”
     *
     * @param task_no
     * @param pallet_position_no
     */
    public void updatePreAllocate(String task_no, String pallet_position_no) {
        palletPreAllocatePartRealtimesDao.updatePreAllocate(task_no, pallet_position_no);
    }

    public void deleteByTaskNo(String taskNo) {
        palletPreAllocatePartRealtimesDao.deleteByTaskNo(taskNo);
    }

    //据停靠位、任务编号,分拣状态 从“托盘预分配工件实时表” 删除工件信息。
    public void deleteByTaskNoAndStationAndAllocated(String taskNo, String station_no, String status) {
        palletPreAllocatePartRealtimesDao.deleteByTaskNoAndStationAndAllocated(taskNo, station_no, status);
    }

    /**
     * 更新“托盘预分配工件实时表”中当前任务编号，停靠位为空，分拣状态为4（分拣失败）的数据分拣状态改为0（未分拣）。
     *
     * @param task_no
     * @param status
     */
    public void updateStatusByTaskNoAndStatus(String task_no, String station_no, int status,String sortNos) {
        palletPreAllocatePartRealtimesDao.updateStatusByTaskNoAndStatus(task_no, station_no, status,sortNos);
    }

    /**
     * 根据任务号和停靠位查询托盘预分配工件实时表数据
     *
     * @param task_no
     * @param station_no
     * @return
     */
    public List<PalletPreAllocatePartRealtimes> findByTaskNoAndStationL2(String task_no, String station_no) {
        return palletPreAllocatePartRealtimesDao.findByTaskNoAndStationL2(task_no, station_no);
    }
    public List<Map<String,Object>> findByTaskNoAndStation2(String task_no, String station_no) {
        return palletPreAllocatePartRealtimesDao.findByTaskNoAndStation2(task_no, station_no);
    }

    public List<PalletPreAllocatePartRealtimes> findByTaskNoAndStationL2(String task_no, String station_no, int status) {
        return palletPreAllocatePartRealtimesDao.findByTaskNoAndStationL2(task_no, station_no, status);
    }

    public List<PalletPreAllocatePartRealtimes> findByTaskNoAndStationL3(String task_no, String station_no, int status) {
        return palletPreAllocatePartRealtimesDao.findByTaskNoAndStationL3(task_no, station_no, status);
    }

    public List<PalletPreAllocatePartRealtimes> findByTaskNoAndStationL3(String task_no, String station_no, int status,int allocated) {
        return palletPreAllocatePartRealtimesDao.findByTaskNoAndStationL3(task_no, station_no, status,allocated);
    }

    public void deleteByPalletNoAndStackStatus(String palletNo, Integer stackStatus) {
        palletPreAllocatePartRealtimesDao.deleteByPalletNoAndStackStatus(palletNo, stackStatus);
    }

    public List<PalletPreAllocatePartRealtimes> getByPalletNoAndStackStatus(String palletNo, Integer stackStatus){
        return palletPreAllocatePartRealtimesDao.getByPalletNoAndStackStatus(palletNo,stackStatus);
    }

    public void updateStatusByTaskNoAndStationNo(String taskNoOrVirtualPalletId, String stationNo, int status) {
        palletPreAllocatePartRealtimesDao.updateStatusByTaskNoAndStationNo(taskNoOrVirtualPalletId, stationNo, status);
    }

    public void updateStatusByStationL2AndTask(String taskNoOrVirtualPalletId, String stationNo, int updateStatus, int selectStatus) {
        palletPreAllocatePartRealtimesDao.updateStatusByStationL2AndTask(taskNoOrVirtualPalletId, stationNo, updateStatus, selectStatus);
    }

    public void deleteAllocateParts(String task_no, String stationNo) {
        palletPreAllocatePartRealtimesDao.deleteAllocateParts(task_no, stationNo);
    }

    public List<Map<String, Object>> findByTaskNoAndStationNo2(String taskNo, String stationNo2, int grab_type, int status) {
        return palletPreAllocatePartRealtimesDao.findByTaskNoAndStationNo2(taskNo, stationNo2, grab_type, status);
    }

    public void updateSortStation(String taskNo, String stationNo2, String sortStation, int status, String sort_station) {
        palletPreAllocatePartRealtimesDao.updateSortStation(taskNo, stationNo2, sortStation, status, sort_station);
    }

    public void updateSortStation(String taskNo, String stationNo2, String sortStation, int status, String sort_station, int leftTrussNeedReplenishPartNum) {
        palletPreAllocatePartRealtimesDao.updateSortStation(taskNo, stationNo2, sortStation, status, sort_station, leftTrussNeedReplenishPartNum);
    }

    public PalletPreAllocatePartRealtimes getByTaskNoAndSortNo(String taskNo, int sortNo) {
        return palletPreAllocatePartRealtimesDao.getByTaskNoAndSortNo(taskNo, sortNo);
    }

    public void deleteByTaskNoAndStationNo2(String taskNoOrVirtualPalletId, String parentId) {
        palletPreAllocatePartRealtimesDao.deleteByTaskNoAndStationNo2(taskNoOrVirtualPalletId, parentId);
    }

    public List<Map<String, Object>> findByTaskNoAndStationNo3(String taskNo, String stationNoL3) {
        return palletPreAllocatePartRealtimesDao.findByTaskNoAndStationNo3(taskNo, stationNoL3);
    }

    public List<PalletPreAllocatePartRealtimes> findByTaskNoAndPartModel(String part_model, String task_no) {
        return palletPreAllocatePartRealtimesDao.findByTaskNoAndPartModel(part_model, task_no);
    }

    public void updateByTaskNoAndStationNo(String task_no, String station2) {
        palletPreAllocatePartRealtimesDao.updateByTaskNoAndStationNo(task_no, station2);
    }


    public void updateStatusAndRequestIdByTaskNoAndSortNo(String task_no, Integer sort_number, int status, String requestId,Station station) {
        palletPreAllocatePartRealtimesDao.updateStatusAndRequestIdByTaskNoAndSortNo(task_no, sort_number, status, requestId);
    }

    public void updateByRequestId(String requestId, int status) {
        palletPreAllocatePartRealtimesDao.updateByRequestId(requestId, status);
    }

    public List<PalletPreAllocatePartRealtimes> findByTaskNoAndStatus(String task_no, int status) {
        return palletPreAllocatePartRealtimesDao.findByTaskNoAndStatus(task_no, status);
    }

    public void updateStatus(String task_no, String stationNo, int status) {
        palletPreAllocatePartRealtimesDao.updateStatus(task_no, stationNo, status);
    }

    public void updateStackstatusByTaskNoAndSortNo(String task_no, int sort_number, int stack_status, Integer allocated) {
        palletPreAllocatePartRealtimesDao.updateStackstatusByTaskNoAndSortNo(task_no, sort_number, stack_status, allocated);
    }

    public List<Map<String, Object>> findPalletPreAllocatePartRealtimes(String task_no, String station_no, String sort_station) {
        return palletPreAllocatePartRealtimesDao.findPalletPreAllocatePartRealtimes(task_no, station_no, sort_station);
    }

    public List<PalletPreAllocatePartRealtimes> queryByCondition(String stationNo3, String parentId, String taskNo) {
        return palletPreAllocatePartRealtimesDao.queryByCondition(stationNo3, parentId, taskNo);
    }

    public PalletPreAllocatePartRealtimes findByModelSortnoSta2(String sort_no, String model, String station_no2, String task_no) {
        return palletPreAllocatePartRealtimesDao.findByModelSortnoSta2(sort_no, model, station_no2, task_no);
    }

    public PalletPreAllocatePartRealtimes findPartBySortNo(String sort_no, String model, String station_no2, String taskNo) {
        return palletPreAllocatePartRealtimesDao.findPartBySortNo(sort_no, model, station_no2, taskNo);
    }

    /**
     * @param taskNo
     * @param casingModel
     * @param stationNo
     * @param sortingStrategy 分拣策略
     * @return
     */
    public List<Map<String, Object>> findNeedSortParts(String taskNo, String casingModel, String stationNo, int sortingStrategy,boolean isMixedPart) {
        return palletPreAllocatePartRealtimesDao.findNeedSortParts(taskNo, casingModel, stationNo, sortingStrategy,isMixedPart);
    }


    /**
     * 还原工件数据到托盘预分配工件实时表公共方法
     *
     * @param station2    二级工位实体
     * @param task_no     任务编号
     * @param part_model  工件型号
     * @param sort_number 工件序号
     * @param qr_code     打码内容
     * @param requestId   请求工件ID
     */
    @Transactional(propagation= Propagation.REQUIRES_NEW)
    public void restorePartDataToPalletPreAllocate(Station station2, String task_no, String part_model, String sort_number, String qr_code,String requestId,String allocated) {
        //如果任务编号和工件序号不为空。
        if (StringUtils.isNotEmpty(task_no) && StringUtils.isNotEmpty(sort_number)) {
            //    ①　处理任务数据和工件序号数据；
            //    如果入参二级工位实体中是否虚拟钢板为是，根据任务编号和工件序号从“虚拟托盘表”和“虚拟托盘工件表”联表查询获取任务编号和工件原始序号赋值给入参的任务编号和工件序号。
            boolean isVirtualSteel = station2.getIsVirtualSteel();
            if (isVirtualSteel) {
                VirtualPalletParts virtualPalletParts = virtualPalletPartsService.findTaskNoAndSortNumber(task_no, StringUtils.getIntegerValue(sort_number));
                if (virtualPalletParts != null) {
                    task_no = virtualPalletParts.getTask_no();
                    sort_number = StringUtils.getStringValue(virtualPalletParts.getSort_number());
                }
            }

            //②　处理业务逻辑：
            //    根据任务编号和工件序号“托盘预分配工件实时表”获取数据，如果有数据则结束处理。
            PalletPreAllocatePartRealtimes palletPreAllocatePartRealtimes = palletPreAllocatePartRealtimesDao.findByParams(task_no, sort_number, null);
            if (palletPreAllocatePartRealtimes != null) {
                return;
            } else { // 如果没有数据，则通过任务编号和工件序号从“托盘预分配工件历史表”查询数据，
                PalletPreAllocatePartHistories palletPreAllocatePartHistories = palletPreAllocatePartHistoriesDao.findByTaskNoAndSortNumber(task_no, sort_number,"1");
                // 如果不存在数据，则结束处理，
                if (palletPreAllocatePartHistories == null) {
                    return;
                } else {
                    String station_no = palletPreAllocatePartHistories.getStation_no();
                    Station stationByNo = stationService.getStationByNo(station_no);
                    // 如果存在，将该任务对应的工件序号数据从“托盘预分配工件历史表”迁移到“托盘预分配工件实时表”中。
                    PalletPreAllocatePartRealtimes palletPreAllocatePartRealtimes1 = new PalletPreAllocatePartRealtimes();
                    BeanUtils.copyProperties(palletPreAllocatePartHistories, palletPreAllocatePartRealtimes1);
                    save(palletPreAllocatePartRealtimes1);
                    palletPreAllocatePartHistoriesDao.delete(palletPreAllocatePartHistories.getId());

                    LinkedHashMap<String, Object> keyFieldsMap =  new LinkedHashMap<String, Object>();
                }
            }

        }

        //    (2)如果打码内容不为空。
        if (StringUtils.isNotEmpty(qr_code) && !(StringUtils.isNotEmpty(task_no) && StringUtils.isNotEmpty(sort_number))) {
            //    根据打码内容从“托盘预分配工件实时表”获取数据，如果有数据则结束处理。
            PalletPreAllocatePartRealtimes palletPreAllocatePartRealtimes = palletPreAllocatePartRealtimesDao.findByField("graph_code_content", qr_code);
            // 如果没有数据，则通过打码内容从“托盘预分配工件历史表”查询数据，
            if (palletPreAllocatePartRealtimes == null) {
                PalletPreAllocatePartHistories palletPreAllocatePartHistories = palletPreAllocatePartHistoriesDao.findByField("graph_code_content", qr_code);
                // 如果不存在数据，则结束处理，
                if (palletPreAllocatePartHistories == null) {
                    return;
                } else {
                    String station_no = palletPreAllocatePartHistories.getStation_no();
                    Station stationByNo = stationService.getStationByNo(station_no);
                    // 如果存在，将任务编号对应的工件序号数据从“托盘预分配工件历史表”迁移到“托盘预分配工件实时表”中。
                    // 如果存在，将该任务对应的工件序号数据从“托盘预分配工件历史表”迁移到“托盘预分配工件实时表”中。
                    PalletPreAllocatePartRealtimes palletPreAllocatePartRealtimes1 = new PalletPreAllocatePartRealtimes();
                    BeanUtils.copyProperties(palletPreAllocatePartHistories, palletPreAllocatePartRealtimes1);
                    save(palletPreAllocatePartRealtimes1);
                    palletPreAllocatePartHistoriesDao.delete(palletPreAllocatePartHistories.getId());

                    LinkedHashMap<String, Object> keyFieldsMap =  new LinkedHashMap<String, Object>();
                }

            }

        }

        //   (3)如果任务编号、工件序号和打码内容为空，工件型号不为空。
        if (StringUtils.isEmpty(task_no) && StringUtils.isEmpty(sort_number) && StringUtils.isEmpty(qr_code) && StringUtils.isNotEmpty(part_model)) {
            //    根据工件型号从“托盘预分配工件实时表”获取数据，
            List<PalletPreAllocatePartRealtimes> list = palletPreAllocatePartRealtimesDao.findListByPartModelAndStatus(part_model, "1",allocated);
            // 如果有数据则结束处理。
            if (list != null && list.size() > 0) {
                if (StringUtils.isEmpty(requestId)){
                    return;
                }
                PalletPreAllocatePartRealtimes preAllocatePartRealtimes = palletPreAllocatePartRealtimesDao.findByField("request_id", requestId);
                if (preAllocatePartRealtimes==null){
                    PalletPreAllocatePartHistories historiesDaoByField = palletPreAllocatePartHistoriesDao.findByField("request_id", requestId);
                    if (historiesDaoByField == null){
                        return;
                    }else {
                        String station_no = historiesDaoByField.getStation_no();
                        Station stationByNo = stationService.getStationByNo(station_no);
                        PalletPreAllocatePartRealtimes palletPreAllocatePartRealtimes = new PalletPreAllocatePartRealtimes();
                        BeanUtils.copyProperties(historiesDaoByField, palletPreAllocatePartRealtimes);
                        save(palletPreAllocatePartRealtimes);
                        palletPreAllocatePartHistoriesDao.delete(historiesDaoByField.getId());

                        LinkedHashMap<String, Object> keyFieldsMap =  new LinkedHashMap<String, Object>();
                    }
                }else {
                    return;
                }

            } else {
                // 如果没有数据，则通过工件型号从“托盘预分配工件历史表”查询数据，
                List<PalletPreAllocatePartHistories> partHistorieslist = palletPreAllocatePartHistoriesDao.findListByPartModel(part_model,"1",allocated);
                // 如果不存在数据，则结束处理，
                if (partHistorieslist == null || partHistorieslist.size() <= 0) {
                    return;
                } else {
                    LinkedHashMap<String, Object> keyFieldsMap =  new LinkedHashMap<String, Object>();
                    // 如果存在，将工件型号对应最新一条数据从“托盘预分配工件历史表”迁移到“托盘预分配工件实时表”中。
                    PalletPreAllocatePartHistories palletPreAllocatePartHistories = partHistorieslist.get(0);
                    String station_no = palletPreAllocatePartHistories.getStation_no();
                    Station stationByNo = stationService.getStationByNo(station_no);
                    String logStation = "XTJK";
                    if(stationByNo != null){
                        logStation = stationByNo.getStationNoL1();
                    }else{
                        keyFieldsMap.put("stationNo3",station_no);
                    }
                    PalletPreAllocatePartRealtimes palletPreAllocatePartRealtimes = new PalletPreAllocatePartRealtimes();
                    BeanUtils.copyProperties(palletPreAllocatePartHistories, palletPreAllocatePartRealtimes);
                    save(palletPreAllocatePartRealtimes);
                    palletPreAllocatePartHistoriesDao.delete(palletPreAllocatePartHistories.getId());
                }

            }

        }


    }


    public void updateById(String preAllocatePartRealtimesId, int status) {
        palletPreAllocatePartRealtimesDao.updateById(preAllocatePartRealtimesId,status);
    }

    public List<PalletPreAllocatePartRealtimes> findDataByTime(String needDeleteTaskNo) {
        return palletPreAllocatePartRealtimesDao.findDataByTime(needDeleteTaskNo);
    }

    public List<String> findTaskNoByTime(Integer count) {
        return palletPreAllocatePartRealtimesDao.findTaskNoByTime(count);
    }

    public PalletPreAllocatePartRealtimes findByTaskNoAndSortNumber(String task_no, int sort_number) {
        return palletPreAllocatePartRealtimesDao.findByTaskNoAndSortNumber(task_no,sort_number);
    }

    public List<PalletPreAllocatePartRealtimes> findManualSortTaskInfo(String taskNo, String partSizeTypeNos) {
        return palletPreAllocatePartRealtimesDao.findManualSortTaskInfo(taskNo,partSizeTypeNos);
    }

    public void deleteByTaskNoAndSortNumber(String taskNo, Integer sortNumber) {
        palletPreAllocatePartRealtimesDao.deleteByTaskNoAndSortNumber(taskNo,sortNumber);
    }

    public PalletPreAllocatePartRealtimes queryByCasingAndSortNumber(String casingMode, Integer sortNumber) {
        return palletPreAllocatePartRealtimesDao.queryByCasingAndSortNumber(casingMode,sortNumber);
    }

    public PalletPreAllocatePartRealtimes queryByTaskNoAndSortNumber(String taskNo, Integer sortNumber) {
        return palletPreAllocatePartRealtimesDao.queryByTaskNoAndSortNumber(taskNo,sortNumber);
    }
    public List<Map<String, Object>> getSizeTypeNo(String taskNo,String stationNo,Integer allocated,List<Integer> statusList,List<String> sizeTypeNoList){
        return palletPreAllocatePartRealtimesDao.getSizeTypeNo(taskNo,stationNo,allocated,statusList,sizeTypeNoList);
    }
    public List<Map<String, Object>> getSizeTypeNoByFirstTask(List<String> sizeTypeNoList){
        return palletPreAllocatePartRealtimesDao.getSizeTypeNoByFirstTask(sizeTypeNoList);
    }

    public List<Map<String, Object>> findByPartModelAndStatus(String part_model, String partSizeTypeNos) {
        return palletPreAllocatePartRealtimesDao.findByPartModelAndStatus(part_model,partSizeTypeNos);
    }

    public List<Map<String, Object>> findMaxSortNo(String taskNo, String sortStation) {
        return palletPreAllocatePartRealtimesDao.findMaxSortNo(taskNo,sortStation);
    }

    public  List<Map<String,Object>> findByTaskNoAndNoStatus(String task_no, int status) {
        return palletPreAllocatePartRealtimesDao.findByTaskNoAndNoStatus(task_no,status);
    }

    public List<Map<String, Object>> getPart(boolean sortingType, boolean stackType, String stationNo) {
        return palletPreAllocatePartRealtimesDao.getPart(sortingType,stackType,stationNo);
    }

    public void deleteAlreadySortNeverStack(String pallet_no) {
        palletPreAllocatePartRealtimesDao.deleteAlreadySortNeverStack(pallet_no);
    }

    public void updateNeverSortPart(String pallet_no) {
        palletPreAllocatePartRealtimesDao.updateNeverSortPart(pallet_no);
    }

    public List<Map<String, Object>> findArriveStationParts(String sortingStationNo, String part_model) {
        return palletPreAllocatePartRealtimesDao.findArriveStationParts(sortingStationNo,part_model);
    }

    public List<Map<String, Object>> getTemplatePartList(String taskNo, String stationNo) {
        return palletPreAllocatePartRealtimesDao.getTemplatePartList(taskNo,stationNo);
    }

    public List<Map<String, Object>> findPartFlow(String partModels) {
        return palletPreAllocatePartRealtimesDao.findPartFlow(partModels);
    }

    public List<Map<String, Object>> findModelPartsAndPalletPreAllocatePart(String task_no,String station2){
        return palletPreAllocatePartRealtimesDao.findModelPartsAndPalletPreAllocatePart(task_no,station2);
    }

    public List<Map<String, Object>> findTaskNoAndPartModel(String task_no,String station2){
        return palletPreAllocatePartRealtimesDao.findTaskNoAndPartModel(task_no,station2);
    }

    public List<PalletPreAllocatePartRealtimes> findPalletPreAllocatePartRealtimesByTaskNo(String task_no, Integer code_status) {
        return palletPreAllocatePartRealtimesDao.findPalletPreAllocatePartRealtimesByTaskNo(task_no,code_status);
    }

    public PalletPreAllocatePartRealtimes findTrussGetOnePart(String stationNo,String sortStation){
        return palletPreAllocatePartRealtimesDao.findTrussGetOnePart(stationNo,sortStation);
    }

    public List<Map<String, Object>> getGrabPalletPreAllocatePartRealtimes(String stationNo3, String task){
        return palletPreAllocatePartRealtimesDao.getGrabPalletPreAllocatePartRealtimes(stationNo3,task);
    }


    public List<Map<String, Object>> getNotGrabPalletPreAllocatePartRealtimes(String stationNo3, String task,String joint_grab_no,int sort_order_num){
        return palletPreAllocatePartRealtimesDao.getNotGrabPalletPreAllocatePartRealtimes(stationNo3,task,joint_grab_no,sort_order_num);
    }
    /**
     * 获取当前任务带工件长宽的预分配实时表数据
     * @param taskNo
     * @return
     */
    public List<Map<String, Object>> getAvailablePartList(String taskNo) {
        return palletPreAllocatePartRealtimesDao.getAvailablePartList(taskNo);
    }

    public void updatePalletAndStatus(String palletPositonNo){
        palletPreAllocatePartRealtimesDao.updatePalletAndStatus(palletPositonNo);
    }

    /**
     * 根据工件型号，分拣状态喝分配状态获取数据
     * @param part_model
     * @param status
     * @param allocated
     * @return
     */
    public List<Map<String, Object>> getPalletPreAllocatePartRealtimes(String part_model, int status,int allocated){
        return palletPreAllocatePartRealtimesDao.getPalletPreAllocatePartRealtimes(part_model,status,allocated);
    }

    /**
     * 更新，更新“托盘预分配工件实时表”的“联抓编号”为新的联抓编号
     * “分拣状态”为“0 未分拣”，“分配状态”为“0 未分配”
     * 更新条件：“二级工位编号”为入参“二级工位实体”的“工位编号”、“生产任务编号”为入参“生产任务编号”、“分拣状态”不为“1已分拣（分拣成功）”
     * “新的联抓编号”规则为：如果“原联抓编号”没有“OLD_”前缀，则增加“OLD_”前缀。否则“新的联抓编号”为“原联抓编号”。
     * @param stationNo2
     * @param taskNo
     */
    public void updateJointGrabNo(String stationNo2,String taskNo){
//        palletPreAllocatePartRealtimesDao.updateJointGrabNo(stationNo2,taskNo);
        List<Map<String, Object>> jointGrabNo = palletPreAllocatePartRealtimesDao.findJointGrabNo(stationNo2, taskNo);
        palletPreAllocatePartRealtimesDao.updateJointGrabNo(stationNo2, taskNo);
    }

    public void updateByTaskNoAndSortNo(String jointGrabNo, String taskNo, Integer sortNo) {
        palletPreAllocatePartRealtimesDao.updateByTaskNoAndSortNo(jointGrabNo,taskNo,sortNo);
    }

    public List<PalletPreAllocatePartRealtimes> findByTaskGroupNoAndJoinGrabNo(String taskGroupNo, String jointGrabNo) {
        return palletPreAllocatePartRealtimesDao.findByTaskGroupNoAndJoinGrabNo(taskGroupNo,jointGrabNo);
    }

    /**
     *从“托盘预分配工件实时表”获取“联抓编号”和记录ID。查询条件：“任务编号”为入参“视觉文件内容”中“steel_no”属性值，“工件序号”为入参“视觉文件内容”中“sort_no”属性值。
     * @param taskNo
     * @param sortNumber
     * @return
     */
    public Map<String, Object> findIdAndJointGrabNo(String taskNo,Integer sortNumber){
        List<Map<String, Object>> idAndJointGrabNo = palletPreAllocatePartRealtimesDao.findIdAndJointGrabNo(taskNo, sortNumber);
        if (idAndJointGrabNo==null||idAndJointGrabNo.size()==0){
            return null;
        }else{
            return idAndJointGrabNo.get(0);
        }
    }

    public void updateJointGrabNoAndAllocated(String Ccs_pallet_no,String jointGrabNo,String palletPostionId, String palletBasicId, String palletPostStackPartId, String taskNo, Integer sortNo) {
        palletPreAllocatePartRealtimesDao.updateJointGrabNoAndAllocated(Ccs_pallet_no,jointGrabNo,palletPostionId,palletBasicId,palletPostStackPartId,taskNo,sortNo);
    }

    public void updateAllocatedAndStatus(String taskNo, String sortNo) {
        palletPreAllocatePartRealtimesDao.updateAllocatedAndStatus(taskNo,sortNo);
    }


    public void updateDataByPalletPositionNo(String palletPositionNo) {
        palletPreAllocatePartRealtimesDao.updateDataByPalletPositionNo(palletPositionNo);
    }

    public List<Map<String, Object>> findByPalletAndStatusAndAllocated(String palletPositionNo) {
        return palletPreAllocatePartRealtimesDao.findByPalletAndStatusAndAllocated(palletPositionNo);
    }

    public void updateDataById(String palletPreAllocatePartRealtimesId) {
        palletPreAllocatePartRealtimesDao.updateDataById(palletPreAllocatePartRealtimesId);
    }

    /**
     * “托盘预分配工件实时表”查询出“托盘位置编号”，“三级工位编号”。
     * 查询条件：“生产任务编号”为入参“生产任务实体”的“任务编号”，“工位编号”为入参“二级工位编号”，“分配状态”为“1 已分配”。分组条件：按“托盘位置编号”、“三级工位编号”分组。
     * @return
     */
    public List<PalletPreAllocatePartRealtimes> getByTaskNoAndStationNoAndAllocated(String task_no, String station_no2, int allocated){
        return palletPreAllocatePartRealtimesDao.getByTaskNoAndStationNoAndAllocated(task_no, station_no2, allocated);
    }
}

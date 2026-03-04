package com.tjpd.matching.tasksourcepallets.service;

import com.alibaba.fastjson.JSON;
import com.tjpd.matching.sourcepallet.SourcePalletPartModelDetailService;
import com.tjpd.matching.tasksourcepallets.dao.TaskSourcePalletsDao;
import com.tjpd.matching.tasksourcepallets.domain.TaskSourcePallets;
import com.tjpd.matching.tasktargetpallets.domain.TaskTargetPallets;
import com.tjpd.platform.core.BaseDao;
import com.tjpd.platform.core.BaseService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * @author zhangyong
 * @date 2023/9/26 14:18
 */
@Service
public class TaskSourcePalletsService  extends BaseService<TaskSourcePallets> {
    @Autowired
    private TaskSourcePalletsDao taskSourcePalletsDao;
    @Autowired
    private SourcePalletPartModelDetailService sourcePalletPartModelDetailService;
    @Override
    public BaseDao<TaskSourcePallets> getDao() {
        return taskSourcePalletsDao;
    }

    public List<Map<String, Object>> getByStationNo3AndStatus(String stationNo3, Integer status) {
        return taskSourcePalletsDao.getByStationNo3AndStatus(stationNo3, status);
    }

    public List<Map<String,Object>> queryInfo(String task_no) {
        List<Map<String, Object>> queryList = taskSourcePalletsDao.queryInfo(task_no);
        return queryList;
    }

    public void updByPalletNo(String sourcePalletNo) {
        taskSourcePalletsDao.updByPalletNo(sourcePalletNo);
    }

    public void updTargetByPalletNo(String sourcePalletNo) {
        taskSourcePalletsDao.updTargetByPalletNo(sourcePalletNo);
    }

    public void updSourcePallets(String task_no,String source_pallet_status) {
        taskSourcePalletsDao.updSourcePallets(task_no,source_pallet_status);
    }

    /**
     * @author maohaiyang
     * @date 2023/11/06
     */
    public void updateByPositionNo(String pallet_position_no, TaskSourcePallets taskSourcePallets) {
        taskSourcePalletsDao.updateByPositionNo(pallet_position_no, taskSourcePallets);
    }


    public TaskSourcePallets findIsOrNot(String task_no, String station_no3, String pallet_position_no, int status) {
        TaskSourcePallets taskSourcePallets = taskSourcePalletsDao.findIsOrNot(task_no, station_no3, pallet_position_no, status);
        return taskSourcePallets;
    }

    public void deletByPalletPositionNoAndStatus(String pallet_position_no, int status) {
        taskSourcePalletsDao.deletByPalletPositionNoAndStatus(pallet_position_no,status);
    }

    public List<TaskSourcePallets> queryByPalletPositionNoAndStatus(String station_no3, int status) {
        List<TaskSourcePallets> taskSourcePallets = taskSourcePalletsDao.queryByPalletPositionNoAndStatus(station_no3, status);
        return taskSourcePallets;
    }

    public void deletByStationNoAndStatus(String station_no3, int status, String pallet_position_no) {
        taskSourcePalletsDao.deletByStationNoAndStatus(station_no3,status,pallet_position_no);
    }

    public void updBySourcePalletPositionNo(String pallet_position_id, int status,String ccs_pallet_no) {
        taskSourcePalletsDao.updBySourcePalletPositionNo(pallet_position_id,status,ccs_pallet_no);
    }

    public List<TaskSourcePallets> queryByTaskNoAndStationNo3(String task_no, String stationNo) {
        ArrayList<TaskSourcePallets> arrayList = new ArrayList<>();
        List<Map<String, Object>> list = taskSourcePalletsDao.queryByTaskNoAndStationNo3(task_no, stationNo);
        for (Map<String, Object> map : list) {
            TaskSourcePallets taskSourcePallets = JSON.parseObject(JSON.toJSONString(map), TaskSourcePallets.class);
            arrayList.add(taskSourcePallets);
        }
        return arrayList;
    }

    public void updateById(String id) {
        taskSourcePalletsDao.updateById(id);
    }

    public TaskSourcePallets findSourcePalletNo(String task_no,Integer source_pallet_status){
        List<TaskSourcePallets> sourcePalletNo = taskSourcePalletsDao.findSourcePalletNo(task_no, source_pallet_status);
        if (sourcePalletNo!=null&&sourcePalletNo.size()>0){
            return sourcePalletNo.get(0);
        }else{
            return null;
        }
    }

    public void updateStatus(String sourcePalletNo, String task_no, String stationNo) {
        ////更新更新生产任务来料托盘表状态为0未执行、生产任务编号为空、目标托盘编号为空
        taskSourcePalletsDao.updateStatus(sourcePalletNo,task_no,stationNo);
    }

    public List<TaskSourcePallets> queryByTaskNoAndStationNoAndStatus(String task_no,String station_no,int source_pallet_status){
        return taskSourcePalletsDao.queryByTaskNoAndStationNoAndStatus(task_no, station_no, source_pallet_status);
    }

    public void updateTaskNoAndTargetPalletEmpty(String task_no,String station_no3){
        taskSourcePalletsDao.updateTaskNoAndTargetPalletEmpty(task_no,station_no3);
    }

    public void updateTaskNoAndTargetPalletEmptyAndStatusInitial(String task_no,String station_no3){
        taskSourcePalletsDao.updateTaskNoAndTargetPalletEmptyAndStatusInitial(task_no,station_no3);
    }

    public void updateSourcePalletStatusById(String id,String target_pallet_no) {
        taskSourcePalletsDao.updateSourcePalletStatusById(id,target_pallet_no);
    }

    public List<TaskSourcePallets> queryByTaskNoAndStationNo(String task_no, String stationNo) {
        return taskSourcePalletsDao.queryByTaskNoAndStationNo(task_no,stationNo);
    }

    public void updateByTaskNoAndStationNo3(String task_no, String station_no3) {
        taskSourcePalletsDao.updateByTaskNoAndStationNo3(task_no,station_no3);
    }

    public void updateByPalletNo(String unPlanedSourcePalletNo) {
        taskSourcePalletsDao.updateByPalletNo(unPlanedSourcePalletNo);
    }

    public void updateByParamPalletNo(String palletNoParam, String pallet_no, String css_pallet_no, String pallet_position_no, String taskNo) {
        taskSourcePalletsDao.updateByParamPalletNo(palletNoParam, pallet_no, css_pallet_no, pallet_position_no, taskNo);
    }

    public void deletePallet(String source_pallet_no){
        //删除生产任务来料托盘表
        taskSourcePalletsDao.deletePallet(source_pallet_no);
        //删除来料托盘工件型号详情表
        sourcePalletPartModelDetailService.deleteCode(source_pallet_no);

    }

    public TaskSourcePallets findSourcePalletByPalletNo(String pallet_no, int source_pallet_status) {
        return taskSourcePalletsDao.findSourcePalletByPalletNo(pallet_no,source_pallet_status);
    }

    public TaskSourcePallets getBySourceStatusAndTaskNo(String task_no, int source_pallet_status) {
        return taskSourcePalletsDao.getBySourceStatusAndTaskNo(task_no,source_pallet_status);
    }

    public void updateByUnPlanNo(String unPlanedSourcePalletNo) {
        taskSourcePalletsDao.updateByUnPlanNo(unPlanedSourcePalletNo);
    }

    public TaskSourcePallets queryByStationAndStatus(String station_no3, int source_pallet_status) {
        return taskSourcePalletsDao.queryByStationAndStatus(station_no3,source_pallet_status);
    }
    public boolean findSourceCcsPallet(String source_ccs_pallet_no){
        List<TaskSourcePallets> sourceCcsPallet = taskSourcePalletsDao.findSourceCcsPallet(source_ccs_pallet_no);
        if (sourceCcsPallet==null||sourceCcsPallet.size()==0){
            return true;
        }else{
            return false;
        }
    }
}

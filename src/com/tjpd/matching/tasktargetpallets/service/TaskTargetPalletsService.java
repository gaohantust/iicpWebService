package com.tjpd.matching.tasktargetpallets.service;

import com.tjpd.matching.tasktargetpallets.dao.TaskTargetPalletsDao;
import com.tjpd.matching.tasktargetpallets.domain.TaskTargetPallets;
import com.tjpd.platform.core.BaseDao;
import com.tjpd.platform.core.BaseService;
import com.tjpd.sortingMatching.ccs.receiveTask.domain.Tasks;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

/**
 * @author zhangyong
 * @date 2023/9/26 13:55
 */
@Service
public class TaskTargetPalletsService  extends BaseService<TaskTargetPallets> {
    @Autowired
    private TaskTargetPalletsDao taskTargetPalletsDao;
    @Override
    public BaseDao<TaskTargetPallets> getDao() {
        return taskTargetPalletsDao;
    }

    public List<Map<String, Object>> getByStationNo3AndStatus(String stationNo3, Integer status) {
        return taskTargetPalletsDao.getByStationNo3AndStatus(stationNo3, status);
    }

    /**
     * 修改生产任务目标托盘表状态
     * @param target_pallet_no 目标托盘编号
     * @param status 目标托盘执行状态
     */
    public void updatePalletStatus(String target_pallet_no,int status){
        taskTargetPalletsDao.updatePalletStatus(target_pallet_no,status);
    }

    public List<Map<String,Object>> queryInfo(String task_no) {
        List<Map<String, Object>> queryList = taskTargetPalletsDao.queryInfo(task_no);
        return queryList;
    }

    public void updByPalletNo(String targetPalletNo) {
        taskTargetPalletsDao.updByPalletNo(targetPalletNo);
    }

    public void updTasks(String task_no,String status) {
        taskTargetPalletsDao.updTasks(task_no,status);
    }

    public TaskTargetPallets queryByTaskNo(String task_no) {
        TaskTargetPallets taskTargetPallet = taskTargetPalletsDao.queryByTaskNo(task_no);
        return taskTargetPallet;
    }

    /**
     * @author maohaiyang
     * @date 2023/10/27
     */
    public TaskTargetPallets getByStationNo3AndTarPalletStatus(String station_no3, Integer target_pallet_status) {
        return taskTargetPalletsDao.getByStationNo3AndTarPalletStatus(station_no3, target_pallet_status);
    }

    public void updBySourcePalletPositionNo(String pallet_position_id, int status,String ccs_pallet_no,int is_first_use) {
        taskTargetPalletsDao.updBySourcePalletPositionNo(pallet_position_id,status,ccs_pallet_no,is_first_use);
    }

    /**
     * @param task_no
     * @param stationNo
     * @param status
     * @return
     */
    public List<TaskTargetPallets> queryByStation3AndTaskNoAndStatus(String task_no, String stationNo, int status) {
        return taskTargetPalletsDao.queryByStation3AndTaskNoAndStatus(task_no,stationNo,status);
    }

    public List<TaskTargetPallets> queryByStationNo3AndStatus(String station_no3, int status) {
        return taskTargetPalletsDao.queryByStationNo3AndStatus(station_no3,status);
    }

    public List<TaskTargetPallets> queryByTaskNoAndStation3No(String task_no, String stationNo) {
        return taskTargetPalletsDao.queryByTaskNoAndStation3No(task_no,stationNo);
    }

    public List<TaskTargetPallets> queryByTaskNoAndStation3NoAndStatusNotTo2(String task_no,String station_no){
        return taskTargetPalletsDao.queryByTaskNoAndStation3NoAndStatusNotTo2(task_no,station_no);
    }

    public void updateTargetPalletStatusById(String id) {
        taskTargetPalletsDao.updateTargetPalletStatusById(id);
    }

    public String findTargetPalletNo(String task_no, String pallet_position_no) {
        return taskTargetPalletsDao.findTargetPalletNo(task_no,pallet_position_no);
    }

    public List<Map<String, Object>> queryTaskNoByPalletNo(String pallet_no) {
        return taskTargetPalletsDao.queryTaskNoByPalletNo(pallet_no);
    }

    public List<Map<String, Object>> findByTaskNoAndTargetPalletStatus(String taskNo, int target_pallet_status) {
        return taskTargetPalletsDao.findByTaskNoAndTargetPalletStatus(taskNo, target_pallet_status);
    }

    /*
    根据中控托盘编号查询目标托盘    为空 返回 true
     */
    public boolean findTargetPalletNo(String target_ccs_pallet_no){
        List<Map<String, Object>> targetPalletNo = taskTargetPalletsDao.findTargetPalletNo(target_ccs_pallet_no);
        if (targetPalletNo==null||targetPalletNo.size()==0){
            return true;
        }else{
            return false;
        }
    }

    /**
     *  查询生产任务目标托盘中时候存在不是完成状态的托盘
     *   存在返回 true
     * @param taskNo
     */
    public boolean findTaskTargetPallets(String taskNo){
        List<Map<String, Object>> targetPalletNo = taskTargetPalletsDao.findTaskTargetPallets(taskNo);
        if (targetPalletNo==null||targetPalletNo.size()==0){
            return false;
        }else{
            return true;
        }
    }

    public TaskTargetPallets findTargetCcsPalletNoAndTaskNo(String target_ccs_pallet_no,String task_no){
        return taskTargetPalletsDao.findTargetCcsPalletNoAndTaskNo(target_ccs_pallet_no,task_no);
    }
    public List<TaskTargetPallets> findStationNo2(String station_no2){
        return taskTargetPalletsDao.findStationNo2(station_no2);
    }
}

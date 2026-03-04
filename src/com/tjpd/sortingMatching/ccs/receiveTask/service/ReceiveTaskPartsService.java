package com.tjpd.sortingMatching.ccs.receiveTask.service;

import com.tjpd.platform.core.BaseDao;
import com.tjpd.platform.core.BaseService;
import com.tjpd.sortingMatching.ccs.receiveTask.dao.ReceiveTaskPartsDao;
import com.tjpd.sortingMatching.ccs.receiveTask.domain.TaskParts;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

@Service
public class ReceiveTaskPartsService extends BaseService<TaskParts> {

    @Autowired
    private ReceiveTaskPartsDao receiveTaskPartsDao;

    @Override
    public BaseDao<TaskParts> getDao() {
        return receiveTaskPartsDao;
    }

    public List<TaskParts> findByTaskId(String taskId) {
        return receiveTaskPartsDao.findByTaskId(taskId);
    }

    public void deleteByTaskId(String task_id) {
        receiveTaskPartsDao.deleteByTaskId(task_id);
    }

    public  List<Map<String,Object>> getByTaskNoAndPartModelAndSortNum(String taskNo,String partModel,String sortNum){
        return receiveTaskPartsDao.getByTaskNoAndPartModelAndSortNum(taskNo,partModel,sortNum);
    }

    public List<Map<String, Object>> findDetails(Map<String, Object> params) {
        return receiveTaskPartsDao.findDetails(params);
    }

    public TaskParts findByTaskIdAndSortNum(String task_no, int sort_number) {
        return receiveTaskPartsDao.findByTaskIdAndSortNum(task_no,sort_number);
    }
    public TaskParts findByTaskIdAndPartModel(String task_no, String part_model) {
        return receiveTaskPartsDao.findByTaskIdAndPartModel(task_no,part_model);
    }

    public void updateByTaskNoAndPartModel(String taskNo, int sort_number,String coding_result) {
        receiveTaskPartsDao.updateByTaskNoAndPartModel(taskNo,sort_number,coding_result);
    }

    public void deleteByTaskNoAndSortNumber(String taskNo, Integer sortNumber) {
        receiveTaskPartsDao.deleteByTaskNoAndSortNumber(taskNo,sortNumber);
    }


    public void updateByTaskNoAndSortNumber(String steel_no, int sort_no, String coding_result) {
        receiveTaskPartsDao.updateByTaskNoAndSortNumber(steel_no,sort_no,coding_result);
    }

    public List<TaskParts> findByTaskIdAndSortNumAndPartModel(String copyBeforeCasing, String partModel, int copyBeforeSortNo) {
        return receiveTaskPartsDao.findByTaskIdAndSortNumAndPartModel(copyBeforeCasing,partModel,copyBeforeSortNo);
    }

    public void updateJointGrabNo(String station,String task_no,String station2){
        receiveTaskPartsDao.updateJointGrabNo(station,task_no,station2);
    }

    public List<Map<String, Object>> findSortNoByTaskIdAndSortNo(String steel_no, String steel_station, String joint_grab_no, Integer sort_no) {
        return receiveTaskPartsDao.findSortNoByTaskIdAndSortNo(steel_no,steel_station,joint_grab_no,sort_no);
    }

    public List<Map<String, Object>> findSortNoByTaskIdAndSortNo1(String steel_no, String steel_station, String joint_grab_no, Integer sort_no) {
        return receiveTaskPartsDao.findSortNoByTaskIdAndSortNo1(steel_no,steel_station,joint_grab_no,sort_no);
    }

    public List<Map<String, Object>> findSortNumberAndPartModel(String taskNo,String stationNo,String joint_grab_no,String id,Integer sort_no){
        return receiveTaskPartsDao.findSortNumberAndPartModel(taskNo,stationNo,joint_grab_no,id,sort_no);
    }
}

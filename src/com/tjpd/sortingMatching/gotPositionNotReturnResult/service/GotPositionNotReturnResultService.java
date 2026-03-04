package com.tjpd.sortingMatching.gotPositionNotReturnResult.service;

import com.tjpd.platform.core.BaseDao;
import com.tjpd.platform.core.BaseService;
import com.tjpd.sortingMatching.gotPositionNotReturnResult.dao.GotPositionNotReturnResultDao;
import com.tjpd.sortingMatching.gotPositionNotReturnResult.domain.GotPositionNotReturnResult;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

@Service
public class GotPositionNotReturnResultService extends BaseService<GotPositionNotReturnResult> {

    @Autowired
    private GotPositionNotReturnResultDao gotPositionNotReturnResultDao;

    @Override
    public BaseDao<GotPositionNotReturnResult> getDao() {
        return gotPositionNotReturnResultDao;
    }


    //根据任务编号、套料图型号和工件序号从“已请求托盘位置未返回码盘结果表”删除对应数据。
    public void deleteByTaskNoAndModelAndSortNo(String task_no, String casing_model, Integer sort_no) {
        gotPositionNotReturnResultDao.deleteByTaskNoAndModelAndSortNo(task_no, casing_model, sort_no);
    }

    public List<Map<String, Object>> selectByTaskNoAndModelAndSortNo(String task_no, String casing_model, Integer sort_no) {
        return gotPositionNotReturnResultDao.selectByTaskNoAndModelAndSortNo(task_no, casing_model, sort_no);
    }

    //则根据工件型号和二级工位编号从“已请求托盘位置未返回码盘结果表”删除任务编号为空且时间最早的记录。
    public void deleteByPartModelAndStationNo2(String part_model, String station_no2) {
        gotPositionNotReturnResultDao.deleteByPartModelAndStationNo2(part_model, station_no2);
    }

    public void deleteByStationNo2(String station_no2) {
        gotPositionNotReturnResultDao.deleteByStationNo2(station_no2);
    }
    public void deleteByPartModelAndStationNo3(String part_model, String station_no3) {
        gotPositionNotReturnResultDao.deleteByPartModelAndStationNo3(part_model, station_no3);
    }

    public void deleteByPalletAndSortNo(String pallet_position_no, Integer sort_number) {
        gotPositionNotReturnResultDao.deleteByPalletAndSortNo(pallet_position_no, sort_number);
    }

    /**
     * 根据托盘位置编号查询“已请求托盘位置未返回码盘结果表”
     *
     * @param pallet_position_id
     * @return
     */
    public List<Map<String, Object>> findByPalletPositionNo(String pallet_position_id,String eliminateId) {
        return gotPositionNotReturnResultDao.findByPalletPositionNo(pallet_position_id,eliminateId);
    }

    // 根据入参请求工件唯一号和工位编号（如果当前工位是二级工位，表中“二级工位编号”为当前工位编号，
    // 如果当前工位是三级工位，表中“三级工位编号”为当前工位编号）查询“已请求托盘位置未返回码盘结果表”数据，
//    public GotPositionNotReturnResult findByTaskNumberAndStation2Or3(String taskNumber, String station_no2, String station_no3) {
//        return gotPositionNotReturnResultDao.findByTaskNumberAndStation2Or3(taskNumber, station_no2, station_no3);
//    }

    public List<GotPositionNotReturnResult> findByTaskNumberAndStation2(String taskNumber, String station_no2) {
        return gotPositionNotReturnResultDao.findByTaskNumberAndStation2(taskNumber, station_no2);
    }
    public List<GotPositionNotReturnResult> findByTaskNumberAndStation2(String taskNumber, String station_no2,String eliminateId) {
        return gotPositionNotReturnResultDao.findByTaskNumberAndStation2(taskNumber, station_no2,eliminateId);
    }

    public GotPositionNotReturnResult findByTaskNumberAndSortNo(String taskNumber, Integer sort_no) {
        return gotPositionNotReturnResultDao.findByTaskNumberAndSortNo(taskNumber, sort_no);
    }

    public GotPositionNotReturnResult getByPalletPositionIdAndSortNumber(String pallet_pre_stack_part_id,int sort_no ){
        return gotPositionNotReturnResultDao.getByPreStackPartIdAndSortNumber(pallet_pre_stack_part_id,sort_no);
    }

    public List<Map<String, Object>> findByTaskNoAndStation2(String task_no, String stationNo2) {
        return gotPositionNotReturnResultDao.findByTaskNoAndStation2(task_no,stationNo2);
    }

    public GotPositionNotReturnResult findIdByCondition(String steel_no, String sort_no, String stationNo2) {
        return gotPositionNotReturnResultDao.findIdByCondition(steel_no,sort_no,stationNo2);
    }

    public void deleteById(String id) {
        gotPositionNotReturnResultDao.deleteById(id);
    }
}

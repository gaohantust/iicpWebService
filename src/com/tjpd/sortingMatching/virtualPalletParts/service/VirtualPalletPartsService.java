package com.tjpd.sortingMatching.virtualPalletParts.service;

import com.tjpd.platform.core.BaseDao;
import com.tjpd.platform.core.BaseService;
import com.tjpd.sortingMatching.virtualPalletParts.dao.VirtualPalletPartsDao;
import com.tjpd.sortingMatching.virtualPalletParts.domain.VirtualPalletParts;
import com.tjpd.sortingMatching.virtualPallets.domain.VirtualPallets;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

@Service
public class VirtualPalletPartsService extends BaseService<VirtualPalletParts> {

    @Autowired
    private VirtualPalletPartsDao virtualPalletPartsDao;

    @Override
    public BaseDao<VirtualPalletParts> getDao() {
        return virtualPalletPartsDao;
    }

    /**
     * 根据虚拟托盘基础信息表id删除虚拟托盘工件表数据
     * @param virtual_pallet_id
     */
    public void deleteVirtualPalletId(String virtual_pallet_id){
        virtualPalletPartsDao.deleteVirtualPalletId(virtual_pallet_id);
    }

    public boolean isExistSub(String virtual_pallet_id){
       return virtualPalletPartsDao.isExistSub(virtual_pallet_id);
    }

    public VirtualPalletParts getByVirtualPalletIdAndPartModelAndSortNumber(String virtualPalletId,String partModel,
                                                                            Integer sortNumber){
        return virtualPalletPartsDao.getByVirtualPalletIdAndPartModelAndSortNumber(virtualPalletId,partModel,sortNumber);
    }
    public VirtualPalletParts getByVirtualPalletIdAndNewSortNumber(String virtualPalletId,
                                                                            Integer newSortNum){
        return virtualPalletPartsDao.getByVirtualPalletIdAndNewSortNumber(virtualPalletId,newSortNum);
    }

    public VirtualPalletParts getByTaskNoAndSortNumber(String taskNo,Integer sortNum){
        return virtualPalletPartsDao.getByTaskNoAndSortNumber(taskNo,sortNum);
    }
    public List<Map<String, Object>> getByVirtualPalletId(String virtualPalletId){
        return virtualPalletPartsDao.getByVirtualPalletId(virtualPalletId);
    }

    public List<Map<String, Object>> getByVirtualPalletNo(String virtualPalletNo,Integer stackStatus){
        return virtualPalletPartsDao.getByVirtualPalletNo(virtualPalletNo,stackStatus);
    }

    public List<Map<String, Object>> getByVirtualPalletNoAndStationL3No(String virtualPalletNo,String stationL3No){
        return virtualPalletPartsDao.getByVirtualPalletNoAndStationL3No(virtualPalletNo,stationL3No);
    }

    public List<Map<String, Object>> getByTaskNoAndStation(String taskNo,String stationNo,int status, int partStatus){
        return virtualPalletPartsDao.getByTaskNoAndStation(taskNo,stationNo,status,partStatus);
    }
    public List<Map<String, Object>> getByTaskNoAndStationCoding(String taskNo,String stationNo,int status, int partStatus,String sub_pallet_no){
        return virtualPalletPartsDao.getByTaskNoAndStationCoding(taskNo,stationNo,status,partStatus,sub_pallet_no);
    }

    public void updateStationInfo(String virtual_pallet_id, String station_no2, String station_no3,double virtualPartInterval) {
        virtualPalletPartsDao.updateStationInfo(virtual_pallet_id,station_no2,station_no3,virtualPartInterval);
    }

    public void updateSortOrderNum(String virtualPalletPartId,int sortOrderNo){
        virtualPalletPartsDao.updateSortOrderNum(virtualPalletPartId,sortOrderNo);
    }

    public VirtualPalletParts findByParams(String task_no, String station_no3, Integer new_sort_number) {
       return virtualPalletPartsDao.findByParams(task_no,station_no3,new_sort_number);
    }

    public void updateStackStatusByVirtualPalletIdAndStationNo(String taskNoOrVirtualPalletId, String stationNo, int status,String sql) {
        virtualPalletPartsDao.updateStackStatusByVirtualPalletIdAndStationNo(taskNoOrVirtualPalletId,stationNo,status,sql);
    }

    public List<Map<String, Object>> getByTaskNoAndStation(String taskNo,String stationNo){
        return virtualPalletPartsDao.getByTaskNoAndStation(taskNo,stationNo);
    }

    public List<Map<String, Object>> getOneByVirtualPalletId(String virtualPalletId){
        return virtualPalletPartsDao.getOneByVirtualPalletId(virtualPalletId);
    }


    public void deleteByVirtualPalletIdAndStationNo2(String taskNoOrVirtualPalletId, String parentId,String sql) {
        virtualPalletPartsDao.deleteByVirtualPalletIdAndStationNo2(taskNoOrVirtualPalletId,parentId,sql);
    }

    public VirtualPalletParts getByidAndSortNumber(String steel_no, Integer sort_no) {
        return virtualPalletPartsDao.getByidAndSortNumber(steel_no,sort_no);
    }

    public List<VirtualPalletParts> findByIdAndStatus(String task_no, int status) {
        return virtualPalletPartsDao.findByIdAndStatus(task_no,status);
    }

    public List<Map<String, Object>> getByVirtualPalletIdAndStation(String virtualPalletId, String stationNo) {
        return virtualPalletPartsDao.getByVirtualPalletIdAndStation(virtualPalletId,stationNo);
    }

    public List<Map<String, Object>> getCodeConfigSuccessByVirtualPalletId(String virtualPalletId){
        return virtualPalletPartsDao.getCodeConfigFailedByVirtualPalletId(virtualPalletId);
    }

    public VirtualPalletParts findTaskNoAndSortNumber(String task_no, Integer sort_no) {
        return virtualPalletPartsDao.findTaskNoAndSortNumber(task_no,sort_no);
    }

    public List<VirtualPalletParts> findByVirtualPalletIdAndStation(String virtual_pallet_id, String station_no) {
        return virtualPalletPartsDao.findByVirtualPalletIdAndStation(virtual_pallet_id,station_no);
    }

    public void deleteByTaskNoAndSortNumber(String taskNo, Integer sortNumber) {
        virtualPalletPartsDao.deleteByTaskNoAndSortNumber(taskNo,sortNumber);
    }

    public VirtualPalletParts queryByIdAndSortNumber(String id, int sortNumber) {
        return virtualPalletPartsDao.queryByIdAndSortNumber(id,sortNumber);
    }

    public List<Map<String,Object>> queryByVirtualPalletNoAndSortNumber(String virtualPalletNo, Integer sortNumber) {
        return virtualPalletPartsDao.queryByVirtualPalletNoAndSortNumber(virtualPalletNo,sortNumber);
    }
}

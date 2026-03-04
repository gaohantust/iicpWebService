package com.tjpd.sortingMatching.standardPartSucker.service;

import com.tjpd.platform.core.BaseDao;
import com.tjpd.platform.core.BaseService;
import com.tjpd.sortingMatching.standardPartSucker.dao.StandardPartSuckerDao;
import com.tjpd.sortingMatching.standardPartSucker.domain.StandardPartSucker;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

@Service
public class StandardPartSuckerService extends BaseService<StandardPartSucker> {
    @Autowired
    private StandardPartSuckerDao standardPartSuckerDao;
    @Override
    public BaseDao<StandardPartSucker> getDao() {
        return standardPartSuckerDao;
    }

    public boolean deleteByStandardPartIds(List<String> standardPartIdList){
        List<StandardPartSucker> suckerList = standardPartSuckerDao.selectByStandardPartIds(standardPartIdList);
        if(suckerList != null && suckerList.size() > 0){
            return standardPartSuckerDao.deleteByStandardPartIds(standardPartIdList);
        }
        return true;
    }

    public List<StandardPartSucker> getByStandardPartIds(List<String> standardPartIdList){
        return standardPartSuckerDao.selectByStandardPartIds(standardPartIdList);
    }

    public List<Map<String,Object>> getByStandardPartId(String partId){
        return standardPartSuckerDao.selectByStandardPartId(partId);
    }

    public List<Map<String, Object>> getStandardPartSuckerTemplateInfo(String standardPartId, String stationNoL1) {
        return standardPartSuckerDao.getStandardPartSuckerTemplateInfo(standardPartId,stationNoL1);
    }

    public List<Map<String,Object>> getByVirtualPalletsIdAndSortNumber(String virtualPalletsId,int sortNumber,String station_no) {
        return standardPartSuckerDao.getByVirtualPalletsIdAndSortNumber(virtualPalletsId,sortNumber,station_no);
    }

    public List<StandardPartSucker> getByPartIdAndStationNo(String partId,String stationNo) {
        return standardPartSuckerDao.getByPartIdAndStationNo(partId,stationNo);
    }

    public List<Map<String, Object>> getSuckList(String id, String stationNoL1) {
        return standardPartSuckerDao.getSuckList(id, stationNoL1);
    }

}

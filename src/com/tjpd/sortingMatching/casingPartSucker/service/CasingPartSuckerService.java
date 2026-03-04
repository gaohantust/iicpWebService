package com.tjpd.sortingMatching.casingPartSucker.service;

import com.tjpd.platform.core.BaseDao;
import com.tjpd.platform.core.BaseService;
import com.tjpd.sortingMatching.casingPartSucker.dao.CasingPartSuckerDao;
import com.tjpd.sortingMatching.casingPartSucker.domain.CasingPartSucker;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

@Service
public class CasingPartSuckerService extends BaseService<CasingPartSucker> {
    @Autowired
    private CasingPartSuckerDao casingPartSuckerDao;
    @Override
    public BaseDao<CasingPartSucker> getDao() {
        return casingPartSuckerDao;
    }

    public List<Map<String,Object>> getCasingPartSucker(String casing_part_id) {

        return casingPartSuckerDao.getCasingPartSucker(casing_part_id);
    }

    public List<Map<String,Object>> getByCasingModelAndSortNumber(String casingModel,int sortNumber,String station_no) {
        return casingPartSuckerDao.getByCasingModelAndSortNumber(casingModel,sortNumber,station_no);
    }

    public List<Map<String,Object>> getByCasingPartIdAndStationNo(String casingPartId,String stationNo) {
        return casingPartSuckerDao.getByCasingPartIdAndStationNo(casingPartId,stationNo);
    }

    public List<Map<String, Object>> findByCasingModel(String casing_model) {
        return casingPartSuckerDao.findByCasingModel(casing_model);
    }

    public List<Map<String, Object>> getSuckerType(String sucker_id) {
        return casingPartSuckerDao.getSuckerType(sucker_id);
    }

    public List<Map<String, Object>> getCasingPartSuckerTemplateInfo(String id, String stationNoL1) {
        return casingPartSuckerDao.getCasingPartSuckerTemplateInfo(id,stationNoL1);
    }
}

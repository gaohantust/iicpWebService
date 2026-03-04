package com.tjpd.setting.station.service;

import com.tjpd.platform.core.BaseDao;
import com.tjpd.platform.core.BaseService;
import com.tjpd.setting.station.dao.StationRunStatusDao;
import com.tjpd.setting.station.domain.StationRunStatus;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class StationRunStatusService extends BaseService<StationRunStatus> {
    @Autowired
    private StationRunStatusDao stationRunStatusDao;
    @Override
    public BaseDao<StationRunStatus> getDao() {
        return stationRunStatusDao;
    }

    public List<StationRunStatus> getByParentIdAndStatus(String parent_id, Integer safety_mark_status){
        return stationRunStatusDao.getByParentIdAndStatus(parent_id,safety_mark_status);
    }

    public void updateSafetyMarkByParentId(String parent_id, Integer safety_mark_status){
        stationRunStatusDao.updateSafetyMarkByParentId(parent_id,safety_mark_status);
    }

    public StationRunStatus findByStationL2AndL3(String station_no2, String station_no3) {
        return stationRunStatusDao.findByStationL2AndL3(station_no2,station_no3);
    }

    public List<StationRunStatus> findByStationL2AndStatus(String station_no, Integer safety_mark_status) {
        return stationRunStatusDao.getByParentIdAndStatus(station_no,safety_mark_status);
    }
}

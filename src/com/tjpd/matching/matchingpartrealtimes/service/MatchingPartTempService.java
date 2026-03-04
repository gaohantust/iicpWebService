package com.tjpd.matching.matchingpartrealtimes.service;

import com.tjpd.matching.matchingpartrealtimes.dao.MatchingPartTempDao;
import com.tjpd.matching.matchingpartrealtimes.domain.MatchingPartRealtimes;
import com.tjpd.matching.matchingpartrealtimes.domain.MatchingPartTemp;
import com.tjpd.platform.core.BaseDao;
import com.tjpd.platform.core.BaseService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

@Service
public class MatchingPartTempService extends BaseService<MatchingPartTemp> {
    @Autowired
    private MatchingPartTempDao matchingPartTempDao;
    @Override
    public BaseDao<MatchingPartTemp> getDao() {
        return matchingPartTempDao;
    }
    public void deleteByTaskNo(String taskNo){
        matchingPartTempDao.deleteByTaskNo(taskNo);
    }
    public List<Map<String, Object>> findByTPNAndMatchStatus(String pallet_no, int status) {
        return matchingPartTempDao.findByTPNAndMatchStatus(pallet_no, status);
    }


    public List<MatchingPartTemp> queryListByTaskNoAndStationNoAndStatus(String taskNo, String stationNo3, String sourcePalletNo,Integer status) {
        return matchingPartTempDao.queryListByTaskNoAndStationNoAndStatus(taskNo,stationNo3,sourcePalletNo,status);
    }

    public void updateIsUsedByTaskNoAndSourcePalletNo(String task_no, String sourcePalletNo, String oldUsedStatus, String newUsedStatus) {
        matchingPartTempDao.updateIsUsedByTaskNoAndSourcePalletNo(task_no,sourcePalletNo,oldUsedStatus,newUsedStatus);
    }

}

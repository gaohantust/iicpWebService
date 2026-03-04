package com.tjpd.coding.codingResults.service;

import com.tjpd.coding.codingResults.dao.CodingResultsDao;
import com.tjpd.coding.codingResults.domain.CodingResults;
import com.tjpd.platform.core.BaseDao;
import com.tjpd.platform.core.BaseService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class CodingResultsService extends BaseService<CodingResults> {
    @Autowired
    private CodingResultsDao codingResultsDao;

    @Override
    public BaseDao<CodingResults> getDao() {
        return codingResultsDao;
    }

    public void clearCodingResults(String taskNo, String stationNo) {
        if (taskNo != null && stationNo != null) {
            codingResultsDao.clearCodingResults(taskNo,stationNo);
        }
    }

    public void updateEndTime(String taskNo, String stationId) {
        codingResultsDao.updateEndTime(taskNo,stationId);
    }
}

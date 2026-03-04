package com.tjpd.sortingMatching.ccs.steelRealtimes.service;

import com.tjpd.platform.core.BaseDao;
import com.tjpd.platform.core.BaseService;
import com.tjpd.sortingMatching.ccs.steelRealtimes.dao.SteelRealTimesDao;
import com.tjpd.sortingMatching.ccs.steelRealtimes.domain.SteelRealTimes;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

@Service
public class SteelRealTimesService extends BaseService<SteelRealTimes> {
    @Autowired
    private SteelRealTimesDao steelRealTimesDao;
    @Override
    public BaseDao<SteelRealTimes> getDao() {
        return steelRealTimesDao;
    }

    public List<SteelRealTimes> getAll(){
        return steelRealTimesDao.getAll();
    }

    public void deleteByTaskNo(String task_no) {
        steelRealTimesDao.deleteByTaskNo(task_no);
    }



    /**
     * 查询“钢板信息实时表”中数据，根据“开始时间”正序排序，
     * @return
     */
    public List<Map<String, Object>> findData() {
        return steelRealTimesDao.findData();
    }

    public void deleteSteelRealtimes(String taskNo){
        steelRealTimesDao.deleteSteelRealtimes(taskNo);
    }

    public List<Map<String, Object>> findByStatus(int status) {
        return steelRealTimesDao.findByStatus(status);
    }

    public void updateBeginTime(String task_no) {
        steelRealTimesDao.updateBeginTime(task_no);
    }
}

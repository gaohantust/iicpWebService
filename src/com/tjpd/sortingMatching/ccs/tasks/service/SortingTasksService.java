package com.tjpd.sortingMatching.ccs.tasks.service;

import com.tjpd.iicp.log.LogService;
import com.tjpd.platform.core.BaseDao;
import com.tjpd.platform.core.BaseService;
import com.tjpd.sortingMatching.ccs.receiveTask.domain.Tasks;
import com.tjpd.sortingMatching.ccs.tasks.dao.SortingTasksDao;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
public class SortingTasksService extends BaseService<Tasks> {
    private final static org.slf4j.Logger log = LoggerFactory.getLogger(SortingTasksService.class);//新增
    private final LogService logService = new LogService();
    @Autowired
    private SortingTasksDao sortingTasksDao;//生产任务表

    @Override
    public BaseDao<Tasks> getDao() {
        return sortingTasksDao;
    }

    public List<Map<String, Object>> queryCountBy(String taskNo) {
        List<Map<String, Object>> mapPage = sortingTasksDao.queryCountBy(taskNo);
        return mapPage;
    }

    public void finish(String taskNo) {
        sortingTasksDao.finish(taskNo);
    }

    public List<Map<String, Object>> queryStationName() {
        List<Map<String, Object>> maps = sortingTasksDao.queryStationName();
        return maps;
    }
}

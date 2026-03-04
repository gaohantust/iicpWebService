package com.tjpd.extension.plugin.sortingStrategy;

import com.tjpd.extension.plugin.sortingStrategy.bean.PartsOfStation3;
import com.tjpd.setting.station.domain.Station;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 *按工件排列顺序从右向左分拣。双抓优先实现类
 */
@Service
public class SortingStrategy5 extends AbstractSortingStrategy {
    @Override
    public List<PartsOfStation3> execute(String requestId, Station station2, String casingModel, String taskNo,String request_log_id) throws Exception {
        return super.execute(requestId, station2, casingModel, taskNo,request_log_id);
    }
}

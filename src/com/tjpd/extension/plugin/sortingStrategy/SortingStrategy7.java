package com.tjpd.extension.plugin.sortingStrategy;


import com.tjpd.extension.plugin.sortingStrategy.bean.PartsOfStation3;
import com.tjpd.setting.station.domain.Station;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 双桁架按托盘均衡分拣实现类
 */
@Service
public class SortingStrategy7 extends AbstractSortingStrategy  {
    @Override
    public List<PartsOfStation3> execute(String requestId, Station station2, String casingModel, String taskNo, String request_log_id) throws Exception {
        return super.execute(requestId, station2, casingModel, taskNo,request_log_id);
    }
}

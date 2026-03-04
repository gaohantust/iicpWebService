package com.tjpd.setting.param.data_interface.service;

import com.tjpd.platform.core.BaseDao;
import com.tjpd.platform.core.BaseService;
import com.tjpd.setting.param.data_interface.dao.DataInterfaceParamDao;
import com.tjpd.setting.param.data_interface.domain.DataInterfaceParam;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * @Description 参数Service层
 * @Version 1.0
 */
@Service
public class DataInterfaceParamService extends BaseService<DataInterfaceParam> {
    public static volatile Map<String, DataInterfaceParam> data = new HashMap<>();
    @Autowired
    public DataInterfaceParamDao dataInterfaceDao;

    @Override
    public BaseDao<DataInterfaceParam> getDao() {
        return dataInterfaceDao;
    }

    public List<DataInterfaceParam> getParams(String group) {
        return dataInterfaceDao.getParams(group);
    }

    public List<DataInterfaceParam> getGroupParams() {
        return dataInterfaceDao.getGroupParams();
    }

    public void updateDataInterfaceParams(List<DataInterfaceParam> dataInterfaceParams) {
        for (int i = 0; i < dataInterfaceParams.size(); i++) {
            DataInterfaceParam dataInterfaceParam = dataInterfaceParams.get(i);
            save(dataInterfaceParam);
            DataInterfaceParamService.data.put(dataInterfaceParam.getId(),dataInterfaceParam);
        }
    }

    public void updateStatus(DataInterfaceParam params) {
        DataInterfaceParam dataInterfaceParam = dataInterfaceDao.findByID(params.getId());
        dataInterfaceParam.setStatus(params.getStatus());
        save(dataInterfaceParam);
        DataInterfaceParamService.data.put(dataInterfaceParam.getId(),dataInterfaceParam);
    }

    public void updateDataInterfaceParams() {
        List<DataInterfaceParam> dataInterfaceParams = dataInterfaceDao.getAllParams();
        for (int i = 0; i < dataInterfaceParams.size(); i++) {
            DataInterfaceParam dataInterfaceParam = dataInterfaceParams.get(i);
            DataInterfaceParamService.data.put(dataInterfaceParam.getId(),dataInterfaceParam);
        }
    }


    public List<Map<String,Object>> getParamsByGroup(String ccs) {
       return dataInterfaceDao.getParamsByGroup(ccs);
    }
}

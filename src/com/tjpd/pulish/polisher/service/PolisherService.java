package com.tjpd.pulish.polisher.service;

import com.tjpd.platform.core.BaseDao;
import com.tjpd.platform.core.BaseService;
import com.tjpd.pulish.polisher.dao.PolisherDao;
import com.tjpd.pulish.polisher.domain.Polisher;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class PolisherService extends BaseService<Polisher> {
    @Autowired
    private PolisherDao polisherDao;
    @Override
    public BaseDao<Polisher> getDao() {
        return polisherDao;
    }

    public List<Polisher> getByTypeAndStatus(Integer polisherType,Integer polisherStatus){
        return polisherDao.getByTypeAndStatus(polisherType,polisherStatus);
    }
}

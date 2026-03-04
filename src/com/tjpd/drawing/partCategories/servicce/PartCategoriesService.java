package com.tjpd.drawing.partCategories.servicce;

import com.tjpd.drawing.partCategories.dao.PartCategoriesDao;
import com.tjpd.drawing.partCategories.domain.PartCategories;
import com.tjpd.platform.core.BaseDao;
import com.tjpd.platform.core.BaseService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class PartCategoriesService extends BaseService<PartCategories> {

    @Autowired
    private PartCategoriesDao partCategoriesDao;

    @Override
    public BaseDao<PartCategories> getDao() {
        return partCategoriesDao;
    }

    public PartCategories verifyId(String id){
    	PartCategories partCategories = findByID(id);
        return partCategories;
    }
}

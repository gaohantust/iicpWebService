package com.tjpd.platform.system.dao;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Component;

import com.tjpd.platform.core.BaseDao;
import com.tjpd.platform.core.BusinessEntity;
import com.tjpd.platform.system.domain.DFile;

import javax.persistence.criteria.CriteriaBuilder;
import javax.persistence.criteria.CriteriaQuery;
import javax.persistence.criteria.Predicate;
import javax.persistence.criteria.Root;

@Component
public class DFileDao extends BaseDao<DFile> {
    public List<DFile> getByEntity(BusinessEntity entity, String key) {
        String jpql = "from DFile f where f.entity_id=:id and f.entity_key=:key";
        Map<String, Object> param = new HashMap<String, Object>();
        param.put("id", entity.getId());
        param.put("key", key);
        return super.findAll(jpql, param);
    }
    public List<DFile> findListByField(String fieldName, Object fieldValue) {
        if (fieldValue == null)
            throw new RuntimeException(DFile.class.getName() + ":" + fieldName + "不允许为空");
        CriteriaBuilder criteriaBuilder = em.getCriteriaBuilder();
        CriteriaQuery<DFile> criteriaQuery = criteriaBuilder.createQuery(DFile.class);
        Root<DFile> root = criteriaQuery.from(DFile.class);
        criteriaQuery.select(root);
        Predicate condition = criteriaBuilder.and(criteriaBuilder.equal(root.get(fieldName), fieldValue));
        criteriaQuery.where(condition);
        List<DFile> list = find(criteriaQuery);
        return list;
    }
}

package com.tjpd.platform.core;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson.serializer.SerializerFeature;
import com.tjpd.iicp.log.LogService;
import com.tjpd.platform.exception.BusinessException;
import com.tjpd.platform.exception.SessionInvalidException;
import com.tjpd.platform.page.Page;
import com.tjpd.platform.page.QueryCondition;
import com.tjpd.platform.security.SecurityUserDetail;
import com.tjpd.platform.system.domain.User;
import com.tjpd.platform.util.Global;
import com.tjpd.platform.util.PostUtil;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.platform.util.SysConfig;
import com.tjpd.platform.util.json.JSONUtil;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpSession;
import java.io.Serializable;
import java.net.ConnectException;
import java.net.SocketTimeoutException;
import java.text.SimpleDateFormat;
import java.util.*;

/**
 * @author LZ.T
 * @version V2.0
 * @ClassName: BaseService
 * @Description: TODO 服务层基类，实现所有实体服务层的CRUD
 * @date 2016-11-26 下午11:49:37
 */
@Transactional
public abstract class BaseService<T extends BusinessEntity> extends CommonMethod {

    private final static org.slf4j.Logger logger = LoggerFactory.getLogger(BaseService.class);
    private LogService logService = new LogService();

    @Autowired
    private PlatformTransactionManager txManager;

    public abstract BaseDao<T> getDao();

    public int execteSql(String sql, Map<String, Object> paraMap) {
        return getDao().execteSql(sql, paraMap);
    }

    /**
     * @param @param T
     * @return void
     * @throws
     * @Title: create 创建对象
     * @Description: TODO
     * @author LZ.T
     */
    @Transactional(propagation = Propagation.REQUIRED)
    public void create(T T) {
        getDao().create(T);
    }

    /**
     * @param @param id
     * @return void
     * @throws
     * @Title: delete
     * @Description: TODO 根据主键删除
     * @author LZ.T
     */
    @Transactional(propagation = Propagation.REQUIRED)
    public void delete(String id) {
        getDao().delete(id);
    }

    /**
     * @param @param ids
     * @return void
     * @throws
     * @Title: batchDelete
     * @Description: TODO 批量删除
     * @author LZ.T
     */
    @Transactional(propagation = Propagation.REQUIRED)
    public void batchDelete(String[] ids) {
        for (String id : ids) {
            getDao().delete(id);
        }
    }

    /**
     * @param @param t
     * @return void
     * @throws
     * @Title: update 更新对象，设置NULL的属性将被写入到数据库
     * @Description: TODO
     * @author LZ.T
     */
    @Transactional(propagation = Propagation.REQUIRED)
    public void update(T t) {
        getDao().update(t);
    }

    /**
     * @param @param t
     * @return void
     * @throws
     * @Title: update 更新对象，并且立即提交
     * @Description: TODO
     * @author 张亚亮
     */
    @Transactional(rollbackFor = Exception.class, propagation = Propagation.REQUIRES_NEW)
    public void updateCommit(T t) {
        getDao().update(t);
    }


    /**
     * @param @param  ID
     * @param @return
     * @return T
     * @throws
     * @Title: findByID 根据ID获取实体
     * @Description: TODO
     * @author LZ.T
     */
    @Transactional(propagation = Propagation.SUPPORTS)
    public T findByID(String ID) {
        T t = getDao().findByID(ID);
        if (t instanceof IAtta) {
            setAtta(t);
        }
        return t;
    }

    private void setAtta(T t) {
        List<Map<String, Object>> fileList = getDao().getAtta(t);
        Map<String, List<Map<String, Object>>> attaMap = new HashMap<String, List<Map<String, Object>>>();
        List<Map<String, Object>> temp;
        for (Map<String, Object> row : fileList) {
            String key = row.get("entity_key").toString();
            if (attaMap.containsKey(key)) {
                temp = attaMap.get(key);
            } else {
                temp = new ArrayList<Map<String, Object>>();
            }
            row.put("url", "file/download/" + row.get("id") + ".do");
            temp.add(row);
            attaMap.put(key, temp);
        }
        if (attaMap.isEmpty()) {
            String key = t.getClass().getSimpleName();
            temp = new ArrayList<Map<String, Object>>();
            attaMap.put(key, temp);
        }
        t.setAtta(attaMap);
    }

    /**
     * @param @param  ID
     * @param @return
     * @return String
     * @throws
     * @Title: findByIDToJson 将根据ID获取的实体以JSON方式返回
     * @Description: TODO
     * @author LZ.T
     */
    @Transactional(propagation = Propagation.SUPPORTS)
    public String findByIDToJson(String ID) {
        T t = findByID(ID);
        return JSONUtil.getJson(t);
    }

    /**
     * @param @return
     * @return List<T>
     * @throws
     * @Title: findAll
     * @Description: TODO 获取所有实体对象
     * @author LZ.T
     */
    @Transactional(propagation = Propagation.SUPPORTS)
    public List<T> findAll() {
        List<T> entitys = getDao().findAll();
        return entitys;
    }

    /**
     * @param @param  code
     * @param @return
     * @return T
     * @throws
     * @Title: findByCode 根据编码获取实体对象，实体需继承ArchiveEntity，或者具有code属性
     * @Description: TODO
     * @author LZ.T
     */
    @Transactional(propagation = Propagation.SUPPORTS)
    public T findByCode(String code) {
        T t = getDao().findByCode(code);
        return t;
    }

    /**
     * @param @param  code
     * @param @return
     * @return T
     * @throws
     * @Title: findByCode 根据编码获取实体对象，忽略主键为id的对象，实体需继承ArchiveEntity，或者具有code属性
     * @Description: TODO
     * @author LZ.T
     */
    @Transactional(propagation = Propagation.SUPPORTS)
    public T findByCode(Serializable code, Serializable id) {
        T t = getDao().findByCode(code, id);
        return t;
    }

    /**
     * @param @param  condition
     * @param @return
     * @return String
     * @throws
     * @Title: findPage
     * @Description: TODO 分页查询
     * @author LZ.T
     */
    @Transactional(propagation = Propagation.SUPPORTS)
    public String findPage(QueryCondition condition) {
        Page<?> page = getDao().findPage(condition);
        return page.toJson();
    }

    /**
     * @param
     * @return void
     * @throws
     * @Title: flush 刷新EM缓存
     * @Description: TODO
     * @author LZ.T
     */
    @Transactional(propagation = Propagation.SUPPORTS)
    public void flush() {
        getDao().flush();
    }

    /**
     * @param @param  fieldName
     * @param @param  fieldValue
     * @param @return
     * @return T
     * @throws
     * @Title: findByField
     * @Description: TODO根据fieldName查询
     * @author LZ.T
     */
    public T findByField(String fieldName, Object fieldValue) {
        return getDao().findByField(fieldName, fieldValue);
    }

    public List<T> findListByField(String fieldName, Object fieldValue) {
        return getDao().findListByField(fieldName, fieldValue);
    }

    /**
     * @param @param  fieldName
     * @param @param  fieldValue
     * @param @param  id
     * @param @return
     * @return T
     * @throws
     * @Title: findByField
     * @Description: TODO 根据fieldName查询
     * @author LZ.T
     */
    public T findByField(String fieldName, Object fieldValue, Serializable id) {
        return getDao().findByField(fieldName, fieldValue, id);
    }

    /**
     * @param @param entity
     * @return void
     * @throws
     * @Title: save
     * @Description: TODO 保存对象，对为持久化的对象，进行创建，否则则进行修改
     * @author LZ.T
     */
    @Transactional(propagation = Propagation.REQUIRED)
    public void save(T entity) {
        setDef(entity);
        validate(entity);
        if (StringUtils.isEmpty(entity.getId())) {
            create(entity);
        } else {
            update(entity);
        }
    }

    /**
     * @param @param entity
     * @return void
     * @throws
     * @Title: validate
     * @Description: TODO 保存对象前进行验证，如父类不满足验证条件，在子类进行重写此方法
     * @author LZ.T
     */
    public void validate(T entity) {
        entity.validateModel();
        if (entity instanceof ArchiveEntity) {
            validateCode((ArchiveEntity) entity);
            validateName((ArchiveEntity) entity);
        }
    }

    /**
     * @param @param entity
     * @return void
     * @throws
     * @Title: setDef
     * @Description: TODO 保存对象前进行设置默认值，一般会重新此方法来设置对象的默认属性
     * @author LZ.T
     */
    public void setDef(T entity) {

    }

    /**
     * @param @return
     * @return User
     * @throws
     * @Title: getCurrentUser
     * @Description: TODO 获取当前登录用户-->未登录则回抛出异常
     * @author LZ.T
     */
    public User getCurrentUser() {
        HttpSession session = getSession();
        Object obj = session.getAttribute(Global.CUR_USER);
        if (!(obj instanceof SecurityUserDetail)) {
            throw new SessionInvalidException("Session失效,需要重新登录");
        }
        SecurityUserDetail userDetails = (SecurityUserDetail) obj;
        if (userDetails == null || userDetails.getUser() == null)
            throw new SessionInvalidException("Session失效,需要重新登录");
        return userDetails.getUser();
    }

    /**
     * @param @return
     * @return SecurityUserDetail
     * @throws
     * @Title: getCurrentUserDetail
     * @Description: TODO 获取当前用户登录信息包括权限信息
     * @author LZ.T
     */
    public SecurityUserDetail getCurrentUserDetail() {
        HttpSession session = getSession();
        Object obj = session.getAttribute(Global.CUR_USER);
        if (!(obj instanceof SecurityUserDetail)) {
            throw new SessionInvalidException("Session失效,需要重新登录");
        }
        SecurityUserDetail userDetails = (SecurityUserDetail) obj;
        if (userDetails == null || userDetails.getUser() == null)
            throw new SessionInvalidException("Session失效,需要重新登录");
        return userDetails;
    }

    public HttpSession getSession() {
        RequestAttributes ra = RequestContextHolder.getRequestAttributes();
        HttpServletRequest request = ((ServletRequestAttributes) ra).getRequest();
        return request.getSession();
    }

    /**
     * @param @return
     * @return String
     * @throws
     * @Title: getRemoteAddress
     * @Description: TODO  获取IP
     * @author LZ.T
     */
    public String getRemoteAddress() {
        RequestAttributes ra = RequestContextHolder.getRequestAttributes();
        HttpServletRequest request = ((ServletRequestAttributes) ra).getRequest();
        String ip = request.getHeader("X-forwarded-for");
        if (ip == null || ip.length() == 0 || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("Proxy-Client-IP");
        }
        if (ip == null || ip.length() == 0 || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("WL-Proxy-Client-IP");
        }
        if (ip == null || ip.length() == 0 || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getRemoteAddr();
        }
        return ip;
    }

    /**
     * @param @param entity
     * @return void
     * @throws
     * @Title: validateCode
     * @Description: TODO 验证编码是否重复
     * @author LZ.T
     */
    protected void validateCode(ArchiveEntity entity) {
        ArchiveEntity other = null;
        if (entity.isNew()) {
            other = (ArchiveEntity) findByCode(entity.getCode());
        } else {
            other = (ArchiveEntity) findByCode(entity.getCode(), entity.getId());
        }
        if (other != null) {
            throw new BusinessException("code", "编码重复,请重新填写！");
        }
    }

    /**
     * @param @param entity
     * @return void
     * @throws
     * @Title: validateName
     * @Description: TODO 验证名称是否重复
     * @author LZ.T
     */
    protected void validateName(ArchiveEntity entity) {
        ArchiveEntity other = null;
        if (entity.isNew()) {
            other = (ArchiveEntity) findByField("name", entity.getName());
        } else {
            other = (ArchiveEntity) findByField("name", entity.getName(), entity.getId());
        }
        if (other != null) {
            throw new BusinessException("code", "名称重复,请重新填写！");
        }
    }

    /**
     * @param grab_steel_x_mm      钢板工件抓取点X坐标的mm值
     * @param width_mm             钢板排版图的宽mm值
     * @param left_area_proportion 钢板左边区域所占百分比
     * @return 1 表示在左侧  2表示在右侧
     */
    public int getPartPosition(double grab_steel_x_mm, double width_mm, Double left_area_proportion) {
        if (left_area_proportion == null) {
            left_area_proportion = 0.5;
        }
        //获取托盘的长度不要从SysConfig中取，应从托盘类型表中获取-20210520
        Double palletLength = Double.parseDouble(SysConfig.getString("palletLength").toString());

        return grab_steel_x_mm < (palletLength * left_area_proportion) ? 1 : 2;
    }

    public List<Map<String, Object>> findListBySql(String sql, Map<String, Object> queryMap) {
        return getDao().findBySql(sql, queryMap);
    }

    public int batchUpdate(String sql, Map<String, Object> queryMap) {
        return getDao().update(sql, queryMap);
    }

    /**
     * @Title: findAll
     * @Description: TODO 获取所有实体对象
     * @param @return
     * @return List<T>
     * @author LZ.T
     * @throws
     */
    @Transactional(propagation = Propagation.SUPPORTS)
    public List<T> findAll(String hql) {
        List<T> entitys = getDao().findAll(hql);
        return entitys;
    }
    @Transactional(propagation = Propagation.SUPPORTS)
    public List<T> findAll(String hql,Map<String, Object> map) {
        List<T> entitys = getDao().findAll(hql,map);
        return entitys;
    }

    public <B> List<B> findBeanListBySql(Class<B> clazz, String sql) {
        return getDao().findBeanListBySql(clazz, sql);
    }

}

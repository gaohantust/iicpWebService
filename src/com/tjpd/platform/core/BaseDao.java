package com.tjpd.platform.core;

import com.tjpd.platform.exception.SessionInvalidException;
import com.tjpd.platform.page.Page;
import com.tjpd.platform.page.QueryCondition;
import com.tjpd.platform.security.SecurityUserDetail;
import com.tjpd.platform.system.domain.User;
import com.tjpd.platform.util.Global;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.platform.util.system.QueryConditionTransformTuple;
import com.tjpd.platform.util.system.QueryFirstColumnTransformTuple;
import org.hibernate.SQLQuery;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import javax.persistence.*;
import javax.persistence.criteria.CriteriaBuilder;
import javax.persistence.criteria.CriteriaQuery;
import javax.persistence.criteria.Predicate;
import javax.persistence.criteria.Root;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpSession;
import java.io.Serializable;
import java.lang.reflect.Field;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.text.SimpleDateFormat;
import java.util.*;

/**
 * @ClassName: BaseDao
 * @Description: TODO 持久层基类，实现了基础的CRUD方法
 * @author LZ.T
 * @date 2016-11-26 下午11:48:47
 * @version V2.0
 */
public class BaseDao<T extends BusinessEntity> extends CommonMethod{
	private SimpleDateFormat fmt = new SimpleDateFormat("yyyy-MM-dd");
	private Class<T> entityClass;
	@PersistenceContext(unitName = "entityManagerFactory")
	protected EntityManager em;

	@SuppressWarnings("unchecked")
	public BaseDao() {
		Type type = getClass().getGenericSuperclass();
		Type paraTypes[] = ((ParameterizedType) type).getActualTypeArguments();
		entityClass = (Class<T>) paraTypes[0];
	}

	/**
	 * @Title: flush
	 * @Description: TODO 刷新EM预执行操作
	 * @param
	 * @return void
	 * @author LZ.T
	 * @throws
	 */
	public void flush() {
		em.flush();
	}

	/**
	 * @Title: create
	 * @Description:持久化Entity
	 * @param
	 * @author CST-TONGLZ
	 * @return void
	 * @throws
	 */
	public void create(T entity) {
		em.persist(entity);
	}

	/**
	 * @Title: findByID
	 * @Description:根据主键查询
	 * @param
	 * @author CST-TONGLZ
	 * @return T
	 * @throws
	 */
	public T findByID(Serializable entityID) {
		if (entityID == null)
			throw new RuntimeException(entityClass.getName() + ":id 不允许为空");
		return em.find(entityClass, entityID);
	}

	/**
	 * @Title: update
	 * @Description:更新Entity
	 * @param
	 * @author CST-TONGLZ
	 * @return void
	 * @throws
	 */
	public T update(T entity) {
		return em.merge(entity);
	}

	/**
	 * @Title: delete
	 * @Description:单个实体删除
	 * @param
	 * @author CST-TONGLZ
	 * @return void
	 * @throws
	 */
	public void delete(Serializable entityID) {
		em.remove(em.getReference(entityClass, entityID));
	}

	/**
	 * @Title: delete
	 * @Description:多行删除
	 * @param
	 * @author CST-TONGLZ
	 * @return void
	 * @throws
	 */
	public void batchDelete(Serializable[] entityids) {
		for (Serializable id : entityids) {
			em.remove(em.getReference(entityClass, id));
		}
	}

	/**
	 * @Title: findByField
	 * @Description:根据fieldName查询
	 * @param
	 * @author CST-TONGLZ
	 * @return void
	 * @throws
	 */
	public T findByField(String fieldName, Object fieldValue) {
		if (fieldValue == null)
			throw new RuntimeException(entityClass.getName() + ":" + fieldName + "不允许为空");
		CriteriaBuilder criteriaBuilder = em.getCriteriaBuilder();
		CriteriaQuery<T> criteriaQuery = criteriaBuilder.createQuery(entityClass);
		Root<T> root = criteriaQuery.from(entityClass);
		criteriaQuery.select(root);
		Predicate condition = criteriaBuilder.and(criteriaBuilder.equal(root.get(fieldName), fieldValue));
		criteriaQuery.where(condition);
		List<T> list = find(criteriaQuery);
		if (list.size() > 0) {
			return list.get(0);
		}
		return null;
	}

	/**
	 * @Title: findByCode
	 * @Description:根据fieldName查询
	 * @param
	 * @author CST-TONGLZ
	 * @return void
	 * @throws
	 */
	public T findByField(String fieldName, Object fieldValue, Serializable id) {
		if (fieldValue == null)
			throw new RuntimeException(entityClass.getName() + ":" + fieldName + "不允许为空");
		CriteriaBuilder criteriaBuilder = em.getCriteriaBuilder();
		CriteriaQuery<T> criteriaQuery = criteriaBuilder.createQuery(entityClass);
		Root<T> root = criteriaQuery.from(entityClass);
		criteriaQuery.select(root);
		Predicate condition = criteriaBuilder.and(criteriaBuilder.equal(root.get(fieldName), fieldValue),
				criteriaBuilder.and(criteriaBuilder.notEqual(root.get("id"), id)));
		criteriaQuery.where(condition);
		List<T> list = find(criteriaQuery);
		if (list.size() > 0) {
			return list.get(0);
		}
		return null;
	}

	/**
	 * @Title: findByCode
	 * @Description:根据Code查询
	 * @param
	 * @author CST-TONGLZ
	 * @return void
	 * @throws
	 */
	public T findByCode(Serializable code) {
		if (code == null)
			throw new RuntimeException(entityClass.getName() + ":code不允许为空");
		CriteriaBuilder criteriaBuilder = em.getCriteriaBuilder();
		CriteriaQuery<T> criteriaQuery = criteriaBuilder.createQuery(entityClass);
		Root<T> root = criteriaQuery.from(entityClass);
		criteriaQuery.select(root);
		Predicate condition = criteriaBuilder.and(criteriaBuilder.equal(root.get("code"), code));
		criteriaQuery.where(condition);
		List<T> list = find(criteriaQuery);
		if (list.size() > 0) {
			return list.get(0);
		}
		return null;
	}

	/**
	 * @Title: findByCode
	 * @Description:根据Code查询
	 * @param
	 * @author CST-TONGLZ
	 * @return void
	 * @throws
	 */
	public T findByCode(Serializable code, Serializable id) {
		if (code == null)
			throw new RuntimeException(entityClass.getName() + ":code不允许为空");
		CriteriaBuilder criteriaBuilder = em.getCriteriaBuilder();
		CriteriaQuery<T> criteriaQuery = criteriaBuilder.createQuery(entityClass);
		Root<T> root = criteriaQuery.from(entityClass);
		criteriaQuery.select(root);
		Predicate condition = criteriaBuilder.and(criteriaBuilder.equal(root.get("code"), code),
				criteriaBuilder.and(criteriaBuilder.notEqual(root.get("id"), id)));
		criteriaQuery.where(condition);
		List<T> list = find(criteriaQuery);
		if (list.size() > 0) {
			return list.get(0);
		}
		return null;
	}

	/**
	 * @Title: findAll
	 * @Description:查询T的所有数据
	 * @param
	 * @author CST-TONGLZ
	 * @return List<T>
	 * @throws
	 */
	public List<T> findAll() {
		CriteriaBuilder criteriaBuilder = em.getCriteriaBuilder();
		CriteriaQuery<T> criteriaQuery = criteriaBuilder.createQuery(entityClass);
		Root<T> root = criteriaQuery.from(entityClass);
		criteriaQuery.select(root);
		return find(criteriaQuery);
	}

	/**
	 * @Title: find
	 * @Description:执行查询
	 * @param
	 * @author CST-TONGLZ
	 * @return List<T>
	 * @throws
	 */
	protected List<T> find(CriteriaQuery<T> criteriaQuery) {
		TypedQuery<T> query = em.createQuery(criteriaQuery).setFlushMode(FlushModeType.COMMIT);
		return query.getResultList();
	}

	/**
	 * @Title: find
	 * @Description:接受JPQL的条件查询,用于返回单个实体，如：结果集大于或者等于1条数据，则返回结果集的第一条数据。否则返回NULL
	 * @param where条件
	 * @author CST-TONGLZ
	 * @return List<T>
	 * @throws
	 */
	public T find(String jpql, Map<String, Object> map) {
		TypedQuery<T> query = em.createQuery(jpql, entityClass).setFlushMode(FlushModeType.COMMIT);
		if (map != null)
			for (String key : map.keySet())
				query.setParameter(key, map.get(key));
		query.setFirstResult(0).setMaxResults(1);// 设置查询1条
		List<T> list = query.getResultList();
		if (list.size() > 0)
			return list.get(0);
		return null;
	}

	/**
	 * @Title: find
	 * @Description:接受JPQL的条件查询,用于返回单个实体，如：结果集大于或者等于1条数据，则返回结果集的第一条数据。否则返回NULL
	 * @param where条件
	 * @author CST-TONGLZ
	 * @return List<T>
	 * @throws
	 */
	public T find(String jpql) {
		return find(jpql, null);
	}

	/**
	 * @Title: find4Jpql
	 * @Description:执行JPQL语句并装载指定类型，如JPQL语句是基于多个实体的查询，则抛出异常
	 * @param
	 * @author CST-TONGLZ
	 * @return List<E>
	 * @throws
	 */
	public List<T> findAll(String jpql, Map<String, Object> map) {
		TypedQuery<T> query = em.createQuery(jpql, entityClass).setFlushMode(FlushModeType.COMMIT);
		if (map != null)
			for (String key : map.keySet())
				query.setParameter(key, map.get(key));
		return query.getResultList();
	}

	/**
	 * @Title: find4Jpql
	 * @Description:执行JPQL语句并装载指定类型
	 * @param
	 * @author CST-TONGLZ
	 * @return List<E>
	 * @throws
	 */
	protected List<T> findAll(String jpql) {
		return findAll(jpql, null);
	}

	/**
	 * @Title: update4Jpql
	 * @Description:执行批量删除JPQL
	 * @param
	 * @author CST-TONGLZ
	 * @return
	 * @throws
	 */
	protected int batchDelete(String jpql, Map<String, Object> map) {
		Query query = em.createQuery(jpql);
		for (String key : map.keySet())
			query.setParameter(key, map.get(key));
		return query.executeUpdate();
	}

	/**
	 * @Title: batchUpdate
	 * @Description:批量更新JPQL
	 * @param
	 * @author CST-TONGLZ
	 * @return int
	 * @throws
	 */
	protected int batchUpdate(String jpql, Map<String, Object> map) {
		Query query = em.createQuery(jpql);
		for (String key : map.keySet())
			query.setParameter(key, map.get(key));
		return query.executeUpdate();
	}

	/**
	 * @Title: findPage
	 * @Description:获取分页数据，以Page数据格式返回
	 * @param
	 * @author CST-TONGLZ
	 * @return Page<Map<String,Object>>
	 * @throws
	 */
	public Page<Map<String, Object>> findPage(QueryCondition condition) {
		if (condition == null)
			throw new RuntimeException(entityClass.getName() + "查询器不能为空");
		String sql = condition.getSQL();
		if (StringUtils.isEmpty(sql))
			throw new RuntimeException(entityClass.getName() + "SQL不能为空");

		long total = 0;
		int totalPages = 0;
		if (condition.getPageSize() > 0) {
			total = count4Condition(condition);
			totalPages = (int) (total + condition.getPageSize() - 1) / condition.getPageSize();
			if (totalPages < condition.getCurrentPage()) {
				condition.setCurrentPage(totalPages);
			}
		}
		List<Map<String, Object>> list = findListByCondition(condition);
		return new Page<Map<String, Object>>(list, total, condition);
	}

	/**
	 * @Title: findListBySql
	 * @Description:执行SQL查询
	 * @param
	 * @author CST-TONGLZ
	 * @return List<Map<String,Object>>
	 * @throws
	 */
	@SuppressWarnings("unchecked")
	protected List<Map<String, Object>> findListByCondition(QueryCondition condition) {
		Object[] para = condition.getSqlInfo();
		String sql = (String) para[0];
		Map<String, Object> paraMap = (Map<String, Object>) para[1];
		Query query = em.createNativeQuery(sql);
		query.unwrap(SQLQuery.class).setResultTransformer(QueryConditionTransformTuple.INSTANCE);
		if (paraMap != null) {
			for (String key : paraMap.keySet())
				query.setParameter(key, paraMap.get(key));
		}
		int currentPage = condition.getCurrentPage();
		int pageSize = condition.getPageSize();
		if (currentPage > 0 && pageSize > 0)
			query.setFirstResult(pageSize * (currentPage - 1)).setMaxResults(pageSize);
		return query.getResultList();
	}

	/**
	 * @Title: findBySql
	 * @Description:根据SQL查询
	 * @param
	 * @author CST-TONGLZ
	 * @return List<Map<String,Object>>
	 * @throws
	 */
	@SuppressWarnings("unchecked")
	public List<Map<String, Object>> findBySql(String sql, Map<String, Object> paraMap) {
		Query query = em.createNativeQuery(sql);
		query.unwrap(SQLQuery.class).setResultTransformer(QueryConditionTransformTuple.INSTANCE);
		if (paraMap != null) {
			for (String key : paraMap.keySet())
				query.setParameter(key, paraMap.get(key));
		}
		return query.getResultList();
	}
	public List<Object> findFirstColumnBySql(String sql, Map<String, Object> paraMap) {
		Query query = em.createNativeQuery(sql);
		query.unwrap(SQLQuery.class).setResultTransformer(QueryFirstColumnTransformTuple.INSTANCE);
		if (paraMap != null) {
			for (String key : paraMap.keySet())
				query.setParameter(key, paraMap.get(key));
		}
		return query.getResultList();
	}

	public List<Object> findFirstColumnBySql(String sql) {
		return findFirstColumnBySql(sql,null);
	}

	/**
	 * @Title: findBySql
	 * @Description:根据SQL查询
	 * @param
	 * @author CST-TONGLZ
	 * @return List<Map<String,Object>>
	 * @throws
	 */
	protected List<Map<String, Object>> findBySql(String sql) {
		return findBySql(sql, null);
	}

	/**
	 * @Title: findSingleResultBySql
	 * @Description:获取单结果的SQL结果
	 * @param
	 * @author CST-TONGLZ
	 * @return Object
	 * @throws
	 */
	protected Object findSingleResultBySql(String sql, Map<String, Object> paraMap) {
		Query query = em.createNativeQuery(sql);
		if (paraMap != null) {
			for (String key : paraMap.keySet())
				query.setParameter(key, paraMap.get(key));
		}
		return query.getSingleResult();
	}

	/**
	 * @Title: findSingleResultBySql
	 * @Description:
	 * @param
	 * @author CST-TONGLZ
	 * @return Object
	 * @throws
	 */
	protected Object findSingleResultBySql(String sql) {
		return findSingleResultBySql(sql, null);
	}

	/**
	 * @Title: count4Sql
	 * @Description:获取查询的行数用户分页处理
	 * @param
	 * @author CST-TONGLZ
	 * @return int
	 * @throws
	 */
	@SuppressWarnings("unchecked")
	private int count4Condition(QueryCondition condition) {
		Object[] para = condition.getSqlInfo(false);
		String sql = (String) para[0];
		sql = condition.getCountSql(sql);
		Map<String, Object> paraMap = (Map<String, Object>) para[1];
		Query query = em.createNativeQuery(sql);
		if (paraMap != null) {
			for (String key : paraMap.keySet())
				query.setParameter(key, paraMap.get(key));
		}
		Object result = query.getSingleResult();
		if (result instanceof BigDecimal)
			return ((BigDecimal) result).intValue();
		if (result instanceof BigInteger)
			return ((BigInteger) result).intValue();
		return (Integer) result;
	}

	public Date getyymmdd() {
		Calendar curDate = Calendar.getInstance();
		String str = fmt.format(curDate.getTime());
		try {
			return fmt.parse(str);
		} catch (Exception e) {

		}
		return null;
	}

	protected int update(String sql, Map<String, Object> paraMap) {
		Query query = em.createNativeQuery(sql);
		if (paraMap != null) {
			for (String key : paraMap.keySet())
				query.setParameter(key, paraMap.get(key));
		}
		return query.executeUpdate();
	}
	/**
	 * 将SQL查询的结果集转化为指定类型的集合
	 * <br><b>注意:Bean的属性应保留getter及setter<b>
	 * <br>属性匹配规则Bean-->Map
	 * <br>如：
	 * 	  <br>优先级1：name-->name(完全匹配)
	 * 	  <br>优先级2：userName-->user_name(小驼峰与下划线)
	 * 	  <br>优先级3：userName-->username(小驼峰与全小写)
	 * @param clazz
	 * @param sql
	 * @param paraMap
	 * @author TONG
	 * @return
	 */
	protected <B> List<B> findBeanListBySql(Class<B> clazz, String sql) {
		return findBeanListBySql(clazz, sql, null);
	}
	/**
	 * 将SQL及参数查询的结果集转化为指定类型的集合<br><b>注意:Bean的属性应保留getter及setter<b>
	 * <br>属性匹配规则Bean-->Map
	 * <br>如：
	 * 	  <br>优先级1：name-->name(完全匹配)
	 * 	  <br>优先级2：userName-->user_name(小驼峰与下划线)
	 * 	  <br>优先级3：userName-->username(小驼峰与全小写)
	 * @param clazz
	 * @param sql
	 * @param paraMap
	 * @author TONG
	 * @return
	 */
	protected <B> List<B> findBeanListBySql(Class<B> clazz, String sql, Map<String, Object> paraMap) {
		try {
			List<Map<String, Object>> data = findBySql(sql, paraMap);
			List<B> list = new ArrayList<B>();
			for (Map<String, Object> row : data) {
				list.add(mapToBean(row, clazz));
			}
			return list;
		} catch (Exception e) {
			throw new RuntimeException(e);
		}
	}

	/**
	 * Map填充指定Class类型，并返回Class实例
	 * @param source
	 * @param clazz
	 * @return
	 * @throws Exception
	 */
	private <B> B mapToBean(Map<String, Object> source, Class<B> clazz) throws Exception {

		Field[] ownerFields = clazz.getDeclaredFields();
		List<Field> ownerFieldList = Arrays.asList(ownerFields);
		List<Field> ownerFieldList1 = new ArrayList<>(ownerFieldList);
		if(clazz.getSuperclass() != null){
			Field[] superFields = clazz.getSuperclass().getDeclaredFields();
			List<Field> superFieldList = Arrays.asList(superFields);
			List<Field> superFieldList1 = new ArrayList<>(superFieldList);
			ownerFieldList1.addAll(superFieldList1);
		}
		Field[] fields = ownerFieldList1.toArray(new Field[ownerFieldList1.size()]);

		B bean = clazz.newInstance();
		for (Field field : fields) {
			String name = field.getName();
			Object value = getValueByFieldName(source, name);
			if (value != null) {
				//String 类型处理，对应数据库中VChar、char、Int、double等
				if(field.getType() == String.class){
					value = value.toString();
				}else if(field.getType() == Long.class || field.getType() == long.class){
					value = Long.parseLong(value.toString());
				}else if(field.getType() == Integer.class || field.getType() == int.class){
					value = parseIntegerValue(value);;
				}else if(field.getType() == Double.class || field.getType() == double.class){
					value = Double.parseDouble(value.toString());
				}else if(field.getType() == Date.class){
					value = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").parse(value.toString());
				}
				field.setAccessible(true);
				field.set(bean, value);
			}
		}
		return bean;
	}
	private Integer parseIntegerValue(Object value) {
		if (value == null) return null;

		String stringValue = value.toString().trim();
		if (stringValue.isEmpty()) return null;

		try {
			// 如果是浮点数格式，先转换为double再取整
			if (stringValue.contains(".")) {
				return (int) Math.round(Double.parseDouble(stringValue));
			} else {
				return Integer.parseInt(stringValue);
			}
		} catch (NumberFormatException e) {
			throw new RuntimeException("Cannot parse '" + stringValue + "' to integer", e);
		}
	}

	/**
	 * 根据属性名自动获取Map中的数据
	 * @param source
	 * @param name
	 * @return
	 */
	private Object getValueByFieldName(Map<String, Object> source, String name) {
		// 完全匹配
		if (source.containsKey(name)) {
			return source.get(name);
		}
		// 驼峰
		String _name = StringUtils.toUnderScoreCase(name);
		if (source.containsKey(_name)) {
			return source.get(_name);
		}
		// 全小写
		String lowerName = name.toLowerCase();
		if (source.containsKey(lowerName)) {
			return source.get(lowerName);
		}
		return null;
	}

	public boolean isAdmin() {
		return true;
	}

	/**
	 * @Title: getCurrentUser
	 * @Description: TODO 获取当前登录用户-->未登录则回抛出异常
	 * @param @return
	 * @return User
	 * @author LZ.T
	 * @throws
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

	public HttpSession getSession() {
		RequestAttributes ra = RequestContextHolder.getRequestAttributes();
		HttpServletRequest request = ((ServletRequestAttributes) ra).getRequest();
		return request.getSession();
	}

	public List<Map<String, Object>> getAtta(BusinessEntity entity) {
		String sql = "SELECT id,name,file_size as size,entity_key FROM pl_file where entity_id=:id order by entity_createdate";
		Map<String, Object> para = new HashMap<String, Object>();
		para.put("id", entity.getId());
		return findBySql(sql, para);
	}
	public int execteSql(String sql, Map<String, Object> paraMap) {
		Query query = em.createNativeQuery(sql);
		if (paraMap != null) {
			for (String key : paraMap.keySet())
				query.setParameter(key, paraMap.get(key));
		}
		return query.executeUpdate();
	}

	/**
	 * @param
	 * @return List<T>
	 * @Title: findListByField
	 * @Description:根据fieldName查询
	 */
	public List<T> findListByField(String fieldName, Object fieldValue) {
		if (fieldValue == null)
			throw new RuntimeException(entityClass.getName() + ":" + fieldName + "不允许为空");
		CriteriaBuilder criteriaBuilder = em.getCriteriaBuilder();
		CriteriaQuery<T> criteriaQuery = criteriaBuilder.createQuery(entityClass);
		Root<T> root = criteriaQuery.from(entityClass);
		criteriaQuery.select(root);
		Predicate condition = criteriaBuilder.and(criteriaBuilder.equal(root.get(fieldName), fieldValue));
		criteriaQuery.where(condition);
		List<T> list = find(criteriaQuery);
		if (list.size() > 0) {
			return list;
		}else {
			return new ArrayList<T>();
		}

	}
}

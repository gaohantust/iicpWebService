package com.tjpd.platform.core;

import java.util.Date;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;

import javax.persistence.Column;
import javax.persistence.Id;
import javax.persistence.MappedSuperclass;
import javax.persistence.PrePersist;
import javax.persistence.PreUpdate;
import javax.persistence.Temporal;
import javax.persistence.TemporalType;
import javax.persistence.Transient;
import javax.persistence.Version;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpSession;
import javax.validation.ConstraintViolation;
import javax.validation.Validation;
import javax.validation.Validator;

import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import com.tjpd.platform.exception.BusinessException;
import com.tjpd.platform.security.SecurityUserDetail;
import com.tjpd.platform.util.Global;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.platform.util.UUIDGenerator;
import com.tjpd.platform.util.jpa.annotation.ColumnExt;
import com.tjpd.platform.util.json.JSONUtil;
import com.tjpd.platform.util.json.annotation.RefJsonWrite;
import com.tjpd.platform.util.json.annotation.SelfJsonIngore;

/**
 * @ClassName: BusinessEntity
 * @Description: TODO 实体基类，参与业务计算的所有类的基类
 * @author LZ.T
 * @date 2016-11-26 下午11:50:14
 * @version V2.0
 */
@MappedSuperclass
public class BusinessEntity {

	// 实体的id,由父类生成,采用UUID的方式实现
	@Id
	@Column(nullable = true,length = 40)
	@RefJsonWrite
	@ColumnExt(comment="表主键",order=-9999)
	private String id;

	// 实体的版本,实现并发控制
	@Version
	@Column(nullable = true,columnDefinition = "int default 0")
	@RefJsonWrite
	@ColumnExt(comment="行数据版本，用户控制用户修改并发",order=9995)
	private int version;
	// 实体的创建时间
	@Temporal(TemporalType.TIMESTAMP)
	@Column(nullable = true)
	@RefJsonWrite
	@ColumnExt(comment="数据创建时间",order=9996)
	private Date entity_createdate;
	@Column(nullable = true)
	@RefJsonWrite
	@ColumnExt(comment="数据创建人",order=9997)
	private String entity_createuser;
	@Column(nullable = true)
	@SelfJsonIngore
	@RefJsonWrite
	@ColumnExt(comment="数据最后一次修改人",order=9999)
	private String entity_modifyuser;
	// 实体的最新修改时间
	@Temporal(TemporalType.TIMESTAMP)
	@Column(nullable = true)
	@SelfJsonIngore
	@RefJsonWrite
	@ColumnExt(comment="数据最后一次修改时间",order=9998)
	private Date entity_modifydate;
	@Transient
	private Map<String, List<Map<String, Object>>> atta;

	public Map<String, List<Map<String, Object>>> getAtta() {
		return atta;
	}

	public void setAtta(Map<String, List<Map<String, Object>>> atta) {
		this.atta = atta;
	}

	@PrePersist
	private void entityBeforeInsert() {
		if (StringUtils.isEmpty(getId())) {
			setId(UUIDGenerator.getUUID());
		}
		if (getEntity_createdate()==null) {
			setEntity_createdate(new Date());
		}

		setEntity_createuser(getUserName());
	}

	public String getUserName() {
		RequestAttributes ra = RequestContextHolder.getRequestAttributes();
		if(ra == null)
			return "";
		HttpServletRequest request = ((ServletRequestAttributes) ra).getRequest();
		HttpSession session = request.getSession();
		Object obj = session.getAttribute(Global.CUR_USER);
		if (obj == null || !(obj instanceof SecurityUserDetail)) {
			return "";
		}
		SecurityUserDetail userDetails = (SecurityUserDetail) obj;
		if (userDetails == null || userDetails.getUser() == null)
			return "";
		return userDetails.getUser().getName();
	}

	// 更新实体时,给修改时间赋值
	@PreUpdate
	private void entityBeforeModify() {
		setEntity_modifydate(new Date());
		setEntity_modifyuser(getUserName());
	}

	public String getId() {
		return id;
	}

	public void setId(String id) {
		this.id = id;
	}

	public int getVersion() {
		return version;
	}

	public void setVersion(int version) {
		this.version = version;
	}

	public Date getEntity_createdate() {
		return entity_createdate;
	}

	public void setEntity_createdate(Date entity_createdate) {
		this.entity_createdate = entity_createdate;
	}

	public String getEntity_createuser() {
		return entity_createuser;
	}

	public void setEntity_createuser(String entity_createuser) {
		this.entity_createuser = entity_createuser;
	}

	public String getEntity_modifyuser() {
		return entity_modifyuser;
	}

	public void setEntity_modifyuser(String entity_modifyuser) {
		this.entity_modifyuser = entity_modifyuser;
	}

	public Date getEntity_modifydate() {
		return entity_modifydate;
	}

	public void setEntity_modifydate(Date entity_modifydate) {
		this.entity_modifydate = entity_modifydate;
	}

	/**
	 * @Title: validateModel @Description:验证Entity数据，不符合设定规则，则抛出BusinessException @param
	 *         entity @author CST-TONGLZ @return void @throws
	 */
	public void validateModel() {
		Validator validator = Validation.buildDefaultValidatorFactory().getValidator();
		Set<ConstraintViolation<BusinessEntity>> constraintViolations = validator.validate(this);
		Iterator<ConstraintViolation<BusinessEntity>> iter = constraintViolations.iterator();
		while (iter.hasNext()) {// 只捕获第一个抛出
			ConstraintViolation<BusinessEntity> con = iter.next();
			String message = con.getMessage();
			String field = con.getPropertyPath().toString();
			throw new BusinessException(field, message);
		}
	}

	/**
	 * @Title: validateProperty @Description:验证Entity指定的属性，不合法则抛出BusinessException @param
	 *         entity @param propertys 属性数组 @author CST-TONGLZ @return
	 *         void @throws
	 */
	public void validateProperty(String... propertys) {
		Validator validator = Validation.buildDefaultValidatorFactory().getValidator();
		for (String property : propertys) {
			Set<ConstraintViolation<BusinessEntity>> constraintViolations = validator.validateProperty(this, property);
			Iterator<ConstraintViolation<BusinessEntity>> iter = constraintViolations.iterator();
			while (iter.hasNext()) {
				ConstraintViolation<BusinessEntity> con = iter.next();
				String message = con.getMessage();
				String field = con.getPropertyPath().toString();
				throw new BusinessException(field, message);
			}
		}
	}

	public String toJson() {
		return JSONUtil.getJson(this);
	}

	/**
	* @Title: isNew  是否是新对象
	* @Description: TODO
	* @param @return
	* @return boolean
	* @author LZ.T
	* @throws
	 */
	public boolean isNew() {
		return StringUtils.isEmpty(getId());
	}

}

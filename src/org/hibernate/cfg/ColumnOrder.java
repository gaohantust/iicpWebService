package org.hibernate.cfg;

import org.hibernate.annotations.common.reflection.XProperty;

public class ColumnOrder implements Comparable<ColumnOrder>{
	private String name;
	private XProperty property;
	private int order;
	public ColumnOrder(){}
	public ColumnOrder(String name,XProperty property,int order){
		this.name = name;
		this.property = property;
		this.order = order;
	}
	public String getName() {
		return name;
	}

	public void setName(String name) {
		this.name = name;
	}

	public XProperty getProperty() {
		return property;
	}

	public void setProperty(XProperty property) {
		this.property = property;
	}

	public int getOrder() {
		return order;
	}

	public void setOrder(int order) {
		this.order = order;
	}

	@Override
	public int compareTo(ColumnOrder o) {
		return this.getOrder() - o.getOrder();
	}

}

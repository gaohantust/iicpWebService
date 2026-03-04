package org.hibernate.cfg.comparator;

import java.util.Comparator;

import org.hibernate.annotations.common.reflection.XProperty;
import org.hibernate.annotations.common.reflection.java.JavaXProperty;
import org.hibernate.cfg.PropertyData;

public class PropertyDataComparator implements Comparator<PropertyData>{

	@Override
	public int compare(PropertyData p1, PropertyData p2) {
		XProperty x1 = p1.getProperty();
		XProperty x2 = p2.getProperty();
		if(x1 instanceof JavaXProperty && x1 instanceof JavaXProperty){
			return ((JavaXProperty)x1).getOrder() - ((JavaXProperty)x2).getOrder();
		}
		return 0;
	}

}

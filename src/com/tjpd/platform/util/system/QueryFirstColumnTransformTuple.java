package com.tjpd.platform.util.system;

import org.hibernate.transform.AliasedTupleSubsetResultTransformer;

public class QueryFirstColumnTransformTuple extends
        AliasedTupleSubsetResultTransformer {

    public static final AliasedTupleSubsetResultTransformer INSTANCE = new QueryFirstColumnTransformTuple();
    @Override
    public Object transformTuple(Object[] tuple, String[] aliases) {
        return tuple[0];
    }
    @Override
    public boolean isTransformedValueATupleElement(String[] strings, int i) {
        return false;
    }
}
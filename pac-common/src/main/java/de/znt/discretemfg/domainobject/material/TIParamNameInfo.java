package de.znt.discretemfg.domainobject.material;

import de.znt.pac.domainobject.DomainObjectImpl;
import de.znt.pac.domainobject.DomainObjectType;
import de.znt.pac.domainobject.filter.FilterDomainObject;
import de.znt.pac.domainobject.filter.FilterDomainObjectsSelectAll;

import java.util.List;

public class TIParamNameInfo extends DomainObjectImpl {
    public static final DomainObjectType TYPE = new DomainObjectType("ParamNameInfo");
    private static String ATTR_PARAM_NAME = "ParamName";
    private static String ATTR_PARAM_VALUE = "ParamValue";

    public TIParamNameInfo()
    {
        super();
    }

    public TIParamNameInfo(String id) {
        super(id, TYPE);
    }

    public String getParamName()
    {
        return getPropertyContainer().getString(ATTR_PARAM_NAME, "");
    }
    public void setParamName(String paraName)
    {
        getPropertyContainer().setString(ATTR_PARAM_NAME, paraName);
    }
    public String getParamValue()
    {
        return getPropertyContainer().getString(ATTR_PARAM_VALUE, "");
    }

    public String[] getParamValueArray()
    {
        return getPropertyContainer().getStringArray(ATTR_PARAM_VALUE, new String[0]);
    }

    public void setParamValue(String paraValue)
    {
        getPropertyContainer().setString(ATTR_PARAM_VALUE, paraValue);
    }

    public void setParamValue(String[] paraValue)
    {
        getPropertyContainer().setStringArray(ATTR_PARAM_VALUE, paraValue);
    }

    public List<TIParamNameInfo> getParamNameInfo(FilterDomainObject<TIParamNameInfo> filter)
    {
        return getAll(filter, TIParamNameInfo.TYPE);
    }

    public List<TIParamNameInfo> getParamNameInfo()
    {
        return getParamNameInfo(new FilterDomainObjectsSelectAll<TIParamNameInfo>());
    }

}

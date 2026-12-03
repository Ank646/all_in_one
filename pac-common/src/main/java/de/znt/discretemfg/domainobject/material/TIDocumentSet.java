package de.znt.discretemfg.domainobject.material;

import de.znt.pac.domainobject.DomainObjectImpl;
import de.znt.pac.domainobject.DomainObjectType;
public class TIDocumentSet
        extends DomainObjectImpl
{
    private static final long serialVersionUID = 1L;
    public static final DomainObjectType TYPE = new DomainObjectType("DocumentSet");

    private static String ATTR_IDENTIFIER = "Identifier";

    public TIDocumentSet(String id) {
        super(id, TYPE);
    }

    public TIDocumentSet() {
    }

    public String getIdentifier()
    {
        return getPropertyContainer().getString(ATTR_IDENTIFIER, "");
    }
    public void setIdentifier(String identifier)
    {
        logInfo("setIdentifier: " + identifier);
        getPropertyContainer().setString(ATTR_IDENTIFIER, identifier);
    }

}

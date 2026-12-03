package de.znt.discretemfg.domainobject.material;

import de.znt.pac.domainobject.DomainObjectImpl;
import de.znt.pac.domainobject.DomainObjectType;

public class TiLotBinProcess
        extends DomainObjectImpl
{
    private static final long serialVersionUID = 1L;
    public static final DomainObjectType TYPE = new DomainObjectType("LotBinProcess");

    private static String ATTR_BIN = "Bin";
    private static String ATTR_BIN_CATEGORY = "BinCategory";
    private static String ATTR_BIN_PRODUCT = "BinProduct";
    private static String ATTR_BIN_QTY = "BinQty";
    private static String ATTR_REJECT_TYPE = "TI_RejectType";
    private static String ATTR_BIN_COMMENT = "BinComment";
    private static String ATTR_BIN_PRODUCT_REV = "BinProductRev";

    public TiLotBinProcess()
    {
    }

    public TiLotBinProcess(String id)
    {
        super(id, TYPE);
    }

    public String getBin()
    {
        return getPropertyContainer().getString(ATTR_BIN, "");
    }

    public void setBin(String bin)
    {
        logInfo("setBin: '" + bin);
        getPropertyContainer().setString(ATTR_BIN, bin);
    }

    public String getBinCategory()
    {
        return getPropertyContainer().getString(ATTR_BIN_CATEGORY, "");
    }

    public void setBinCategory(String binCategory)
    {
        logInfo("setBinCategory: '" + binCategory);
        getPropertyContainer().setString(ATTR_BIN_CATEGORY, binCategory);
    }

    public String getBinProduct()
    {
        return getPropertyContainer().getString(ATTR_BIN_PRODUCT, "");
    }

    public void setBinProduct(String binProduct)
    {
        logInfo("setBinProduct: '" + binProduct);
        getPropertyContainer().setString(ATTR_BIN_PRODUCT, binProduct);
    }

    public String getBinQty()
    {
        return getPropertyContainer().getString(ATTR_BIN_QTY, "");
    }

    public void setBinQty(String binQty)
    {
        logInfo("setBinQty: '" + binQty);
        getPropertyContainer().setString(ATTR_BIN_QTY, binQty);
    }

    public String getRejectType()
    {
        return getPropertyContainer().getString(ATTR_REJECT_TYPE, "");
    }

    public void setRejectType(String rejectType)
    {
        logInfo("setRejectType: '" + rejectType);
        getPropertyContainer().setString(ATTR_REJECT_TYPE, rejectType);
    }

    public String getBinComment()
    {
        return getPropertyContainer().getString(ATTR_BIN_COMMENT, "");
    }

    public void setBinComment(String binComment)
    {
        logInfo("setBinComment: '" + binComment);
        getPropertyContainer().setString(ATTR_BIN_COMMENT, binComment);
    }

    public String getBinProductRev()
    {
        return getPropertyContainer().getString(ATTR_BIN_PRODUCT_REV, "");
    }

    public void setBinProductRev(String binProductRev)
    {
        logInfo("setBinProductRev: '" + binProductRev);
        getPropertyContainer().setString(ATTR_BIN_PRODUCT_REV, binProductRev);
    }
}

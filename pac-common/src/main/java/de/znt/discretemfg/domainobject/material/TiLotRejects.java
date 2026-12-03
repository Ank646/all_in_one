/*
 * Copyright (c) 2024, by znt Zentren fuer Neue Technologien GmbH.
 * All Rights Reserved.
 *
 * znt Zentren fuer Neue Technologien GmbH ("ZNT")
 * Lena-Christ-Str. 2
 * 82031 Gruenwald
 * GERMANY
 * +49 (89) 6418080
 *
 * This software is furnished under a license and may only be used,
 * copied, modified or distributed in accordance with the terms of such
 * license or as otherwise permitted by ZNT or an authorized third party.
 *
 * ZNT's warranty for the software and liability in connection with this
 * software are limited in accordance with the applicable license terms.
 */

package de.znt.discretemfg.domainobject.material;

import de.znt.pac.domainobject.DomainObjectImpl;
import de.znt.pac.domainobject.DomainObjectType;

public class TiLotRejects
        extends DomainObjectImpl
{
    private static final long serialVersionUID = 1L;
    public static final DomainObjectType TYPE = new DomainObjectType("LotRejects");

    private static String ATTR_REJECT_CATEGORY = "RejectCategory";
    private static String ATTR_WAFER_REJECTS_TYPE = "WaferRejectsType";
    private static String ATTR_DEFECT_QTY = "DefectQty";
    private static String ATTR_LOSS_REASON = "LossReason";
    private static String ATTR_YIELD_OFF_WAFER = "YieldOffWafer";
    private static String ATTR_WAFER_SCRIBE_NUMBER = "WaferScribeNumber";
    private static String ATTR_WAFER_REJECTS_X_LOCATION = "WaferRejectsXLocation";
    private static String ATTR_WAFER_REJECTS_Y_LOCATION = "WaferRejectsYLocation";
    private static String ATTR_WAFER_REJECTS_Z_LOCATION = "WaferRejectsZLocation";
    private static String ATTR_DUMMY_QTY = "DummyQty";

    public TiLotRejects()
    {
    }

    public TiLotRejects(String id)
    {
        super(id, TYPE);
    }

    public Integer getDefectQty()
    {
        return Integer.parseInt(getPropertyContainer().getString(ATTR_DEFECT_QTY, "0"));
    }

    public void setDefectQty(String defectQty)
    {
        logInfo("setDefectQty: '" + defectQty);
        getPropertyContainer().setString(ATTR_DEFECT_QTY, defectQty);
    }

    public String getWaferRejectsType()
    {
        return getPropertyContainer().getString(ATTR_WAFER_REJECTS_TYPE, "");
    }

    public void setWaferRejectsType(String waferRejectsType)
    {
        logInfo("setWaferRejectsType: '" + waferRejectsType);
        getPropertyContainer().setString(ATTR_WAFER_REJECTS_TYPE, waferRejectsType);
    }

    public String getLossReason()
    {
        return getPropertyContainer().getString(ATTR_LOSS_REASON, "");
    }

    public void setLossReason(String lossReason)
    {
        logInfo("setLossReason: '" + lossReason);
        getPropertyContainer().setString(ATTR_LOSS_REASON, lossReason);
    }

    public String getRejectCategory()
    {
        return getPropertyContainer().getString(ATTR_REJECT_CATEGORY, "");
    }

    public void setRejectCategory(String rejectCategory)
    {
        logInfo("setRejectCategory: '" + rejectCategory);
        getPropertyContainer().setString(ATTR_REJECT_CATEGORY, rejectCategory);
    }

    public String getWaferScribeNumber()
    {
        return getPropertyContainer().getString(ATTR_WAFER_SCRIBE_NUMBER, "");
    }

    public void setWaferScribeNumber(String waferScribeNumber)
    {
        logInfo("setWaferScribeNumber: '" + waferScribeNumber);
        getPropertyContainer().setString(ATTR_WAFER_SCRIBE_NUMBER, waferScribeNumber);
    }

    public Boolean isYieldOffWafer()
    {
        return Boolean.parseBoolean(getPropertyContainer().getString(ATTR_YIELD_OFF_WAFER, "false"));
    }

    public void setYieldOffWafer(String yieldOffWafer)
    {
        logInfo("setYieldOffWafer: '" + yieldOffWafer);
        getPropertyContainer().setString(ATTR_YIELD_OFF_WAFER, yieldOffWafer);
    }

    public Integer getWaferRejectsXLocation()
    {
        return Integer.parseInt(getPropertyContainer().getString(ATTR_WAFER_REJECTS_X_LOCATION, "0"));
    }
    public void setWaferRejectsXLocation(String waferRejectsXLocation)
    {
        logInfo("setWaferRejectsXLocation: '" + ATTR_WAFER_REJECTS_X_LOCATION);
        getPropertyContainer().setString(ATTR_WAFER_REJECTS_X_LOCATION, waferRejectsXLocation);
    }
    public Integer getWaferRejectsYLocation()
    {
        return Integer.parseInt(getPropertyContainer().getString(ATTR_WAFER_REJECTS_Y_LOCATION, "0"));
    }
    public void setWaferRejectsYLocation(String waferRejectsYLocation)
    {
        logInfo("setWaferRejectsYLocation: '" + ATTR_WAFER_REJECTS_Y_LOCATION);
        getPropertyContainer().setString(ATTR_WAFER_REJECTS_Y_LOCATION, waferRejectsYLocation);
    }
    public Integer getWaferRejectsZLocation()
    {
        return Integer.parseInt(getPropertyContainer().getString(ATTR_WAFER_REJECTS_Z_LOCATION, "0"));
    }
    public void setWaferRejectsZLocation(String waferRejectsZLocation)
    {
        logInfo("setWaferRejectsZLocation: '" + ATTR_WAFER_REJECTS_Z_LOCATION);
        getPropertyContainer().setString(ATTR_WAFER_REJECTS_Z_LOCATION, waferRejectsZLocation);
    }

    public Integer getDummyQty()
    {
        return Integer.parseInt(getPropertyContainer().getString(ATTR_DUMMY_QTY, "0"));
    }
    public void setDummyQty(String dummyQty)
    {
        logInfo("setDummyQty: '" + ATTR_DUMMY_QTY);
        getPropertyContainer().setString(ATTR_DUMMY_QTY, dummyQty);
    }
}

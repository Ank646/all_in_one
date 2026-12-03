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

package de.znt.pac.domainobject.material;

import de.znt.pac.domainobject.DomainObjectImpl;
import de.znt.pac.domainobject.DomainObjectType;

public class TiTool
    extends DomainObjectImpl
{
    public static final DomainObjectType TYPE                 = new DomainObjectType("TiTool");
    public static final String           TOOL_FAMILY          = "ToolFamily";
    public static final String           TOOL_PLAN_ITEM       = "ToolPlanItem";
    public static final String           TOOL_PLAN            = "ToolPlan";
    public static final String           TOOL_FAMILY_QUANTITY = "ToolFamilyQuantity";

    public static final String TOOL_NAME = "ToolName";

    public TiTool()
    {
    }

    public TiTool(String toolName)
    {
        super(toolName + "_" + System.currentTimeMillis(), TYPE);

        setToolName(toolName);
    }

    public TiTool(String toolPlan, String toolPlanItem, String toolFamily, String toolFamilyQuantity)
    {
        super(toolPlan + "_" + toolPlanItem + "_" + System.currentTimeMillis(), TYPE);

        setToolPlan(toolPlan);
        setToolPlanItem(toolPlanItem);
        setToolFamily(toolFamily);
        setToolFamilyQuantity(toolFamilyQuantity);
    }

    public void setToolFamily(String toolFamily)
    {
        getPropertyContainer().setString(TOOL_FAMILY, toolFamily);
    }

    public String getToolFamily()
    {
        return getPropertyContainer().getString(TOOL_FAMILY, "");
    }

    public void setToolPlanItem(String toolName)
    {
        getPropertyContainer().setString(TOOL_PLAN_ITEM, toolName);
    }

    public String getToolPlanItem()
    {
        return getPropertyContainer().getString(TOOL_PLAN_ITEM, "");
    }

    public void setToolPlan(String toolName)
    {
        getPropertyContainer().setString(TOOL_PLAN, toolName);
    }

    public String getToolPlan()
    {
        return getPropertyContainer().getString(TOOL_PLAN, "");
    }

    public void setToolFamilyQuantity(String toolFamilyQuantity)
    {
        getPropertyContainer().setString(TOOL_FAMILY_QUANTITY, toolFamilyQuantity);
    }

    public String getToolFamilyQuantity()
    {
        return getPropertyContainer().getString(TOOL_FAMILY_QUANTITY, "");
    }

    public void setToolName(String toolName)
    {
        getPropertyContainer().setString(TOOL_NAME, toolName);
    }

    public String getToolName()
    {
        return getPropertyContainer().getString(TOOL_NAME, "");
    }
}



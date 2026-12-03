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

package de.znt.pac.domainobject.recipematrix;

import de.znt.pac.domainobject.DomainObjectImpl;
import de.znt.pac.domainobject.DomainObjectType;
import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;

import java.util.UUID;

public class TiRecipeMatrixEntry
    extends DomainObjectImpl
{
    public static final DomainObjectType TYPE = new DomainObjectType("TiRecipeMatrixEntry");

    public static final String JOB_TYPE            = "JobType";
    public static final String ORIGINAL_FACTORY    = "OriginalFactory";
    public static final String WAFER_SIZE          = "WaferSize";
    public static final String WAFER_THICKNESS     = "WaferThickness";
    public static final String WAFER_SEPARATOR     = "WaferSeparator";
    public static final String CANISTER_TYPE       = "CanisterType";
    public static final String FOUP1_CASSETTE_TYPE = "Foup1CassetteType";
    public static final String FOUP2_CASSETTE_TYPE = "Foup2CassetteType";
    public static final String RECIPE              = "Recipe";

    private final Log logger = LogFactory.getLog(getClass());

    public TiRecipeMatrixEntry()
    {
        super(String.valueOf(UUID.randomUUID()), TYPE);
    }

    public void setJobType(String jobType)
    {
        getPropertyContainer().setString(JOB_TYPE, jobType);
        logger.info("setJobType '" + jobType + "'");
    }

    public String getJobType()
    {
        return getPropertyContainer().getString(JOB_TYPE, "");
    }

    public void setOriginalFactory(String originalFactory)
    {
        getPropertyContainer().setString(ORIGINAL_FACTORY, originalFactory);
        logger.info("setOriginalFactory '" + originalFactory + "'");
    }

    public String getOriginalFactory()
    {
        return getPropertyContainer().getString(ORIGINAL_FACTORY, "");
    }

    public void setWaferSize(String waferSize)
    {
        getPropertyContainer().setString(WAFER_SIZE, waferSize);
        logger.info("setWaferSize '" + waferSize + "'");
    }

    public String getWaferSize()
    {
        return getPropertyContainer().getString(WAFER_SIZE, "");
    }

    public void setWaferThickness(String waferThickness)
    {
        getPropertyContainer().setString(WAFER_THICKNESS, waferThickness);
        logger.info("setWaferThickness '" + waferThickness + "'");
    }

    public String getWaferThickness()
    {
        return getPropertyContainer().getString(WAFER_THICKNESS, "");
    }

    public void setWaferSeparator(String waferSeparator)
    {
        getPropertyContainer().setString(WAFER_SEPARATOR, waferSeparator);
        logger.info("setWaferSeparator '" + waferSeparator + "'");
    }

    public String getWaferSeparator()
    {
        return getPropertyContainer().getString(WAFER_SEPARATOR, "");
    }

    public void setCanisterType(String canisterType)
    {
        getPropertyContainer().setString(CANISTER_TYPE, canisterType);
        logger.info("setCanisterType '" + canisterType + "'");
    }

    public String getCanisterType()
    {
        return getPropertyContainer().getString(CANISTER_TYPE, "");
    }

    public void setFoup1CassetteType(String foup1CassetteType)
    {
        getPropertyContainer().setString(FOUP1_CASSETTE_TYPE, foup1CassetteType);
        logger.info("setFoup1CassetteType '" + foup1CassetteType + "'");
    }

    public String getFoup1CassetteType()
    {
        return getPropertyContainer().getString(FOUP1_CASSETTE_TYPE, "");
    }

    public void setFoup2CassetteType(String foup2CassetteType)
    {
        getPropertyContainer().setString(FOUP2_CASSETTE_TYPE, foup2CassetteType);
        logger.info("setFoup2CassetteType '" + foup2CassetteType + "'");
    }

    public String getFoup2CassetteType()
    {
        return getPropertyContainer().getString(FOUP2_CASSETTE_TYPE, "");
    }

    public void setRecipe(String recipe)
    {
        getPropertyContainer().setString(RECIPE, recipe);
        logger.info("setRecipe '" + recipe + "'");
    }

    public String getRecipe()
    {
        return getPropertyContainer().getString(RECIPE, "");
    }
}

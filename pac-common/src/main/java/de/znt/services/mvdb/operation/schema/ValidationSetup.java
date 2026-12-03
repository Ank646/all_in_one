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

package de.znt.services.mvdb.operation.schema;

public class ValidationSetup
{
    private String eparm;
    private String kparm;
    private String scannerOnly;
    private String required;
    private String comparison;
    private String type;
    private String clear;
    private String format;

    public String getEparm()
    {
        return eparm;
    }

    public void setEparm(String eparm)
    {
        this.eparm = eparm;
    }

    public String getKparm()
    {
        return kparm;
    }

    public void setKparm(String kparm)
    {
        this.kparm = kparm;
    }

    public String getScannerOnly()
    {
        return scannerOnly;
    }

    public void setScannerOnly(String scannerOnly)
    {
        this.scannerOnly = scannerOnly;
    }

    public String getRequired()
    {
        return required;
    }

    public void setRequired(String required)
    {
        this.required = required;
    }

    public String getComparison()
    {
        return comparison;
    }

    public void setComparison(String comparison)
    {
        this.comparison = comparison;
    }

    public String getType()
    {
        return type;
    }

    public void setType(String type)
    {
        this.type = type;
    }

    public String getClear()
    {
        return clear;
    }

    public void setClear(String clear)
    {
        this.clear = clear;
    }

    public String getFormat()
    {
        return format;
    }

    public void setFormat(String format)
    {
        this.format = format;
    }
}

/*
 * Copyright (c) 2026, by znt Zentren fuer Neue Technologien GmbH.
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

package de.znt.services.cms.operation;

import de.znt.services.restclient.operation.RestClientRequestBase;

import jakarta.ws.rs.core.MediaType;

public class CarrierCheckInRequest
    extends RestClientRequestBase
{
    private String empId;
    private String location;
    private String carrierId;
    private String requestBody;

    public CarrierCheckInRequest()
    {
        setMediaType(MediaType.APPLICATION_JSON_TYPE);
    }

    public String getEmpId()
    {
        return empId;
    }

    public void setEmpId(String empId)
    {
        this.empId = empId;
    }

    public String getLocation()
    {
        return location;
    }

    public void setLocation(String location)
    {
        this.location = location;
    }

    public String getCarrierId()
    {
        return carrierId;
    }

    public void setCarrierId(String carrierId)
    {
        this.carrierId = carrierId;
    }

    public String getRequestBody()
    {
        return requestBody;
    }

    public void setRequestBody(String requestBody)
    {
        this.requestBody = requestBody;
    }

    public void generateResourcePath()
    {
        setResourcePath("/api/v1/carrier/checkIn");
    }
}

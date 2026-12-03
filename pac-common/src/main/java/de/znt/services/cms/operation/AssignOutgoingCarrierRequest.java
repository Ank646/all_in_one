/*
 * Copyright (c) 2026, Texas Instruments Inc.
 * All Rights Reserved.
 *
 */

package de.znt.services.cms.operation;

import com.fasterxml.jackson.annotation.JsonProperty;
import de.znt.services.restclient.operation.RestClientRequestBase;

import jakarta.ws.rs.core.MediaType;
import java.util.List;

public class AssignOutgoingCarrierRequest
    extends RestClientRequestBase
{
    @JsonProperty("api_command")
    private String apiCommand;

    @JsonProperty("toolId")
    private String toolId;

    @JsonProperty("logpoint")
    private String logpoint;

    @JsonProperty("employeeId")
    private String employeeId;

    @JsonProperty("facility")
    private String facility;

    @JsonProperty("retainPrevCarrierLoc")
    private String retainPrevCarrierLoc;

    @JsonProperty("lotId")
    private List<String> lotId;

    @JsonProperty("carrierList")
    private List<CarrierInfo> carrierList;

    private String requestBody;

    public AssignOutgoingCarrierRequest()
    {
        setMediaType(MediaType.APPLICATION_JSON_TYPE);
        this.apiCommand = "assignOutgoingCarrier";
    }

    public String getApiCommand()
    {
        return apiCommand;
    }

    public void setApiCommand(String apiCommand)
    {
        this.apiCommand = apiCommand;
    }

    public String getToolId()
    {
        return toolId;
    }

    public void setToolId(String toolId)
    {
        this.toolId = toolId;
    }

    public String getLogpoint()
    {
        return logpoint;
    }

    public void setLogpoint(String logpoint)
    {
        this.logpoint = logpoint;
    }

    public String getEmployeeId()
    {
        return employeeId;
    }

    public void setEmployeeId(String employeeId)
    {
        this.employeeId = employeeId;
    }

    public String getFacility()
    {
        return facility;
    }

    public void setFacility(String facility)
    {
        this.facility = facility;
    }

    public String getRetainPrevCarrierLoc()
    {
        return retainPrevCarrierLoc;
    }

    public void setRetainPrevCarrierLoc(String retainPrevCarrierLoc)
    {
        this.retainPrevCarrierLoc = retainPrevCarrierLoc;
    }

    public List<String> getLotId()
    {
        return lotId;
    }

    public void setLotId(List<String> lotId)
    {
        this.lotId = lotId;
    }

    public List<CarrierInfo> getCarrierList()
    {
        return carrierList;
    }

    public void setCarrierList(List<CarrierInfo> carrierList)
    {
        this.carrierList = carrierList;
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
        setResourcePath("/api/v1/carrier/assignOutgoingCarrier");
    }

    public static class CarrierInfo
    {
        @JsonProperty("superCarrierId")
        private String superCarrierId;

        @JsonProperty("carrierId")
        private String carrierId;

        public CarrierInfo()
        {
        }

        public CarrierInfo(String superCarrierId, String carrierId)
        {
            this.superCarrierId = superCarrierId;
            this.carrierId = carrierId;
        }

        public String getSuperCarrierId()
        {
            return superCarrierId;
        }

        public void setSuperCarrierId(String superCarrierId)
        {
            this.superCarrierId = superCarrierId;
        }

        public String getCarrierId()
        {
            return carrierId;
        }

        public void setCarrierId(String carrierId)
        {
            this.carrierId = carrierId;
        }
    }
}

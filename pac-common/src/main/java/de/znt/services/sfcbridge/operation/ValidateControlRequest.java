/*
 * Copyright (c) 2025, by znt Zentren fuer Neue Technologien GmbH.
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

package de.znt.services.sfcbridge.operation;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import de.znt.services.restclient.operation.RestClientRequestBase;
import de.znt.services.sfcbridge.SfcBridgeConstant;

import jakarta.ws.rs.core.MediaType;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class ValidateControlRequest
    extends RestClientRequestBase
{
    private List<String> lots;
    private String logpoint;
    private String operation;
    private String opn;
    private String tool;
    private String operatorId;
    private String rtdArea;
    private String scope;
    private List<CurrentJob> currentJob;
    private String mcmPairLot1;
    private String mcmPairLot2;

    public ValidateControlRequest()
    {
        setMediaType(MediaType.APPLICATION_JSON_TYPE);
    }

    public List<String> getLots()
    {
        return lots;
    }

    public void setLots(List<String> lots)
    {
        this.lots = lots;
    }

    public String getLogpoint()
    {
        return logpoint;
    }

    public void setLogpoint(String logpoint)
    {
        this.logpoint = logpoint;
    }

    public String getOperation()
    {
        return operation;
    }

    public void setOperation(String operation)
    {
        this.operation = operation;
    }

    public String getOpn()
    {
        return opn;
    }

    public void setOpn(String opn)
    {
        this.opn = opn;
    }

    public String getTool()
    {
        return tool;
    }

    public void setTool(String tool)
    {
        this.tool = tool;
    }

    public String getOperatorId()
    {
        return operatorId;
    }

    public void setOperatorId(String operatorId)
    {
        this.operatorId = operatorId;
    }

    public String getRtdArea()
    {
        return rtdArea;
    }

    public void setRtdArea(String rtdArea)
    {
        this.rtdArea = rtdArea;
    }

    public String getScope()
    {
        return scope;
    }

    public void setScope(String scope)
    {
        this.scope = scope;
    }

    public List<CurrentJob> getCurrentJob()
    {
        return currentJob;
    }

    public void setCurrentJob(List<CurrentJob> currentJob)
    {
        this.currentJob = currentJob;
    }

    public String getMcmPairLot2() {
        return mcmPairLot2;
    }

    public void setMcmPairLot2(String mcmPairLot2) {
        this.mcmPairLot2 = mcmPairLot2;
    }

    public String getMcmPairLot1() {
        return mcmPairLot1;
    }

    public void setMcmPairLot1(String mcmPairLot1) {
        this.mcmPairLot1 = mcmPairLot1;
    }

    public void generateResourcePath()
    {
        // For POST requests to /validate, the resource path is fixed
        setResourcePath("/validate");
    }

    public String getRequestBody()
    {
        // Build request body matching the expected format
        Map<String, Object> requestBody = new LinkedHashMap<>();
        requestBody.put(SfcBridgeConstant.LOTS, lots);
        requestBody.put(SfcBridgeConstant.LOGPOINT, logpoint);
        requestBody.put(SfcBridgeConstant.OPERATION, operation);
        requestBody.put(SfcBridgeConstant.OPN, opn);
        requestBody.put(SfcBridgeConstant.TOOL, tool);
        requestBody.put(SfcBridgeConstant.OPERATOR_ID, operatorId);
        requestBody.put(SfcBridgeConstant.RTDAREA, rtdArea);
        requestBody.put(SfcBridgeConstant.SCOPE, scope);
        requestBody.put(SfcBridgeConstant.MCM_PAIR_LOT_1, mcmPairLot1);
        requestBody.put(SfcBridgeConstant.MCM_PAIR_LOT_2, mcmPairLot2);

        if (currentJob != null) {
            List<Map<String, String>> currentJobList = new ArrayList<>();
            for (CurrentJob job : currentJob) {
                java.util.Map<String, String> jobMap = new LinkedHashMap<>();
                jobMap.put(SfcBridgeConstant.LOT, job.getLot());
                jobMap.put(SfcBridgeConstant.DEVICE, job.getDevice());
                jobMap.put(SfcBridgeConstant.PORT, job.getPort());
                currentJobList.add(jobMap);
            }
            requestBody.put(SfcBridgeConstant.CURRENT_JOB, currentJobList);
        } else {
            requestBody.put(SfcBridgeConstant.CURRENT_JOB, new ArrayList<>());
        }

        // Convert to JSON string
        ObjectMapper mapper = new ObjectMapper();
        mapper.enable(SerializationFeature.INDENT_OUTPUT);
        try {
            return mapper.writeValueAsString(requestBody);
        } catch (Exception e) {
            // Fallback to simple representation if JSON serialization fails
            return requestBody.toString();
        }
    }

    /**
     * Inner class representing a current job entry
     */
    public static class CurrentJob
    {
        private String lot;
        private String device;
        private String port;

        public String getLot()
        {
            return lot;
        }

        public void setLot(String lot)
        {
            this.lot = lot;
        }

        public String getDevice()
        {
            return device;
        }

        public void setDevice(String device)
        {
            this.device = device;
        }

        public String getPort()
        {
            return port;
        }

        public void setPort(String port)
        {
            this.port = port;
        }
    }
}
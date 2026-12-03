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

package de.znt.services.tw.operation;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import de.znt.pac.TestwareConstant;
import de.znt.services.base.ServiceException;
import de.znt.services.restclient.operation.RestClientRequestBase;

import jakarta.ws.rs.core.MediaType;
import java.util.LinkedHashMap;

public class TwRunScriptRequest
    extends RestClientRequestBase
{
    public static final String RESOURCE_PATH = "/runScript";
    //private final       String scriptname    = "tw_s2s_yield";
    private             String scriptName;
    private             String arguments;
    private             String twDB;
    private             String twFlag;
    private             String testArea;
    private             String setupName;
    private             String lot;
    private             String directory;
    private             String testProgram;
    private             String srcFacility;

    public TwRunScriptRequest()
    {
        setResourcePath(RESOURCE_PATH);
        setMediaType(MediaType.APPLICATION_JSON_TYPE);
    }

    @Override
    public String getContent() {
        LinkedHashMap<String, String> jsonMap = new LinkedHashMap<>();
        jsonMap.put(TestwareConstant.TW_FIELD_SCRIPT_NAME,scriptName);
        jsonMap.put(TestwareConstant.TW_FIELD_ARGUMENTS,getArguments());

        ObjectMapper mapper = new ObjectMapper();
        try {
            return mapper.writeValueAsString(jsonMap);
        } catch (JsonProcessingException e) {
            throw new RuntimeException(e);
        }
    }

    public void generateResourcePath()
    {
        String resourcePath = RESOURCE_PATH  + generateParams();
        setResourcePath(resourcePath);
    }

    @Override
    protected String generateParams() {
        String prefix = "?";
        String params = prefix + "format=json";

        return params;
    }

    public String getScriptName()
    {
        return scriptName;
    }
    public void setScriptName(String scriptName) { this.scriptName = scriptName; }
    public String getArguments()
    {
        if (TestwareConstant.SCRIPT_NAME_GET_CURRENT_WAFERS.equals(scriptName))
        {
            //"-d mkbmtwdb -a BUMP -p G4GNSR025A0_2ED093505_T01 -l 9999999"
            arguments = "-d " + twDB + " -a " + testArea + " -p " + setupName + " -l " + lot;
        } else if (TestwareConstant.SCRIPT_NAME_AVI_WRAPPER.equals(scriptName)) {
            arguments = "-l " + lot + " -d " + twDB  + " " + twFlag;
        } else if (TestwareConstant.SCRIPT_NAME_AVI_SHIFT_CHECK.equals(scriptName)) {
            arguments = lot;
        } else if (TestwareConstant.SCRIPT_NAME_HOST_ID.equals(scriptName)) {
            arguments = "";
        }
        else if (TestwareConstant.SCRIPT_NAME_GET_GECS.equals(scriptName)) {
            arguments = "-l " + lot + " -d " + twDB + " -a " + testArea + " -D";
        }
        else if (TestwareConstant.SCRIPT_NAME_LOAD_PPO_DATA.equals(scriptName)) {
            arguments = "";
        }
        else if (TestwareConstant.SCRIPT_NAME_CONVERT_WAFER_MAP.equals(scriptName)) {
            arguments = "";
        }
        else if (TestwareConstant.SCRIPT_NAME_PARSE_WAFER_ID.equals(scriptName)) {
            arguments = "";
        }
        else if (TestwareConstant.SCRIPT_NAME_GEN_AVI.equals(scriptName)) {
            arguments = "-d " + twDB + " -a " + testArea + " -p " + testProgram + " -l "
                    + lot + " -o " + directory;
        }
        else if (TestwareConstant.SCRIPT_NAME_TWSETUP_CPW.equals(scriptName)) {
            arguments = "-l " + lot + " -d " + twDB + " -a " + testArea + " -f " + srcFacility;;
        }
        else if (TestwareConstant.SCRIPT_NAME_LOCK_LOT.equals(scriptName)) {
    		arguments = "-l " + lot + " -d " + twDB + " -a " + testArea;;
		}
        else {
            arguments = "";
        }
        return arguments;
    }
    public void setArguments(String arguments) { this.arguments = arguments; }
    public String getTwDB() { return twDB; }
    public void setTwDB(String twDB) { this.twDB = twDB; }
    public String getTestArea() { return testArea; }
    public void setTestArea(String testArea) { this.testArea = testArea; }
    public String getSetupName() { return setupName; }
    public void setSetupName(String setupName) { this.setupName = setupName; }
    public String getLot() { return lot; }
    public void setLot(String lot) { this.lot = lot; }

    public String getDirectory() { return directory; }
    public void setDirectory(String directory) { this.directory = directory; }

    public String getTestProgram() { return testProgram; }
    public void setTestProgram(String testProgram) { this.testProgram = testProgram; }
    public void setTwFlag(String twFlag) { this.twFlag = twFlag; }
    public void setSrcFacility(String srcFacility) { this.srcFacility = srcFacility; }

}

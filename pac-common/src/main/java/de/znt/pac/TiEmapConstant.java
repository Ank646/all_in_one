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

package de.znt.pac;

import java.util.Arrays;
import java.util.List;

public interface TiEmapConstant
{
    public static final String LOT_ID               = "LotId";
    public static final String MFG_AREA             = "MfgArea";
    public static final String INCLUDE_BIN_CODES    = "IncludeBinCodes";
    public static final String INCLUDE_SCRAP        = "IncludeScrap";
    public static final String SCRAP_ONLY           = "ScrapOnly";
    public static final String CURRENT_PASS         = "CurrentPass";
    public static final String TOTAL_PASS           = "TotalPass";
    public static final String BIN_CODES            = "BinCodes";
    public static final String IN_BIN_CODES         = "InBinCodes";
    public static final String STRIPS               = "Strips";
    public static final String STRIP_ID             = "StripId";
    public static final String MANUFACTURING_AREA   = "ManufacturingArea";
    public static final String DATE                 = "Date";
    public static final String EQ_ID                = "EqId";
    public static final String TOOL_ID              = "ToolId";
    public static final String DEVICE               = "Device";
    public static final String ORIGIN_LOCATION      = "OriginLocation";
    public static final String ROWS                 = "Rows";
    public static final String COLUMNS              = "Columns";
    public static final String CELL_GRADE           = "CellGrade";
    public static final String CELL_STATUS          = "CellStatus";
    public static final String MAP_FORMAT           = "MapFormat";
    public static final String XSD_NAME             = "XsdName";
    public static final String CONVERSION_MODEL     = "ConversionModel";
    public static final String STATUS               = "Status";
    public static final String MESSAGE              = "Message";
    public static final String STRIP_SEQ            = "StripSeq";
    public static final String REVISION             = "Revision";
    public static final String CREATE_DTTM          = "CreateDttm";
    public static final String SUBSTRATE_SIDE       = "SubstrateSide";
    public static final String ORIENTATION          = "Orientation";
    public static final String REASON               = "Reason";
    public static final String SCRAP                = "Scrap";
    public static final String TOTAL_BIN_CODE_COUNT = "TotalBinCodeCount";
    public static final String BIN_CODE_COUNT       = "BinCodeCount";
    public static final String IN_BIN_CODE_COUNT    = "InBinCodeCount";
    public static final String OUT_BIN_CODE_COUNT   = "OutBinCodeCount";
    public static final String OUT_BIN_CODES        = "OutBinCodes";
    public static final String ACTION               = "Action";
    public static final String SRC_LOT              = "SrcLot";
    public static final String DEST_LOT             = "DestLot";
    public static final String AREA_LOGPT           = "AreaLogpt";
    public static final String SENDER               = "Sender";
    public static final String DEBUG                = "Debug";
    public static final String STRIP_LIST           = "StripList";
    public static final String STRIP_MAP            = "StripMap";
    public static final String STRIP_MAP_DATA       = "StripMapData";
    public static final String LOT                  = "Lot";
    public static final String STRIP_COUNT          = "StripCount";
    public static final String VERSION              = "Version";
    public static final String TIME_STAMP           = "TimeStamp";
    public static final String STRIP_SEQUENCE       = "StripSequence";
    public static final String ERROR_MESSAGE        = "ErrorMessage";
    public static final String GROUP_ID             = "GroupId";
    public static final String STRIP_MAP_XML        = "StripMapXml";
    public static final String NDPW = "NDPW";
    public static final String GOOD_QTY = "GoodQty";
    public static final String WAFER_NUMBER = "WaferNumber";
    public static final String WAFER_SCRIBE_NUMBER = "WaferScribeNumber";
    public static final String REQUEST_WITHOUT_PARMS = "RequestWithoutParms";
}

class ConstantsGenerator
{
    public static void main(String[] args)
    {
        // List of string values to be converted to constants
        List<String> stringValues = Arrays.asList("LotId", "MfgArea", "IncludeBinCodes", "IncludeScrap", "ScrapOnly",
                                                  "CurrentPass", "TotalPass", "BinCodes", "InBinCodes", "Strips",
                                                  "StripId", "ManufacturingArea", "Date", "ToolId", "Device", "OriginLocation",
                                                  "Rows", "Columns", "CellGrade", "CellStatus", "MapFormat", "XsdName",
                                                  "ConversionModel", "Status", "Message", "StripSeq", "Revision",
                                                  "CreateDttm", "SubstrateSide", "Orientation", "Reason", "Scrap",
                                                  "TotalBinCodeCount", "BinCodeCount", "InBinCodeCount", "OutBinCodeCount",
                                                  "OutBinCodes", "Action", "SrcLot", "DestLot", "AreaLogpt", "Sender",
                                                  "Debug", "StripList", "StripMap", "StripMapData", "Lot", "StripCount",
                                                  "Version", "TimeStamp", "StripSequence", "ErrorMessage", "GroupId");

        // Generate and print constant definitions
        for (String value : stringValues)
        {
            String constantName = convertToConstantName(value);
            String constantDefinition = generateConstantDefinition(constantName, value);
            System.out.println(constantDefinition);
        }
        // Print constant
        for (String value : stringValues)
        {
            String constantName = convertToConstantName(value);
            String constantExample = generateUsageExample(constantName);
            System.out.println(constantExample);
        }
    }

    // Converts a string value to a constant name (upper case with underscores)
    private static String convertToConstantName(String value)
    {
        return value.replaceAll("([a-z])([A-Z]+)", "$1_$2").toUpperCase();
    }

    // Generates the constant definition for a given name and value
    private static String generateConstantDefinition(String constantName, String value)
    {
        return "public static final String " + constantName + " = \"" + value + "\";";
    }

    // Generates an example usage of a constant
    private static String generateUsageExample(String constantName)
    {
        return "TiEmapConstant." + constantName;
    }
}

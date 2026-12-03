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

package de.znt.ti.scenario

import de.znt.pac.deo.annotations.DeoParameter
import de.znt.pac.deo.annotations.DeoParameterRegistration
import de.znt.pac.deo.annotations.DeoTrigger
import de.znt.services.wish.operation.schema.ReferencePointXY

import static de.znt.services.wish.WishConstant.*

@DeoParameterRegistration(name = TiOutbound_WISH.NAME, type = TiOutbound_WISH.class)
public class TiOutbound_WISH
    extends TiOutbound
{
    // Adapt Name (must be unique from other deo providers) so it can be found by the deo event dispatcher
    public static final String NAME                      = "TI-Outbound_WISH"
    public static final String TRIGGER_WAFERMAP_DOWNLOAD = "WaferMapDownload"
    public static final String TRIGGER_WAFERMAP_UPLOAD   = "WaferMapUpload"
    public static final String TRIGGER_WAFERMAP_DOWNLOAD_G85 = "WaferMapDownloadG85"
    public static final String TRIGGER_WAFERMAP_UPLOAD_G85 = "WaferMapUploadG85"

    public static final String BINDING_PARAMETERS = "Parameters"
    public static final String BINDING_RESULTS    = "Results"

    @DeoTrigger(id = TRIGGER_WAFERMAP_DOWNLOAD, category = CATEGORY_WISH, sortSequence = 1001,
        description = "This DEO trigger should be used to download a wafer map",
        input = [
            @DeoParameter(id = BINDING_PARAMETERS, type = Map.class)
        ], result = @DeoParameter(id = BINDING_RESULTS, type = Map.class))
    public Map handleGetWaferMap(String mapId, String idType, Integer ffRot, Integer orLoc, Integer fnLoc, String bcequ, String nullBC, String toolType, String toolId, String processType, Integer praxis)
    {
        Map<String, Object> parameters = new HashMap<String, Object>()
        parameters.put(MAP_ID, mapId)
        parameters.put(ID_TYPE, idType)
        parameters.put(FILM_FRAME_ROT, ffRot)
        parameters.put(ORIGIN_LOC, orLoc)
        parameters.put(FLAT_NOTCH_LOC, fnLoc)
        parameters.put(BIN_CODE_EQUUIPMENT, bcequ)
        parameters.put(NULL_BIN_CODE, nullBC)
        parameters.put(TOOL_TYPE, toolType)
        parameters.put(TOOL_ID, toolId)
        parameters.put(PROCESS_TYPE, processType)
        parameters.put(PRAXIS, praxis)

        Map<String, Object> bindingMap = new HashMap<>()
        bindingMap.put(BINDING_PARAMETERS, parameters)

        return getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_WISH, TRIGGER_WAFERMAP_DOWNLOAD, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_WAFERMAP_UPLOAD, category = CATEGORY_WISH, sortSequence = 1002,
        description = "This DEO trigger should be used to upload a wafer map",
        input = [
            @DeoParameter(id = BINDING_PARAMETERS, type = Map.class)
        ], result = @DeoParameter(id = BINDING_RESULTS, type = Map.class))
    public Map handleUploadWaferMap(String mapId, String idType, String toolId, String toolType, String processType, Integer orLoc, Integer ffRot, Integer fnLoc, Integer rowCnt, Integer colCnt, List<ReferencePointXY> refpXY, String nullBin,
                                    String binList, Integer prdCt, String binType)
    {
        Map<String, Object> parameters = new HashMap<String, Object>()
        parameters.put(MAP_ID, mapId)
        parameters.put(ID_TYPE, idType)
        parameters.put(TOOL_ID, toolId)
        parameters.put(TOOL_TYPE, toolType)
        parameters.put(PROCESS_TYPE, processType)
        parameters.put(ORIGIN_LOC, orLoc)
        parameters.put(FILM_FRAME_ROT, ffRot)
        parameters.put(FLAT_NOTCH_LOC, fnLoc)

        parameters.put(ROW_COUNT, rowCnt)
        parameters.put(COL_COUNT, colCnt)
        parameters.put(REFERENCE_POINT_XY, refpXY)
        parameters.put(NULL_BIN, nullBin)
        parameters.put(BIN_LIST, binList)
        parameters.put(PRD_COUNT, prdCt)
        parameters.put(BIN_TYPE, binType)

        Map<String, Object> bindingMap = new HashMap<>()
        bindingMap.put(BINDING_PARAMETERS, parameters)

        return getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_WISH, TRIGGER_WAFERMAP_UPLOAD, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_WAFERMAP_DOWNLOAD_G85, category = CATEGORY_WISH, sortSequence = 1003,
            description = "This DEO trigger should be used to download a G85 wafer map",
            input = [
                    @DeoParameter(id = BINDING_PARAMETERS, type = Map.class)
            ], result = @DeoParameter(id = BINDING_RESULTS, type = Map.class))
    public Map handleGetWaferMapG85(String waferId)
    {
        Map<String, Object> parameters = new HashMap<String, Object>()
        parameters.put(WAFER_ID, waferId)

        Map<String, Object> bindingMap = new HashMap<>()
        bindingMap.put(BINDING_PARAMETERS, parameters)

        return getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_WISH, TRIGGER_WAFERMAP_DOWNLOAD_G85, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_WAFERMAP_UPLOAD_G85, category = CATEGORY_WISH, sortSequence = 1004,
            description = "This DEO trigger should be used to upload a G85 wafer map",
            input = [
                    @DeoParameter(id = BINDING_PARAMETERS, type = Map.class)
            ], result = @DeoParameter(id = BINDING_RESULTS, type = Map.class))
    public Map handleUploadWaferMapG85(String waferId, String g85Map)
    {
        Map<String, Object> parameters = new HashMap<String, Object>()
        parameters.put(WAFER_ID, waferId)
        parameters.put(G85_MAP, g85Map)

        Map<String, Object> bindingMap = new HashMap<>()
        bindingMap.put(BINDING_PARAMETERS, parameters)

        return getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_WISH, TRIGGER_WAFERMAP_UPLOAD_G85, bindingMap)
    }
}

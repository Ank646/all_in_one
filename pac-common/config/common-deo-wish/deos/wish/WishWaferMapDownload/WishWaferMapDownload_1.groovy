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

package wish.WishWaferMapDownload

import de.znt.pac.TiConfig
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.deo.error.DeoExecutionException
import de.znt.services.wish.WishService
import de.znt.services.wish.operation.GetWaferMapRequest
import de.znt.services.wish.operation.GetWaferMapResponse
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

import static de.znt.services.wish.WishConstant.*

@CompileStatic
@Deo(description = '''
This DEO makes an API call to the external WISH service to retrieve wafer map.<br/><br/>
It sends a <b>GetWaferMapRequest</b> with parameters such as map ID, ID type, film frame rotation, origin location, flat notch location, bin code equipment, null bin code, tool type, tool ID, process type, and praxis. 
Configuration values are used as defaults if the parameters are not provided. 
The response is processed to extract various details, including map ID, ID type, film frame rotation, flat notch location, origin location, reference points, strip XY coordinates, die counts, bin codes, and bin list. 
These values are then stored in a result map for further use. 
If the response indicates failure, an error is logged and an exception is thrown.
''')
class WishWaferMapDownload_1
{

    @DeoBinding(id = "Logger")
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "WishService")
    WishService wishService

    @DeoBinding(id = "Parameters")
    Map parameters

    @DeoExecute(result = "Result")
    public Map execute()
    {
        String mapId = parameters.get(MAP_ID)
        String idType = parameters.get(ID_TYPE)
        Integer ffRot = parameters.get(FILM_FRAME_ROT) as Integer
        Integer orLoc = parameters.get(ORIGIN_LOC) as Integer
        Integer fnLoc = parameters.get(FLAT_NOTCH_LOC) as Integer
        //        Integer defRot = parameters.get(DEF_ROT) as Integer
        //        int setRot = parameters.get(SET_ROT) as int
        String bcequ = parameters.get(BIN_CODE_EQUUIPMENT)
        //        String bcequType = parameters.get(BIN_CODE_EQUUIPMENT_TYPE)
        String nullBC = parameters.get(NULL_BIN_CODE)
        //        String nullBCType = parameters.get(NULL_BIN_CODE_TYPE)
        //        String mapFormat = parameters.get(MAP_FORMAT)
        String toolType = parameters.get(TOOL_TYPE)
        String toolID = parameters.get(TOOL_ID)
        String processType = parameters.get(PROCESS_TYPE)
        Integer praxis = parameters.get(PRAXIS) as Integer
        //        String xyDies = parameters.get(XY_DIES)
        //        String negCol = parameters.get(NEGATIVE_COL)
        //        String negRow = parameters.get(NEGATIVE_ROW)
        //        String strpSetup = parameters.get(STRP_SETUP)

        GetWaferMapRequest request = new GetWaferMapRequest(mapId)

        request.setIdType(idType)

        /*
            Use ffRot, orLoc, fnLoc if they are provided
            else use defRot
         */
        if (ffRot != null && orLoc != null && fnLoc != null)
        {
            request.setFfRot(ffRot)
            request.setOrLoc(orLoc)
            request.setFnLoc(fnLoc)
        }
        else
        {
            request.setDefRot(TiConfig.getWishWaferMapFinalRotation())
        }

        String stringValue = validateStringValue(bcequ, TiConfig.getWishWaferMapBinCodeEquipment())
        if (stringValue != null && !stringValue.isEmpty())
        {
            request.setBcequ(stringValue)
        }

        request.setBcequType(TiConfig.getWishWaferMapBinCodeEquipmentType())

        stringValue = validateStringValue(nullBC, TiConfig.getWishWaferMapNullBinCode())
        if (stringValue != null)
        {
            request.setNullBC(stringValue)
        }

        request.setNullBCType(TiConfig.getWishWaferMapNullBinCodeType())
        request.setMapFormat(TiConfig.getWishWaferMapMapFormat())
        request.setToolType(toolType)
        request.setToolID(toolID)
        request.setProcessType(processType)

        Integer intValue = validateIntegerValue(praxis, TiConfig.getWishWaferMapPraxis())
        if (intValue != null)
        {
            request.setPraxi(intValue)
        }

        request.setXyDies(TiConfig.getWishWaferMapXYDies())
        request.setNegCol(TiConfig.getWishWaferMapNegativeCol())
        request.setNegRow(TiConfig.getWishWaferMapNegativeRow())
        request.setStrpSetup(TiConfig.getWishWaferMapStrpSetup())

        GetWaferMapResponse response = wishService.getWaferMapRequest(request)

        if (!response.isSuccessful())
        {
            String errorDescription = response.getErrorMessage()
            logger.error(errorDescription)
            throw new DeoExecutionException(errorDescription)
        }

        HashMap<String, Object> result = new HashMap<String, Object>()
        result.put(MAP_ID, response.getMapId())
        result.put(ID_TYPE, response.getIdType())
        result.put(FILM_FRAME_ROT, response.getFfRot())
        result.put(FLAT_NOTCH_LOC, response.getFnLoc())
        result.put(ORIGIN_LOC, response.getOrLoc())
        result.put(DUTMS, response.getDutms())
        result.put(REFERENCE_POINT_XY, response.getRefpXY())
        result.put(REFERENCE_POINT_SELECT, response.getRpSel())
        result.put(STRP_XY, response.getStrpXY())
        result.put(X_DIES, response.getxDies())
        result.put(Y_DIES, response.getyDies())
        result.put(ROW_COUNT, response.getRowCnt())
        result.put(COL_COUNT, response.getColCnt())
        result.put(PRD_COUNT, response.getPrdCnt())
        result.put(BIN_CODE_EQUUIPMENT, response.getBcequ())
        result.put(NULL_BIN_CODE, response.getNullBC())
        result.put(BIN_LIST, response.getBinList())

        return result
    }

    // Will prioritize  configValue if available
    private String validateStringValue(String eqpValue, String configValue)
    {
        if (configValue != null && !configValue.isEmpty())
        {
            return configValue
        }
        return eqpValue
    }

    // Will prioritize  configValue if available
    private Integer validateIntegerValue(Integer eqpValue, Integer configValue)
    {
        if (configValue != null)
        {
            return configValue
        }
        return eqpValue
    }
}
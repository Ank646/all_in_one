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

package wish.WishWaferMapUpload

import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.deo.error.DeoExecutionException
import de.znt.services.wish.WishService
import de.znt.services.wish.operation.UploadWaferMapRequest
import de.znt.services.wish.operation.UploadWaferMapResponse
import de.znt.services.wish.operation.schema.ReferencePointXY
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

import static de.znt.services.wish.WishConstant.*

@CompileStatic
@Deo(description = '''
This DEO makes an API call to the external WISH service to upload wafer map.<br/><br/>
It sends an <b>UploadWaferMapRequest</b> with parameters such as map ID, ID type, tool ID, tool type, process type, origin location, film frame rotation, flat notch location, row count, column count, reference points, null bin, bin list, product count, and bin type. 
The request content is generated, and the response is processed to extract details, including map ID, ID type, tool ID, tool type, process type, film frame rotation, origin location, flat notch location, reference points, row count, column count, product count, null bin, bin type, and bin list. 
These values are then stored in a result map for further use. 
If the response indicates failure, an error is logged and an exception is thrown.
''')
class WishWaferMapUpload_1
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
        String toolId = parameters.get(TOOL_ID)
        String toolType = parameters.get(TOOL_TYPE)
        String processType = parameters.get(PROCESS_TYPE)

        Integer orLoc = parameters.get(ORIGIN_LOC) as Integer
        Integer ffRot = parameters.get(FILM_FRAME_ROT) as Integer
        Integer fnLoc = parameters.get(FLAT_NOTCH_LOC) as Integer
        Integer rowCnt = parameters.get(ROW_COUNT) as Integer
        Integer colCnt = parameters.get(COL_COUNT) as Integer
        List<ReferencePointXY> refpXY = parameters.get(REFERENCE_POINT_XY) as List<ReferencePointXY>

        String nullBin = parameters.get(NULL_BIN)

        String binList = parameters.get(BIN_LIST)
        Integer prdCt = parameters.get(PRD_COUNT) as Integer
        String binType = parameters.get(BIN_TYPE)

        UploadWaferMapRequest request = new UploadWaferMapRequest(mapId)
        request.setIdType(idType)
        request.setToolId(toolId)
        request.setToolType(toolType)
        request.setProcessType(processType)
        request.setOrLoc(orLoc)
        request.setFfRot(ffRot)
        request.setFnLoc(fnLoc)
        request.setRowCnt(rowCnt)
        request.setColCnt(colCnt)
        request.setRefpXY(refpXY)
        request.setNullBin(nullBin)
        request.setBinList(binList)
        request.setPrdCnt(prdCt)
        request.setBinType(binType)
        request.generateContent() //must
        UploadWaferMapResponse response = wishService.uploadWaferMapRequest(request)

        if (!response.isSuccessful())
        {
            String errorDescription = response.getErrorMessage()
            logger.error(errorDescription)
            throw new DeoExecutionException(errorDescription)
        }

        HashMap<String, Object> result = new HashMap<String, Object>()
        result.put(MAP_ID, response.getMapId())
        result.put(ID_TYPE, response.getIdType())
        result.put(TOOL_ID, response.getToolId())
        result.put(TOOL_TYPE, response.getToolType())
        result.put(PROCESS_TYPE, response.getProcessType())
        result.put(FILM_FRAME_ROT, response.getFfRot())
        result.put(ORIGIN_LOC, response.getOrLoc())
        result.put(FLAT_NOTCH_LOC, response.getFnLoc())
        result.put(REFERENCE_POINT_XY, response.getRefpXY())
        result.put(ROW_COUNT, response.getRowCnt())
        result.put(COL_COUNT, response.getColCnt())
        result.put(PRD_COUNT, response.getPrdCnt())
        result.put(NULL_BIN, response.getNullBin())
        result.put(BIN_TYPE, response.getBinType())
        result.put(BIN_LIST, response.getBinList())

        return result
    }
}
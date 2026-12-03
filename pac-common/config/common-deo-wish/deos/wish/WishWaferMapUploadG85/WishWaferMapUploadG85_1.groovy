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

package wish.WishWaferMapUploadG85

import de.znt.pac.TiConfig
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.deo.error.DeoExecutionException
import de.znt.services.wish.WishService
import de.znt.services.wish.operation.UploadG85WaferMapRequest
import de.znt.services.wish.operation.UploadG85WaferMapResponse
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
class WishWaferMapUploadG85_1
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
        String waferId = parameters.get(WAFER_ID)
        String g85Map = parameters.get(G85_MAP)

        UploadG85WaferMapRequest request = new UploadG85WaferMapRequest(waferId)
        request.setG85Map(g85Map)
        if (TiConfig.getWishHeaderClientId() != "")
        {
            request.setHeaderClientId(TiConfig.getWishHeaderClientId())
        }

        UploadG85WaferMapResponse response = wishService.uploadG85WaferMapRequest(request)

        if (!response.isSuccessful())
        {
            String errorDescription = response.getErrorMessage()
            logger.error(errorDescription)
            throw new DeoExecutionException(errorDescription)
        }

        HashMap<String, Object> result = new HashMap<String, Object>()
        result.put(MESSAGE, response.getMessage())

        return result
    }
}
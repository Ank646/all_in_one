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

package wish.WishWaferMapDownloadG85

import de.znt.pac.TiConfig
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.deo.error.DeoExecutionException
import de.znt.services.wish.WishService
import de.znt.services.wish.operation.GetG85WaferMapRequest
import de.znt.services.wish.operation.GetG85WaferMapResponse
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
class WishWaferMapDownloadG85_1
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

        GetG85WaferMapRequest request = new GetG85WaferMapRequest(waferId)
        if (TiConfig.getWishHeaderClientId() != "")
        {
            request.setHeaderClientId(TiConfig.getWishHeaderClientId())
        }

        GetG85WaferMapResponse response = wishService.getG85WaferMapRequest(request)

        if (!response.isSuccessful())
        {
            String errorDescription = response.getErrorMessage()
            logger.error(errorDescription)
            throw new DeoExecutionException(errorDescription)
        }

        HashMap<String, Object> result = new HashMap<String, Object>()
        result.put(G85_MAP, response.getMap())

        return result
    }
}
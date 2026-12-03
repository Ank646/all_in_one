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

package opcenter.OpcenterSetLotComment

import de.znt.camstar.custom.service.TiLotAddCommentsRequest
import de.znt.pac.DeoConstant
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.services.camstar.CCamstarService
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

import java.text.SimpleDateFormat

@CompileStatic
@Deo(description = '''
This DEO makes an API call to the external Opcenter service to add a comment to a lot.<br/><br/>
It constructs a <b>TiLotAddCommentsRequest</b> and sends the request to Opcenter. 
The comment text is constructed with the recipe name, equipment ID, and the formatted date and time, indicating when the recipe was loaded to the equipment.
''')
class OpcenterSetLotComment_1
{

    @DeoBinding(id = "Logger")
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "CamstarService")
    CCamstarService camstarService

    @DeoBinding(id = "Parameters")
    Map<String, Object> parameters

    @DeoExecute
    public void execute()
    {
        def dateTime = new SimpleDateFormat("YYYY-MM-dd HH:mm:ss").format(new Date())

        def recipeName = parameters.get(DeoConstant.PARAM_RECIPE_NAME) as String
        def equipmentId = parameters.get(DeoConstant.PARAM_EQUIPMENT_ID) as String
        def containerId = parameters.get(DeoConstant.PARAM_CONTAINER_ID) as String
        def state = parameters.get("State") as String

        def comment = "'$recipeName' with State '$state' loaded to '$equipmentId' at '$dateTime'." as String

        def request = new TiLotAddCommentsRequest(comment, containerId)
        def response = camstarService.sendLotAddComments(request)
    }
}
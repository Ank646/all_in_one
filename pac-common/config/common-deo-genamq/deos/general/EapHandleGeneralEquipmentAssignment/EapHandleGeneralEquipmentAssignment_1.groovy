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

package general.EapHandleGeneralEquipmentAssignment

import de.znt.discretemfg.domainobject.resource.Equipment
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.domainobject.DomainObjects
import de.znt.pac.domainobject.wrapper.TiEquipmentWrapper
import de.znt.pac.json.TiJsonUtils
import de.znt.services.jms.message.JmsMessage
import de.znt.services.jms.message.JmsTextMessage
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory
import org.json.JSONObject

import static de.znt.pac.domainobject.wrapper.TiEquipmentWrapper.EQUIPMENT_ASSIGNMENT_DATETIME
import static de.znt.pac.domainobject.wrapper.TiEquipmentWrapper.OPERATOR_ID
import static de.znt.pac.json.TiJsonConstant.RESULT_FAIL
import static de.znt.pac.json.TiJsonConstant.RESULT_OK

@CompileStatic
@Deo(description = '''
This DEO processes an incoming JMS message and updates the equipment's operator ID and assignment datetime.<br/><br/>
It performs the following steps:
<ul>
    <li>Parses the JMS message to extract the operator ID and assignment datetime.</li>
    <li>Stores the operator ID and datetime in the equipment domain object.</li>
    <li>Generates a JSON response indicating the result of the operation.</li>
    <li>Returns the response as a `JmsTextMessage`.</li>
</ul>
If any exception occurs during processing, the DEO sets the result to fail, captures the error code, and includes the error message in the JSON response.
''')
class EapHandleGeneralEquipmentAssignment_1
{

    @DeoBinding(id = "Logger")
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "JmsMessage")
    JmsMessage jmsMessage

    @DeoBinding(id = "Equipment")
    Equipment equipment

    @DeoExecute(result = "JmsMessage")
    public JmsMessage execute()
    {
        String result = RESULT_OK
        String errorCode = ""
        String errorMessage = ""
        try
        {
            JmsTextMessage msg = (JmsTextMessage) jmsMessage
            JSONObject jsonNode = new JSONObject(msg.getText())
            String operatorId = jsonNode.get(OPERATOR_ID)
            Long datetime = jsonNode.get(EQUIPMENT_ASSIGNMENT_DATETIME) as Long

            // Store OperatorId, datetime
            TiEquipmentWrapper tiEquipmentWrapper = new TiEquipmentWrapper(equipment)
            DomainObjects.access {
                tiEquipmentWrapper.setOperatorId(operatorId)
                tiEquipmentWrapper.setEquipmentAssignmentDatetimeLong(datetime)
            }
        }
        catch (Exception e)
        {
            result = RESULT_FAIL
            errorCode = "-1"
            errorMessage = e.getMessage()
        }
        JSONObject jsonResponse = TiJsonUtils.generateJSONResponse(result, errorCode, errorMessage)

        JmsTextMessage responseMsg = new JmsTextMessage(jsonResponse.toString(4))

        return responseMsg
    }
}
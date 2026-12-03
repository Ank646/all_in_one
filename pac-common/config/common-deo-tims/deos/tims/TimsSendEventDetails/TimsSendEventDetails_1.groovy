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

package tims.TimsSendEventDetails

import de.znt.ZTypes.ZList
import de.znt.ZTypes.ZType
import de.znt.discretemfg.domainobject.resource.Equipment
import de.znt.pac.TiConfig
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.domainobject.event.EquipmentEvent
import de.znt.pac.domainobject.event.EquipmentReport
import de.znt.pac.domainobject.filter.FilterAllDomainObjects
import de.znt.pac.domainobject.filter.FilterDomainObject
import de.znt.services.kafka.operation.ProduceMessageRequest
import de.znt.services.tims.TimsSendEventRequest
import de.znt.services.tims.TimsService
import de.znt.zutil.container.PropertyContainerImpl
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
This DEO makes an API call to the external TIMS service to send an event details.<br/><br/>
It constructs a <b>TimsSendEventRequest</b> and fills the request content with equipment event reports. 
The constructed request is sent to the TIMS service topic via Kafka.
''')
class TimsSendEventDetails_1
{

    @DeoBinding(id = "Logger")
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "Equipment")
    Equipment equipment

    @DeoBinding(id = "EquipmentEvent")
    EquipmentEvent equipmentEvent

    @DeoBinding(id = "TimsService")
    TimsService timsService

    @DeoExecute
    public void execute()
    {
        def request = new TimsSendEventRequest("", "", 0)
        fillRequestContent(request)
        def pacService = TiConfig.getPacService()
        request.addContent("EqpId", pacService)
        def timsTopic = TiConfig.getTimsServiceTopic()
        def response = timsService.sendEvent(timsTopic, request)

        if (response.isSuccess())
        {
            //do nothing
        }
    }

    private void fillRequestContent(ProduceMessageRequest request)
    {
        def reports = equipmentEvent.getEquipmentReports(new FilterAllDomainObjects() as FilterDomainObject<EquipmentReport>)
        for (final def rpt in reports)
        {
            HashMap<String, Object> jsonContent = new HashMap<>()
            def zListModel = ((PropertyContainerImpl) rpt.getPropertyContainer()).getListModel()
            for (int i = 0; i < zListModel.getElementCount(); i++)
            {
                def zModel = zListModel.getElementAt(i)
                def key = zModel.getZIdentifier().getZID()
                if (zModel instanceof ZList)
                {
                    fillRequestContent(key, (ZList) zModel, jsonContent)
                }
                else
                {
                    def value = rpt.getPropertyContainer().getValueAsString(key, "")
                    jsonContent.put(key, value)
                }
            }

            request.addContent(rpt.getName(), jsonContent)
        }
    }

    private void fillRequestContent(String key, ZList zModel, HashMap<String, Object> jsonContent)
    {
        for (int i = 0; i < zModel.getElementCount(); i++)
        {
            def model = zModel.getElementAt(i)
            def k = ""
            if (model.getZIdentifier() != null)
            {
                k = model.getZIdentifier().getZID()
            }
            else
            {
                k = (i + 1) + ""
            }
            if (model instanceof ZList)
            {
                fillRequestContent(key + "." + k, model, jsonContent)
            }
            else
            {
                def value = ZType.getValueAsString(model)
                jsonContent.put(key + "." + k, value)
            }
        }
    }
}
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

package opcenter.EapHandleOpcenterEqpStateChanged

import de.znt.discretemfg.domainobject.resource.Equipment
import de.znt.pac.OpcenterConstant
import de.znt.pac.TiCommonI18n
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.deo.error.DeoExecutionException
import de.znt.pac.domainobject.wrapper.TiEquipmentResourceWrapper
import de.znt.pac.domainobject.wrapper.TiEquipmentWrapper
import de.znt.pac.resources.i18n.PacAllI18n
import de.znt.services.camstar.CamstarInboundRequests
import de.znt.services.camstar.inbound.CamstarInboundRequest
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
This DEO processes an inbound Opcenter XML message and updates equipment status and availability.<br/><br/>
''')
class EapHandleOpcenterEqpStateChanged_1
{

    public static final String STATUS_CODE          = "StatusCode"
    public static final String AVAILABILITY         = "Availability"
    public static final String RESOURCE_NAME        = "ResourceName"
    public static final String PARENT_RESOURCE_NAME = "ParentResourceName"
    public static final String EQUIPMENT_TYPE       = "EquipmentType"

    @DeoBinding(id = "Logger")
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "Equipment")
    private Equipment equipment

    @DeoExecute(input = ["InputXmlDocument"])
    public void execute(String message)
    {
        def request = new CamstarInboundRequest(message)
        def statusCode = CamstarInboundRequests.getStringParameter(request, STATUS_CODE, true)
        def availability = CamstarInboundRequests.getStringParameter(request, AVAILABILITY, true)
        def resourceName = CamstarInboundRequests.getStringParameter(request, RESOURCE_NAME, true)

        Boolean avail = false
        if (availability.equalsIgnoreCase("TRUE") || availability.equals("1"))
        {
            avail = true
        }
        if (resourceName.equals(equipment.getSystemId()))
        {
            equipment.setResourceState(statusCode)

            def equipmentWrapper = new TiEquipmentWrapper(equipment)
            equipmentWrapper.setAvailability(avail)
        }
        else
        {
            def parentResourceName = CamstarInboundRequests.getStringParameter(request, PARENT_RESOURCE_NAME, true)
            if (!parentResourceName.equals(equipment.getSystemId()))
            {
                def errorMessage = PacAllI18n.localize(TiCommonI18n.EAPHANDLERESOURCESTATEDETAILS_ERROR_EQUIPMENTSUBRESOURCENOTFOUND, resourceName, parentResourceName)
                throw new DeoExecutionException(errorMessage)
            }
            def equipmentType = CamstarInboundRequests.getStringParameter(request, EQUIPMENT_TYPE, true)
            if (equipmentType.equals(OpcenterConstant.MES_RESOURCE_EQUIPMENT_TYPE_LOAD_PORT))
            {
                equipment.getPortResources().each {
                    def resourceWrapper = new TiEquipmentResourceWrapper(it)
                    def systemId = resourceWrapper.getSystemId()
                    if (systemId.equals(resourceName))
                    {
                        it.setResourceState(statusCode)
                        resourceWrapper.setAvailability(avail)
                    }
                }
            }
            else if (equipmentType.equals(OpcenterConstant.MES_RESOURCE_EQUIPMENT_TYPE_CHAMBER))
            {
                def chamber = equipment.getSubResource(resourceName).get()
                chamber.setResourceState(statusCode)
                def resourceWrapper = new TiEquipmentResourceWrapper(chamber)
                resourceWrapper.setAvailability(avail)
            }
        }

    }
}
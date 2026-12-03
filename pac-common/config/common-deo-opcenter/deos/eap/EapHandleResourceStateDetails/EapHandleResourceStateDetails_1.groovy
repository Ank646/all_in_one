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

package eap.EapHandleResourceStateDetails

import de.znt.discretemfg.domainobject.resource.Equipment
import de.znt.discretemfg.domainobject.resource.EquipmentPortResource
import de.znt.discretemfg.domainobject.resource.EquipmentSubResource
import de.znt.pac.DeoConstant
import de.znt.pac.OpcenterConstant
import de.znt.pac.TiCommonI18n
import de.znt.pac.TiConfig
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.deo.annotations.DeoTriggerReference
import de.znt.pac.deo.error.DeoExecutionException
import de.znt.pac.domainobject.wrapper.TiEquipmentResourceWrapper
import de.znt.pac.domainobject.wrapper.TiEquipmentWrapper
import de.znt.pac.machine.PortResource
import de.znt.pac.machine.ProcessResource
import de.znt.pac.resources.i18n.PacAllI18n
import de.znt.services.kafka.KafkaService
import de.znt.ti.scenario.TiOutbound
import de.znt.ti.scenario.TiOutbound_OPCENTER
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
This DEO retrieves and updates the resource state details of equipment by making an API call to the external Opcenter service.<br/>
It constructs a ResourceStateDetails query and sends it to Opcenter using the equipment's system ID as a parameter. The response is processed to update the resource states of load ports and chambers.
If the equipment has no existing port or sub-resources, they are initialized and added to the machine. The DEO updates the resource state of each retrieved resource. If a resource is not found, a DeoExecutionException is thrown with an appropriate error message.
Finally, the DEO validates whether the retrieved resource counts match the expected load port and chamber counts. If there is a mismatch, an error is logged and a DeoExecutionException is thrown.
''',
    delegates = [
        @DeoTriggerReference(id = TiOutbound_OPCENTER.TRIGGER_USER_QUERY, category = TiOutbound.CATEGORY_OPCENTER, provider = TiOutbound.PROVIDER)
    ])
class EapHandleResourceStateDetails_1
{

    @DeoBinding
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding
    TiOutbound_OPCENTER tiOutbound

    @DeoBinding
    Equipment equipment

    @DeoBinding
    KafkaService kafkaService

    @DeoExecute
    public void execute()
    {
        def parameters = new HashMap()
        parameters.put(DeoConstant.PARAM_USER_QUERY_NAME, "TI_ResourceStateDetails")

        def params = new HashMap<String, Object>()
        def equipmentId = equipment.getSystemId()
        params.put("Resource", equipmentId)
        parameters.put(DeoConstant.PARAM_QUERY_PARAMETERS, params)

        def result = tiOutbound.handleUserQuery(parameters)

        if (result.size() < 1)
        {
            logger.info("No resource state details")
            return
        }

        def loadPortCount = 0
        def chamberCount = 0

        def portResourcesExist = false
        def portResources = equipment.getPortResources()
        if (portResources.size() > 0)
        {
            portResourcesExist = true
        }

        def subResourcesExist = false
        def subResources = equipment.getSubResources()
        if (subResources.size() > 0)
        {
            subResourcesExist = true
        }

        result.each {row ->
            def resultSet = row.getValue() as Map
            def resourceName = resultSet.get("RESOURCENAME") as String
            if (equipmentId.equals(resourceName))
            {
                return
            }

            def equipmentType = resultSet.get("EQUIPMENTTYPE") as String
            def logicalId = resultSet.get("SUBEQUIPMENTLOGICALID") as String
            def resourceState = resultSet.get("RESOURCESTATUSCODENAME") as String
            def isAvailable = resultSet.get("AVAILABILITY") as String

            if (equipmentType.equalsIgnoreCase(OpcenterConstant.MES_RESOURCE_EQUIPMENT_TYPE_LOAD_PORT))
            {
                def domainObjectName = "PORT_" + logicalId
                if (!portResourcesExist)
                {
                    def machine = new TiEquipmentWrapper(equipment).getMachine()
                    PortResource res = new PortResource(domainObjectName, machine, Integer.parseInt(logicalId), resourceName);
                    machine.addResource(res)
                }
                def optPort = equipment.getPort(domainObjectName)
                if (optPort.isPresent())
                {
                    EquipmentPortResource portResource = optPort.get()
                    portResource.setResourceState(resourceState)
                    portResource.getPropertyContainer().setString("LogicalId", logicalId)
                    def resourceWrapper = new TiEquipmentResourceWrapper(portResource)
                    resourceWrapper.setSystemId(resourceName)
                    def avail = isAvailable.equalsIgnoreCase("true") || isAvailable.equals("1")
                    resourceWrapper.setAvailability(avail)
                }
                else
                {
                    def errorMessage = PacAllI18n.localize(TiCommonI18n.EAPHANDLERESOURCESTATEDETAILS_ERROR_EQUIPMENTPORTRESOURCENOTFOUND, resourceName)
                    throw new DeoExecutionException(errorMessage)
                }
                loadPortCount++
            }
            else if (equipmentType.equalsIgnoreCase(OpcenterConstant.MES_RESOURCE_EQUIPMENT_TYPE_CHAMBER))
            {
                if (!subResourcesExist)
                {
                    def machine = new TiEquipmentWrapper(equipment).getMachine()
                    ProcessResource res = new ProcessResource(resourceName, machine);
                    machine.addResource(res)
                }
                def optSubResource = equipment.getSubResource(resourceName)
                if (optSubResource.isPresent())
                {
                    EquipmentSubResource subResource = optSubResource.get()
                    subResource.setResourceState(resourceState)
                    subResource.getPropertyContainer().setString("LogicalId", logicalId)
                    def resourceWrapper = new TiEquipmentResourceWrapper(subResource)
                    resourceWrapper.setSystemId(resourceName)
                    def avail = isAvailable.equalsIgnoreCase("true") || isAvailable.equals("1")
                    new TiEquipmentResourceWrapper(subResource).setAvailability(avail)
                }
                else
                {
                    def errorMessage = PacAllI18n.localize(TiCommonI18n.EAPHANDLERESOURCESTATEDETAILS_ERROR_EQUIPMENTSUBRESOURCENOTFOUND, resourceName)
                    throw new DeoExecutionException(errorMessage)
                }
                chamberCount++

                try
                {
                    if (!kafkaService.isConnected())
                    {
                        throw new DeoExecutionException("KafkaService not connected!")
                    }
                    if (!kafkaService.topicExists(TiConfig.getTimsServiceTopic() + resourceName))
                    {
                        kafkaService.createTopic(TiConfig.getTimsServiceTopic() + resourceName)
                    }
                }
                catch (Exception e)
                {
                    def errorMessage = "Unable to create Kafka topic for $resourceName"
                    if (TiConfig.stopEquipmentResourceCreationWhenKafkaError())
                    {
                        throw new DeoExecutionException(errorMessage)
                    }
                    else
                    {
                        logger.warn(errorMessage)
                    }
                }
            }
        }

        if (portResourcesExist && !portResources.size().equals(loadPortCount))
        {
            def errorMessage = PacAllI18n.localize(TiCommonI18n.EAPHANDLERESOURCESTATEDETAILS_ERROR_EQUIPMENTPORTRESOURCENOTTALLY)
            throw new DeoExecutionException(errorMessage)
        }

        if (subResourcesExist && !subResources.size().equals(chamberCount))
        {
            def errorMessage = PacAllI18n.localize(TiCommonI18n.EAPHANDLERESOURCESTATEDETAILS_ERROR_EQUIPMENTSUBRESOURCENOTTALLY)
            throw new DeoExecutionException(errorMessage)
        }
    }
}
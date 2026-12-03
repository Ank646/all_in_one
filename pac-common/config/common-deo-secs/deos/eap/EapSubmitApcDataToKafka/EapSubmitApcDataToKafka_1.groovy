package eap.EapSubmitApcDataToKafka

import de.znt.discretemfg.domainobject.job.TiProcessJobManager
import de.znt.discretemfg.domainobject.material.TiContainerState
import de.znt.discretemfg.domainobject.resource.Equipment
import de.znt.pac.DeoConstant
import de.znt.pac.TiConfig
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.domainobject.wrapper.TiEquipmentWrapper
import de.znt.pac.util.TiUtils
import de.znt.services.kafka.KafkaService
import de.znt.services.kafka.operation.ProduceMessageRequest
import de.znt.ti.scenario.TiOutbound_EQUIPMENT
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description='''
Describe your DEO here.<br/>
<b>You can use HTML tags.</b>
''')
class EapSubmitApcDataToKafka_1 {

    @DeoBinding
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding
    TiOutbound_EQUIPMENT tiOutboundEquipment

    @DeoBinding
    Equipment equipment

    @DeoBinding
    TiProcessJobManager tiProcessJobManager

    @DeoBinding
    Integer specificTraceReportId

    @DeoBinding
    KafkaService kafkaService

    @DeoExecute
    public void execute()
    {
        def request = new ProduceMessageRequest()
        request.addContent("msgType", "TrackOut")

        def valueMap = new LinkedHashMap<String, Object>()
        def equipmentWrapper = new TiEquipmentWrapper(equipment)
        def containerId = equipmentWrapper.getCurrentContainerId()
        if (containerId != null && containerId.length() > 0)
        {
            def container = tiProcessJobManager.getContainerByContainerId(containerId)
            if (container.isPresent())
            {
                def tiContainer = container.get()
                if (tiContainer.isState(TiContainerState.PROCESSING))
                {
                    valueMap.put("lotId", tiContainer.getId())
                    valueMap.put("pn", tiContainer.getProduct())
                    valueMap.put("equipment", equipment.getSystemId())
                    valueMap.put("recipe", tiContainer.getRecipe())

                    def traceReportVids = TiUtils.getTraceReportVids(equipment.getId())
                    traceReportVids.entrySet().forEach {it ->
                        if (it.getKey().equals(specificTraceReportId))
                        {
                            def vids = it.getValue()
                            def valueList = queryVariableValue(vids)

                            int count = 0
                            vids.each {vid ->
                                def value = valueList.get(count)

                                valueMap.put(vid, value)
                                count++
                            }

                            request.addContent("data", valueMap)
                            def topic = TiConfig.getApcKafkaTopic()
                            kafkaService.produce(topic, request)
                        }
                    }
                }
            }
        }
    }

    private List queryVariableValue(String[] vids)
    {
        def parameters = new HashMap()
        parameters.put(DeoConstant.PARAM_VARIABLE_NAME_LIST, Arrays.asList(vids))

        def result = tiOutboundEquipment.handleS1F3QueryVariableValue(equipment.getId(), parameters)
        def valueList = result.get(DeoConstant.PARAM_VALUE_LIST) as ArrayList

        return valueList
    }

    def getValueType(def value)
    {
        if (value instanceof Long)
        {
            return "long"
        }
        else if (value instanceof Short)
        {
            return "short"
        }
        else if (value instanceof Integer)
        {
            return "integer"
        }
        else if (value instanceof Character)
        {
            return "char"
        }
        else if (value instanceof Float)
        {
            return "float"
        }
        else if (value instanceof Double)
        {
            return "double"
        }
        else if (value instanceof Byte)
        {
            return "byte"
        }
        else if (value instanceof String)
        {
            return "string"
        }
        else if (value instanceof Boolean)
        {
            return "boolean"
        }
        else
        {
            return "unknown"
        }
    }
}
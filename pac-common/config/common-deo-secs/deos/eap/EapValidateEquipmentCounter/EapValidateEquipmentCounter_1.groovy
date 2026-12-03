package eap.EapValidateEquipmentCounter

import de.znt.discretemfg.domainobject.job.TiProcessJob
import org.apache.commons.logging.*
import groovy.transform.CompileStatic
import de.znt.pac.deo.annotations.*
import de.znt.pac.DeoConstant
import de.znt.pac.TiConfig
import de.znt.discretemfg.domainobject.resource.Equipment
import de.znt.ti.scenario.TiOutbound_EQUIPMENT

@CompileStatic
@Deo(description='''
Validate the equipment counter and throw the error.<br/>
<b></b>
''')
class EapValidateEquipmentCounter_1 {

    @DeoBinding
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding
    Equipment equipment

    @DeoBinding
    TiProcessJob tiProcessJob

    @DeoBinding
    TiOutbound_EQUIPMENT tiOutboundEQUIPMENT

    @DeoExecute
    public void execute()
    {
        def validateCounter = false
        for (tiContainer in tiProcessJob.getContainers())
        {
            if (tiContainer.getPropertyContainer().getString("AllowMaterialLoading", "false").equalsIgnoreCase("true"))
            {
                validateCounter = true
                break
            }
        }

        def vidLimitMap = TiConfig.getVidLimit()
        if (validateCounter && vidLimitMap.size() > 0)
        {
            def serviceName = equipment.getId()
            def parameters = new LinkedHashMap()
            def variableNameList = new ArrayList(vidLimitMap.keySet())

            parameters.put(DeoConstant.PARAM_VARIABLE_NAME_LIST, variableNameList)
            def result = tiOutboundEQUIPMENT.handleS1F3QueryVariableValue(serviceName, parameters)
            List<String> valueList = result.get(DeoConstant.PARAM_VALUE_LIST) as ArrayList

            // Validate equipment values against thresholds
            variableNameList.eachWithIndex {Object variableName, int i ->
                {
                    try
                    {
                        def equipmentValue = Long.parseLong(valueList.get(i) as String)
                        def thresholdLimit = Long.parseLong(vidLimitMap.get(variableName) as String)

                        logger.info("Validating $variableName - Equipment Value: $equipmentValue, Threshold Limit: $thresholdLimit")

                        if (equipmentValue >= thresholdLimit)
                        {
                            String errorMessage = "Equipment counter validation failed for variable: $variableName. Value: $equipmentValue exceeds threshold limit: $thresholdLimit"
                            logger.error(errorMessage)
                            throw new RuntimeException(errorMessage)
                        }
                    }
                    catch (NumberFormatException e)
                    {
                        String errorMessage = "Invalid equipment value for variable: $variableName. Expected numeric value but got: ${valueList.get(i)}"
                        logger.error(errorMessage, e)
                        throw new RuntimeException(errorMessage, e)
                    }
                }
            }

            logger.info("Equipment counter validation completed successfully")
        }
    }
}
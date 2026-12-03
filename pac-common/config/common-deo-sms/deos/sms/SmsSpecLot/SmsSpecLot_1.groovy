package sms.SmsSpecLot

import de.znt.discretemfg.domainobject.material.TIParamNameInfo
import de.znt.discretemfg.domainobject.material.TiContainer
import de.znt.mapping.schema.TiMappingConstant
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.domainobject.message.MessageManager
import de.znt.pac.mapping.MappingManager
import de.znt.services.sms.SmsService
import de.znt.services.sms.SmsConstant
import de.znt.services.sms.operation.GetSpecLotRequest
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
Retrieves spec lot information and kparm values from SMS Factory API.<br/>
<b>Input:</b> Container ID, logpoint, operation, and kof (keep-out flag) parameter.<br/>
<b>Output:</b> Sets kparm arrays in container properties from dynamic attributes and parameter lists.
''')
class SmsSpecLot_1 {

    @DeoBinding
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "SmsService")
    private SmsService smsService

    @DeoBinding(id = "UILogger")
    private MessageManager messageManager

    @DeoBinding(id = "MappingManager")
    MappingManager mappingManager

    @DeoBinding(id = "TiContainer")
    TiContainer container

    @DeoBinding(id = "kof")
    String kof

    @DeoExecute
    public void execute() {
        def schemaComponent = mappingManager.getSchemaComponentByName(TiMappingConstant.SCHEMA_NAME_SPEC_LOT, TiMappingConstant.SCHEMA_COMPONENT_NAME_SPEC_LOT_KPARM)

        def kparms = schemaComponent.getSchemaItems()
        def mapIdToProperty = new HashMap<Object, String>()
        kparms.each {
            def kparmId = it.getName()
            def propertyName = it.getDescription()

            mapIdToProperty.put(kparmId, propertyName)
        }

        def recipeSchemaComponent = mappingManager.getSchemaComponentByName(TiMappingConstant.SCHEMA_NAME_SPEC_LOT, TiMappingConstant.SCHEMA_COMPONENT_NAME_SPEC_LOT_RECIPE)
        def recipeKparms = recipeSchemaComponent.getSchemaItems()
        def recipeKparmMap = new HashMap<Integer, String>()
        def recipeKparmOrder = 0
        recipeKparms.each {
            def kparmId = it.getName()
            recipeKparmOrder++
            recipeKparmMap.put(recipeKparmOrder, kparmId)
        }

        def propertyContainer = container.getPropertyContainer()
        def logpoint = propertyContainer.getString("Logpoint", "")
        def operation = propertyContainer.getString("Operation", "")
        def request = new GetSpecLotRequest(container.getId(), logpoint, operation)
        request.setKof(kof)

        def response = smsService.getSpecLot(request)

        smsService.checkSmsResponse(response)

        HashMap<String, Object> result = new HashMap<String, Object>()
        result.put(SmsConstant.SMS_CODE, response.getSmscode())
        result.put(SmsConstant.SMS_ERROR, response.getSmserr())
        result.put(SmsConstant.REPLY, response.getReply())
        result.put(SmsConstant.COMMAND, response.getCommand())
        result.put(SmsConstant.COMMENT, response.getComment())
        result.put(SmsConstant.SPEC_LOT, response.getSpeclot())
        result.put(SmsConstant.LOT_ID, response.getLot())
//
        // Add all dynamic properties (attr.*, desc.*, parm.*)
        result.putAll(response.getDynamicProperties())
//
        // Add list of kparm keys
        result.put("kparm", response.getKparm())
//
        // Add parameter lists for each kparm (handles dynamic count: parm.K1030.1, parm.K1030.2, etc.)
        for (String key : response.getKparm()) {
            result.put("parms." + key, response.getParameters(key))
        }

        for (String key : result.get("kparm")) {
            String attr = result.get("attr." + key)
            String desc = result.get("desc." + key)
            List<String> parms = result.get("parms." + key) as List<String>
            addToParam(container, key, parms.stream().toArray(String[]::new), key, attr, desc)
            if (mapIdToProperty.containsKey(key))
            {
                addToParam(container, mapIdToProperty.getOrDefault(key, key), parms.stream().toArray(String[]::new), key, attr, desc)
            }
        }

        for (int i = 1; i <= recipeKparmMap.size(); i++)
        {
            def recipeKparm = recipeKparmMap.getOrDefault(i, "")
            if (recipeKparm.length() > 0)
            {
                def opt = container.getParamNameInfoById(recipeKparm)
                if (opt.isPresent())
                {
                    def recipe = opt.get().getParamValueArray()[0]
                    container.getPropertyContainer().setString("Recipe", recipe)
                    break
                }
            }
        }
    }

    private void addToParam(TiContainer tiContainer, String paramKey, String[] paramValue, String kparmId, String attr, String description)
    {
        def paramName = tiContainer.getParamNameInfoById(paramKey)
        if (paramName.isEmpty())
        {
            TIParamNameInfo paramNameInfo = new TIParamNameInfo(paramKey)
            paramNameInfo.setParamName(paramKey)
            paramNameInfo.setParamValue(paramValue)
            paramNameInfo.getPropertyContainer().setString("Kparm", kparmId)
            paramNameInfo.getPropertyContainer().setString("Attr", attr)
            paramNameInfo.getPropertyContainer().setString("Description", description)
            paramNameInfo.getPropertyContainer().setString("Source", "SpecLot")

            tiContainer.addParamNameInfo(paramNameInfo)
        }
    }
}
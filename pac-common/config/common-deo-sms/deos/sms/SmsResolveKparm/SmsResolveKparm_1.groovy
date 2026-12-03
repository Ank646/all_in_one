package sms.SmsResolveKparm

import de.znt.discretemfg.domainobject.material.TIParamNameInfo
import de.znt.discretemfg.domainobject.material.TiContainer
import de.znt.mapping.schema.TiMappingConstant
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.deo.error.DeoExecutionException
import de.znt.pac.mapping.MappingManager
import de.znt.pac.resources.i18n.PacAllI18n
import de.znt.services.sms.SmsService
import de.znt.services.sms.operation.ResolveKparmRequest
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
Resolves kparm values from SMS Factory API using a schema mapping.<br/>
<b>Input:</b> Container ID, item type, and kparm list from ResolveKparm schema.<br/>
<b>Output:</b> Sets resolved parameter values in container properties, with defaults for failed resolutions.
''')
class SmsResolveKparm_1 {
    private static final String SUCCESS_CODE = "0"
    private static final String PARAM_STATUS_GOOD = "Good"

    @DeoBinding
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "SmsService")
    private SmsService smsService

    @DeoBinding(id = "TiContainer")
    TiContainer container

    @DeoBinding(id = "ItemType")
    String itemType

    @DeoBinding(id = "MappingManager")
    MappingManager mappingManager

    @DeoBinding(id = "UILogger")
    private Log uiLogger

    @DeoBinding
    String kparmSet

    @DeoExecute()
    public void execute() {
        def schemaComponent = mappingManager.getSchemaComponentByName(TiMappingConstant.SCHEMA_NAME_RESOLVE_KPARM, kparmSet)
        if (schemaComponent == null) {
            return
        }
        def kparms = schemaComponent.getSchemaItems()
        ArrayList<String> kparmList = new ArrayList<>()
        def mapIdToProperty = new HashMap<Object, String>()
        kparms.each {
            def kparmId = it.getName()
            def propertyName = it.getDescription()
            def datatype = it.getType().value()
            def defaultValue = it.getUnit()

            mapIdToProperty.put(kparmId, propertyName)
            mapIdToProperty.put(kparmId + "_TYPE", datatype)
            mapIdToProperty.put(kparmId + "_DEF", defaultValue)

            kparmList.add(kparmId)
        }

        def request = new ResolveKparmRequest(container.getId(), container.getId(), itemType)
        request.setKparmList(kparmList)

        def response = smsService.resolveKparm(request)
        final String containerId = container.getId()

        if (!response.isSuccessful()) {
            logAndThrowError(response.getErrorMessage(), containerId)
        }

        if (response.hasBadField()) {
            String errorDescription = "Failed to execute SMS " + response.getCommand() + "; Bad Field : " + response.getBad_field() + " , Comment : " + response.getComment()
            logAndThrowError(errorDescription, containerId)
        }

        if (response.hasSmsError() && response.getSmscode() != SUCCESS_CODE) {
            logAndThrowError(response.getSmserr(), containerId)
        }

        def failedKparm = new ArrayList()
        def propertyContainer = container.getPropertyContainer()
        for (String key : response.getKparmKeys()) {
            def propertyName = mapIdToProperty.get(key)
            if (!propertyName.isEmpty()) {
                if (response.getParmerr(key) != PARAM_STATUS_GOOD) {
                    failedKparm.add(propertyName)
                    if (!mapIdToProperty.get(key + "_DEF").isEmpty()) {
//                        propertyContainer.setString(propertyName, mapIdToProperty.get(key + "_DEF"))
                        addToParam(container, key + "_DEF", mapIdToProperty.get(key + "_DEF"))
                    }
                } else {
                    String[] parmValues = response.getParms(key).toArray(new String[0])
//                    propertyContainer.setStringArray(propertyName, parmValues)
                    addToParam(container, propertyName, parmValues, key)
                }
            }
        }

        if (!failedKparm.isEmpty()) {
            uiLogger.error("[${containerId}] Failed to resolve kparm: " + failedKparm.toListString())
        }
    }

    private void addToParam(TiContainer tiContainer, String paramKey, String paramValue)
    {
        def paramName = tiContainer.getParamNameInfoById(paramKey)
        if (paramName.isEmpty())
        {
            TIParamNameInfo paramNameInfo = new TIParamNameInfo(paramKey)
            paramNameInfo.setParamName(paramKey)
            paramNameInfo.setParamValue(paramValue)

            tiContainer.addParamNameInfo(paramNameInfo)
        }
    }

    private void addToParam(TiContainer tiContainer, String paramKey, String[] paramValue, String kparmId)
    {
        def paramName = tiContainer.getParamNameInfoById(paramKey)
        if (paramName.isEmpty())
        {
            TIParamNameInfo paramNameInfo = new TIParamNameInfo(paramKey)
            paramNameInfo.setParamName(paramKey)
            paramNameInfo.setParamValue(paramValue)
            paramNameInfo.getPropertyContainer().setString("Kparm", kparmId)

            tiContainer.addParamNameInfo(paramNameInfo)
        }
    }

    private void logAndThrowError(String errorDescription, String containerId) {
        logger.error(errorDescription)
        throw new DeoExecutionException(PacAllI18n.localize(errorDescription, containerId))
    }
}
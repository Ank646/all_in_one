package sms.SmsTemplate

import de.znt.discretemfg.domainobject.datacollection.DataCollectionItem
import de.znt.discretemfg.domainobject.datacollection.DataCollectionPlan
import de.znt.discretemfg.domainobject.material.MaterialManager
import de.znt.discretemfg.domainobject.material.TiContainer
import de.znt.mapping.schema.TiMappingConstant
import de.znt.pac.TiConfig
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.deo.error.DeoExecutionException
import de.znt.pac.mapping.MappingManager
import de.znt.services.sms.SmsService
import de.znt.services.sms.operation.GetTemplateRequest
import de.znt.services.sms.operation.GetTemplateResponse
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
Retrieves a template from SMS Factory API and builds a Data Collection Plan.<br/>
<b>Input:</b> Template ID and Template Revision from container properties.<br/>
<b>Output:</b> Creates DataCollectionItems from template parameters and assigns the plan to the container.
''')
class SmsTemplate_1 {

    @DeoBinding
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "SmsService")
    private SmsService SmsService

    @DeoBinding(id = "TiContainer")
    TiContainer container

    @DeoBinding(id = "MaterialManager")
    MaterialManager materialManager

    @DeoBinding(id = "TemplateID")
    String templateId

    @DeoBinding(id = "TemplateRevision")
    String templateRev

    @DeoBinding(id = "MappingManager")
    MappingManager mappingManager

    @DeoExecute
    public void execute() {

        def facility = TiConfig.getSmsFacility()
        def sitecode = TiConfig.getSmsSitecode()

        def request = new GetTemplateRequest(container.getId(), templateId)
        request.setFacility(facility)
        request.setSitecode(sitecode)
        request.setTemplateRev(templateRev)

        def response = SmsService.getTemplate(request)

        if (response.hasBadField()) {
            String errorDescription = "Failed to execute SMS " + response.getCommand() + "; Bad Field : " + response.getBad_field() + " , Comment : " + response.getComment()
            logger.error(errorDescription)
            throw new DeoExecutionException(errorDescription)
        }

        if (response.hasSmsError() && response.getSmscode() != "0") {
            String errorDescription = response.getSmserr()
            logger.error(errorDescription)
            throw new DeoExecutionException(errorDescription)
        }

        // Create data collection items from queried template
        buildDataCollectionItems(container.getId(), response)
    }

    private void buildDataCollectionItems(String lotId, GetTemplateResponse response) {
        def parms = response.getParm()
        if (parms == null || parms.isEmpty()) {
            logger.info("No parms to collect for lot: " + lotId)
            return
        }

        def readOnlyItemList = new ArrayList()
        def readOnlySchema = mappingManager.getSchemaComponentByName(TiMappingConstant.SCHEMA_NAME_WIP_DATA, "READ_ONLY")
        if (readOnlySchema != null) {
            def schemaItemList = readOnlySchema.getSchemaItems()
            schemaItemList.each {
                def itemId = it.getName()
                readOnlyItemList.add(itemId)
            }
        }

        def templateId = response.getTemplateId()
        def templateRev = response.getTemplateRev()

        def superCarrierKparms = TiConfig.getSmsSupercarrierKparms()
        def trackOutQtyParms = TiConfig.getSmsTrackOutQtyParms() as List<String>

        def dataCollectionPlanName = "${templateId}.${templateRev}"
        DataCollectionPlan dcp = new DataCollectionPlan(container.getId() + "_" + dataCollectionPlanName)
        for (def parm : parms) {
            def id = parm.getParmid()
            def attr = parm.getAttr()
            def dtype = parm.getDtype()
            def parmDesc = parm.getParmdesc()

            DataCollectionItem dci = new DataCollectionItem(parmDesc)
            def propertyContainer = dci.getPropertyContainer()

            dci.setDataType(dtype)
            dci.getPropertyContainer().setString("Attr", attr)
            dci.getPropertyContainer().setString("ParmId", id)
            parm.getReq() != "0" ? dci.setRequired("true") : dci.setRequired("false")
            dci.getPropertyContainer().setString("RequiredCount", parm.getReq())
            dci.getPropertyContainer().setString("Synonym", parm.getSyn())

            def occurrence = parm.getMax().toInteger()
            dci.getPropertyContainer().setInteger("Occurrence", occurrence)

            dci.getPropertyContainer().setString("SecurityLevel", parm.getSeclev())
            dci.getPropertyContainer().setBoolean("isCalculation", parm.getCal().equalsIgnoreCase("T"))
            dci.getPropertyContainer().setBoolean("isReadOnly", readOnlyItemList.contains(parmDesc))

            switch (dtype) {
                case "A": dci.getPropertyContainer().setString("TranslatedDataType", "asc"); break
                case "I": dci.getPropertyContainer().setString("TranslatedDataType", "int"); break
                case "F": dci.getPropertyContainer().setString("TranslatedDataType", "fl"); break
                case "L": dci.getPropertyContainer().setString("TranslatedDataType", "int"); break
                default: dci.getPropertyContainer().setString("TranslatedDataType", "asc")
            }

            // Mark this as TrackOutQty parm
            if (trackOutQtyParms.contains(id)) {
                propertyContainer.setBoolean("isTrackOutQtyParm", true)
            }

            // Detect if this is a SuperCarrier Kparm for CMS, if yes assign as additional properties
            if (superCarrierKparms.contains(id)) {
                propertyContainer.setBoolean("isSuperCarrierKparm", true)
                def superCarrierLabel = TiConfig.getSmsSupercarrierLabel()
                propertyContainer.setString("superCarrierLabel", superCarrierLabel)
                def numCarriers = TiConfig.getSmsCarrierCount()
                propertyContainer.setInteger("carrierCount", numCarriers)
                def carrierLabel = TiConfig.getSmsCarrierLabel()
                propertyContainer.setString("carrierLabel", carrierLabel)
                for (int i = 1; i <= occurrence; i++) {
                    for (int j = 1; j <= numCarriers; j++) {
                        def carrierValueProperty = "CarrierId" + i + "_" + j
                        propertyContainer.setString(carrierValueProperty, "")
                    }
                }
            }

            dcp.addDataCollectionItem(dci)
        }
        def existingPlan = materialManager.getDataCollectionPlan(container.getId() + "_" + dataCollectionPlanName)
        if (existingPlan.isPresent()) {
            materialManager.removeDataCollectionPlan(existingPlan.get())
        }
        materialManager.addDataCollectionPlan(dcp)
    }
}
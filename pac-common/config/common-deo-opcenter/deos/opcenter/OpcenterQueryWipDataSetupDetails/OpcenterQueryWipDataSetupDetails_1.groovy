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

package opcenter.OpcenterQueryWipDataSetupDetails

import de.znt.camstar.semisuite.service.dto.WIPDataRequest
import de.znt.discretemfg.domainobject.material.MaterialManager
import de.znt.discretemfg.domainobject.material.TiContainer
import de.znt.discretemfg.domainobject.resource.Equipment
import de.znt.pac.TiCommonI18n
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.deo.error.DeoExecutionException
import de.znt.pac.domainobject.wrapper.TiEquipmentWrapper
import de.znt.pac.resources.i18n.PacAllI18n
import de.znt.services.camstar.semisuite.CamstarService
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
This DEO makes an API call to the external Opcenter service to query WIP data setup details for the equipment and container.<br/><br/>
It constructs a <b>WIPDataRequest</b> and sends the request to Opcenter. 
The DEO retrieves the service name by calling <b>resolveServiceName</b> and sets it in the request input data. 
Additional nodes are added to the request data for WIP data setup and details selection. 
If the response is successful, the DEO processes the response data to update the data collection plans. 
It removes existing data collection plans and creates a new one based on the WIP data object ID. 
The details selection items are processed to update the data collection items with WIP data name, value, wafer scribe number, and other relevant properties. 
If any required WIP data is not set, the material setup required flag is set to true.
The WIP data required flag is updated in the equipment wrapper accordingly.
''')
class OpcenterQueryWipDataSetupDetails_1
{

    public static final String NORMAL              = "NORMAL"
    public static final String WIPDATA_SETUP       = "WIPDataSetup"
    public static final String DETAILS_SELECTION   = "DetailsSelection"
    public static final String SS__UOM             = "ss_UOM"
    public static final String WAFER_SCRIBE_NUMBER = "WaferScribeNumber"
    public static final String IS_REQUIRED         = "IsRequired"
    public static final String IS_HIDDEN           = "IsHidden"
    public static final String CURRENT_VALUE       = "CurrentValue"
    public static final String CALCULATION_FORMULA_EXPRESSION = "CalculationFormulaExpression"
    public static  final String IS_CALCULATE_DATA = "IsCalculatedData"

    @DeoBinding(id = "Logger")
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "CamstarService")
    CamstarService camstarService

    @DeoBinding(id = "MaterialManager")
    MaterialManager materialManager

    @DeoBinding(id = "Equipment")
    Equipment equipment

    @DeoBinding(id = "TiContainer")
    TiContainer container

    @DeoExecute
    public void execute()
    {
        def currentPlanName = container.getDataCollectionPlan()
        if (currentPlanName == null || currentPlanName.isEmpty())
        {
            logger.debug("OpcenterQueryWipDataSetupDetails: container '" + container.getId() + "' has no data collection plan — skipping Opcenter query")
            return
        }

        def request = new WIPDataRequest()
        if (resolveServiceName() != "LotMoveOut")
        {
            request.getInputData().setEquipment(equipment.getSystemId())
        }
        request.getInputData().setProcessType(NORMAL)
        request.getInputData().setContainer(container.getId())
        request.getInputData().setServiceName(resolveServiceName())
        request.getRequestData().addCsNode(WIPDATA_SETUP)
        request.getRequestData().addCsNode(DETAILS_SELECTION)
        request.removeExecute()
        def operatorId = new TiEquipmentWrapper(equipment).getOperatorId()
        if (operatorId.trim().length() == 0)
        {
            def errorMessage = PacAllI18n.localize(TiCommonI18n.OPCENTERQUERYWIPDATASETUPDETAILS_ERROR_MESSAGE)
            throw new DeoExecutionException(errorMessage)
        }
        request.getInputData().setEmployee(operatorId)

        def response = camstarService.sendWipData(request)
        if (response.isSuccessful())
        {
            def wipDataObjectId = container.getId() + "_" + currentPlanName
            def existingPlan = materialManager.getDataCollectionPlan(wipDataObjectId)
            if (existingPlan.isPresent())
            {
                materialManager.removeDataCollectionPlan(existingPlan.get())
            }

            def dataCollectionPlan = materialManager.createDataCollectionPlan(wipDataObjectId)
            materialManager.addDataCollectionPlan(dataCollectionPlan)

            boolean isRequiredWipData = false;
            def detailsSelection = response.getResponseData().getDetailsSelection()
            def items = detailsSelection.getDetailsSelectionItems()
            items.forEachRemaining {it ->
                def name = it.getWIPDataName().getName()
                def value = it.getWIPDataValue()
                def waferScribeNumber = it.getWaferScribeNumber()
                def uomParam = it.getChildParameter(SS__UOM)
                def isRequired = Boolean.valueOf(it.getIsRequired());
                def isHidden = Boolean.valueOf(it.getIsHidden())
                def fieldType = it.getFieldType()
                def isCalculatedData = Boolean.valueOf(it.isCalculatedData)

                def dataCollectionItem = dataCollectionPlan.withDataCollectionItem(name)
                dataCollectionItem.setItemData("" + (waferScribeNumber.length() > 0))
                if (uomParam != null)
                {
                    dataCollectionItem.setUom(uomParam.getValue())
                }

                if (isRequired == true && (value.equals("") || value == null))
                {
                    isRequiredWipData = true;
                }

                dataCollectionItem.getPropertyContainer().setString(WAFER_SCRIBE_NUMBER, waferScribeNumber)
                dataCollectionItem.getPropertyContainer().setBoolean(IS_REQUIRED, isRequired)
                dataCollectionItem.getPropertyContainer().setBoolean(IS_HIDDEN, isHidden)
                dataCollectionItem.getPropertyContainer().setString(CURRENT_VALUE, value)
                dataCollectionItem.getPropertyContainer().setBoolean(IS_CALCULATE_DATA, isCalculatedData)
                dataCollectionItem.setFieldType(fieldType)
            }

            def equipmentWrapper = new TiEquipmentWrapper(equipment)
            if (!equipmentWrapper.isWipDataRequired())
            {
                equipmentWrapper.setWipDataRequired(isRequiredWipData)
            }
        }
    }

    def String resolveServiceName()
    {
        return container.getWIPDataServiceNameByWipFlag()
    }
}
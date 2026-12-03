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

package opcenter.OpcenterSubmitWipData

import de.znt.camstar.semisuite.service.dto.WIPDataRequest
import de.znt.discretemfg.domainobject.datacollection.DataCollectionItem
import de.znt.discretemfg.domainobject.datacollection.DataCollectionPlan
import de.znt.discretemfg.domainobject.material.TiContainer
import de.znt.discretemfg.domainobject.resource.Equipment
import de.znt.pac.TiCommonI18n
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.deo.error.DeoExecutionException
import de.znt.pac.domainobject.message.MessageManager
import de.znt.pac.domainobject.wrapper.TiEquipmentWrapper
import de.znt.pac.resources.i18n.PacAllI18n
import de.znt.pac.util.TiUtils
import de.znt.services.camstar.semisuite.CamstarService
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
This DEO makes an API call to the external Opcenter service to submit WIP data for a given container and data collection plan.<br/><br/>
It constructs a <b>WIPDataRequest</b> and sends the request to Opcenter. 
Iterates over the data collection items in the data collection plan, setting WIP data name, value, and optionally the wafer scribe number in the request details. 
If the response is not successful, an error message is logged and a <b>DeoExecutionException</b> is thrown. 
Updates the data collection items with the current value from the response data.
''')
class OpcenterSubmitWipData_1
{

    public static final String NORMAL              = "NORMAL"
    public static final String WAFER_SCRIBE_NUMBER = "WaferScribeNumber"
    public static final String WIP_DATA_VALUE      = "WipDataValue"
    public static final String CURRENT_VALUE       = "CurrentValue"
    public static final String AUTO_WIP_DATA_VALUE = "AutoWipDataValue"
    public static  final String IS_CALCULATE_DATA = "IsCalculatedData"

    @DeoBinding(id = "Logger")
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "UILogger")
    private MessageManager messageManager

    @DeoBinding(id = "Equipment")
    private Equipment equipment

    @DeoBinding(id = "CamstarService")
    private CamstarService camstarService

    @DeoExecute(input = ["TiContainer", "DataCollectionPlan"])
    public void execute(TiContainer container, DataCollectionPlan dataCollectionPlan)
    {
        if (container == null)
        {
            def errorMessage = PacAllI18n.localize(TiCommonI18n.OPCENTERSUBMITWIPDATA_ERROR_CONTAINERISNULL)
            throw new DeoExecutionException(errorMessage)
        }

        if (dataCollectionPlan == null)
        {
            def errorMessage = PacAllI18n.localize(TiCommonI18n.OPCENTERSUBMITWIPDATA_ERROR_DATACOLLECTIONPLANISNULL)
            throw new DeoExecutionException(errorMessage)
        }

        def wipDataService = container.getWIPDataServiceNameByWipFlag()
        def operatorId = new TiEquipmentWrapper(equipment).getOperatorId()
        if (operatorId.trim().length() == 0)
        {
            def errorMessage = PacAllI18n.localize(TiCommonI18n.OPCENTERSUBMITWIPDATA_ERROR_OPERATORIDNOTSET)

            throw new DeoExecutionException(errorMessage)
        }

        def request = new WIPDataRequest()
        def inputData = request.getInputData()
        if (wipDataService != "LotMoveOut")
        {
            request.getInputData().setEquipment(equipment.getSystemId())
        }
        inputData.setProcessType(NORMAL)
        inputData.setContainer(container.getId())
        inputData.setServiceName(wipDataService)
        inputData.setSkipSPCFailureEmail(Boolean.toString(true))
        inputData.setEmployee(operatorId)

        def dataCollectionItems = dataCollectionPlan.getDataCollectionItems()
        for (DataCollectionItem collectionItem : dataCollectionItems)
        {
            def itemWipData = inputData.getDetails().addDetailsItem()

            if (collectionItem.isItemData())
            {
                itemWipData.setWaferScribeNumber(collectionItem.getPropertyContainer().getString(WAFER_SCRIBE_NUMBER, ""))
            }
            itemWipData.setWIPDataName(collectionItem.getId())
            if (collectionItem.getPropertyContainer().getString(AUTO_WIP_DATA_VALUE, "").length() > 0)
            {
                itemWipData.setWIPDataValue(collectionItem.getPropertyContainer().getString(AUTO_WIP_DATA_VALUE, ""))
            }
            else
            {
                itemWipData.setWIPDataValue(collectionItem.getPropertyContainer().getString(WIP_DATA_VALUE, ""))
            }
            itemWipData.setIsCalculatedData(collectionItem.getPropertyContainer().getBoolean(IS_CALCULATE_DATA, false).toString())
        }

        def response = camstarService.sendWipData(request)

        if (!response.isSuccessful())
        {
            String errorDescription = response.getExceptionData().getErrorDescription()
            logger.error(errorDescription)
            throw new DeoExecutionException(errorDescription)
        }

        for (DataCollectionItem collectionItem : dataCollectionItems)
        {
            def wipDataValue
            if (collectionItem.getPropertyContainer().getString(AUTO_WIP_DATA_VALUE, "").length() > 0)
            {
                wipDataValue = collectionItem.getPropertyContainer().getString(AUTO_WIP_DATA_VALUE, "")
            }
            else
            {
                wipDataValue = collectionItem.getPropertyContainer().getString(WIP_DATA_VALUE, "")
            }

            collectionItem.getPropertyContainer().setString(CURRENT_VALUE, wipDataValue)
        }

        def responseData = response.getResponseData()
        def message = TiUtils.createSuccessMessage(messageManager, responseData.getCompletionMsg(), container)
        messageManager.addMessage(message)
    }
}
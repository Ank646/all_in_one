package eap.EapPopulateWipData

import de.znt.discretemfg.domainobject.datacollection.DataCollectionPlan
import de.znt.discretemfg.domainobject.material.Item
import de.znt.discretemfg.domainobject.material.MaterialManager
import de.znt.discretemfg.domainobject.material.TiContainer
import de.znt.mapping.schema.TiMappingConstant
import de.znt.pac.ItemNotFoundException
import de.znt.pac.domainobject.event.EquipmentEvent
import de.znt.pac.domainobject.wrapper.TiEquipmentEventWrapper
import de.znt.pac.mapping.MappingManager
import de.znt.ti.scenario.TiOutbound_OPCENTER
import de.znt.zutil.container.PropertyContainer
import org.apache.commons.logging.*
import groovy.transform.CompileStatic
import de.znt.pac.deo.annotations.*
import de.znt.discretemfg.domainobject.job.TiProcessJob

@CompileStatic
@Deo(description='''
DEO to populate the Wip data collection based on mapping defined.
''')
class EapPopulateWipData_1 {

    public static final String WAFER_SCRIBE_NUMBER = "WaferScribeNumber"
    public static final String AUTO_WIP_DATA_VALUE = "AutoWipDataValue"

    @DeoBinding(id = "Logger")
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "TiOutbound")
    private TiOutbound_OPCENTER tiOutbound

    @DeoBinding(id = "MappingManager")
    MappingManager mappingManager

    @DeoBinding(id = "MaterialManager")
    MaterialManager materialManager

    @DeoBinding(id = "TiProcessJob")
    TiProcessJob tiProcessJob = new TiProcessJob("NULL")

    @DeoBinding
    TiContainer tiContainer = new TiContainer("NULL")

    @DeoBinding
    Item item = new Item("NULL")

    @DeoBinding
    EquipmentEvent equipmentEvent = new EquipmentEvent("NULL")

    @DeoBinding
    String dataCollectionScenario

    @DeoBinding
    Boolean updateOpcenter

    @DeoExecute
    public void execute() {
        def schemaComponent = mappingManager.getSchemaComponentByName(TiMappingConstant.SCHEMA_NAME_WIP_DATA, dataCollectionScenario)
        if (schemaComponent == null)
        {
            return
        }
        def wipDataList = schemaComponent.getSchemaItems()
        def wipDataDetails = new HashMap<Object, String>()
        wipDataList.each {
            def wipDataName = it.getName()
            def wipDataType = it.getType().value()
            def wipDataUnit = it.getUnit().isInteger() ? it.getUnit() : "0"
            def wipDataSource = it.getDescription()
            wipDataDetails.put(wipDataName, wipDataSource)
            wipDataDetails.put(wipDataName + "_TYPE", wipDataType)
            wipDataDetails.put(wipDataName + "_UNIT", wipDataUnit)
        }

        if (item != null && item.getId() != "NULL" && tiContainer != null && tiContainer.getId() != "NULL")
        {
            submitWipData(tiContainer, item, wipDataDetails)
        }
        else if (tiContainer != null && tiContainer.getId() != "NULL")
        {
            submitWipData(tiContainer, null, wipDataDetails)
        }
        else if (tiProcessJob != null && tiProcessJob.getId() != "NULL")
        {
            tiProcessJob.getContainers().each {container ->
                submitWipData(container, null, wipDataDetails)
            }
        }
    }

    private void submitWipData(TiContainer container, Item item, HashMap<Object, String> wipDataDetails)
    {
        def dataCollectionPlanId = container.getId() + "_" + container.getDataCollectionPlan()
        DataCollectionPlan dataCollectionPlan = materialManager.getDataCollectionPlan(dataCollectionPlanId).get()

        if (dataCollectionPlan != null)
        {
            dataCollectionPlan.getDataCollectionItems().each { collectionItem ->
                def wipDataSource = wipDataDetails.get(collectionItem.getId())
                if (wipDataSource != null && wipDataSource.length() > 0)
                {
                    def wipDataType = wipDataDetails.get(collectionItem.getId() + "_TYPE")
                    def wipDataUnit = wipDataDetails.get(collectionItem.getId() + "_UNIT") as Integer
                    if (collectionItem.isItemData())
                    {
                        def waferScribe = collectionItem.getPropertyContainer().getString(WAFER_SCRIBE_NUMBER, "")
                        if (item == null || (item != null && item.getId() == waferScribe))
                        {
                            def wafer = container.getItemByScribeId(waferScribe).get()
                            if (equipmentEvent != null && equipmentEvent.getId() != "NULL")
                            {
                                if (getValueFromEvent(wipDataSource, wipDataType, wipDataUnit) != "")
                                {
                                    collectionItem.getPropertyContainer().setString(AUTO_WIP_DATA_VALUE, getValueFromEvent(wipDataSource, wipDataType, wipDataUnit))
                                }
                            }
                            else
                            {
                                collectionItem.getPropertyContainer().setString(AUTO_WIP_DATA_VALUE, getValueFromPropertyContainer(wafer.getPropertyContainer(), wipDataSource, wipDataType))
                            }
                        }
                    }
                    else
                    {
                        if (equipmentEvent != null && equipmentEvent.getId() != "NULL")
                        {
                            if (getValueFromEvent(wipDataSource, wipDataType, wipDataUnit) != "")
                            {
                                collectionItem.getPropertyContainer().setString(AUTO_WIP_DATA_VALUE, getValueFromEvent(wipDataSource, wipDataType, wipDataUnit))
                            }
                        }
                        else
                        {
                            collectionItem.getPropertyContainer().setString(AUTO_WIP_DATA_VALUE, getValueFromPropertyContainer(container.getPropertyContainer(), wipDataSource, wipDataType))
                        }
                    }
                }
            }
            if (updateOpcenter)
            {
                tiOutbound.handleSubmitWipData(container, dataCollectionPlan)
            }
        }
    }

    private String getValueFromEvent(String eventDataName, String eventDataType, Integer eventDataUnit)
    {
        def wipDataValue = ""
        try
        {
            if (eventDataType == "String" || eventDataType == "Boolean")
            {
                wipDataValue = equipmentEvent.getMatchingStringValueFromAssignedReports(eventDataName)
            }
            else if (eventDataType == "StringArray")
            {
                TiEquipmentEventWrapper equipmentEventWrapper = new TiEquipmentEventWrapper(equipmentEvent)
                def arrayData = equipmentEventWrapper.getStringArrayFromSecsEventReport(eventDataName)
                wipDataValue = (arrayData.length >= eventDataUnit ? arrayData[eventDataUnit-1] : "") + ""
            }
            else if (eventDataType == "BooleanArray")
            {
                TiEquipmentEventWrapper equipmentEventWrapper = new TiEquipmentEventWrapper(equipmentEvent)
                def arrayData = equipmentEventWrapper.getBooleanArrayFromSecsEventReport(eventDataName)
                wipDataValue = (arrayData.length >= eventDataUnit ? arrayData[eventDataUnit-1].toString() : "") + ""
            }
            else if (eventDataType == "IntegerArray")
            {
                TiEquipmentEventWrapper equipmentEventWrapper = new TiEquipmentEventWrapper(equipmentEvent)
                def arrayData = equipmentEventWrapper.getIntegerArrayFromSecsEventReport(eventDataName)
                wipDataValue = (arrayData.length >= eventDataUnit ? arrayData[eventDataUnit-1].toString() : "") + ""
            }
            else if (eventDataType == "LongArray")
            {
                TiEquipmentEventWrapper equipmentEventWrapper = new TiEquipmentEventWrapper(equipmentEvent)
                def arrayData = equipmentEventWrapper.getLongArrayFromSecsEventReport(eventDataName)
                wipDataValue = (arrayData.length >= eventDataUnit ? arrayData[eventDataUnit-1].toString() : "") + ""
            }
            else if (eventDataType == "ShortArray")
            {
                TiEquipmentEventWrapper equipmentEventWrapper = new TiEquipmentEventWrapper(equipmentEvent)
                def arrayData = equipmentEventWrapper.getShortArrayFromSecsEventReport(eventDataName)
                wipDataValue = (arrayData.length >= eventDataUnit ? arrayData[eventDataUnit-1].toString() : "") + ""
            }
            else if (eventDataType == "ByteArray")
            {
                TiEquipmentEventWrapper equipmentEventWrapper = new TiEquipmentEventWrapper(equipmentEvent)
                def arrayData = equipmentEventWrapper.getByteArrayFromSecsEventReport(eventDataName)
                wipDataValue = (arrayData.length >= eventDataUnit ? arrayData[eventDataUnit-1].toString() : "") + ""
            }
            else if (eventDataType == "FloatArray")
            {
                TiEquipmentEventWrapper equipmentEventWrapper = new TiEquipmentEventWrapper(equipmentEvent)
                def arrayData = equipmentEventWrapper.getFloatArrayFromSecsEventReport(eventDataName)
                wipDataValue = (arrayData.length >= eventDataUnit ? arrayData[eventDataUnit-1].toString() : "") + ""
            }
            else if (eventDataType == "DoubleArray")
            {
                TiEquipmentEventWrapper equipmentEventWrapper = new TiEquipmentEventWrapper(equipmentEvent)
                def arrayData = equipmentEventWrapper.getDoubleArrayFromSecsEventReport(eventDataName)
                wipDataValue = (arrayData.length >= eventDataUnit ? arrayData[eventDataUnit-1].toString() : "") + ""
            }
            else
            {
                wipDataValue = equipmentEvent.getMatchingNumberValueFromAssignedReports(eventDataName) + ""
            }
        }
        catch (ItemNotFoundException e)
        {

        }
        return wipDataValue
    }

    private String getValueFromPropertyContainer(PropertyContainer propertyContainer, String dataName, String dataType)
    {
        def wipDataValue = ""
        if (dataType == "String" || dataType == "Boolean")
        {
            wipDataValue = propertyContainer.getString(dataName, "")
        }
        else
        {
            wipDataValue = propertyContainer.getNumber(dataName, 0).toString()
        }
        return wipDataValue
    }
}